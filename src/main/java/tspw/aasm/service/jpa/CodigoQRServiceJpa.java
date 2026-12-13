package tspw.aasm.service.jpa;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.Repository.AsistenciaRepository;
import tspw.aasm.Repository.CodigoQREventoRepository;
import tspw.aasm.Repository.CodigoQRRepository;
import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.Repository.InscripcionRepository;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.CodigoQR;
import tspw.aasm.model.CodigoQREvento;
import tspw.aasm.model.Evento;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.ICodigoQRService;

@Service
@Primary
@Transactional
public class CodigoQRServiceJpa implements ICodigoQRService {
    @Autowired 
    private CodigoQRRepository repoCodigoQR;
    
    @Autowired
    private CodigoQREventoRepository repoCodigoQREvento;
    
    @Autowired private 
    AgendaRepository repoAgenda;
    
    @Autowired private 
    AsistenciaRepository repoAsistencia;
    
    @Autowired
    private EventoRepository repoEvento;

    @Autowired
    private InscripcionRepository repoInscripcion;
    private final SecureRandom random = new SecureRandom();
    @Value("${eventoitch.url-base:http://localhost:8080}")
    private String urlBase;
    
    @Override
    @Transactional(readOnly = true)
    public List<Evento> buscarEventosConResumen() {

        List<Agenda> agendas = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .filter(a -> a.getEvento() != null)
                .collect(Collectors.toList());

        List<Inscripcion> inscripciones = repoInscripcion.findAll();

        return repoEvento.findAll().stream()

                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))

                .map(evento -> {
                    cargarResumenEvento(evento, agendas, inscripciones);
                    return evento;
                })

                // solamente eventos que tengan Agenda registrada
                .filter(e -> !e.getAgendasQR().isEmpty())

                .sorted(Comparator.comparing(
                        Evento::getTitulo,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))

                .collect(Collectors.toList());
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<CodigoQR> buscarTodosCodigos() {
        return repoCodigoQR.findAll().stream()
                .sorted(Comparator.comparing(CodigoQR::getFechaEvento, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public void generarParaInscripcion(Inscripcion inscripcion) {
        Set<LocalDate> fechas = new TreeSet<>();
        for (tspw.aasm.model.Agenda agenda : repoAgenda.findAll()) {
            if (Integer.valueOf(1).equals(agenda.getEstatus())
                    && agenda.getEvento() != null
                    && agenda.getEvento().getIdEvento().equals(inscripcion.getEvento().getIdEvento())
                    && agenda.getFechaInicio() != null && agenda.getFechaFin() != null) {
                for (LocalDate fecha = agenda.getFechaInicio();
                        !fecha.isAfter(agenda.getFechaFin()); fecha = fecha.plusDays(1)) {
                    fechas.add(fecha);
                }
            }
        }
        for (LocalDate fecha : fechas) {
            boolean existe = repoCodigoQR.findAll().stream()
                    .anyMatch(q -> q.getInscripcion() != null
                            && q.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion())
                            && fecha.equals(q.getFechaEvento()));
            if (existe) continue;
            String token = crearToken();
            CodigoQR qr = new CodigoQR();
            qr.setInscripcion(inscripcion);
            qr.setCodigoToken(token);
            qr.setCodigoHash(calcularHash(token));
            qr.setVersionQR(1);
            qr.setQrImagenBase64Url(crearImagenQR(token, urlBase));
            qr.setFechaGeneracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            qr.setFechaEvento(fecha);
            qr.setFechaExpiracion(fecha.atTime(23, 59, 59));
            qr.setFueUsado(false);
            repoCodigoQR.save(qr);
        }
    }

    @Override
    public CodigoQREvento obtenerOCrearCodigoEvento(int idEvento) {
        Evento evento = repoEvento.findById(idEvento).orElse(null);
        if (evento == null) {
            throw new IllegalArgumentException("No se encontró el evento seleccionado.");
        }

        CodigoQREvento codigo = repoCodigoQREvento.findAll().stream()
                .filter(q -> q.getEvento() != null
                        && q.getEvento().getIdEvento().equals(idEvento))
                .findFirst().orElse(null);

        if (codigo == null) {
            codigo = new CodigoQREvento();
            codigo.setEvento(evento);
            codigo.setCodigoToken(crearToken());
            codigo.setCodigoHash(calcularHash(codigo.getCodigoToken()));
            codigo.setVersionQR(1);
            codigo.setFechaGeneracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
        }

        if (codigo.getCodigoToken() == null || codigo.getCodigoToken().isBlank()) {
            codigo.setCodigoToken(crearToken());
            codigo.setCodigoHash(calcularHash(codigo.getCodigoToken()));
            codigo.setVersionQR(codigo.getVersionQR() == null ? 1 : codigo.getVersionQR() + 1);
        }

        String imagen = crearImagenQRContenido(codigo.getCodigoToken());
        if (!imagen.equals(codigo.getQrImagenBase64Url())) {
            codigo.setQrImagenBase64Url(imagen);
        }

        return repoCodigoQREvento.save(codigo);
    }

    @Override
    public String registrarAsistenciaConCodigoEvento(String codigo, Usuario usuario) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("No se pudo leer el código QR del evento.");
        }
        if (usuario == null || !Integer.valueOf(1).equals(usuario.getEstado())
                || (usuario.getTipoUsuario() != Usuario.TipoUsuario.ESTUDIANTE
                    && usuario.getTipoUsuario() != Usuario.TipoUsuario.DOCENTE
                    && usuario.getTipoUsuario() != Usuario.TipoUsuario.INVITADO)) {
            throw new IllegalArgumentException("Tu cuenta no tiene permiso para registrar asistencia por este medio.");
        }

        String hash = calcularHash(codigo.trim());
        CodigoQREvento codigoEvento = repoCodigoQREvento.findAll().stream()
                .filter(q -> hash.equals(q.getCodigoHash()))
                .findFirst().orElse(null);
        if (codigoEvento == null || codigoEvento.getEvento() == null) {
            throw new IllegalArgumentException("El código QR del evento no es válido.");
        }

        Evento evento = codigoEvento.getEvento();
        if (!Integer.valueOf(1).equals(evento.getEstatus())
                || evento.getEstado() == Evento.EstadoEvento.CANCELADO
                || evento.getEstado() == Evento.EstadoEvento.FINALIZADO) {
            throw new IllegalArgumentException("El evento no admite registros de asistencia.");
        }

        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        LocalDate hoy = ahora.toLocalDate();
        Agenda agendaHoy = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus())
                        && a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(evento.getIdEvento())
                        && a.getFechaInicio() != null && a.getFechaFin() != null
                        && !hoy.isBefore(a.getFechaInicio()) && !hoy.isAfter(a.getFechaFin()))
                .findFirst().orElse(null);

        if (agendaHoy == null) {
            throw new IllegalArgumentException("El evento no tiene una fecha programada para hoy.");
        }

        LocalDateTime inicioPermitido = hoy.atTime(agendaHoy.getHoraInicio()).minusMinutes(30);
        LocalDateTime finPermitido = hoy.atTime(agendaHoy.getHoraFin());
        if (ahora.isBefore(inicioPermitido) || ahora.isAfter(finPermitido)) {
            throw new IllegalArgumentException(
                    "La asistencia QR se habilita 30 minutos antes del evento y se cierra al finalizar su horario.");
        }

        Inscripcion inscripcion = repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null
                        && i.getEvento().getIdEvento().equals(evento.getIdEvento())
                        && i.getUsuario() != null
                        && i.getUsuario().getIdUsuario().equals(usuario.getIdUsuario())
                        && i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO)
                .findFirst().orElse(null);
        if (inscripcion == null) {
            throw new IllegalArgumentException("No tienes una inscripción confirmada para este evento.");
        }

        Asistencia asistencia = repoAsistencia.findAll().stream()
                .filter(a -> a.getInscripcion() != null
                        && a.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion())
                        && hoy.equals(a.getFechaEvento()))
                .findFirst().orElse(null);
        if (asistencia == null) {
            throw new IllegalArgumentException("No existe un control de asistencia para este día.");
        }
        if (Boolean.TRUE.equals(asistencia.getAsistio())) {
            throw new IllegalArgumentException("Tu asistencia de este día ya fue registrada.");
        }

        asistencia.setFechaHoraEntrada(ahora);
        asistencia.setMetodoValidacion(Asistencia.MetodoValidacion.QR);
        asistencia.setAsistio(true);
        repoAsistencia.save(asistencia);

        // El QR personal de esa misma fecha ya no debe poder utilizarse de nuevo.
        repoCodigoQR.findAll().stream()
                .filter(q -> q.getInscripcion() != null
                        && q.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion())
                        && hoy.equals(q.getFechaEvento()))
                .forEach(q -> {
                    q.setFueUsado(true);
                    repoCodigoQR.save(q);
                });

        return "Tu asistencia al evento '" + evento.getTitulo() + "' fue registrada correctamente.";
    }

    @Override
    public void invalidarPorInscripcion(Inscripcion inscripcion) {
        repoCodigoQR.findAll().stream()
                .filter(q -> q.getInscripcion() != null
                        && q.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion()))
                .forEach(q -> {
                    q.setFueUsado(true);
                    q.setFechaExpiracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
                    repoCodigoQR.save(q);
                });
    }

    @Override
    public void invalidarPorEvento(int idEvento) {
        repoCodigoQR.findAll().stream()
                .filter(q -> q.getInscripcion() != null && q.getInscripcion().getEvento() != null
                        && q.getInscripcion().getEvento().getIdEvento().equals(idEvento))
                .forEach(q -> {
                    q.setFueUsado(true);
                    q.setFechaExpiracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
                    repoCodigoQR.save(q);
                });
    }

    @Override
    public String validarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) throw new IllegalArgumentException("Escribe o escanea el contenido del código QR.");
        String hash = calcularHash(codigo.trim());
        CodigoQR qr = repoCodigoQR.findAll().stream()
                .filter(q -> hash.equals(q.getCodigoHash())).findFirst().orElse(null);
        if (qr == null) throw new IllegalArgumentException("El código QR no es válido.");
        if (Boolean.TRUE.equals(qr.getFueUsado())) throw new IllegalArgumentException("Este código QR ya fue utilizado.");
        if (qr.getInscripcion() == null
                || qr.getInscripcion().getEstado() != Inscripcion.EstadoInscripcion.INSCRITO)
            throw new IllegalArgumentException("La inscripción no está confirmada.");
        Evento evento = qr.getInscripcion().getEvento();
        if (evento == null || !Integer.valueOf(1).equals(evento.getEstatus())
                || evento.getEstado() == Evento.EstadoEvento.CANCELADO
                || evento.getEstado() == Evento.EstadoEvento.FINALIZADO)
            throw new IllegalArgumentException("El evento no admite registros de asistencia.");
        if (qr.getFechaExpiracion().isBefore(LocalDateTime.now(ZoneId.of("America/Mexico_City")))) throw new IllegalArgumentException("El código QR está vencido.");
        if (!qr.getFechaEvento().equals(java.time.LocalDate.now(ZoneId.of("America/Mexico_City"))))
            throw new IllegalArgumentException("Este QR corresponde al día " + qr.getFechaEvento() + ".");

        LocalDateTime momento = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        Agenda agendaHoy = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()) && a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(evento.getIdEvento())
                        && a.getFechaInicio() != null && a.getFechaFin() != null
                        && !qr.getFechaEvento().isBefore(a.getFechaInicio())
                        && !qr.getFechaEvento().isAfter(a.getFechaFin()))
                .findFirst().orElse(null);

        if (agendaHoy == null) {
            throw new IllegalArgumentException("No existe una agenda activa para la fecha de este código QR.");
        }

        // Se comparan fecha y hora juntas. Esto permite eventos que inician
        // poco después de medianoche: por ejemplo, 00:23 habilita desde 23:53
        // del día anterior. Comparar solamente LocalTime rechazaba ese caso.
        LocalDateTime inicioPermitido = qr.getFechaEvento()
                .atTime(agendaHoy.getHoraInicio()).minusMinutes(30);
        LocalDateTime finPermitido = qr.getFechaEvento()
                .atTime(agendaHoy.getHoraFin());

        if (momento.isBefore(inicioPermitido) || momento.isAfter(finPermitido)) {
            throw new IllegalArgumentException(
                    "La asistencia QR se habilita 30 minutos antes del evento y se cierra al finalizar su horario.");
        }

        Asistencia asistencia = repoAsistencia.findAll().stream()
                .filter(a -> a.getInscripcion() != null
                        && a.getInscripcion().getIdInscripcion().equals(qr.getInscripcion().getIdInscripcion())
                        && qr.getFechaEvento().equals(a.getFechaEvento()))
                .findFirst().orElse(null);
        if (asistencia == null) throw new IllegalArgumentException("No existe el control de asistencia para este día.");
        if (Boolean.TRUE.equals(asistencia.getAsistio())) throw new IllegalArgumentException("La asistencia de este día ya fue registrada.");

        asistencia.setFechaHoraEntrada(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
        asistencia.setMetodoValidacion(Asistencia.MetodoValidacion.QR);
        asistencia.setAsistio(true);
        repoAsistencia.save(asistencia);
        qr.setFueUsado(true);
        repoCodigoQR.save(qr);
        return "Asistencia registrada por QR para " + asistencia.getUsuario().getNombre()
                + " el día " + asistencia.getFechaEvento() + ".";
    }

    @Override
    public void actualizarImagenesPorEvento(int idEvento, String urlActual) {
        for (CodigoQR qr : repoCodigoQR.findAll()) {
            if (qr.getInscripcion() == null || qr.getInscripcion().getEvento() == null
                    || !qr.getInscripcion().getEvento().getIdEvento().equals(idEvento)) continue;
            actualizarImagen(qr, urlActual);
        }
    }

    @Override
    public void actualizarImagenesPorUsuario(int idUsuario, String urlActual) {
        for (CodigoQR qr : repoCodigoQR.findAll()) {
            if (qr.getInscripcion() == null || qr.getInscripcion().getUsuario() == null
                    || !qr.getInscripcion().getUsuario().getIdUsuario().equals(idUsuario)) continue;
            actualizarImagen(qr, urlActual);
        }
    }

    private void actualizarImagen(CodigoQR qr, String urlActual) {
        String token = qr.getCodigoToken();
        if (token == null || token.isBlank()) {
            // Los QR de versiones anteriores no guardaban el token, por lo que se renuevan una vez.
            token = crearToken();
            qr.setCodigoToken(token);
            qr.setCodigoHash(calcularHash(token));
        }
        String imagen = crearImagenQR(token, urlActual);
        if (!imagen.equals(qr.getQrImagenBase64Url())) {
            qr.setQrImagenBase64Url(imagen);
            qr.setVersionQR(qr.getVersionQR() == null ? 2 : qr.getVersionQR() + 1);
        }
        repoCodigoQR.save(qr);
    }

    @Override
    public void regenerarPorEvento(int idEvento, String urlActual) {
        Set<LocalDate> fechas = new TreeSet<>();
        for (Agenda agenda : repoAgenda.findAll()) {
            if (Integer.valueOf(1).equals(agenda.getEstatus()) && agenda.getEvento() != null
                    && agenda.getEvento().getIdEvento().equals(idEvento)
                    && agenda.getFechaInicio() != null && agenda.getFechaFin() != null) {
                for (LocalDate fecha = agenda.getFechaInicio(); !fecha.isAfter(agenda.getFechaFin()); fecha = fecha.plusDays(1)) {
                    fechas.add(fecha);
                }
            }
        }

        List<Inscripcion> inscritos = repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO)
                .collect(Collectors.toList());

        for (Inscripcion inscripcion : inscritos) {
            for (LocalDate fecha : fechas) {
                CodigoQR qr = repoCodigoQR.findAll().stream()
                        .filter(q -> q.getInscripcion() != null
                                && q.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion())
                                && fecha.equals(q.getFechaEvento()))
                        .findFirst().orElse(null);
                if (qr == null) {
                    qr = new CodigoQR();
                    qr.setInscripcion(inscripcion);
                }
                String token = crearToken();
                qr.setCodigoToken(token);
                qr.setCodigoHash(calcularHash(token));
                qr.setQrImagenBase64Url(crearImagenQR(token, urlActual));
                qr.setFechaGeneracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
                qr.setFechaEvento(fecha);
                qr.setFechaExpiracion(fecha.atTime(23, 59, 59));
                qr.setFueUsado(false);
                qr.setVersionQR(qr.getVersionQR() == null ? 1 : qr.getVersionQR() + 1);
                repoCodigoQR.save(qr);
            }
        }

        // Los códigos de fechas que ya no forman parte de Agenda quedan invalidados.
        for (CodigoQR qr : repoCodigoQR.findAll()) {
            if (qr.getInscripcion() != null && qr.getInscripcion().getEvento() != null
                    && qr.getInscripcion().getEvento().getIdEvento().equals(idEvento)
                    && !fechas.contains(qr.getFechaEvento())) {
                qr.setFueUsado(true);
                qr.setFechaExpiracion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
                repoCodigoQR.save(qr);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CodigoQR buscarCodigoPorAsistencia(int idAsistencia) {
        Asistencia asistencia = repoAsistencia.findById(idAsistencia).orElse(null);
        if (asistencia == null || asistencia.getInscripcion() == null) return null;
        return repoCodigoQR.findAll().stream()
                .filter(q -> q.getInscripcion() != null
                        && q.getInscripcion().getIdInscripcion().equals(asistencia.getInscripcion().getIdInscripcion())
                        && q.getFechaEvento().equals(asistencia.getFechaEvento()))
                .findFirst().orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodigoQR> buscarCodigosPorUsuario(int idUsuario) {
        return repoCodigoQR.findAll().stream()
                .filter(q -> q.getInscripcion() != null && q.getInscripcion().getUsuario() != null
                        && q.getInscripcion().getUsuario().getIdUsuario().equals(idUsuario))
                .sorted(Comparator.comparing(CodigoQR::getFechaEvento,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    private String crearToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String calcularHash(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(valor.getBytes(StandardCharsets.UTF_8));
            StringBuilder resultado = new StringBuilder();
            for (byte b : hash) resultado.append(String.format("%02x", b & 0xff));
            return resultado.toString();
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible proteger el código QR.", e);
        }
    }

    private String crearImagenQRContenido(String contenido) {
        try {
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.MARGIN, 2);
            var matriz = new QRCodeWriter().encode(
                    contenido, BarcodeFormat.QR_CODE, 300, 300, hints);
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(salida.toByteArray());
        } catch (WriterException | java.io.IOException e) {
            throw new IllegalStateException("No fue posible generar la imagen del código QR del evento.", e);
        }
    }

    private String crearImagenQR(String token, String urlActual) {
        try {

            String base = (urlActual == null || urlActual.isBlank() ? urlBase : urlActual).replaceAll("/+$", "");

            String enlaceQR = base
                    + "/codigoqr/validar?codigo="
                    + token;

            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.MARGIN, 2);

            var matriz = new QRCodeWriter().encode(
                    enlaceQR,
                    BarcodeFormat.QR_CODE,
                    280,
                    280,
                    hints);

            ByteArrayOutputStream salida = new ByteArrayOutputStream();

            MatrixToImageWriter.writeToStream(
                    matriz, "PNG", salida);

            return "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(salida.toByteArray());

        } catch (WriterException | java.io.IOException e) {

            throw new IllegalStateException(
                    "No fue posible generar la imagen del código QR.", e);
        }
    }
    private void cargarResumenEvento(
            Evento evento,
            List<Agenda> agendas,
            List<Inscripcion> inscripciones) {

        List<Agenda> agendasEvento = agendas.stream()

                .filter(a -> a.getEvento().getIdEvento()
                        .equals(evento.getIdEvento()))

                .sorted(Comparator.comparing(
                        Agenda::getFechaInicio,
                        Comparator.nullsLast(Comparator.naturalOrder())))

                .collect(Collectors.toList());

        long inscritos = inscripciones.stream()

                .filter(i -> i.getEvento() != null
                        && i.getEvento().getIdEvento()
                        .equals(evento.getIdEvento()))

                .filter(i -> i.getEstado()
                        == Inscripcion.EstadoInscripcion.INSCRITO)

                .count();

        long enEspera = inscripciones.stream()

                .filter(i -> i.getEvento() != null
                        && i.getEvento().getIdEvento()
                        .equals(evento.getIdEvento()))

                .filter(i -> i.getEstado()
                        == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)

                .count();

        evento.setAgendasQR(agendasEvento);
        evento.setInscritosQR((int) inscritos);
        evento.setEnEsperaQR((int) enEspera);
    }
    @Override
    @Transactional(readOnly = true)
    public Evento buscarEventoPorId(int idEvento) {

        Evento evento = repoEvento.findById(idEvento).orElse(null);

        if (evento != null) {

            List<Agenda> agendas = repoAgenda.findAll().stream()
                    .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                    .filter(a -> a.getEvento() != null)
                    .collect(Collectors.toList());

            List<Inscripcion> inscripciones = repoInscripcion.findAll();

            cargarResumenEvento(evento, agendas, inscripciones);
        }

        return evento;
    }
    @Override
    @Transactional(readOnly = true)
    public List<CodigoQR> buscarCodigosPorEvento(int idEvento) {

        return repoCodigoQR.findAll().stream()

                .filter(q -> q.getInscripcion() != null)

                .filter(q -> q.getInscripcion().getEvento() != null
                        && q.getInscripcion().getEvento()
                        .getIdEvento().equals(idEvento))

                //  usuarios cs con inscripción confirmada
                .filter(q -> q.getInscripcion().getEstado()
                        == Inscripcion.EstadoInscripcion.INSCRITO)

                .sorted(Comparator.comparing(
                        CodigoQR::getFechaEvento,
                        Comparator.nullsLast(Comparator.naturalOrder())))

                .collect(Collectors.toList());
    }
}
