-- MIGRACIÓN INCREMENTAL PARA EventoITCH
-- Ejecutar una sola vez sobre la base tspproyecto EXISTENTE.
-- Requiere que agenda ya utilice fechaInicio y fechaFin y que existan las tablas
-- del esquema base (categoria, espacio, evento, agenda, usuario, inscripcion,
-- asistencia, codigo_qr y notificacion). No elimina registros ni tablas.
-- HAZ RESPALDO DE LA BASE ANTES DE EJECUTAR.

-- TERCER AVANCE - MIGRACION INCREMENTAL PARA EventoITCH
-- Ejecutar sobre la base tspproyecto EXISTENTE.
-- Requiere que agenda ya utilice fechaInicio y fechaFin.
-- No elimina tablas ni registros. Realiza una copia de seguridad antes de ejecutarlo.

USE tspproyecto;

-- 1. Credenciales directamente en usuario; tipoUsuario conserva el rol. No se crean tablas separadas de autenticación.
ALTER TABLE usuario
    ADD COLUMN username VARCHAR(80) NULL AFTER fotografia,
    ADD COLUMN password VARCHAR(100) NULL COMMENT 'Hash BCrypt, nunca texto plano' AFTER username,
    ADD COLUMN ultimoAcceso DATETIME NULL AFTER password,
    ADD UNIQUE KEY uk_usuario_username (username);

-- Si existe una tabla autenticacion de una versión intermedia, conserva sus hashes.
-- La FK se ha llamado usuarioId en la especificación y idUsuario en alguna versión.
SET @existe_autenticacion = (
    SELECT COUNT(*) FROM information_schema.tables
    WHERE table_schema = DATABASE() AND table_name = 'autenticacion'
);
SET @columna_usuario_auth = IF((
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'autenticacion'
      AND column_name = 'usuarioId'
) > 0, 'usuarioId', 'idUsuario');
SET @sql_copiar = IF(@existe_autenticacion > 0,
    CONCAT('UPDATE usuario u INNER JOIN autenticacion a ON a.', @columna_usuario_auth,
           ' = u.idUsuario SET u.username = a.username, u.password = a.passwordHash, ',
           'u.ultimoAcceso = COALESCE(u.ultimoAcceso, a.ultimoAcceso) ',
           'WHERE u.username IS NULL OR u.password IS NULL'),
    'SELECT ''No existe tabla autenticacion; se conservarán las credenciales existentes de usuario.'' AS mensaje'
);
PREPARE stmt_copiar FROM @sql_copiar;
EXECUTE stmt_copiar;
DEALLOCATE PREPARE stmt_copiar;

-- No se eliminan tablas antiguas automáticamente: se conservan para no perder información.
-- La aplicación ya utiliza username, password BCrypt y tipoUsuario en la tabla usuario.

-- 2. Quién realizó la acción que originó una notificación.
ALTER TABLE notificacion
    ADD COLUMN idUsuarioAccion INT NULL AFTER idUsuario,
    ADD KEY ix_notificacion_usuario_accion (idUsuarioAccion),
    ADD CONSTRAINT fk_notificacion_usuario_accion FOREIGN KEY (idUsuarioAccion)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE SET NULL;

-- 3. Porcentaje mínimo de asistencia para emitir una constancia.
ALTER TABLE evento
    ADD COLUMN porcentajeAsistencia DECIMAL(5,2) NOT NULL DEFAULT 80.00 AFTER cupoMaximo;

-- 4. Coordenadas de los espacios para consultar el pronóstico meteorológico.
ALTER TABLE espacio
    ADD COLUMN ciudad VARCHAR(100) NOT NULL DEFAULT 'Chilpancingo, Guerrero' AFTER ubicacionFisica,
    ADD COLUMN latitud DECIMAL(9,6) NULL AFTER ciudad,
    ADD COLUMN longitud DECIMAL(9,6) NULL AFTER latitud;

-- 5. Un administrador puede permitir fechas extraordinarias (por ejemplo, sábado o domingo).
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

-- 6. Solicitudes de participación de docentes. Al aprobarse, el organizador
-- podrá registrar al docente en el evento; la decisión se notifica a ambas partes.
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

-- 7. Constancias PDF: una por inscripción confirmada que cumpla el porcentaje.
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

-- 8. Historial de consultas del servicio meteorológico.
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

-- 9. Historial opcional de reportes generados. Los datos siempre se consultan con JPA.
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

-- 10. Token y versión del contenido QR. codigoToken permite reconstruir la imagen QR
-- con la IP/dominio actual; los QR anteriores se renovarán al volver a consultarse.
ALTER TABLE codigo_qr
    ADD COLUMN versionQR TINYINT NOT NULL DEFAULT 1 AFTER codigoHash,
    ADD COLUMN codigoToken VARCHAR(80) NULL AFTER codigoHash;

-- 11. Comprobaciones.
SHOW TABLES;
SELECT idEvento, titulo, porcentajeAsistencia FROM evento ORDER BY idEvento;
SELECT idUsuario, idUsuarioAccion, titulo, fechaEnvio FROM notificacion ORDER BY idNotificacion DESC LIMIT 10;
SELECT idUsuario, username, tipoUsuario, ultimoAcceso FROM usuario ORDER BY idUsuario;


-- 12. Auditoría de correcciones manuales de asistencia realizadas por administración.
ALTER TABLE asistencia
    ADD COLUMN idUsuarioModifico INT NULL AFTER asistio,
    ADD COLUMN fechaModificacion DATETIME NULL AFTER idUsuarioModifico,
    ADD KEY ix_asistencia_usuario_modifico (idUsuarioModifico),
    ADD CONSTRAINT fk_asistencia_usuario_modifico FOREIGN KEY (idUsuarioModifico)
        REFERENCES usuario (idUsuario) ON UPDATE CASCADE ON DELETE SET NULL;
