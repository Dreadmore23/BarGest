
package com.barbergest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.dao.DataAccessException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class BarberoDAO {

    private final JdbcTemplate jdbcTemplate = ConexionBD.obtenerJdbcTemplate();

    // READ - Consultar barberos
    public void listarBarberos() {
        // Consulta los registros mediante un procedimiento almacenado.
        try {
            jdbcTemplate.execute("{CALL listar_barberos()}",
                (CallableStatementCallback<Void>) consulta -> {
                    try (ResultSet resultado = consulta.executeQuery()) {
                        System.out.println("=== LISTA DE BARBEROS ===");
                        while (resultado.next()) {
                            System.out.println("id_barbero: " + resultado.getString("id_barbero") + " | " + "nombre: " + resultado.getString("nombre") + " | " + "telefono: " + resultado.getString("telefono"));
                        }
                    }
                    return null;
                });
        } catch (DataAccessException e) {
            System.out.println("Error al consultar: " + e.getMessage());
        }
    }

    // CREATE - Registrar barbero
    public void registrarBarbero(String nombre, String telefono) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL registrar_barbero(?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setString(1, nombre);
                    consulta.setString(2, telefono);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "registrarBarbero: operación correcta." : "registrarBarbero: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en registrarBarbero: " + e.getMessage());
        }
    }

    // UPDATE - Actualizar barbero
    public void actualizarBarbero(int id, String nombre, String telefono) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL actualizar_barbero(?, ?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, id);
                    consulta.setString(2, nombre);
                    consulta.setString(3, telefono);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "actualizarBarbero: operación correcta." : "actualizarBarbero: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en actualizarBarbero: " + e.getMessage());
        }
    }

    // DELETE - Eliminar barbero
    public void eliminarBarbero(int id) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL eliminar_barbero(?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, id);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "eliminarBarbero: operación correcta." : "eliminarBarbero: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en eliminarBarbero: " + e.getMessage());
        }
    }
    // API - Consultar todos los barberos.
    public List<Barbero> obtenerBarberos() {

        String sql = "CALL listar_barberos()";

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Barbero(
                        rs.getInt("id_barbero"),
                        rs.getString("nombre"),
                        rs.getString("telefono")
                )
        );
    }

    // API - Consultar un barbero mediante su ID.
    public Barbero buscarBarberoPorId(int id) {

        String sql = "CALL buscar_barbero_por_id(?)";

        List<Barbero> barberos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Barbero(
                        rs.getInt("id_barbero"),
                        rs.getString("nombre"),
                        rs.getString("telefono")
                ),
                id
        );

        if (barberos.isEmpty()) {
            return null;
        }

        return barberos.get(0);
    }

    // API - Registrar un nuevo barbero.
    public void registrarBarberoAPI(
            String nombre, String telefono) {

        String sql = "CALL registrar_barbero(?, ?)";

        int filas = jdbcTemplate.update(
                sql, nombre, telefono
        );

        if (filas <= 0) {
            throw new IllegalStateException(
                    "No se pudo registrar el barbero"
            );
        }
    }

    // API - Actualizar un barbero existente.
    public boolean actualizarBarberoAPI(
            int id, String nombre, String telefono) {

        String sql = "CALL actualizar_barbero(?, ?, ?)";

        int filas = jdbcTemplate.update(
                sql, id, nombre, telefono
        );

        return filas > 0 || buscarBarberoPorId(id) != null;
    }

    // API - Eliminar un barbero mediante su ID.
    public boolean eliminarBarberoAPI(int id) {

        String sql = "CALL eliminar_barbero(?)";

        int filas = jdbcTemplate.update(sql, id);

        return filas > 0;
    }
}
