USE barberia;

DROP PROCEDURE IF EXISTS buscar_cliente_por_id;

DELIMITER $$

-- Consulta un cliente mediante su identificador.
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
END $$

DELIMITER ;

USE barberia;

DROP PROCEDURE IF EXISTS buscar_barbero_por_id;

DELIMITER $$

-- Consulta un barbero mediante su identificador.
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
END $$

DELIMITER ;

USE barberia;

DROP PROCEDURE IF EXISTS buscar_servicio_por_id;

DELIMITER $$

-- Consulta un servicio mediante su identificador.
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
END $$

DELIMITER ;

USE barberia;

DROP PROCEDURE IF EXISTS buscar_cita_por_id;

DELIMITER $$

-- Consulta una cita con sus datos relacionados.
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
END $$

DELIMITER ;

USE barberia;

DROP PROCEDURE IF EXISTS consultar_historial;
DROP PROCEDURE IF EXISTS consultar_disponibilidad;

DELIMITER $$

-- Consulta el historial con filtros opcionales.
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
END $$


-- Comprueba la disponibilidad considerando la duracion.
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
END $$

DELIMITER ;

CALL buscar_cliente_por_id(1);
CALL buscar_barbero_por_id(1);
CALL buscar_servicio_por_id(1);
CALL buscar_cita_por_id(1);
CALL consultar_historial(NULL, NULL);
CALL consultar_disponibilidad( 1, 1, '2027-01-20', '10:00:00', NULL);