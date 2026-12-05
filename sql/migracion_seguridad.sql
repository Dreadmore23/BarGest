-- Ejecutar UNA SOLA VEZ sobre la base actual, después de hacer respaldo.
-- DDL MySQL realiza commits implicitos; no se revierte con ROLLBACK.
USE barberia;
ALTER TABLE usuario
    ADD COLUMN rol ENUM('ADMIN','BARBERO') NOT NULL DEFAULT 'BARBERO',
    ADD COLUMN id_barbero INT NULL,
    ADD COLUMN activo TINYINT(1) NOT NULL DEFAULT 0,
    ADD UNIQUE KEY uq_usuario_barbero (id_barbero),
    ADD CONSTRAINT fk_usuario_barbero FOREIGN KEY (id_barbero) REFERENCES barbero(id_barbero),
    ADD CONSTRAINT ck_usuario_rol CHECK ((rol = 'ADMIN' AND id_barbero IS NULL) OR (rol = 'BARBERO' AND (activo = 0 OR id_barbero IS NOT NULL))),
    ADD CONSTRAINT ck_usuario_activo CHECK (activo IN (0,1));
DELIMITER $$
DROP PROCEDURE IF EXISTS registrar_usuario $$
CREATE PROCEDURE registrar_usuario(IN p_nombre_usuario VARCHAR(50), IN p_contrasena_hash VARCHAR(255), IN p_rol VARCHAR(10), IN p_id_barbero INT)
BEGIN
    INSERT INTO usuario (nombre_usuario, contrasena_hash, rol, id_barbero, activo)
    VALUES (p_nombre_usuario, p_contrasena_hash, p_rol, p_id_barbero, 1);
END $$
DROP PROCEDURE IF EXISTS buscar_usuario $$
CREATE PROCEDURE buscar_usuario(IN p_nombre_usuario VARCHAR(50))
BEGIN
    SELECT id_usuario, nombre_usuario, contrasena_hash, rol, id_barbero, activo
    FROM usuario WHERE nombre_usuario = p_nombre_usuario;
END $$
DELIMITER ;
SELECT id_usuario, nombre_usuario, rol, id_barbero, activo FROM usuario;
SELECT id_barbero, nombre FROM barbero;
