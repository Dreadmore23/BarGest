package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;
import java.util.concurrent.atomic.AtomicBoolean;
import com.barbergest.seguridad.FiltroSeguridad;

/** Pruebas aisladas de FiltroSeguridad. */
public class FiltroSeguridadTest {

    @Test
    public void rechazaPeticionSinSesion() throws Exception {
        Respuesta r = new Respuesta();
        new FiltroSeguridad().doFilter(peticion("GET", "/api/clientes", null, null, Map.of(), null), r.http,
            (peticion, respuesta) -> fail("No debe alcanzar el controlador"));
        r.comprobar(401, "Sesion requerida");
    }

    @Test
    public void rechazaMetodoTrace() throws Exception {
        Respuesta r = new Respuesta();
        new FiltroSeguridad().doFilter(peticion("TRACE", "/api/clientes", null, null, Map.of(), null), r.http,
            (peticion, respuesta) -> fail("No debe alcanzar el controlador"));
        r.comprobar(405, "Metodo no permitido");
    }

    @Test
    public void permiteLlegarAlLoginSinSesion() throws Exception {
        AtomicBoolean paso = new AtomicBoolean(false);
        Respuesta r = new Respuesta();
        new FiltroSeguridad().doFilter(peticion("POST", "/api/auth", "/login", null, Map.of(), null), r.http,
            (peticion, respuesta) -> paso.set(true));
        assertTrue(paso.get());
    }
}
