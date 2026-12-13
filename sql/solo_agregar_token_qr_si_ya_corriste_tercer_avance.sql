-- Ejecuta este archivo SOLAMENTE si ya ejecutaste el basededatos.txt anterior
-- y codigo_qr ya tiene versionQR. Sirve para agregar el token recuperable.
USE tspproyecto;
ALTER TABLE codigo_qr ADD COLUMN codigoToken VARCHAR(80) NULL AFTER codigoHash;
