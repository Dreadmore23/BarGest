package com.barbergest;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

//Gestiona el acceso a los datos de los usuarios.//

public class UsuarioDAO {

    private final JdbcTemplate jdbcTemplate =
            ConexionBD.obtenerJdbcTemplate();

    // Registra un nuevo usuario en la base de datos.
    public void registrarUsuario(
            String nombreUsuario, String contrasenaHash) {

        String sql = "CALL registrar_usuario(?, ?)";

        jdbcTemplate.update(
                sql,
                nombreUsuario,
                contrasenaHash
        );
    }

    // Busca un usuario mediante su nombre de usuario.
    public Usuario buscarUsuario(String nombreUsuario) {

        String sql = "CALL buscar_usuario(?)";

        List<Usuario> usuarios = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("nombre_usuario"),
                        rs.getString("contrasena_hash")
                ),
                nombreUsuario
        );

        if (usuarios.isEmpty()) {
            return null;
        }

        return usuarios.get(0);
    }
}