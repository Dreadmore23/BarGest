package com.barbergest.servlet;

import com.barbergest.Cita;
import com.barbergest.CitaDAO;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DateTimeException;
import java.util.Map;

//API REST para gestionar las citas de BarberGest. Permite consultar, registrar, actualizar, cancelar y eliminar citas.
 
@WebServlet("/api/citas/*")
public class CitaApiServlet extends HttpServlet {

    private final CitaDAO citaDAO = new CitaDAO();

    private final Gson gson = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .create();

    // Permite atender peticiones PATCH en Servlet 6.0.
    @Override
    protected void service(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        if ("PATCH".equals(request.getMethod())) {

            cancelarCita(request, response);

        } else {

            super.service(request, response);
        }
    }

    // GET - Consultar todas las citas o una por su ID.
    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderJSON(
                        response, 200,
                        citaDAO.obtenerCitas()
                );

            } else {

                Cita cita = citaDAO.buscarCitaPorId(id);

                if (cita == null) {

                    responderMensaje(
                            response, 404,
                            "Cita no encontrada"
                    );

                } else {

                    responderJSON(response, 200, cita);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // POST - Registrar una nueva cita.
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        guardarCita(request, response, false);
    }

    // PUT - Actualizar una cita existente.
    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        guardarCita(request, response, true);
    }

    // Comparte las validaciones de registro y actualizacion.
    private void guardarCita(
            HttpServletRequest request,
            HttpServletResponse response,
            boolean actualizar) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (actualizar && id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID de la cita"
                );

                return;
            }

            if (!actualizar && id != null) {

                responderMensaje(
                        response, 400,
                        "El registro no requiere un ID"
                );

                return;
            }

            JsonObject datos = leerJSON(request, response);

            if (datos == null) {
                return;
            }

            Integer idCliente = obtenerEntero(datos, "idCliente");
            Integer idBarbero = obtenerEntero(datos, "idBarbero");
            Integer idServicio = obtenerEntero(datos, "idServicio");

            String fecha = obtenerCampo(datos, "fecha");
            String hora = obtenerCampo(datos, "hora");

            // Validar los identificadores relacionados.
            if (idCliente == null || idCliente <= 0
                    || idBarbero == null || idBarbero <= 0
                    || idServicio == null || idServicio <= 0) {

                responderMensaje(
                        response, 400,
                        "Identificadores no validos"
                );

                return;
            }

            // Validar el formato y contenido de la fecha.
            if (!fechaValida(fecha)) {

                responderMensaje(
                        response, 400,
                        "Fecha no valida"
                );

                return;
            }

            // Validar el formato y contenido de la hora.
            if (!horaValida(hora)) {

                responderMensaje(
                        response, 400,
                        "Hora no valida"
                );

                return;
            }

            if (actualizar) {

                String estado = obtenerCampo(datos, "estado");

                if (!estadoValido(estado)) {

                    responderMensaje(
                            response, 400,
                            "Estado de cita no valido"
                    );

                    return;
                }

                Cita citaActual = citaDAO.buscarCitaPorId(id);

                if (citaActual == null) {

                    responderMensaje(
                            response, 404,
                            "Cita no encontrada"
                    );

                    return;
                }

                // Solo se permite modificar citas programadas.
                if (!"PROGRAMADA".equals(citaActual.getEstado())) {

                    responderMensaje(
                            response, 409,
                            "Solo se pueden actualizar citas programadas"
                    );

                    return;
                }

                int filas = citaDAO.actualizarCitaAPI(
                        id,
                        idCliente,
                        idBarbero,
                        idServicio,
                        fecha,
                        hora,
                        estado
                );

                // Comprobar el resultado cuando no hay filas afectadas.
                if (filas <= 0) {

                    Cita resultado = citaDAO.buscarCitaPorId(id);

                    if (resultado == null) {

                        responderMensaje(
                                response, 404,
                                "Cita no encontrada"
                        );

                        return;
                    }

                    boolean mismosDatos =
                            resultado.getIdCliente() == idCliente
                            && resultado.getIdBarbero() == idBarbero
                            && resultado.getIdServicio() == idServicio
                            && fecha.equals(resultado.getFecha())
                            && hora.equals(resultado.getHora())
                            && estado.equals(resultado.getEstado());

                    if (!mismosDatos) {

                        responderMensaje(
                                response, 409,
                                "No se pudo actualizar la cita"
                        );

                        return;
                    }
                }

                responderMensaje(
                        response, 200,
                        "Cita actualizada correctamente"
                );

            } else {

                citaDAO.registrarCitaAPI(
                        idCliente,
                        idBarbero,
                        idServicio,
                        fecha,
                        hora
                );

                responderMensaje(
                        response, 201,
                        "Cita registrada correctamente"
                );
            }

        } catch (JsonParseException e) {

            responderMensaje(
                    response, 400,
                    "Formato JSON incorrecto"
            );

        } catch (IllegalArgumentException e) {

            responderMensaje(
                    response, 400,
                    "Solicitud no valida"
            );

        } catch (CitaDAO.HorarioOcupadoException e) {

            responderMensaje(
                    response, 409,
                    "El barbero ya tiene una cita en ese horario"
            );

        } catch (DuplicateKeyException e) {

            responderMensaje(
                    response, 409,
                    "El barbero ya tiene una cita en ese horario"
            );

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto con los datos relacionados de la cita"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // PATCH - Cancelar una cita programada.
    private void cancelarCita(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            String ruta = request.getPathInfo();

            if (ruta == null
                    || !ruta.matches("/[0-9]+/cancelar")) {

                responderMensaje(
                        response, 400,
                        "Ruta de cancelacion no valida"
                );

                return;
            }

            String[] partes = ruta.split("/");

            int id = Integer.parseInt(partes[1]);

            if (id <= 0) {

                responderMensaje(
                        response, 400,
                        "ID no valido"
                );

                return;
            }

            Cita cita = citaDAO.buscarCitaPorId(id);

            if (cita == null) {

                responderMensaje(
                        response, 404,
                        "Cita no encontrada"
                );

                return;
            }

            if (!"PROGRAMADA".equals(cita.getEstado())) {

                responderMensaje(
                        response, 409,
                        "Solo se pueden cancelar citas programadas"
                );

                return;
            }

            boolean cancelada = citaDAO.cancelarCitaAPI(id);

            if (cancelada) {

                responderMensaje(
                        response, 200,
                        "Cita cancelada correctamente"
                );

            } else {

                responderMensaje(
                        response, 409,
                        "No se pudo cancelar la cita"
                );
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // DELETE - Eliminar una cita mediante su ID.
    @Override
    protected void doDelete(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID de la cita"
                );

                return;
            }

            boolean eliminada = citaDAO.eliminarCitaAPI(id);

            if (eliminada) {

                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Cita no encontrada"
                );
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "No se puede eliminar la cita"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // Obtiene el ID incluido en la URL.
    private Integer obtenerId(HttpServletRequest request) {

        String ruta = request.getPathInfo();

        if (ruta == null || "/".equals(ruta)) {
            return null;
        }

        if (!ruta.matches("/[0-9]+")) {
            throw new IllegalArgumentException("Ruta no valida");
        }

        int id = Integer.parseInt(ruta.substring(1));

        if (id <= 0) {
            throw new IllegalArgumentException("ID no valido");
        }

        return id;
    }

    // Lee y valida el formato JSON.
    private JsonObject leerJSON(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        String tipoContenido = request.getContentType();

        if (tipoContenido == null
                || !tipoContenido.split(";")[0].trim()
                        .equalsIgnoreCase("application/json")) {

            responderMensaje(
                    response, 415,
                    "Se requiere formato JSON"
            );

            return null;
        }

        request.setCharacterEncoding("UTF-8");

        JsonObject datos = gson.fromJson(
                request.getReader(),
                JsonObject.class
        );

        if (datos == null) {

            responderMensaje(
                    response, 400,
                    "Datos requeridos"
            );
        }

        return datos;
    }

    // Extrae un campo de texto.
    private String obtenerCampo(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isString()) {

            return null;
        }

        return valor.getAsString();
    }

    // Extrae un numero entero.
    private Integer obtenerEntero(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isNumber()) {

            return null;
        }

        try {

            return valor.getAsBigDecimal().intValueExact();

        } catch (ArithmeticException | NumberFormatException e) {

            return null;
        }
    }

    // Valida fechas con formato YYYY-MM-DD.
    private boolean fechaValida(String fecha) {

        if (fecha == null
                || !fecha.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {

            return false;
        }

        try {

            LocalDate valor = LocalDate.parse(fecha);

            return valor.getYear() >= 1000;

        } catch (DateTimeException e) {

            return false;
        }
    }

    // Valida horas con formato HH:mm:ss.
    private boolean horaValida(String hora) {

        if (hora == null
                || !hora.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}")) {

            return false;
        }

        try {

            LocalTime.parse(hora);

            return true;

        } catch (DateTimeException e) {

            return false;
        }
    }

    // Valida los estados permitidos.
    private boolean estadoValido(String estado) {

        return "PROGRAMADA".equals(estado)
                || "CANCELADA".equals(estado)
                || "REALIZADA".equals(estado);
    }

    // Configura las respuestas HTTP.
    private void prepararRespuesta(
            HttpServletResponse response) {

        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
    }

    // Convierte los objetos Java en JSON.
    private void responderJSON(
            HttpServletResponse response,
            int codigo,
            Object datos) throws IOException {

        response.setStatus(codigo);
        response.getWriter().write(gson.toJson(datos));
    }

    // Devuelve mensajes en formato JSON.
    private void responderMensaje(
            HttpServletResponse response,
            int codigo,
            String mensaje) throws IOException {

        responderJSON(
                response, codigo,
                Map.of("mensaje", mensaje)
        );
    }

    // Registra errores internos del servidor.
    private void responderError(
            HttpServletResponse response,
            Exception e) throws IOException {

        log("Error interno en la API de citas", e);

        responderMensaje(
                response, 500,
                "Error interno del servidor"
        );
    }
}
