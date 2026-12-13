package tspw.aasm.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;

import tspw.aasm.Repository.SolicitudPerfilRepository;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.SolicitudPerfil;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    @Autowired
    private SolicitudPerfilRepository repoSolicitud;

    @Autowired
    private UsuarioRepository repoUsuario;

    @Autowired
    private IUsuarioService usuarioService;

    // Mostrar formulario para solicitar perfil
    @GetMapping("/solicitar")
    public String solicitarPerfil() {
        return "perfil/solicitarPerfil";
    }

    // Guardar solicitud del invitado
    @PostMapping("/solicitar")
    public String enviarSolicitud(
            String perfilSolicitado,
            String motivo,
            Authentication authentication,
            RedirectAttributes attributes) {

        Usuario usuario = usuarioService.buscarUsuarioPorUsername(authentication.getName());

        try {
            if (usuario == null || usuario.getTipoUsuario() != Usuario.TipoUsuario.INVITADO) {
                throw new IllegalArgumentException(
                        "Solamente los usuarios invitados pueden solicitar un perfil.");
            }

            List<SolicitudPerfil> solicitudes = repoSolicitud
                    .findByUsuario_IdUsuarioOrderByFechaSolicitudDesc(usuario.getIdUsuario());

            boolean pendiente = solicitudes.stream()
                    .anyMatch(s -> s.getEstado() == SolicitudPerfil.EstadoSolicitud.PENDIENTE);

            if (pendiente) {
                throw new IllegalArgumentException(
                        "Ya tienes una solicitud pendiente de revisión.");
            }

            Usuario.TipoUsuario tipo = Usuario.TipoUsuario.valueOf(perfilSolicitado);

            if (tipo != Usuario.TipoUsuario.ESTUDIANTE
                    && tipo != Usuario.TipoUsuario.DOCENTE) {
                throw new IllegalArgumentException("El perfil seleccionado no es válido.");
            }

            SolicitudPerfil solicitud = new SolicitudPerfil();
            solicitud.setUsuario(usuario);
            solicitud.setPerfilSolicitado(tipo);
            solicitud.setMotivo(motivo);
            solicitud.setEstado(SolicitudPerfil.EstadoSolicitud.PENDIENTE);

            repoSolicitud.save(solicitud);

            attributes.addFlashAttribute("msg",
                    "¡Solicitud enviada correctamente! Tu solicitud está pendiente de revisión.");

        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/perfil/mis-solicitudes";
    }

    // Consultar las solicitudes propias
    @GetMapping("/mis-solicitudes")
    public String misSolicitudes(Authentication authentication, Model model) {

        Usuario usuario = usuarioService.buscarUsuarioPorUsername(authentication.getName());

        model.addAttribute("listaSolicitudes", repoSolicitud
                .findByUsuario_IdUsuarioOrderByFechaSolicitudDesc(usuario.getIdUsuario()));

        return "perfil/misSolicitudes";
    }

    // Mostrar solicitudes pendientes al administrador
    @GetMapping("/admin/solicitudes")
    public String solicitudesAdmin(Model model) {

        model.addAttribute("listaSolicitudes", repoSolicitud
                .findByEstadoOrderByFechaSolicitudDesc(
                        SolicitudPerfil.EstadoSolicitud.PENDIENTE));

        return "perfil/solicitudesAdmin";
    }

    // Aprobar solicitud
    @PostMapping("/admin/aprobar/{id}")
    public String aprobarSolicitud(
            @PathVariable Integer id,
            RedirectAttributes attributes) {

        SolicitudPerfil solicitud = repoSolicitud.findById(id).orElse(null);

        if (solicitud == null
                || solicitud.getEstado() != SolicitudPerfil.EstadoSolicitud.PENDIENTE) {

            attributes.addFlashAttribute("error",
                    "La solicitud no existe o ya fue atendida.");

            return "redirect:/perfil/admin/solicitudes";
        }

        Usuario usuario = solicitud.getUsuario();

        if (usuario.getTipoUsuario() != Usuario.TipoUsuario.INVITADO) {
            attributes.addFlashAttribute("error",
                    "El usuario ya cuenta con otro perfil.");

            return "redirect:/perfil/admin/solicitudes";
        }

        // Cambiar el perfil del usuario
        usuario.setTipoUsuario(solicitud.getPerfilSolicitado());
        repoUsuario.save(usuario);

        // Marcar la solicitud como aprobada
        solicitud.setEstado(SolicitudPerfil.EstadoSolicitud.APROBADA);
        solicitud.setObservaciones("Solicitud aprobada por el administrador.");

        repoSolicitud.save(solicitud);

        attributes.addFlashAttribute("msg",
                "Solicitud aprobada correctamente. El perfil del usuario ha sido actualizado.");

        return "redirect:/perfil/admin/solicitudes";
    }

    // Rechazar solicitud
    @PostMapping("/admin/rechazar/{id}")
    public String rechazarSolicitud(
            @PathVariable Integer id,
            String observaciones,
            RedirectAttributes attributes) {

        SolicitudPerfil solicitud = repoSolicitud.findById(id).orElse(null);

        if (solicitud == null
                || solicitud.getEstado() != SolicitudPerfil.EstadoSolicitud.PENDIENTE) {

            attributes.addFlashAttribute("error",
                    "La solicitud no existe o ya fue atendida.");

            return "redirect:/perfil/admin/solicitudes";
        }

        solicitud.setEstado(SolicitudPerfil.EstadoSolicitud.RECHAZADA);
        solicitud.setObservaciones(observaciones);

        repoSolicitud.save(solicitud);

        attributes.addFlashAttribute("msg",
                "La solicitud ha sido rechazada.");

        return "redirect:/perfil/admin/solicitudes";
    }
}