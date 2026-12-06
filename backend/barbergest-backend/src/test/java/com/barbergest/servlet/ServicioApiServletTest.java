package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;

/** Pruebas aisladas de ServicioApiServlet. */
public class ServicioApiServletTest {

    @Test
    public void rechazaNombreVacio() throws Exception {
        Respuesta r = new Respuesta();
        new ServicioApiServlet().doPost(peticion("POST", "/api/servicios", null, "{\"nombre\":\"\",\"duracion\":30,\"precio\":20000}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Nombre no valido");
    }

    @Test
    public void rechazaDuracionCero() throws Exception {
        Respuesta r = new Respuesta();
        new ServicioApiServlet().doPost(peticion("POST", "/api/servicios", null, "{\"nombre\":\"QA\",\"duracion\":0,\"precio\":20000}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Duracion no valida");
    }

    @Test
    public void rechazaPrecioNegativo() throws Exception {
        Respuesta r = new Respuesta();
        new ServicioApiServlet().doPost(peticion("POST", "/api/servicios", null, "{\"nombre\":\"QA\",\"duracion\":30,\"precio\":-1}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Precio no valido");
    }

    @Test
    public void rechazaPrecioConTresDecimales() throws Exception {
        Respuesta r = new Respuesta();
        new ServicioApiServlet().doPost(peticion("POST", "/api/servicios", null, "{\"nombre\":\"QA\",\"duracion\":30,\"precio\":20.123}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Precio no valido");
    }
}
