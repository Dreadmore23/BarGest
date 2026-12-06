USE barberia;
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
