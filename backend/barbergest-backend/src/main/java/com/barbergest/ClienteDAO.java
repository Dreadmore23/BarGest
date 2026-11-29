
package com.barbergest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.dao.DataAccessException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO {

    private final JdbcTemplate jdbcTemplate = ConexionBD.obtenerJdbcTemplate();
    //READ - Consultar cliente
    public void listarClientes() {
        // Consulta los registros mediante un procedimiento almacenado.
        try {
            jdbcTemplate.execute("{CALL listar_clientes()}",
                (CallableStatementCallback<Void>) consulta -> {
                    try (ResultSet resultado = consulta.executeQuery()) {
                        System.out.println("=== LISTA DE CLIENTES ===");
                        while (resultado.next()) {
                            System.out.println("id_cliente: " + resultado.getString("id_cliente") + " | " + "nombre: " + resultado.getString("nombre") + " | " + "telefono: " + resultado.getString("telefono"));
                        }
                    }
                    return null;
                });
        } catch (DataAccessException e) {
            System.out.println("Error al consultar: " + e.getMessage());
        }
    }

    // READ - Obtener clientes para mostrar en la página web
    public List<Cliente> obtenerClientes() throws SQLException {
        // Convierte el resultado del procedimiento en objetos para el Servlet.
        try {
            return jdbcTemplate.execute("{CALL listar_clientes()}",
                (CallableStatementCallback<List<Cliente>>) consulta -> {
                    List<Cliente> clientes = new ArrayList<>();
                    try (ResultSet resultado = consulta.executeQuery()) {
                        while (resultado.next()) {
                            clientes.add(new Cliente(resultado.getInt("id_cliente"),
                                resultado.getString("nombre"), resultado.getString("telefono")));
                        }
                    }
                    return clientes;
                });
        } catch (DataAccessException e) {
            throw new SQLException("Error al consultar clientes", e);
        }
    }

    //CREATE - Registrar cliente
    
public boolean registrarCliente(String nombre, String telefono) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL registrar_cliente(?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setString(1, nombre);
                    consulta.setString(2, telefono);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "registrarCliente: operación correcta." : "registrarCliente: sin filas afectadas.");
            return filas > 0;
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en registrarCliente: " + e.getMessage());
            return false;
        }
    }

    //UPDATE - Actualizar cliente 
    public void actualizarCliente(int id, String nombre, String telefono) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL actualizar_cliente(?, ?, ?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, id);
                    consulta.setString(2, nombre);
                    consulta.setString(3, telefono);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "actualizarCliente: operación correcta." : "actualizarCliente: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en actualizarCliente: " + e.getMessage());
        }
    }
    //DELETE - Eliminar cliente
    public void eliminarCliente(int id) {
        // Spring prepara la llamada y libera los recursos JDBC al finalizar.
        try {
            int filas = jdbcTemplate.execute("{CALL eliminar_cliente(?)}",
                (CallableStatementCallback<Integer>) consulta -> {
                    // Los parámetros siguen el orden declarado en MySQL.
                    consulta.setInt(1, id);
                    return consulta.executeUpdate();
                });
            System.out.println(filas > 0 ? "eliminarCliente: operación correcta." : "eliminarCliente: sin filas afectadas.");
        } catch (DataAccessException | IllegalArgumentException e) {
            System.out.println("Error en eliminarCliente: " + e.getMessage());
        }
    }
    // API - Consultar un cliente mediante su ID.
    public Cliente buscarClientePorId(int id) {

        String sql = "CALL buscar_cliente_por_id(?)";

        List<Cliente> clientes = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Cliente(
                        rs.getInt("id_cliente"),
                        rs.getString("nombre"),
                        rs.getString("telefono")
                ),
                id
        );

        if (clientes.isEmpty()) {
            return null;
        }

        return clientes.get(0);
    }

    // API - Registrar un cliente y propagar posibles errores.
    public void registrarClienteAPI(
            String nombre, String telefono) {

        String sql = "CALL registrar_cliente(?, ?)";

        int filas = jdbcTemplate.update(
                sql, nombre, telefono
        );

        if (filas <= 0) {
            throw new IllegalStateException(
                    "No se pudo registrar el cliente"
            );
        }
    }

    // API - Actualizar un cliente existente.
    public boolean actualizarClienteAPI(
            int id, String nombre, String telefono) {

        String sql = "CALL actualizar_cliente(?, ?, ?)";

        int filas = jdbcTemplate.update(
                sql, id, nombre, telefono
        );

        // Si los datos no cambiaron, comprueba que el cliente exista.
        return filas > 0 || buscarClientePorId(id) != null;
    }

    // API - Eliminar un cliente y comprobar el resultado.
    public boolean eliminarClienteAPI(int id) {

        String sql = "CALL eliminar_cliente(?)";

        int filas = jdbcTemplate.update(sql, id);

        return filas > 0;
    }
}
