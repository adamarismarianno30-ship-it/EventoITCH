-- BASE DE DATOS COMPLETA DEL PROYECTO INTEGRADOR EventoITCH
-- Este archivo crea la estructura completa desde cero.
-- ATENCION: DROP DATABASE elimina todos los datos anteriores. Se deja comentado.

CREATE DATABASE IF NOT EXISTS tspproyecto
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE tspproyecto;

CREATE TABLE IF NOT EXISTS categoria (
    idCategoria INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT NULL,
    colorIdentificador VARCHAR(20) NOT NULL DEFAULT '#0d6efd',
    estado TINYINT NOT NULL DEFAULT 1 COMMENT '1 = ACTIVO, 0 = INACTIVO',
    PRIMARY KEY (idCategoria),
    UNIQUE KEY uk_categoria_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS espacio (
    idEspacio INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    fotoLugar VARCHAR(255) NOT NULL DEFAULT 'noImagen.jpg',
    tipo VARCHAR(30) NOT NULL COMMENT 'AULA, AUDITORIO, CANCHA, LABORATORIO',
    capacidad INT NOT NULL,
    esAlAireLibre TINYINT(1) NOT NULL DEFAULT 0,
    ubicacionFisica VARCHAR(200) NULL,
    ciudad VARCHAR(100) NOT NULL DEFAULT 'Chilpancingo, Guerrero',
    latitud DECIMAL(9,6) NULL,
    longitud DECIMAL(9,6) NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'DISPONIBLE' COMMENT 'DISPONIBLE o MANTENIMIENTO',
    estatus TINYINT NOT NULL DEFAULT 1 COMMENT '1 = ACTIVO, 0 = INACTIVO',
    PRIMARY KEY (idEspacio),
    UNIQUE KEY uk_espacio_nombre (nombre),
    KEY ix_espacio_estatus (estatus)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS evento (
    idEvento INT NOT NULL AUTO_INCREMENT,
    titulo VARCHAR(180) NOT NULL,
    descripcion TEXT NULL,
    idCategoria INT NOT NULL,
    idEspacio INT NOT NULL,
    organizador VARCHAR(150) NOT NULL,
    cupoMaximo INT NOT NULL,
    porcentajeAsistencia DECIMAL(5,2) NOT NULL DEFAULT 80.00,
    esAlAireLibre TINYINT(1) NOT NULL DEFAULT 0,
    estado ENUM('PROGRAMADO','EN_RIESGO','MANTENIDO','REPROGRAMADO','CAMBIO_UBICACION','CANCELADO','FINALIZADO') NOT NULL DEFAULT 'PROGRAMADO',
    estatus TINYINT NOT NULL DEFAULT 1 COMMENT '1 = ACTIVO, 0 = INACTIVO',
    PRIMARY KEY (idEvento),
    KEY ix_evento_titulo (titulo),
    KEY ix_evento_estatus (estatus),
    CONSTRAINT fk_evento_categoria FOREIGN KEY (idCategoria) REFERENCES categoria (idCategoria)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_evento_espacio FOREIGN KEY (idEspacio) REFERENCES espacio (idEspacio)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS agenda (
    idAgenda INT NOT NULL AUTO_INCREMENT,
    idEvento INT NOT NULL,
    idEspacio INT NOT NULL,
    fechaInicio DATE NOT NULL,
    fechaFin DATE NOT NULL,
    horaInicio TIME NOT NULL,
    horaFin TIME NOT NULL,
    estadoDisponibilidad VARCHAR(50) NOT NULL,
    estatus TINYINT NOT NULL DEFAULT 1 COMMENT '1 = ACTIVO, 0 = INACTIVO',
    PRIMARY KEY (idAgenda),
    KEY ix_agenda_fecha_horas (fechaInicio, fechaFin, horaInicio, horaFin),
    KEY ix_agenda_estatus (estatus),
    KEY ix_agenda_evento (idEvento),
    KEY ix_agenda_espacio_fecha (idEspacio, fechaInicio, fechaFin),
    CONSTRAINT fk_agenda_evento FOREIGN KEY (idEvento) REFERENCES evento (idEvento)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_agenda_espacio FOREIGN KEY (idEspacio) REFERENCES espacio (idEspacio)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_agenda_horario CHECK (horaFin > horaInicio),
    CONSTRAINT chk_agenda_periodo CHECK (fechaFin >= fechaInicio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Un solo catalogo de personas. No existe una tabla separada estudiante.
CREATE TABLE IF NOT EXISTS usuario (
    idUsuario INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    apellidos VARCHAR(150) NOT NULL,
    numeroControlRFC VARCHAR(30) NULL,
    email VARCHAR(150) NOT NULL,
    telefono VARCHAR(20) NULL,
    fotografia VARCHAR(255) NULL,
    username VARCHAR(80) NULL,
    password VARCHAR(100) NULL COMMENT 'Hash BCrypt, nunca texto plano',
    ultimoAcceso DATETIME NULL,
    tipoUsuario ENUM('ESTUDIANTE','DOCENTE','ADMINISTRADOR','ORGANIZADOR','INVITADO') NOT NULL DEFAULT 'INVITADO',
    estado TINYINT NOT NULL DEFAULT 1 COMMENT '1 = ACTIVO, 0 = INACTIVO',
    PRIMARY KEY (idUsuario),
    UNIQUE KEY uk_usuario_numero_control_rfc (numeroControlRFC),
    UNIQUE KEY uk_usuario_email (email),
    UNIQUE KEY uk_usuario_username (username),
    KEY ix_usuario_tipo_estado (tipoUsuario, estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS inscripcion (
    idInscripcion INT NOT NULL AUTO_INCREMENT,
    idEvento INT NOT NULL,
    idUsuario INT NOT NULL,
    fechaInscripcion DATETIME NOT NULL,
    estado ENUM('PENDIENTE','INSCRITO','CANCELADO','EN_LISTA_ESPERA','RECHAZADO') NOT NULL DEFAULT 'INSCRITO',
    PRIMARY KEY (idInscripcion),
    KEY ix_inscripcion_evento_estado_fecha (idEvento, estado, fechaInscripcion),
    KEY ix_inscripcion_usuario (idUsuario),
    CONSTRAINT fk_inscripcion_evento FOREIGN KEY (idEvento) REFERENCES evento (idEvento)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_inscripcion_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS asistencia (
    idAsistencia INT NOT NULL AUTO_INCREMENT,
    idInscripcion INT NOT NULL,
    idEvento INT NOT NULL,
    idUsuario INT NOT NULL,
    fechaEvento DATE NOT NULL,
    fechaHoraEntrada DATETIME NULL,
    metodoValidacion ENUM('QR','MANUAL') NULL,
    asistio TINYINT(1) NOT NULL DEFAULT 0,
    idUsuarioModifico INT NULL,
    fechaModificacion DATETIME NULL,
    PRIMARY KEY (idAsistencia),
    UNIQUE KEY uk_asistencia_inscripcion_dia (idInscripcion, fechaEvento),
    KEY ix_asistencia_evento_fecha (idEvento, fechaEvento),
    KEY ix_asistencia_usuario (idUsuario),
    KEY ix_asistencia_usuario_modifico (idUsuarioModifico),
    CONSTRAINT fk_asistencia_usuario_modifico FOREIGN KEY (idUsuarioModifico) REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_asistencia_inscripcion FOREIGN KEY (idInscripcion) REFERENCES inscripcion (idInscripcion)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_asistencia_evento FOREIGN KEY (idEvento) REFERENCES evento (idEvento)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_asistencia_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS codigo_qr (
    idCodigoQR INT NOT NULL AUTO_INCREMENT,
    idInscripcion INT NOT NULL,
    codigoHash CHAR(64) NOT NULL,
    codigoToken VARCHAR(80) NULL COMMENT 'Token de acceso para reconstruir el QR con el host actual',
    versionQR TINYINT NOT NULL DEFAULT 1,
    qrImagenBase64_URL LONGTEXT NOT NULL,
    fechaGeneracion DATETIME NOT NULL,
    fechaExpiracion DATETIME NOT NULL,
    fechaEvento DATE NOT NULL,
    fueUsado TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (idCodigoQR),
    UNIQUE KEY uk_codigo_qr_hash (codigoHash),
    UNIQUE KEY uk_codigo_qr_inscripcion_dia (idInscripcion, fechaEvento),
    CONSTRAINT fk_codigo_qr_inscripcion FOREIGN KEY (idInscripcion) REFERENCES inscripcion (idInscripcion)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Un código QR compartido por evento. Los QR personales permanecen en codigo_qr.
CREATE TABLE IF NOT EXISTS codigo_qr_evento (
    idCodigoQREvento INT NOT NULL AUTO_INCREMENT,
    idEvento INT NOT NULL,
    codigoHash CHAR(64) NOT NULL,
    codigoToken VARCHAR(80) NOT NULL,
    versionQR TINYINT NOT NULL DEFAULT 1,
    qrImagenBase64_URL LONGTEXT NOT NULL,
    fechaGeneracion DATETIME NOT NULL,
    PRIMARY KEY (idCodigoQREvento),
    UNIQUE KEY uk_codigo_qr_evento (idEvento),
    UNIQUE KEY uk_codigo_qr_evento_hash (codigoHash),
    CONSTRAINT fk_codigo_qr_evento FOREIGN KEY (idEvento) REFERENCES evento (idEvento)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notificacion (
    idNotificacion INT NOT NULL AUTO_INCREMENT,
    idUsuario INT NOT NULL,
    idUsuarioAccion INT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensaje TEXT NOT NULL,
    tipo ENUM('EMAIL','SISTEMA') NOT NULL DEFAULT 'SISTEMA',
    fechaEnvio DATETIME NOT NULL,
    leido TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (idNotificacion),
    KEY ix_notificacion_usuario_fecha (idUsuario, fechaEnvio),
    KEY ix_notificacion_leido (leido),
    KEY ix_notificacion_usuario_accion (idUsuarioAccion),
    CONSTRAINT fk_notificacion_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_notificacion_usuario_accion FOREIGN KEY (idUsuarioAccion) REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;



-- Excepciones autorizadas por administración para permitir agenda en sábado/domingo.
CREATE TABLE IF NOT EXISTS dia_excepcion (
    idDiaExcepcion INT NOT NULL AUTO_INCREMENT,
    fecha DATE NOT NULL,
    habilitado TINYINT(1) NOT NULL DEFAULT 1,
    idUsuarioCreador INT NULL,
    fechaRegistro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (idDiaExcepcion),
    UNIQUE KEY uk_dia_excepcion_fecha (fecha),
    CONSTRAINT fk_dia_excepcion_usuario FOREIGN KEY (idUsuarioCreador)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Solicitudes de participación que presentan los docentes.
CREATE TABLE IF NOT EXISTS solicitud_participacion (
    idSolicitudParticipacion INT NOT NULL AUTO_INCREMENT,
    idEvento INT NOT NULL,
    idDocente INT NOT NULL,
    estado ENUM('PENDIENTE','APROBADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
    fechaSolicitud DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fechaRespuesta DATETIME NULL,
    idUsuarioRevisor INT NULL,
    observaciones VARCHAR(500) NULL,
    PRIMARY KEY (idSolicitudParticipacion),
    UNIQUE KEY uk_solicitud_docente_evento (idEvento, idDocente),
    KEY ix_solicitud_estado_fecha (estado, fechaSolicitud),
    CONSTRAINT fk_solicitud_evento FOREIGN KEY (idEvento)
        REFERENCES evento (idEvento) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_solicitud_docente FOREIGN KEY (idDocente)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_solicitud_revisor FOREIGN KEY (idUsuarioRevisor)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Una constancia por inscripción que cumpla el porcentaje requerido por el evento.
CREATE TABLE IF NOT EXISTS constancia (
    idConstancia INT NOT NULL AUTO_INCREMENT,
    idInscripcion INT NOT NULL,
    idUsuario INT NOT NULL,
    idEvento INT NOT NULL,
    folioUnico VARCHAR(60) NOT NULL,
    fechaEmision DATETIME NOT NULL,
    urlDocumentoPDF VARCHAR(500) NOT NULL,
    plantillaUsada VARCHAR(255) NOT NULL,
    PRIMARY KEY (idConstancia),
    UNIQUE KEY uk_constancia_folio (folioUnico),
    UNIQUE KEY uk_constancia_inscripcion (idInscripcion),
    CONSTRAINT fk_constancia_inscripcion FOREIGN KEY (idInscripcion)
        REFERENCES inscripcion (idInscripcion) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_constancia_usuario FOREIGN KEY (idUsuario)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_constancia_evento FOREIGN KEY (idEvento)
        REFERENCES evento (idEvento) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Historial de consultas de clima por fecha de pronóstico.
CREATE TABLE IF NOT EXISTS clima (
    idClima INT NOT NULL AUTO_INCREMENT,
    idEvento INT NOT NULL,
    ciudad VARCHAR(100) NOT NULL,
    latitud DECIMAL(9,6) NOT NULL,
    longitud DECIMAL(9,6) NOT NULL,
    temperatura DECIMAL(6,2) NULL,
    probabilidadLluvia DECIMAL(5,2) NULL,
    condicionClimatica VARCHAR(120) NULL,
    velocidadViento DECIMAL(7,2) NULL,
    fechaConsulta DATETIME NOT NULL,
    fechaPronostico DATETIME NOT NULL,
    alertaRiesgo TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (idClima),
    KEY ix_clima_evento_fecha (idEvento, fechaConsulta),
    CONSTRAINT fk_clima_evento FOREIGN KEY (idEvento)
        REFERENCES evento (idEvento) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Historial opcional de reportes generados. Las consultas se hacen con JPA.
CREATE TABLE IF NOT EXISTS reporte_generado (
    idReporte INT NOT NULL AUTO_INCREMENT,
    idUsuario INT NULL,
    tipoReporte VARCHAR(60) NOT NULL,
    parametrosFiltro TEXT NULL,
    fechaGeneracion DATETIME NOT NULL,
    datosResumen TEXT NULL,
    urlDocumentoPDF VARCHAR(500) NULL,
    PRIMARY KEY (idReporte),
    KEY ix_reporte_fecha (fechaGeneracion),
    CONSTRAINT fk_reporte_usuario FOREIGN KEY (idUsuario)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
