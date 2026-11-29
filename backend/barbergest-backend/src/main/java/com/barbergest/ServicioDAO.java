
package com.barbergest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.dao.DataAccessException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.math.BigDecimal;

public class ServicioDAO {

    private final JdbcTemplate jdbcTemplate = ConexionBD.obtenerJdbcTemplate();

    // CREATE - Registrar servicio
    public void registrarServicio(String nombre, String descripcion,
                                  int duracion, double precio) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL registrar_servicio(?, ?, ?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setString(1, nombre);
                    consulta.setString(2, descripcion);
                    consulta.setInt(3, duracion);
                    consulta.setDouble(4, precio);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "registrarServicio: operación correcta." : "registrarServicio: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en registrarServicio: " + e.getMessage());
        }
    }

    // READ - Listar servicios
    public void listarServicios() {
        // Consulta los registros mediante un procedimiento almacenado.
        try {
            jdbcTemplate.execute("{CALL listar_servicios()}",
                (CallableStatementCallback<Void>) consulta -> {
                    try (ResultSet resultado = consulta.executeQuery()) {
                        System.out.println("=== LISTA DE SERVICIOS ===");
                        while (resultado.next()) {
                            System.out.println("id_servicio: " + resultado.getString("id_servicio") + " | " + "nombre: " + resultado.getString("nombre") + " | " + "descripcion: " + resultado.getString("descripcion") + " | " + "duracion: " + resultado.getString("duracion") + " | " + "precio: " + resultado.getString("precio"));
                        }
                    }
                    return null;
                });
        } catch (DataAccessException e) {
            System.out.println("Error al consultar: " + e.getMessage());
        }
    }

    // UPDATE - Actualizar servicio
    public void actualizarServicio(int idServicio, String nombre,
                                   String descripcion, int duracion,
                                   double precio) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL actualizar_servicio(?, ?, ?, ?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, idServicio);
                    consulta.setString(2, nombre);
                    consulta.setString(3, descripcion);
                    consulta.setInt(4, duracion);
                    consulta.setDouble(5, precio);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "actualizarServicio: operación correcta." : "actualizarServicio: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en actualizarServicio: " + e.getMessage());
        }
    }

    // DELETE - Eliminar servicio
    public void eliminarServicio(int idServicio) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL eliminar_servicio(?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, idServicio);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "eliminarServicio: operación correcta." : "eliminarServicio: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en eliminarServicio: " + e.getMessage());
        }
    }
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
