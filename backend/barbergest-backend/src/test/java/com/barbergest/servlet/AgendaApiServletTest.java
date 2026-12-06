package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;

/** Pruebas aisladas de AgendaApiServlet. */
public class AgendaApiServletTest {

    @Test
    public void historialRechazaEstadoProgramada() throws Exception {
        Respuesta r = new Respuesta();
        new AgendaApiServlet().doGet(peticion("GET", "/api/historial", null, null, Map.of("estado", "PROGRAMADA"), ADMIN), r.http);
        r.comprobar(400, "Estado de historial no valido");
    }

    @Test
    public void historialRechazaIdCero() throws Exception {
        Respuesta r = new Respuesta();
        new AgendaApiServlet().doGet(peticion("GET", "/api/historial", null, null, Map.of("idCliente", "0"), ADMIN), r.http);
        r.comprobar(400, "Parametros no validos");
    }

    @Test
    public void disponibilidadRechazaHoraIncompleta() throws Exception {
        Respuesta r = new Respuesta();
        new AgendaApiServlet().doGet(peticion("GET", "/api/citas/disponibilidad", null, null, Map.of("idBarbero", "7", "idServicio", "1", "fecha", "2027-01-15", "hora", "10:00"), ADMIN), r.http);
        r.comprobar(400, "Fecha u hora no valida");
    }

    @Test
    public void disponibilidadImpideConsultarOtroBarbero() throws Exception {
        Respuesta r = new Respuesta();
        new AgendaApiServlet().doGet(peticion("GET", "/api/citas/disponibilidad", null, null, Map.of("idBarbero", "8", "idServicio", "1", "fecha", "2027-01-15", "hora", "10:00:00"), BARBERO), r.http);
        r.comprobar(403, "Permisos insuficientes");
    }
}
