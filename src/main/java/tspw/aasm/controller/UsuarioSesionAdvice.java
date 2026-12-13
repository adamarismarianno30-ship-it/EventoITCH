package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Usuario;

@ControllerAdvice
public class UsuarioSesionAdvice {
    @Autowired private UsuarioRepository repoUsuario;

    @ModelAttribute
    public void usuarioSesion(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName())) {
            Usuario usuario = repoUsuario.findByUsername(authentication.getName()).orElse(null);
            model.addAttribute("usuarioSesion", usuario);
        }
    }
}
