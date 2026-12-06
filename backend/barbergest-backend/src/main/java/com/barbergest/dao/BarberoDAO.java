package com.barbergest.dao;

import com.barbergest.config.ConexionBD;
import com.barbergest.modelo.Barbero;

import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;

public class BarberoDAO {

    private final JdbcTemplate jdbcTemplate = ConexionBD.obtenerJdbcTemplate();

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
