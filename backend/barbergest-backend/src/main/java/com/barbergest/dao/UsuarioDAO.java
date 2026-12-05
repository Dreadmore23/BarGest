package com.barbergest.dao;
import com.barbergest.config.ConexionBD;
import com.barbergest.modelo.Usuario;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
public class UsuarioDAO {
    private final JdbcTemplate jdbcTemplate=ConexionBD.obtenerJdbcTemplate();
    public void registrarUsuario(String usuario,String hash,String rol,Integer idBarbero){
        jdbcTemplate.update("CALL registrar_usuario(?, ?, ?, ?)",usuario,hash,rol,idBarbero);
    }
    public Usuario buscarUsuario(String usuario){
        List<Usuario> lista=jdbcTemplate.query("CALL buscar_usuario(?)", (rs,n)->new Usuario(
            rs.getInt("id_usuario"),rs.getString("nombre_usuario"),rs.getString("contrasena_hash"),
            rs.getString("rol"),rs.getObject("id_barbero",Integer.class),rs.getBoolean("activo")),usuario);
        return lista.isEmpty()?null:lista.get(0);
    }
}
