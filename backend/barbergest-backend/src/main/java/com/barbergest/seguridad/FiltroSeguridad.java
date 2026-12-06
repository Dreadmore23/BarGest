package com.barbergest.seguridad;
import com.barbergest.dao.UsuarioDAO;
import com.barbergest.modelo.Usuario;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
@WebFilter("/api/*")
public class FiltroSeguridad implements Filter {
    public static final String USUARIO="barbergest.usuario";
    public static final String CSRF="barbergest.csrf";
    private final UsuarioDAO dao=new UsuarioDAO();
    @Override public void doFilter(ServletRequest req,ServletResponse res,FilterChain chain) throws IOException,ServletException {
        HttpServletRequest r=(HttpServletRequest)req;
        HttpServletResponse s=(HttpServletResponse)res;
        s.setHeader("Cache-Control","no-store");
        String path=r.getServletPath();
        String extra=r.getPathInfo();
        String metodo=r.getMethod();
        if ("TRACE".equals(metodo) || "CONNECT".equals(metodo)) {error(s,405,"Metodo no permitido");return;}
        if ("/api/auth".equals(path) && "/login".equals(extra) && "POST".equals(metodo)) {chain.doFilter(req,res);return;}
        HttpSession sesion=r.getSession(false);
        Object nombre=sesion==null?null:sesion.getAttribute(USUARIO);
        if (!(nombre instanceof String)) {error(s,401,"Sesion requerida");return;}
        Usuario u;
        try {u=dao.buscarUsuario((String)nombre);} catch(RuntimeException e){error(s,500,"Error interno del servidor");return;}
        if(u==null || !u.isActivo() || (!u.isAdmin() && (!"BARBERO".equals(u.getRol()) || u.getIdBarbero()==null))){
            sesion.invalidate();error(s,401,"Cuenta no habilitada");return;
        }
        boolean lectura="GET".equals(metodo)||"HEAD".equals(metodo);
        if(!lectura){
            String token=r.getHeader("X-CSRF-Token"); Object esperado=sesion.getAttribute(CSRF);
            if(!(esperado instanceof String)||token==null||!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),((String)esperado).getBytes(StandardCharsets.UTF_8))){error(s,403,"Token CSRF no valido");return;}
        }
        // El administrador tiene acceso total a los endpoints existentes.
        // El barbero opera clientes y su propia agenda; no elimina registros.
        if(!u.isAdmin()){
            boolean permitido= switch(path){
                case "/api/auth" -> ("/sesion".equals(extra)&&lectura)||("/logout".equals(extra)&&"POST".equals(metodo));
                case "/api/clientes" -> lectura||"POST".equals(metodo)||"PUT".equals(metodo);
                case "/api/barberos", "/api/servicios", "/api/historial", "/api/citas/disponibilidad" -> lectura;
                case "/api/citas" -> lectura||"POST".equals(metodo)||"PUT".equals(metodo)||"PATCH".equals(metodo);
                default -> false;
            };
            if(!permitido){error(s,403,"Permisos insuficientes");return;}
        }
        r.setAttribute(USUARIO,u);
        chain.doFilter(req,res);
    }
    private void error(HttpServletResponse s,int status,String mensaje)throws IOException{
        s.setStatus(status);s.setContentType("application/json;charset=UTF-8");
        s.getWriter().write("{\"mensaje\":\""+mensaje+"\"}");
    }
    public static Usuario usuario(HttpServletRequest r){return (Usuario)r.getAttribute(USUARIO);}
    public static Integer propietario(HttpServletRequest r){Usuario u=usuario(r);return u.isAdmin()?null:u.getIdBarbero();}
}
