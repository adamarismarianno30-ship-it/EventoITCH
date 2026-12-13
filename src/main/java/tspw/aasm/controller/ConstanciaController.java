package tspw.aasm.controller;

import java.nio.file.Files;
import java.nio.file.Path;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.Repository.ConstanciaRepository;
import tspw.aasm.model.Constancia;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IConstanciaService;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/constancias")
public class ConstanciaController {

    @Autowired private IConstanciaService constanciaService;
    @Autowired private ConstanciaRepository repoConstancia;
    @Autowired private IUsuarioService usuarioService;

    @Value("${file.upload-dir}")
    private String uploadDirString;

    @GetMapping("/mis-constancias")
    public String misConstancias(Authentication authentication, Model model) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        model.addAttribute("listaConstancias", actual == null ? java.util.List.of()
                : constanciaService.buscarPorUsuario(actual.getIdUsuario()));
        return "constancia/misConstancias";
    }

    @PostMapping("/generar")
    public String generar(@org.springframework.web.bind.annotation.RequestParam("idEvento") int idEvento,
            RedirectAttributes attributes) {
        try {
            var lista = constanciaService.generarPorEvento(idEvento);
            attributes.addFlashAttribute("msg", "Constancias procesadas. Documentos disponibles: " + lista.size());
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/evento/listarevento";
    }

    @GetMapping("/pdf/{id}")
    public ResponseEntity<byte[]> verPdf(@PathVariable int id, Authentication authentication) {
        Constancia constancia = repoConstancia.findById(id).orElse(null);
        if (constancia == null) return ResponseEntity.notFound().build();
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        boolean administra = actual != null && (actual.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR
                || actual.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR);
        if (actual == null || (!administra && !actual.getIdUsuario().equals(constancia.getUsuario().getIdUsuario())))
            return ResponseEntity.status(403).build();
        try {
            Path base = Path.of(uploadDirString).toAbsolutePath().normalize();
            Path archivo = base.resolve(constancia.getUrlDocumentoPDF()).normalize();
            if (!archivo.startsWith(base) || !Files.exists(archivo)) return ResponseEntity.notFound().build();
            byte[] contenido = Files.readAllBytes(archivo);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.inline().filename("constancia-" + constancia.getFolioUnico() + ".pdf").build().toString())
                    .body(contenido);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
