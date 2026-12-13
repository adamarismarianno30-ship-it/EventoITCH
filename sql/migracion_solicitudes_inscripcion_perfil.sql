-- RESPALDA tu base antes de ejecutar. Amplía los estados de inscripción para solicitudes.
ALTER TABLE inscripcion
    MODIFY estado ENUM('PENDIENTE','INSCRITO','CANCELADO','EN_LISTA_ESPERA','RECHAZADO')
    NOT NULL DEFAULT 'INSCRITO';
