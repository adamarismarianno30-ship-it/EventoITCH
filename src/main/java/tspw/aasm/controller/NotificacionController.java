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

import tspw.aasm.model.Usuario;
import tspw.aasm.service.INotificacionService;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/notificacion")
public class NotificacionController {

    @Autowired private INotificacionService notificacionService;
    @Autowired private IUsuarioService usuarioService;

    @GetMapping({"", "/", "/lista"})
    public String listar(Authentication authentication, Model model) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        boolean administra = actual != null && (actual.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR
                || actual.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR);
        model.addAttribute("listaNotificacion", actual == null ? java.util.List.of()
                : administra ? notificacionService.buscarTodasNotificaciones()
                        : notificacionService.buscarNotificacionesPorUsuario(actual.getIdUsuario()));
        model.addAttribute("activeTab", "notificacion");
        return "notificacion/listaNotificacion";
    }

    @PostMapping("/leida")
    public String marcarLeida(@RequestParam("id") int id, Authentication authentication,
            RedirectAttributes attributes) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        if (actual != null && (actual.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR
                || actual.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR)) {
            notificacionService.marcarComoLeida(id);
        } else if (actual != null) {
            notificacionService.marcarComoLeida(id, actual.getIdUsuario());
        }
        attributes.addFlashAttribute("msg", "Notificación marcada como leída, cuando corresponde a tu cuenta.");
        return "redirect:/notificacion/lista";
    }
}
