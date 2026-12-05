-- INSTALACION NUEVA. No ejecutar sobre una base barberia existente.
CREATE DATABASE barberia CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE barberia;
CREATE TABLE cliente (
    id_cliente INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL, telefono VARCHAR(20) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE barbero (
    id_barbero INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL, telefono VARCHAR(20) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE servicio (
    id_servicio INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL, descripcion VARCHAR(255) DEFAULT NULL,
    duracion INT NOT NULL, precio DECIMAL(10,2) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE cita (
    id_cita INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL, id_barbero INT NOT NULL, id_servicio INT NOT NULL,
    fecha DATE NOT NULL, hora TIME NOT NULL, estado VARCHAR(20) NOT NULL,
    horario_activo TINYINT GENERATED ALWAYS AS (CASE WHEN estado = 'PROGRAMADA' THEN 1 ELSE NULL END) STORED,
    UNIQUE KEY uq_cita_barbero_fecha_hora (id_barbero,fecha,hora,horario_activo),
    KEY fk_cita_cliente (id_cliente), KEY fk_cita_servicio (id_servicio), KEY idx_cita_barbero (id_barbero),
    CONSTRAINT fk_cita_barbero FOREIGN KEY (id_barbero) REFERENCES barbero(id_barbero),
    CONSTRAINT fk_cita_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
    CONSTRAINT fk_cita_servicio FOREIGN KEY (id_servicio) REFERENCES servicio(id_servicio)
) ENGINE=InnoDB;
CREATE TABLE usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(50) NOT NULL UNIQUE,
    contrasena_hash VARCHAR(255) NOT NULL,
    fecha_registro TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    rol ENUM('ADMIN','BARBERO') NOT NULL DEFAULT 'BARBERO',
    id_barbero INT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 0,
    UNIQUE KEY uq_usuario_barbero (id_barbero),
    CONSTRAINT fk_usuario_barbero FOREIGN KEY (id_barbero) REFERENCES barbero(id_barbero),
    CONSTRAINT ck_usuario_rol CHECK ((rol = 'ADMIN' AND id_barbero IS NULL) OR (rol = 'BARBERO' AND (activo = 0 OR id_barbero IS NOT NULL))),
    CONSTRAINT ck_usuario_activo CHECK (activo IN (0,1))
) ENGINE=InnoDB;

DELIMITER $$
DROP PROCEDURE IF EXISTS registrar_cliente $$
CREATE PROCEDURE registrar_cliente(
    IN p_nombre VARCHAR(100),
    IN p_telefono VARCHAR(20)
)
BEGIN
    INSERT INTO cliente (nombre, telefono)
    VALUES (p_nombre, p_telefono);
END  $$

DROP PROCEDURE IF EXISTS listar_clientes $$
CREATE PROCEDURE listar_clientes()
BEGIN
    SELECT * FROM cliente;
END  $$

DROP PROCEDURE IF EXISTS actualizar_cliente $$
CREATE PROCEDURE actualizar_cliente(
    IN p_id_cliente INT,
    IN p_nombre VARCHAR(100),
    IN p_telefono VARCHAR(20)
)
BEGIN
    UPDATE cliente
    SET nombre = p_nombre,
        telefono = p_telefono
    WHERE id_cliente = p_id_cliente;
END  $$

DROP PROCEDURE IF EXISTS eliminar_cliente $$
CREATE PROCEDURE eliminar_cliente(
    IN p_id_cliente INT
)
BEGIN
    DELETE FROM cliente
    WHERE id_cliente = p_id_cliente;
END  $$

DROP PROCEDURE IF EXISTS registrar_barbero $$
CREATE PROCEDURE registrar_barbero(
    IN p_nombre VARCHAR(100),
    IN p_telefono VARCHAR(20)
)
BEGIN
    INSERT INTO barbero (nombre, telefono)
    VALUES (p_nombre, p_telefono);
END  $$

DROP PROCEDURE IF EXISTS listar_barberos $$
CREATE PROCEDURE listar_barberos()
BEGIN
    SELECT * FROM barbero;
END  $$

DROP PROCEDURE IF EXISTS actualizar_barbero $$
CREATE PROCEDURE actualizar_barbero(
    IN p_id_barbero INT,
    IN p_nombre VARCHAR(100),
    IN p_telefono VARCHAR(20)
)
BEGIN
    UPDATE barbero
    SET nombre = p_nombre,
        telefono = p_telefono
    WHERE id_barbero = p_id_barbero;
END  $$

DROP PROCEDURE IF EXISTS eliminar_barbero $$
CREATE PROCEDURE eliminar_barbero(
    IN p_id_barbero INT
)
BEGIN
    DELETE FROM barbero
    WHERE id_barbero = p_id_barbero;
END  $$

DROP PROCEDURE IF EXISTS registrar_servicio $$
CREATE PROCEDURE registrar_servicio(
    IN p_nombre VARCHAR(100),
    IN p_descripcion VARCHAR(255),
    IN p_duracion INT,
    IN p_precio DECIMAL(10,2)
)
BEGIN
    INSERT INTO servicio (
        nombre,
        descripcion,
        duracion,
        precio
    )
    VALUES (
        p_nombre,
        p_descripcion,
        p_duracion,
        p_precio
    );
END  $$

DROP PROCEDURE IF EXISTS listar_servicios $$
CREATE PROCEDURE listar_servicios()
BEGIN
    SELECT * FROM servicio;
END  $$

DROP PROCEDURE IF EXISTS actualizar_servicio $$
CREATE PROCEDURE actualizar_servicio(
    IN p_id_servicio INT,
    IN p_nombre VARCHAR(100),
    IN p_descripcion VARCHAR(255),
    IN p_duracion INT,
    IN p_precio DECIMAL(10,2)
)
BEGIN
    UPDATE servicio
    SET nombre = p_nombre,
        descripcion = p_descripcion,
        duracion = p_duracion,
        precio = p_precio
    WHERE id_servicio = p_id_servicio;
END  $$

DROP PROCEDURE IF EXISTS eliminar_servicio $$
CREATE PROCEDURE eliminar_servicio(
    IN p_id_servicio INT
)
BEGIN
    DELETE FROM servicio
    WHERE id_servicio = p_id_servicio;
END  $$

DROP PROCEDURE IF EXISTS registrar_cita $$
CREATE PROCEDURE registrar_cita(
    IN p_id_cliente INT,
    IN p_id_barbero INT,
    IN p_id_servicio INT,
    IN p_fecha DATE,
    IN p_hora TIME
)
BEGIN
    INSERT INTO cita (
        id_cliente,
        id_barbero,
        id_servicio,
        fecha,
        hora,
        estado
    )
    VALUES (
        p_id_cliente,
        p_id_barbero,
        p_id_servicio,
        p_fecha,
        p_hora,
        'PROGRAMADA'
    );
END  $$

DROP PROCEDURE IF EXISTS listar_citas $$
CREATE PROCEDURE listar_citas()
BEGIN
    SELECT
        c.id_cita,
        c.id_cliente,
        c.id_barbero,
        c.id_servicio,
        cl.nombre AS cliente,
        b.nombre AS barbero,
        s.nombre AS servicio,
        c.fecha,
        c.hora,
        c.estado
    FROM cita c
    INNER JOIN cliente cl
        ON c.id_cliente = cl.id_cliente
    INNER JOIN barbero b
        ON c.id_barbero = b.id_barbero
    INNER JOIN servicio s
        ON c.id_servicio = s.id_servicio;
END  $$

DROP PROCEDURE IF EXISTS actualizar_cita $$
CREATE PROCEDURE actualizar_cita(
    IN p_id_cita INT,
    IN p_id_cliente INT,
    IN p_id_barbero INT,
    IN p_id_servicio INT,
    IN p_fecha DATE,
    IN p_hora TIME,
    IN p_estado VARCHAR(20)
)
BEGIN
    -- Validar que el estado recibido sea permitido.

    IF p_estado IS NULL OR p_estado NOT IN (
        'PROGRAMADA',
        'CANCELADA',
        'REALIZADA'
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Estado de cita no valido';
    END IF;

    -- Actualizar únicamente las citas programadas.

    UPDATE cita
    SET id_cliente = p_id_cliente,
        id_barbero = p_id_barbero,
        id_servicio = p_id_servicio,
        fecha = p_fecha,
        hora = p_hora,
        estado = p_estado
    WHERE id_cita = p_id_cita
        AND estado = 'PROGRAMADA';
END  $$

DROP PROCEDURE IF EXISTS cancelar_cita $$
CREATE PROCEDURE cancelar_cita(
    IN p_id_cita INT
)
BEGIN
    UPDATE cita
    SET estado = 'CANCELADA'
    WHERE id_cita = p_id_cita
        AND estado = 'PROGRAMADA';
END  $$

DROP PROCEDURE IF EXISTS eliminar_cita $$
CREATE PROCEDURE eliminar_cita(
    IN p_id_cita INT
)
BEGIN
    DELETE FROM cita
    WHERE id_cita = p_id_cita;
END  $$

DROP PROCEDURE IF EXISTS buscar_cliente_por_id $$
CREATE PROCEDURE buscar_cliente_por_id(
    IN p_id_cliente INT
)
BEGIN
    SELECT
        id_cliente,
        nombre,
        telefono
    FROM cliente
    WHERE id_cliente = p_id_cliente;
END  $$

DROP PROCEDURE IF EXISTS buscar_barbero_por_id $$
CREATE PROCEDURE buscar_barbero_por_id(
    IN p_id_barbero INT
)
BEGIN
    SELECT
        id_barbero,
        nombre,
        telefono
    FROM barbero
    WHERE id_barbero = p_id_barbero;
END  $$

DROP PROCEDURE IF EXISTS buscar_servicio_por_id $$
CREATE PROCEDURE buscar_servicio_por_id(
    IN p_id_servicio INT
)
BEGIN
    SELECT
        id_servicio,
        nombre,
        descripcion,
        duracion,
        precio
    FROM servicio
    WHERE id_servicio = p_id_servicio;
END  $$

DROP PROCEDURE IF EXISTS buscar_cita_por_id $$
CREATE PROCEDURE buscar_cita_por_id(
    IN p_id_cita INT
)
BEGIN
    SELECT
        c.id_cita,
        c.id_cliente,
        c.id_barbero,
        c.id_servicio,
        cl.nombre AS cliente,
        b.nombre AS barbero,
        s.nombre AS servicio,
        c.fecha,
        c.hora,
        c.estado
    FROM cita c
    INNER JOIN cliente cl
        ON c.id_cliente = cl.id_cliente
    INNER JOIN barbero b
        ON c.id_barbero = b.id_barbero
    INNER JOIN servicio s
        ON c.id_servicio = s.id_servicio
    WHERE c.id_cita = p_id_cita;
END  $$

DROP PROCEDURE IF EXISTS consultar_historial $$
CREATE PROCEDURE consultar_historial(
    IN p_id_cliente INT,
    IN p_estado VARCHAR(20)
)
BEGIN
    SELECT
        c.id_cita,
        c.id_cliente,
        c.id_barbero,
        c.id_servicio,
        cl.nombre AS cliente,
        b.nombre AS barbero,
        s.nombre AS servicio,
        c.fecha,
        c.hora,
        c.estado
    FROM cita c
    INNER JOIN cliente cl
        ON c.id_cliente = cl.id_cliente
    INNER JOIN barbero b
        ON c.id_barbero = b.id_barbero
    INNER JOIN servicio s
        ON c.id_servicio = s.id_servicio
    WHERE c.estado IN ('REALIZADA', 'CANCELADA')
        AND (p_id_cliente IS NULL
             OR c.id_cliente = p_id_cliente)
        AND (p_estado IS NULL
             OR c.estado = p_estado)
    ORDER BY c.fecha DESC, c.hora DESC;
END  $$

DROP PROCEDURE IF EXISTS consultar_disponibilidad $$
CREATE PROCEDURE consultar_disponibilidad(
    IN p_id_barbero INT,
    IN p_id_servicio INT,
    IN p_fecha DATE,
    IN p_hora TIME,
    IN p_excluir_cita INT
)
BEGIN
    SELECT
        b.id_barbero,
        s.id_servicio,
        s.duracion,
        p_fecha AS fecha,
        p_hora AS hora,
        CASE
            WHEN s.duracion <= 0 THEN 0
            WHEN TIMESTAMPADD(
                MINUTE, s.duracion,
                TIMESTAMP(p_fecha, p_hora)
            ) IS NULL THEN 0
            WHEN EXISTS (
                SELECT 1
                FROM cita c
                INNER JOIN servicio sc
                    ON c.id_servicio = sc.id_servicio
                WHERE c.id_barbero = p_id_barbero
                  AND c.estado = 'PROGRAMADA'
                  AND (
                      p_excluir_cita IS NULL
                      OR c.id_cita <> p_excluir_cita
                  )
                  AND TIMESTAMP(c.fecha, c.hora) <
                      TIMESTAMPADD(
                          MINUTE, s.duracion,
                          TIMESTAMP(p_fecha, p_hora)
                      )
                  AND TIMESTAMPADD(
                          MINUTE, sc.duracion,
                          TIMESTAMP(c.fecha, c.hora)
                      ) > TIMESTAMP(p_fecha, p_hora)
            ) THEN 0
            ELSE 1
        END AS disponible
    FROM barbero b
    CROSS JOIN servicio s
    WHERE b.id_barbero = p_id_barbero
      AND s.id_servicio = p_id_servicio;
END  $$
DELIMITER ;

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
