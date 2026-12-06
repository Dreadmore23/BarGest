package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;
import java.util.concurrent.atomic.AtomicBoolean;
import com.barbergest.seguridad.FiltroSeguridad;
import jakarta.servlet.http.HttpSession;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Pruebas aisladas de AuthServlet. */
public class AuthServletTest {

    @Test
    public void rechazaCredencialesVacias() throws Exception {
        Respuesta r = new Respuesta();
        new AuthServlet().doPost(peticion("POST", "/api/auth", "/login", "{\"usuario\":\"\",\"contrasena\":\"\"}", Map.of(), null), r.http);
        r.comprobar(400, "Credenciales no validas");
    }

    @Test
    public void rechazaRegistroConClaveCorta() throws Exception {
        Respuesta r = new Respuesta();
        new AuthServlet().doPost(peticion("POST", "/api/auth", "/registro", "{\"usuario\":\"qa_nuevo\",\"contrasena\":\"corta\",\"rol\":\"ADMIN\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Rol, barbero o contrasena no validos");
    }

    @Test
    public void rechazaBarberoSinAsociacion() throws Exception {
        Respuesta r = new Respuesta();
        new AuthServlet().doPost(peticion("POST", "/api/auth", "/registro", "{\"usuario\":\"qa_nuevo\",\"contrasena\":\"ClaveFicticia2027!\",\"rol\":\"BARBERO\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Rol, barbero o contrasena no validos");
    }

    @Test
    public void barberoNoPuedeRegistrarUsuario() throws Exception {
        Respuesta r = new Respuesta();
        new AuthServlet().doPost(peticion("POST", "/api/auth", "/registro", "{\"usuario\":\"qa_nuevo\",\"contrasena\":\"ClaveFicticia2027!\",\"rol\":\"ADMIN\"}", Map.of(), BARBERO), r.http);
        r.comprobar(403, "Permisos insuficientes");
    }

    @Test
    public void cerrarSesionInvalidaLaSesion() throws Exception {
        AtomicBoolean invalidada = new AtomicBoolean(false);
        HttpSession sesion = simular(HttpSession.class, (p, m, a) -> {
            if ("invalidate".equals(m.getName())) { invalidada.set(true); return null; }
            throw new AssertionError(m.getName());
        });
        Respuesta r = new Respuesta();
        new AuthServlet().doPost(peticion("POST", "/api/auth", "/logout", null,
                Map.of(), ADMIN, "application/json", sesion), r.http);
        assertEquals(204, r.http.getStatus());
        assertTrue(invalidada.get());
        assertEquals("", r.cuerpo());
    }

    @Test
    public void consultaSesionNoExponeHash() throws Exception {
        HttpSession sesion = simular(HttpSession.class, (p, m, a) -> {
            if ("getAttribute".equals(m.getName()) && FiltroSeguridad.CSRF.equals(a[0])) return "csrf_ficticio";
            throw new AssertionError(m.getName());
        });
        Respuesta r = new Respuesta();
        new AuthServlet().doGet(peticion("GET", "/api/auth", "/sesion", null,
                Map.of(), ADMIN, "application/json", sesion), r.http);
        r.comprobar(200, "Autenticacion satisfactoria");
        JsonObject datos = JsonParser.parseString(r.cuerpo()).getAsJsonObject();
        assertEquals("ADMIN", datos.get("rol").getAsString());
        assertEquals("qa_admin", datos.get("usuario").getAsString());
        assertEquals("csrf_ficticio", datos.get("csrfToken").getAsString());
        assertFalse(r.cuerpo().contains("hash_ficticio"));
        assertFalse(datos.has("contrasenaHash"));
    }
}
