
package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Usuario;

@Controller
public class RegistroController {

    @Autowired
    private UsuarioRepository repoUsuario;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/registro")
    public String mostrarRegistro() {
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(
            @RequestParam String nombre,
            @RequestParam String apellidos,
            @RequestParam String email,
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String confirmarPassword,
            @RequestParam(required = false) String telefono,
            Model model,
            RedirectAttributes attributes) {

        if (!password.equals(confirmarPassword)) {
            model.addAttribute("error", "Las contraseñas no coinciden.");
            return "registro";
        }

        if (repoUsuario.findByUsername(username.trim()).isPresent()) {
            model.addAttribute("error", "Ese nombre de usuario ya está registrado.");
            return "registro";
        }

        if (repoUsuario.findByEmail(email.trim()).isPresent()) {
            model.addAttribute("error", "Ese correo electrónico ya está registrado.");
            return "registro";
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre.trim());
        usuario.setApellidos(apellidos.trim());
        usuario.setEmail(email.trim());
        usuario.setUsername(username.trim());
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setTelefono(telefono == null || telefono.trim().isEmpty()
                ? null : telefono.trim());
        usuario.setTipoUsuario(Usuario.TipoUsuario.INVITADO);
        usuario.setEstado(1);

        repoUsuario.save(usuario);

        attributes.addFlashAttribute("registroExitoso",
                "Tu cuenta se creó correctamente. Ya puedes iniciar sesión.");

        return "redirect:/login";
    }
}
