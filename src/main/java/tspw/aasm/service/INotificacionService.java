package tspw.aasm.service;
import java.util.List;
import tspw.aasm.model.Notificacion;
import tspw.aasm.model.Usuario;
public interface INotificacionService {
    List<Notificacion> buscarTodasNotificaciones();
    List<Notificacion> buscarNotificacionesPorUsuario(int idUsuario);
    void registrarSistema(Usuario usuario, String titulo, String mensaje);
    void notificarInscritosEvento(int idEvento, String titulo, String mensaje);
    void guardarNotificacion(Notificacion notificacion);
    void marcarComoLeida(int idNotificacion);
    void marcarComoLeida(int idNotificacion, int idUsuario);
}
