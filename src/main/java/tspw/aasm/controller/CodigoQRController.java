package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import tspw.aasm.model.CodigoQR;
import tspw.aasm.model.Evento;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.ICodigoQRService;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/codigoqr")
public class CodigoQRController {

    @Autowired private ICodigoQRService codigoQRService;
    @Autowired private IUsuarioService usuarioService;

    private String urlActual() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }

    private boolean esOrganizadorOAdministrador(Usuario usuario) {
        return usuario != null && (usuario.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR
                || usuario.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR);
    }

    @GetMapping({"", "/", "/lista"})
    public String listar(Model model) {
        model.addAttribute("listaEventosQR", codigoQRService.buscarEventosConResumen());
        model.addAttribute("activeTab", "codigoqr");
        return "codigoqr/listaCodigoQR";
    }

    // Un solo QR para cada evento. No muestra los QR personales de los inscritos.
    @GetMapping("/evento/{idEvento}")
    public String verCodigoEvento(@PathVariable int idEvento, Model model,
            RedirectAttributes attributes) {
        Evento evento = codigoQRService.buscarEventoPorId(idEvento);
        if (evento == null) {
            attributes.addFlashAttribute("error", "No se encontró el evento seleccionado.");
            return "redirect:/codigoqr/lista";
        }
        model.addAttribute("eventoQR", evento);
        model.addAttribute("codigoEventoQR", codigoQRService.obtenerOCrearCodigoEvento(idEvento));
        model.addAttribute("activeTab", "codigoqr");
        return "codigoqr/codigosPorEvento";
    }

    // Cada participante consulta únicamente sus propios QR personales.
    @GetMapping("/mis-codigos")
    public String misCodigos(Authentication authentication, Model model) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        if (actual == null) {
            return "redirect:/login";
        }
        codigoQRService.actualizarImagenesPorUsuario(actual.getIdUsuario(), urlActual());
        model.addAttribute("listaCodigoQR", codigoQRService.buscarCodigosPorUsuario(actual.getIdUsuario()));
        model.addAttribute("usuarioQR", actual);
        model.addAttribute("activeTab", "codigoqr");
        return "codigoqr/misCodigosQR";
    }

    // Cámara para que estudiante, docente o invitado lea el QR del evento.
    @GetMapping("/escanear-evento")
    public String escanearCodigoEvento(Model model) {
        model.addAttribute("tituloEscaner", "Registrar asistencia por QR");
        model.addAttribute("descripcionEscaner", "Escanea el código QR que muestra el organizador o administrador para registrar tu propia asistencia.");
        model.addAttribute("accionEscaneo", "/codigoqr/registrar-asistencia-evento");
        model.addAttribute("urlVolver", "/asistencia/mis-asistencias");
        return "codigoqr/escanear";
    }

    // Cámara para que organizador o administrador lea el QR personal de un participante.
    @GetMapping("/escanear-personal")
    public String escanearCodigoPersonal(Model model) {
        model.addAttribute("tituloEscaner", "Escanear código personal");
        model.addAttribute("descripcionEscaner", "Escanea el código QR personal que muestra el estudiante, docente o invitado para registrar su asistencia.");
        model.addAttribute("accionEscaneo", "/codigoqr/validar");
        model.addAttribute("urlVolver", "/asistencia/lista");
        return "codigoqr/escanear";
    }

    @PostMapping("/registrar-asistencia-evento")
    public String registrarConCodigoEvento(@RequestParam("codigo") String codigo,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
            attributes.addFlashAttribute("msg",
                    codigoQRService.registrarAsistenciaConCodigoEvento(codigo, actual));
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/asistencia/mis-asistencias";
    }

    // Compatibilidad con el QR personal: si la cámara nativa abre su URL,
    // solo una sesión de organizador/administrador puede validar el código.
    @GetMapping("/validar")
    public String validarDesdeQR(@RequestParam("codigo") String codigo,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
            if (!esOrganizadorOAdministrador(actual)) {
                throw new IllegalArgumentException("Solo el organizador o administrador puede validar códigos personales.");
            }
            attributes.addFlashAttribute("msg", codigoQRService.validarCodigo(codigo));
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/asistencia/lista";
    }

    @PostMapping("/validar")
    public String validarCodigoPersonal(@RequestParam("codigo") String codigo,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
            if (!esOrganizadorOAdministrador(actual)) {
                throw new IllegalArgumentException("Solo el organizador o administrador puede validar códigos personales.");
            }
            attributes.addFlashAttribute("msg", codigoQRService.validarCodigo(codigo));
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/asistencia/lista";
    }

    @GetMapping("/asistencia/{idAsistencia}")
    public String verCodigoAsistencia(@PathVariable int idAsistencia, Authentication authentication,
            Model model, RedirectAttributes attributes) {
        CodigoQR codigo = codigoQRService.buscarCodigoPorAsistencia(idAsistencia);
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        if (!esOrganizadorOAdministrador(actual)) {
            attributes.addFlashAttribute("error", "Únicamente el organizador o administrador puede consultar códigos personales.");
            return "redirect:/asistencia/mis-asistencias";
        }
        if (codigo == null) {
            attributes.addFlashAttribute("error", "No se encontró el código QR de esta fecha.");
            return "redirect:/asistencia/lista";
        }
        codigoQRService.actualizarImagenesPorUsuario(codigo.getInscripcion().getUsuario().getIdUsuario(), urlActual());
        codigo = codigoQRService.buscarCodigoPorAsistencia(idAsistencia);
        model.addAttribute("codigoQR", codigo);
        model.addAttribute("usuarioSesion", actual);
        return "codigoqr/verCodigoQR";
    }
}
