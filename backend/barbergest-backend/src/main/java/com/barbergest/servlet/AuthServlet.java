package com.barbergest.servlet;
import com.barbergest.dao.UsuarioDAO;
import com.barbergest.modelo.Usuario;
import com.barbergest.seguridad.FiltroSeguridad;
import com.barbergest.seguridad.SeguridadContrasena;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
@WebServlet("/api/auth/*")
public class AuthServlet extends ApiServletBase {
    private final UsuarioDAO dao=new UsuarioDAO();
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s)throws IOException{
        prepararRespuesta(s);
        if(!"/sesion".equals(r.getPathInfo())){responderMensaje(s,404,"Endpoint no encontrado");return;}
        responderJSON(s,200,datosSesion(FiltroSeguridad.usuario(r),r.getSession(false)));
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse s)throws IOException{
        prepararRespuesta(s);
        String ruta=r.getPathInfo();
        if("/logout".equals(ruta)){HttpSession sesion=r.getSession(false);if(sesion!=null)sesion.invalidate();s.setStatus(204);return;}
        if(!"/login".equals(ruta)&&!"/registro".equals(ruta)){responderMensaje(s,404,"Endpoint no encontrado");return;}
        try{
            JsonObject datos=leerJSON(r,s);if(datos==null)return;
            String nombre=obtenerCampo(datos,"usuario"), clave=obtenerCampo(datos,"contrasena");
            if(nombre==null||nombre.isBlank()||nombre.trim().length()>50||clave==null||clave.isBlank()||clave.length()>128){responderMensaje(s,400,"Credenciales no validas");return;}
            nombre=nombre.trim();
            if("/login".equals(ruta)){
                Usuario u=dao.buscarUsuario(nombre);
                if(u==null||!u.isActivo()||(!u.isAdmin()&&(!"BARBERO".equals(u.getRol())||u.getIdBarbero()==null))||!SeguridadContrasena.verificarContrasena(clave,u.getContrasenaHash())){responderMensaje(s,401,"Error en la autenticacion");return;}
                HttpSession anterior=r.getSession(false);if(anterior!=null)anterior.invalidate();
                HttpSession nueva=r.getSession(true);nueva.setMaxInactiveInterval(1800);
                byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
                nueva.setAttribute(FiltroSeguridad.USUARIO,u.getNombreUsuario());
                nueva.setAttribute(FiltroSeguridad.CSRF,Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
                responderJSON(s,200,datosSesion(u,nueva));return;
            }
            Usuario actual=FiltroSeguridad.usuario(r);
            if(actual==null||!actual.isAdmin()){responderMensaje(s,403,"Permisos insuficientes");return;}
            String rol=obtenerCampo(datos,"rol");
            Integer barbero=obtenerEntero(datos,"idBarbero");
            if(clave.length()<15||(!"ADMIN".equals(rol)&&!"BARBERO".equals(rol))||("BARBERO".equals(rol)&&(barbero==null||barbero<=0))||("ADMIN".equals(rol)&&datos.has("idBarbero")&&!datos.get("idBarbero").isJsonNull())){responderMensaje(s,400,"Rol, barbero o contrasena no validos");return;}
            dao.registrarUsuario(nombre,SeguridadContrasena.generarHash(clave),rol,barbero);
            responderMensaje(s,201,"Usuario registrado correctamente");
        }catch(JsonParseException|IllegalArgumentException e){responderMensaje(s,400,"Solicitud no valida");}
        catch(DuplicateKeyException e){responderMensaje(s,409,"Usuario o barbero ya asociado");}
        catch(DataIntegrityViolationException e){responderMensaje(s,409,"Conflicto con datos relacionados");}
        catch(RuntimeException e){responderError(s,e);}
    }
    private Map<String,Object> datosSesion(Usuario u,HttpSession sesion){
        Map<String,Object> m=new LinkedHashMap<>();m.put("mensaje","Autenticacion satisfactoria");m.put("idUsuario",u.getIdUsuario());m.put("usuario",u.getNombreUsuario());m.put("rol",u.getRol());m.put("idBarbero",u.getIdBarbero());m.put("csrfToken",sesion.getAttribute(FiltroSeguridad.CSRF));return m;
    }
}
