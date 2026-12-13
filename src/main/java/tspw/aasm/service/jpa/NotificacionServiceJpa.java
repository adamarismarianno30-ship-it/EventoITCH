package tspw.aasm.service.jpa;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.annotation.Transactional;
import tspw.aasm.Repository.NotificacionRepository;
import tspw.aasm.Repository.InscripcionRepository;
import tspw.aasm.Repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Notificacion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.INotificacionService;

@Service
@Primary
@Transactional
public class NotificacionServiceJpa implements INotificacionService {
    @Autowired private NotificacionRepository repoNotificacion;
    @Autowired private InscripcionRepository repoInscripcion;
    @Autowired private UsuarioRepository repoUsuario;
    @Autowired(required = false) private JavaMailSender mailSender;

    @Override
    @Transactional(readOnly = true)
    public List<Notificacion> buscarTodasNotificaciones() {
        return repoNotificacion.findAll().stream()
                .sorted(Comparator.comparing(Notificacion::getFechaEnvio, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notificacion> buscarNotificacionesPorUsuario(int idUsuario) {
        return buscarTodasNotificaciones().stream()
                .filter(n -> n.getUsuario() != null
                        && n.getUsuario().getIdUsuario().equals(idUsuario))
                .collect(Collectors.toList());
    }

    @Override
    public void registrarSistema(Usuario usuario, String titulo, String mensaje) {
        // si el usuario no está activo, no hay destinatario para guardar la alerta
        if (usuario == null || Integer.valueOf(0).equals(usuario.getEstado())) return;
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setUsuarioAccion(usuarioAccionActual());
        notificacion.setTitulo(titulo);
        notificacion.setMensaje(mensaje);
        notificacion.setTipo(Notificacion.TipoNotificacion.SISTEMA);
        notificacion.setLeido(false);
        repoNotificacion.save(notificacion);
    }

    @Override
    public void notificarInscritosEvento(int idEvento, String titulo, String mensaje) {
        repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO
                        || i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)
                .forEach(i -> registrarSistema(i.getUsuario(), titulo, mensaje));
    }

    @Override
    public void guardarNotificacion(Notificacion notificacion) {
        if (notificacion.getUsuario() == null || notificacion.getUsuario().getIdUsuario() == null)
            throw new IllegalArgumentException("Selecciona un usuario.");
        if (notificacion.getTitulo() == null || notificacion.getTitulo().isBlank()
                || notificacion.getMensaje() == null || notificacion.getMensaje().isBlank())
            throw new IllegalArgumentException("El título y el mensaje son obligatorios.");
        if (notificacion.getTipo() == null) notificacion.setTipo(Notificacion.TipoNotificacion.SISTEMA);
        if (notificacion.getLeido() == null) notificacion.setLeido(false);
        if (notificacion.getUsuarioAccion() == null) notificacion.setUsuarioAccion(usuarioAccionActual());

        if (notificacion.getTipo() == Notificacion.TipoNotificacion.EMAIL && mailSender != null) {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setTo(notificacion.getUsuario().getEmail());
            correo.setSubject(notificacion.getTitulo());
            correo.setText(notificacion.getMensaje());
            mailSender.send(correo);
        }

        repoNotificacion.save(notificacion);
    }

    @Override
    public void marcarComoLeida(int idNotificacion) {
        Optional<Notificacion> optional = repoNotificacion.findById(idNotificacion);
        if (optional.isPresent()) {
            optional.get().setLeido(true);
            repoNotificacion.save(optional.get());
        }
    }

    @Override
    public void marcarComoLeida(int idNotificacion, int idUsuario) {
        Optional<Notificacion> optional = repoNotificacion.findById(idNotificacion);
        if (optional.isPresent() && optional.get().getUsuario() != null
                && optional.get().getUsuario().getIdUsuario().equals(idUsuario)) {
            optional.get().setLeido(true);
            repoNotificacion.save(optional.get());
        }
    }

    private Usuario usuarioAccionActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) return null;
        return repoUsuario.findByUsername(authentication.getName()).orElse(null);
    }
}
