package tspw.aasm.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tspw.aasm.model.Espacio;
import tspw.aasm.service.IEspacioService;

@Controller
@RequestMapping("/espacio")
public class EspacioController {

    @Value("${file.upload-dir}")
    private String uploadDirString;

    @Autowired
    private IEspacioService espacioService;

    @GetMapping({"", "/"})
    public String inicioEspacio() {
        return "redirect:/espacio/listarespacio";
    }

    @GetMapping("/listarespacio")
    public String mostrarListaEspacio(
            @RequestParam(name = "buscador", required = false) String buscador,
            Model model) {
        model.addAttribute("listaEspacio", (buscador == null || buscador.isBlank())
                ? espacioService.buscarTodosEspacios()
                : espacioService.buscarEspacios(buscador));
        model.addAttribute("buscador", buscador == null ? "" : buscador);
        model.addAttribute("activeTab", "espacio");
        return "espacio/listaEspacio";
    }

    @GetMapping("/crearespacio")
    public String crearEspacio(Model model) {
        prepararFormulario(new Espacio(), model);
        return "espacio/formEspacio";
    }

    @GetMapping("/editar/{id}")
    public String editarEspacio(@PathVariable("id") int idEspacio,
            Model model, RedirectAttributes attributes) {
        Espacio espacio = espacioService.buscarEspacioPorId(idEspacio);
        if (espacio == null) {
            attributes.addFlashAttribute("error", "No se encontró el espacio solicitado.");
            return "redirect:/espacio/listarespacio";
        }
        prepararFormulario(espacio, model);
        return "espacio/formEspacio";
    }

    private void prepararFormulario(Espacio espacio, Model model) {
        model.addAttribute("espacio", espacio);
        model.addAttribute("tiposEspacio", Espacio.TipoEspacio.values());
        model.addAttribute("estadosEspacio", Espacio.EstadoEspacio.values());
        model.addAttribute("activeTab", "espacio");
    }

    @PostMapping("/guardar")
    public String guardarEspacio(Espacio espacio,
            @RequestParam(name = "archivo", required = false) MultipartFile archivo,
            RedirectAttributes attributes) {

        Espacio espacioAnterior = null;
        if (espacio.getIdEspacio() != null) {
            espacioAnterior = espacioService.buscarEspacioPorId(espacio.getIdEspacio());
        } else if (espacio.getNombre() != null && !espacio.getNombre().isBlank()) {
            // Permite que un espacio previamente desactivado se actualice y reactive.
            espacioAnterior = espacioService.buscarEspacioPorNombre(espacio.getNombre().trim());
            if (espacioAnterior != null) {
                espacio.setIdEspacio(espacioAnterior.getIdEspacio());
            }
        }

        String fotoAnterior = espacioAnterior == null ? null : espacioAnterior.getFotoLugar();
        String fotoNueva = null;

        try {
            if (archivo != null && !archivo.isEmpty()) {
                fotoNueva = guardarImagen(archivo);
                espacio.setFotoLugar(fotoNueva);
            } else if (espacioAnterior != null) {
                // Si no se elige otra fotografía, se conserva la que ya tenía el espacio.
                espacio.setFotoLugar(espacioAnterior.getFotoLugar());
            } else if (espacio.getFotoLugar() == null || espacio.getFotoLugar().isBlank()) {
                espacio.setFotoLugar("noImagen.jpg");
            }

            espacioService.guardarEspacio(espacio);

            if (fotoAnterior != null && !fotoAnterior.equals("noImagen.jpg")
                    && !fotoAnterior.equals(espacio.getFotoLugar())) {
                eliminarImagenSiYaNoSeUsa(fotoAnterior, espacio.getIdEspacio());
            }

            attributes.addFlashAttribute("msg", "Espacio guardado correctamente.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", "No fue posible guardar el espacio o su imagen: " + e.getMessage());
        }
        return "redirect:/espacio/listarespacio";
    }

    private String guardarImagen(MultipartFile archivo) throws IOException {
        Path directorio = obtenerDirectorioImagenes();
        String nombreOriginal = archivo.getOriginalFilename();
        if (nombreOriginal == null || nombreOriginal.isBlank()) {
            throw new IOException("El archivo no tiene un nombre válido.");
        }

        // Evita rutas enviadas desde el navegador y conserva el nombre del archivo como en el ZIP.
        String nombreLimpio = Paths.get(nombreOriginal.replace("\\", "/")).getFileName().toString();
        if (nombreLimpio.equalsIgnoreCase("noImagen.jpg")) {
            throw new IOException("Ese nombre está reservado para la imagen predeterminada.");
        }

        Path destino = directorio.resolve(nombreLimpio).normalize();
        if (!destino.getParent().equals(directorio)) {
            throw new IOException("Nombre de archivo no válido.");
        }
        Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);
        return nombreLimpio;
    }

    private Path obtenerDirectorioImagenes() throws IOException {
        Path directorio = Paths.get(uploadDirString).toAbsolutePath().normalize();
        Files.createDirectories(directorio);
        return directorio;
    }

    private void eliminarImagenSiYaNoSeUsa(String nombreImagen, Integer idEspacio) {
        if (nombreImagen == null || nombreImagen.isBlank() || nombreImagen.equals("noImagen.jpg")) return;
        if (espacioService.imagenEnUso(nombreImagen, idEspacio)) return;
        try {
            Files.deleteIfExists(obtenerDirectorioImagenes().resolve(nombreImagen).normalize());
        } catch (IOException e) {
            System.err.println("No se pudo eliminar la imagen " + nombreImagen + ": " + e.getMessage());
        }
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleEspacio(@PathVariable("id") int idEspacio,
            Model model, RedirectAttributes attributes) {
        Espacio espacio = espacioService.buscarEspacioPorId(idEspacio);
        if (espacio == null) {
            attributes.addFlashAttribute("error", "No se encontró el espacio solicitado.");
            return "redirect:/espacio/listarespacio";
        }
        model.addAttribute("espacio", espacio);
        model.addAttribute("activeTab", "espacio");
        return "espacio/detalleEspacio";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarEspacio(@PathVariable("id") int idEspacio,
            RedirectAttributes attributes) {
        Espacio espacio = espacioService.buscarEspacioPorId(idEspacio);
        if (espacio != null) {
            String foto = espacio.getFotoLugar();
            espacioService.eliminarEspacio(idEspacio);
            eliminarImagenSiYaNoSeUsa(foto, idEspacio);
        }
        attributes.addFlashAttribute("msg", "Espacio desactivado correctamente.");
        return "redirect:/espacio/listarespacio";
    }
}
