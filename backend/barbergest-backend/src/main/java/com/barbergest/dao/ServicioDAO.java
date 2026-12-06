package com.barbergest.dao;

import com.barbergest.config.ConexionBD;
import com.barbergest.modelo.Servicio;

import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.math.BigDecimal;

public class ServicioDAO {

    private final JdbcTemplate jdbcTemplate = ConexionBD.obtenerJdbcTemplate();

    // API - Consultar todos los servicios.
    public List<Servicio> obtenerServicios() {

        String sql = "CALL listar_servicios()";

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Servicio(
                        rs.getInt("id_servicio"),
                        rs.getString("nombre"),
                        rs.getString("descripcion"),
                        rs.getInt("duracion"),
                        rs.getBigDecimal("precio")
                )
        );
    }

    // API - Consultar un servicio mediante su ID.
    public Servicio buscarServicioPorId(int id) {

        String sql = "CALL buscar_servicio_por_id(?)";

        List<Servicio> servicios = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Servicio(
                        rs.getInt("id_servicio"),
                        rs.getString("nombre"),
                        rs.getString("descripcion"),
                        rs.getInt("duracion"),
                        rs.getBigDecimal("precio")
                ),
                id
        );

        if (servicios.isEmpty()) {
            return null;
        }

        return servicios.get(0);
    }

    // API - Registrar un servicio.
    public void registrarServicioAPI(
            String nombre, String descripcion,
            int duracion, BigDecimal precio) {

        String sql = "CALL registrar_servicio(?, ?, ?, ?)";

        int filas = jdbcTemplate.update(
                sql, nombre, descripcion, duracion, precio
        );

        if (filas <= 0) {
            throw new IllegalStateException(
                    "No se pudo registrar el servicio"
            );
        }
    }

    // API - Actualizar un servicio.
    public boolean actualizarServicioAPI(
            int id, String nombre, String descripcion,
            int duracion, BigDecimal precio) {

        String sql = "CALL actualizar_servicio(?, ?, ?, ?, ?)";

        int filas = jdbcTemplate.update(
                sql, id, nombre, descripcion,
                duracion, precio
        );

        return filas > 0 || buscarServicioPorId(id) != null;
    }

    // API - Eliminar un servicio.
    public boolean eliminarServicioAPI(int id) {

        String sql = "CALL eliminar_servicio(?)";

        int filas = jdbcTemplate.update(sql, id);

        return filas > 0;
    }

}
