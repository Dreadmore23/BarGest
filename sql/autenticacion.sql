USE barberia;

DROP PROCEDURE IF EXISTS registrar_usuario;
DROP PROCEDURE IF EXISTS buscar_usuario;

DELIMITER $$

-- Registra un usuario con su contraseña protegida.
CREATE PROCEDURE registrar_usuario(
    IN p_nombre_usuario VARCHAR(50),
    IN p_contrasena_hash VARCHAR(255)
)
BEGIN
    INSERT INTO usuario (
        nombre_usuario,
        contrasena_hash
    )
    VALUES (
        p_nombre_usuario,
        p_contrasena_hash
    );
END $$

-- Consulta un usuario mediante su nombre.
CREATE PROCEDURE buscar_usuario(
    IN p_nombre_usuario VARCHAR(50)
)
BEGIN
    SELECT
        id_usuario,
        nombre_usuario,
        contrasena_hash
    FROM usuario
    WHERE nombre_usuario = p_nombre_usuario;
END $$

DELIMITER ;