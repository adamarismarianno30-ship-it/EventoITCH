package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tspw.aasm.model.Categoria;
import tspw.aasm.service.ICategoriaService;

@Controller
@RequestMapping("/categoria")
public class CategoriaController {

    @Autowired
    private ICategoriaService categoriaService;

    @GetMapping({"", "/"})
    public String inicioCategoria() {
        return "redirect:/categoria/listacategoria";
    }

    @GetMapping("/listacategoria")
    public String mostrarListaCategoria(
            @RequestParam(name = "buscador", required = false) String buscador,
            Model model) {
        model.addAttribute("listaCategoria", (buscador == null || buscador.isBlank())
                ? categoriaService.buscarTodasCategoria()
                : categoriaService.buscarCategoria(buscador));
        model.addAttribute("buscador", buscador == null ? "" : buscador);
        model.addAttribute("activeTab", "categoria");
        return "categoria/listaCategoria";
    }

    @GetMapping("/nuevacategoria")
    public String registrarCategoria(Model model) {
        model.addAttribute("categoria", new Categoria());
        model.addAttribute("activeTab", "categoria");
        return "categoria/formCategoria";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") int idCategoria, Model model,
            RedirectAttributes attributes) {
        Categoria categoria = categoriaService.buscarcategoriaPorId(idCategoria);
        if (categoria == null) {
            attributes.addFlashAttribute("error", "No se encontró la categoría solicitada.");
            return "redirect:/categoria/listacategoria";
        }
        model.addAttribute("categoria", categoria);
        model.addAttribute("activeTab", "categoria");
        return "categoria/formCategoria";
    }

    @PostMapping("/guardar")
    public String guardarCategoria(Categoria categoria, RedirectAttributes attributes) {
        if (categoria.getNombre() == null || categoria.getNombre().isBlank()) {
            attributes.addFlashAttribute("error", "Escribe el nombre de la categoría.");
            return "redirect:/categoria/nuevacategoria";
        }
        categoriaService.guardarCategoria(categoria);
        attributes.addFlashAttribute("msg", "Categoría guardada correctamente.");
        return "redirect:/categoria/listacategoria";
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleCategoria(@PathVariable("id") int idCategoria,
            Model model, RedirectAttributes attributes) {
        Categoria categoria = categoriaService.buscarcategoriaPorId(idCategoria);
        if (categoria == null) {
            attributes.addFlashAttribute("error", "No se encontró la categoría solicitada.");
            return "redirect:/categoria/listacategoria";
        }
        model.addAttribute("categoria", categoria);
        model.addAttribute("activeTab", "categoria");
        return "categoria/detalleCategoria";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarCategoria(@PathVariable("id") int idCategoria,
            RedirectAttributes attributes) {
        categoriaService.eliminarCategoria(idCategoria);
        attributes.addFlashAttribute("msg", "Categoría desactivada correctamente.");
        return "redirect:/categoria/listacategoria";
    }
}
