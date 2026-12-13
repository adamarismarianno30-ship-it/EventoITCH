package tspw.aasm.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.Repository.DiaExcepcionRepository;
import tspw.aasm.model.DiaExcepcion;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/agenda/excepciones")
public class DiaExcepcionController {

    @Autowired private DiaExcepcionRepository repoDiaExcepcion;
    @Autowired private IUsuarioService usuarioService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("listaExcepciones", repoDiaExcepcion.findAll());
        return "agenda/diasExcepcion";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam("fecha") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            if (fecha == null || fecha.isBefore(LocalDate.now(ZoneId.of("America/Mexico_City"))))
                throw new IllegalArgumentException("La fecha de excepción no puede ser pasada.");
            DiaExcepcion excepcion = repoDiaExcepcion.findByFecha(fecha).orElse(new DiaExcepcion());
            excepcion.setFecha(fecha);
            excepcion.setHabilitado(true);
            excepcion.setUsuarioCreador(usuarioService.buscarUsuarioPorUsername(authentication.getName()));
            repoDiaExcepcion.save(excepcion);
            attributes.addFlashAttribute("msg", "Fecha extraordinaria habilitada.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/agenda/excepciones";
    }

    @PostMapping("/deshabilitar")
    public String deshabilitar(@RequestParam("id") int id, RedirectAttributes attributes) {
        repoDiaExcepcion.findById(id).ifPresent(d -> { d.setHabilitado(false); repoDiaExcepcion.save(d); });
        attributes.addFlashAttribute("msg", "La excepción fue deshabilitada.");
        return "redirect:/agenda/excepciones";
    }
}
