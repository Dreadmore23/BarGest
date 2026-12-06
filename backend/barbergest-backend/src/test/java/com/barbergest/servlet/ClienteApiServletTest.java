package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;

/** Pruebas aisladas de ClienteApiServlet. */
public class ClienteApiServletTest {

    @Test
    public void rechazaNombreVacio() throws Exception {
        Respuesta r = new Respuesta();
        new ClienteApiServlet().doPost(peticion("POST", "/api/clientes", null, "{\"nombre\":\"  \",\"telefono\":\"3000000000\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Nombre o telefono no valido");
    }

    @Test
    public void rechazaTelefonoNumerico() throws Exception {
        Respuesta r = new Respuesta();
        new ClienteApiServlet().doPost(peticion("POST", "/api/clientes", null, "{\"nombre\":\"QA\",\"telefono\":123}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Nombre o telefono no valido");
    }

    @Test
    public void rechazaIdCero() throws Exception {
        Respuesta r = new Respuesta();
        new ClienteApiServlet().doGet(peticion("GET", "/api/clientes", "/0", null, Map.of(), ADMIN), r.http);
        r.comprobar(400, "ID no valido");
    }
}
