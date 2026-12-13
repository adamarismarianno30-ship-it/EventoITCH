-- MIGRACION: sustituir la tabla estudiante por usuarios de tipo ESTUDIANTE.
-- Ejecutar UNA SOLA VEZ sobre la base tspproyecto que ya tiene las tablas
-- del primer avance y la version anterior del segundo_avance.sql.
-- HAZ UNA COPIA DE SEGURIDAD ANTES DE EJECUTAR ESTE ARCHIVO.

USE tspproyecto;

-- 1. Completar la tabla usuario con los atributos del proyecto.
-- Se conserva la informacion existente de correo y estatus, renombrando
-- esos campos a email y estado.
ALTER TABLE usuario
    DROP INDEX uk_usuario_correo,
    CHANGE COLUMN correo email VARCHAR(150) NOT NULL,
    CHANGE COLUMN estatus estado TINYINT NOT NULL DEFAULT 1,
    ADD COLUMN apellidos VARCHAR(150) NOT NULL DEFAULT '' AFTER nombre,
    ADD COLUMN numeroControlRFC VARCHAR(30) NULL AFTER apellidos,
    ADD COLUMN telefono VARCHAR(20) NULL AFTER email,
    ADD COLUMN fotografia VARCHAR(255) NULL AFTER telefono,
    ADD COLUMN tipoUsuario ENUM('ESTUDIANTE','DOCENTE','ADMINISTRADOR','ORGANIZADOR','INVITADO') NOT NULL DEFAULT 'INVITADO' AFTER fotografia,
    ADD UNIQUE KEY uk_usuario_email (email),
    ADD UNIQUE KEY uk_usuario_numero_control_rfc (numeroControlRFC);

-- 2. Pasar la matricula y tipo de usuario desde estudiante hacia usuario.
UPDATE usuario u
INNER JOIN estudiante e ON e.idUsuario = u.idUsuario
SET u.numeroControlRFC = e.matricula,
    u.tipoUsuario = 'ESTUDIANTE';

-- 3. Cambiar la relacion de inscripcion: ahora apunta directamente a usuario.
ALTER TABLE inscripcion
    DROP FOREIGN KEY fk_inscripcion_estudiante,
    ADD COLUMN idUsuario INT NULL AFTER idEvento;

UPDATE inscripcion i
INNER JOIN estudiante e ON e.idEstudiante = i.idEstudiante
SET i.idUsuario = e.idUsuario;

ALTER TABLE inscripcion
    DROP INDEX ix_inscripcion_estudiante,
    DROP COLUMN idEstudiante,
    MODIFY COLUMN idUsuario INT NOT NULL,
    ADD KEY ix_inscripcion_usuario (idUsuario),
    ADD CONSTRAINT fk_inscripcion_usuario FOREIGN KEY (idUsuario)
        REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE RESTRICT;

-- 4. Cambiar la relacion de asistencia: ahora apunta directamente a usuario.
ALTER TABLE asistencia
    DROP FOREIGN KEY fk_asistencia_estudiante,
    ADD COLUMN idUsuario INT NULL AFTER idEvento;

UPDATE asistencia a
INNER JOIN estudiante e ON e.idEstudiante = a.idEstudiante
SET a.idUsuario = e.idUsuario;

ALTER TABLE asistencia
    DROP INDEX ix_asistencia_estudiante,
    DROP COLUMN idEstudiante,
    MODIFY COLUMN idUsuario INT NOT NULL,
    ADD KEY ix_asistencia_usuario (idUsuario),
    ADD CONSTRAINT fk_asistencia_usuario FOREIGN KEY (idUsuario)
        REFERENCES usuario (idUsuario)
        ON UPDATE CASCADE ON DELETE RESTRICT;

-- 5. La entidad y tabla estudiante dejan de ser necesarias.
DROP TABLE estudiante;

-- 6. Comprobaciones posteriores a la migracion.
SELECT idUsuario, nombre, apellidos, numeroControlRFC, email,
       telefono, fotografia, tipoUsuario, estado
FROM usuario
ORDER BY idUsuario;

SELECT idInscripcion, idEvento, idUsuario, fechaInscripcion, estado
FROM inscripcion
ORDER BY idInscripcion;

SELECT idAsistencia, idInscripcion, idEvento, idUsuario, fechaEvento,
       fechaHoraEntrada, metodoValidacion, asistio
FROM asistencia
ORDER BY idAsistencia;

SHOW TABLES;
