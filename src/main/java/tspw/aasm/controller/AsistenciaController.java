package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.service.IAsistenciaService;
import tspw.aasm.service.IUsuarioService;
import org.springframework.web.bind.annotation.PathVariable;
import tspw.aasm.model.Usuario;

@Controller
@RequestMapping("/asistencia")
public class AsistenciaController {

    @Autowired private IAsistenciaService asistenciaService;
    @Autowired private IUsuarioService usuarioService;

    @GetMapping({"", "/", "/lista"})
    public String listar(Authentication authentication, Model model) {
        model.addAttribute("listaAsistencia", asistenciaService.buscarTodasAsistencias());
        model.addAttribute("activeTab", "asistencia");
        model.addAttribute("esAdministrador", authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ADMINISTRADOR".equals(a.getAuthority())));
        model.addAttribute("esOrganizador", authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ORGANIZADOR".equals(a.getAuthority()) || "ADMINISTRADOR".equals(a.getAuthority())));
        model.addAttribute("esParticipanteQr", false);
        return "asistencia/listaAsistencia";
    }

    @GetMapping("/mis-asistencias")
    public String misAsistencias(Authentication authentication, Model model) {
        var usuario = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        model.addAttribute("listaAsistencia", usuario == null ? java.util.List.of()
                : asistenciaService.buscarAsistenciasPorUsuario(usuario.getIdUsuario()));
        model.addAttribute("esConsultaPersonal", true);
        model.addAttribute("esAdministrador", false);
        model.addAttribute("esOrganizador", false);
        model.addAttribute("esParticipanteQr", usuario != null
                && (usuario.getTipoUsuario() == Usuario.TipoUsuario.ESTUDIANTE
                    || usuario.getTipoUsuario() == Usuario.TipoUsuario.DOCENTE
                    || usuario.getTipoUsuario() == Usuario.TipoUsuario.INVITADO));
        return "asistencia/listaAsistencia";
    }

    @PostMapping("/editar")
    public String editarAsistencia(@RequestParam("id") int id,
            @RequestParam("asistio") boolean asistio, Authentication authentication,
            RedirectAttributes attributes) {
        try {
            asistenciaService.editarAsistencia(id, asistio, authentication.getName());
            attributes.addFlashAttribute("msg", "La corrección de asistencia fue guardada.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/asistencia/lista";
    }

 // Buscar estudiantes para consultar sus asistencias.
    @GetMapping("/alumnos")
    public String buscarAlumnos(
            @RequestParam(defaultValue = "") String buscar,
            Model model) {

        model.addAttribute("listaAlumnos",
                asistenciaService.buscarEstudiantes(buscar));

        model.addAttribute("busqueda", buscar);

        return "asistencia/alumnos";
    }

    // Consultar las asistencias de un estudiante seleccionado.
    @GetMapping("/alumnos/{idUsuario}")
    public String asistenciasAlumno(
            @PathVariable int idUsuario,
            Model model) {

        Usuario alumno = asistenciaService.buscarEstudiantePorId(idUsuario);

        model.addAttribute("alumnoConsultado", alumno);

        model.addAttribute("listaAsistencia",
                asistenciaService.buscarAsistenciasPorUsuario(idUsuario));

        model.addAttribute("esConsultaPersonal", true);
        model.addAttribute("esAdministrador", false);
        model.addAttribute("esOrganizador", false);
        model.addAttribute("esParticipanteQr", false);

        return "asistencia/listaAsistencia";
    }
}
