package com.barbergest.servlet;

import java.util.Map;
import org.junit.Test;
import static com.barbergest.servlet.HttpPrueba.*;
import static org.junit.Assert.*;

/** Pruebas aisladas de CitaApiServlet. */
public class CitaApiServletTest {

    @Test
    public void rechazaIdClienteCero() throws Exception {
        Respuesta r = new Respuesta();
        new CitaApiServlet().doPost(peticion("POST", "/api/citas", null, "{\"idCliente\":0,\"idBarbero\":7,\"idServicio\":1,\"fecha\":\"2027-01-15\",\"hora\":\"10:00:00\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Identificadores no validos");
    }

    @Test
    public void rechazaFechaInexistente() throws Exception {
        Respuesta r = new Respuesta();
        new CitaApiServlet().doPost(peticion("POST", "/api/citas", null, "{\"idCliente\":1,\"idBarbero\":7,\"idServicio\":1,\"fecha\":\"2027-02-30\",\"hora\":\"10:00:00\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Fecha no valida");
    }

    @Test
    public void rechazaHoraInexistente() throws Exception {
        Respuesta r = new Respuesta();
        new CitaApiServlet().doPost(peticion("POST", "/api/citas", null, "{\"idCliente\":1,\"idBarbero\":7,\"idServicio\":1,\"fecha\":\"2027-01-15\",\"hora\":\"25:00:00\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Hora no valida");
    }

    @Test
    public void rechazaEstadoDesconocido() throws Exception {
        Respuesta r = new Respuesta();
        new CitaApiServlet().doPut(peticion("PUT", "/api/citas", "/1", "{\"idCliente\":1,\"idBarbero\":7,\"idServicio\":1,\"fecha\":\"2027-01-15\",\"hora\":\"10:00:00\",\"estado\":\"PENDIENTE\"}", Map.of(), ADMIN), r.http);
        r.comprobar(400, "Estado de cita no valido");
    }

    @Test
    public void impideReservarParaOtroBarbero() throws Exception {
        Respuesta r = new Respuesta();
        new CitaApiServlet().doPost(peticion("POST", "/api/citas", null, "{\"idCliente\":1,\"idBarbero\":8,\"idServicio\":1,\"fecha\":\"2027-01-15\",\"hora\":\"10:00:00\"}", Map.of(), BARBERO), r.http);
        r.comprobar(403, "Permisos insuficientes");
    }
}
