-- Ejecutar una sola vez en la base existente tspproyecto.
-- No elimina ni modifica las tablas de asistencia o los códigos QR personales.
USE tspproyecto;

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
