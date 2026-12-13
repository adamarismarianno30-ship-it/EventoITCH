-- MIGRACION: agregar fechaInicio y fechaFin a Agenda.
-- Ejecutar UNA SOLA VEZ sobre la base tspproyecto actual.
-- Antes de ejecutarlo, realiza una copia de seguridad.
-- Los registros existentes conservaran su fecha como fechaInicio y fechaFin,
-- por lo que inicialmente seguiran representando un solo dia.

USE tspproyecto;

ALTER TABLE agenda
    CHANGE COLUMN fecha fechaInicio DATE NOT NULL;

ALTER TABLE agenda
    ADD COLUMN fechaFin DATE NULL AFTER fechaInicio;

UPDATE agenda
SET fechaFin = fechaInicio
WHERE fechaFin IS NULL;

ALTER TABLE agenda
    MODIFY COLUMN fechaFin DATE NOT NULL;

ALTER TABLE agenda
    ADD CONSTRAINT chk_agenda_periodo CHECK (fechaFin >= fechaInicio);

-- Verificacion: en los registros antiguos, inicio y fin deben coincidir.
SELECT idAgenda, idEvento, idEspacio, fechaInicio, fechaFin,
       horaInicio, horaFin, estadoDisponibilidad, estatus
FROM agenda
ORDER BY fechaInicio, horaInicio;
