package tspw.aasm.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.Repository.AsistenciaRepository;
import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.Repository.ReporteGeneradoRepository;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.dto.ReporteAsistenciaDTO;
import tspw.aasm.model.Evento;
import tspw.aasm.model.ReporteGenerado;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.ReportePdfService;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    @Autowired private AsistenciaRepository repoAsistencia;
    @Autowired private EventoRepository repoEvento;
    @Autowired private ReporteGeneradoRepository repoReporte;
    @Autowired private UsuarioRepository repoUsuario;
    @Autowired private ReportePdfService pdfService;

    @Value("${file.upload-dir}")
    private String uploadDirString;

    @GetMapping({"", "/"})
    public String consultar(@RequestParam(name = "desde", required = false) LocalDate desde,
            @RequestParam(name = "hasta", required = false) LocalDate hasta,
            @RequestParam(name = "idEvento", required = false) Integer idEvento,
            Model model, RedirectAttributes attributes) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        if (desde == null) desde = hoy;
        if (hasta == null) hasta = desde;
        if (hasta.isBefore(desde)) {
            attributes.addFlashAttribute("error", "La fecha final no puede ser anterior a la fecha inicial.");
            return "redirect:/reportes";
        }
        if (idEvento != null && repoEvento.findById(idEvento).isEmpty()) {
            attributes.addFlashAttribute("error", "El evento seleccionado no existe.");
            return "redirect:/reportes";
        }
        List<ReporteAsistenciaDTO> resultados = consultarDatos(desde, hasta, idEvento);
        long total = resultados.stream().mapToLong(r -> r.getTotalEstudiantes() == null ? 0 : r.getTotalEstudiantes()).sum();
        Evento evento = idEvento == null ? null : repoEvento.findById(idEvento).orElse(null);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("eventoSeleccionado", evento);
        model.addAttribute("listaEvento", repoEvento.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus())).toList());
        model.addAttribute("resultados", resultados);
        model.addAttribute("totalEstudiantes", total);
        model.addAttribute("nombresEventos", resultados.stream().map(ReporteAsistenciaDTO::getNombreEvento).toList());
        model.addAttribute("cantidadesEventos", resultados.stream().map(ReporteAsistenciaDTO::getTotalEstudiantes).toList());
        model.addAttribute("historialReportes", repoReporte.findTop20ByOrderByFechaGeneracionDesc());
        model.addAttribute("activeTab", "reportes");
        return "reporte/listaReportes";
    }

    @GetMapping("/ver-pdf")
    public ResponseEntity<byte[]> verPdf(@RequestParam LocalDate desde, @RequestParam LocalDate hasta,
            @RequestParam(name = "idEvento", required = false) Integer idEvento,
            @RequestParam(name = "vistaPrevia", defaultValue = "false") boolean vistaPrevia,
            Authentication authentication) {
        return crearRespuestaPdf(desde, hasta, idEvento, authentication, true, !vistaPrevia);
    }

    @GetMapping("/descargar-pdf")
    public ResponseEntity<byte[]> descargarPdf(@RequestParam LocalDate desde, @RequestParam LocalDate hasta,
            @RequestParam(name = "idEvento", required = false) Integer idEvento, Authentication authentication) {
        return crearRespuestaPdf(desde, hasta, idEvento, authentication, false, true);
    }

    private ResponseEntity<byte[]> crearRespuestaPdf(LocalDate desde, LocalDate hasta, Integer idEvento,
            Authentication authentication, boolean inline, boolean guardarHistorial) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) return ResponseEntity.badRequest().build();
        Evento evento = idEvento == null ? null : repoEvento.findById(idEvento).orElse(null);
        if (idEvento != null && evento == null) return ResponseEntity.notFound().build();

        List<ReporteAsistenciaDTO> resultados = consultarDatos(desde, hasta, idEvento);
        byte[] pdf = pdfService.generarPdf(resultados, desde, hasta, evento == null ? null : evento.getTitulo());
        String nombre = "reporte-asistencia-" + desde + "-" + hasta + ".pdf";
        String rutaRelativa = "reportes/" + nombre;
        try {
            Path base = Path.of(uploadDirString).toAbsolutePath().normalize();
            Path directorio = base.resolve("reportes").normalize();
            Files.createDirectories(directorio);
            Path archivo = directorio.resolve(nombre).normalize();
            if (!archivo.startsWith(directorio)) return ResponseEntity.badRequest().build();
            Files.write(archivo, pdf);

            if (guardarHistorial) {
                ReporteGenerado registro = new ReporteGenerado();
                Usuario usuario = repoUsuario.findByUsername(authentication.getName()).orElse(null);
                registro.setUsuario(usuario);
                registro.setTipoReporte("ASISTENCIA_ESTUDIANTES");
                registro.setParametrosFiltro("desde=" + desde + "; hasta=" + hasta + "; idEvento=" + idEvento);
                registro.setFechaGeneracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
                registro.setDatosResumen(resumen(resultados));
                registro.setUrlDocumentoPDF(rutaRelativa);
                repoReporte.save(registro);
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

        ContentDisposition disposition = inline ? ContentDisposition.inline().filename(nombre).build()
                : ContentDisposition.attachment().filename(nombre).build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString()).body(pdf);
    }

    private List<ReporteAsistenciaDTO> consultarDatos(LocalDate desde, LocalDate hasta, Integer idEvento) {
        return repoAsistencia.generarReporteEstudiantes(desde, hasta, idEvento, Usuario.TipoUsuario.ESTUDIANTE);
    }

    private String resumen(List<ReporteAsistenciaDTO> resultados) {
        return resultados.stream().map(r -> r.getNombreEvento() + ": " + r.getTotalEstudiantes())
                .reduce((a, b) -> a + " | " + b).orElse("Sin asistencias en el periodo");
    }
}
