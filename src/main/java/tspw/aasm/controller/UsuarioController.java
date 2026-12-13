package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Usuario;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    @Autowired private UsuarioRepository repoUsuario;


    @Value("${file.upload-dir}")
    private String uploadDir;


    @GetMapping("/mi-perfil")
    public String miPerfil(Authentication authentication, Model model) {
        Usuario usuario = repoUsuario.findByUsername(authentication.getName()).orElse(null);
        if (usuario == null) return "redirect:/login";
        model.addAttribute("usuario", usuario);
        return "usuario/perfil";
    }

    @PostMapping("/mi-perfil/guardar")
    public String guardarPerfil(Authentication authentication,
            @RequestParam("nombre") String nombre,
            @RequestParam("apellidos") String apellidos,
            @RequestParam("email") String email,
            @RequestParam(name="telefono", required=false) String telefono,
            @RequestParam(name="numeroControlRFC", required=false) String numeroControlRFC,
            @RequestParam(name="fotografia", required=false) MultipartFile fotografia,
            RedirectAttributes attributes) {
        try {
            Usuario usuario = repoUsuario.findByUsername(authentication.getName()).orElse(null);
            if (usuario == null) throw new IllegalArgumentException("No se encontró tu usuario.");
            if (nombre == null || nombre.isBlank() || apellidos == null || apellidos.isBlank() || email == null || email.isBlank())
                throw new IllegalArgumentException("Nombre, apellidos y correo son obligatorios.");
            usuario.setNombre(nombre.trim());
            usuario.setApellidos(apellidos.trim());
            usuario.setEmail(email.trim());
            usuario.setTelefono(telefono == null ? null : telefono.trim());
            usuario.setNumeroControlRFC(numeroControlRFC == null ? null : numeroControlRFC.trim());
            if (fotografia != null && !fotografia.isEmpty()) {
                String original = fotografia.getOriginalFilename() == null ? "" : fotografia.getOriginalFilename();
                String extension = original.lastIndexOf('.') >= 0 ? original.substring(original.lastIndexOf('.')).toLowerCase() : "";
                if (!java.util.Set.of(".jpg", ".jpeg", ".png", ".webp").contains(extension))
                    throw new IllegalArgumentException("La foto debe ser JPG, JPEG, PNG o WEBP.");
                Path carpeta = Paths.get(uploadDir).toAbsolutePath().normalize();
                Files.createDirectories(carpeta);
                String nuevoNombre = "perfil_" + usuario.getIdUsuario() + "_" + UUID.randomUUID() + extension;
                Path destino = carpeta.resolve(nuevoNombre).normalize();
                if (!destino.startsWith(carpeta)) throw new IllegalArgumentException("Archivo inválido.");
                fotografia.transferTo(destino);
                usuario.setFotografia(nuevoNombre);
            }
            repoUsuario.save(usuario);
            attributes.addFlashAttribute("msg", "Tu perfil se actualizó correctamente.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", "No se pudo actualizar el perfil: " + e.getMessage());
        }
        return "redirect:/usuarios/mi-perfil";
    }

    @GetMapping({"", "/"})
    public String listar(Model model) {
        model.addAttribute("listaUsuarios", repoUsuario.findAll());
        model.addAttribute("tiposUsuario", Usuario.TipoUsuario.values());
        return "usuario/listaUsuarios";
    }

    @PostMapping("/rol")
    public String cambiarRol(@RequestParam("idUsuario") int idUsuario,
            @RequestParam("tipoUsuario") Usuario.TipoUsuario tipoUsuario, RedirectAttributes attributes) {
        try {
            Usuario usuario = repoUsuario.findById(idUsuario).orElse(null);
            if (usuario == null) throw new IllegalArgumentException("No se encontró al usuario.");
            usuario.setTipoUsuario(tipoUsuario);
            repoUsuario.save(usuario);
            attributes.addFlashAttribute("msg", "Rol actualizado. El cambio de permisos se reflejará al volver a iniciar sesión.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }
}
