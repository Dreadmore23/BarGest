package com.barbergest.servlet;

import com.barbergest.dao.CitaDAO;
import com.barbergest.seguridad.FiltroSeguridad;

import com.google.gson.Gson;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DateTimeException;
import java.util.Map;

//API para consultar el historial y la disponibilidad de horarios de BarberGest.
 
@WebServlet({
    "/api/historial",
    "/api/citas/disponibilidad"
})
public class AgendaApiServlet extends ApiServletBase {

    public AgendaApiServlet() {
        super(new Gson());
    }

    private final CitaDAO citaDAO = new CitaDAO();

    // GET - Consultas de historial y disponibilidad.
    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            String ruta = request.getServletPath();

            if ("/api/historial".equals(ruta)) {

                consultarHistorial(request, response);

            } else if (
                "/api/citas/disponibilidad".equals(ruta)) {

                consultarDisponibilidad(request, response);

            } else {

                responderMensaje(
                    response, 404, "Ruta no encontrada"
                );
            }

        } catch (IllegalArgumentException | DateTimeException e) {

            responderMensaje(
                response, 400,
                "Parametros no validos"
            );

        } catch (RuntimeException e) {

            log("Error interno en la API de agenda", e);

            responderMensaje(
                response, 500,
                "Error interno del servidor"
            );
        }
    }

    // Consulta historial con filtros opcionales.
    private void consultarHistorial(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        String parametroCliente =
            request.getParameter("idCliente");

        String estado = request.getParameter("estado");

        Integer idCliente = parametroCliente == null
            ? null : obtenerId(parametroCliente);

        if (estado != null
                && !"REALIZADA".equals(estado)
                && !"CANCELADA".equals(estado)) {

            responderMensaje(
                response, 400,
                "Estado de historial no valido"
            );

            return;
        }

        responderJSON(
            response, 200,
            citaDAO.obtenerHistorial(idCliente, estado).stream().filter(c -> FiltroSeguridad.propietario(request)==null || FiltroSeguridad.propietario(request)==c.getIdBarbero()).toList()
        );
    }

    // Consulta la disponibilidad de un barbero.
    private void consultarDisponibilidad(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        int idBarbero = obtenerId(
            request.getParameter("idBarbero")
        );

        Integer propietario=FiltroSeguridad.propietario(request);
        if (propietario != null && propietario != idBarbero) { responderMensaje(response,403,"Permisos insuficientes"); return; }

        int idServicio = obtenerId(
            request.getParameter("idServicio")
        );

        String fecha = request.getParameter("fecha");
        String hora = request.getParameter("hora");

        // Validar la fecha y la hora solicitadas.
        if (fecha == null
                || !fecha.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")
                || hora == null
                || !hora.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}")) {

            responderMensaje(
                response, 400,
                "Fecha u hora no valida"
            );

            return;
        }

        LocalDate fechaValidada = LocalDate.parse(fecha);
        LocalTime.parse(hora);

        if (fechaValidada.getYear() < 1000) {

            responderMensaje(
                response, 400, "Fecha no valida"
            );

            return;
        }

        Map<String, Object> resultado =
            citaDAO.obtenerDisponibilidad(
                idBarbero,
                idServicio,
                fecha,
                hora,
                null
            );

        if (resultado == null) {

            responderMensaje(
                response, 404,
                "Barbero o servicio no encontrado"
            );

            return;
        }

        responderJSON(response, 200, resultado);
    }

    // Valida identificadores positivos.
    private int obtenerId(String valor) {

        if (valor == null
                || !valor.matches("[0-9]+")) {

            throw new IllegalArgumentException(
                "ID no valido"
            );
        }

        int id = Integer.parseInt(valor);

        if (id <= 0) {

            throw new IllegalArgumentException(
                "ID no valido"
            );
        }

        return id;
    }

}
