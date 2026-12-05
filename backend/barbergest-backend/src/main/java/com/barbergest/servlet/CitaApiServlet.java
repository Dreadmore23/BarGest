package com.barbergest.servlet;

import com.barbergest.modelo.Cita;
import com.barbergest.dao.CitaDAO;
import com.barbergest.seguridad.FiltroSeguridad;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DateTimeException;

//API REST para gestionar las citas de BarberGest. Permite consultar, registrar, actualizar, cancelar y eliminar citas.
 
@WebServlet("/api/citas/*")
public class CitaApiServlet extends ApiServletBase {

    private final CitaDAO citaDAO = new CitaDAO();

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
                        citaDAO.obtenerCitas().stream().filter(c -> permitido(request,c.getIdBarbero())).toList()
                );

            } else {

                Cita cita = citaDAO.buscarCitaPorId(id);

                if (cita == null) {

                    responderMensaje(
                            response, 404,
                            "Cita no encontrada"
                    );

                } else if (!permitido(request,cita.getIdBarbero())) {
                    responderMensaje(response,403,"Permisos insuficientes");
                } else {

                    responderJSON(response, 200, cita);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (CitaDAO.AccesoDenegadoException e) {
            responderMensaje(response,403,"Permisos insuficientes");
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

            if (!permitido(request,idBarbero)) { responderMensaje(response,403,"Permisos insuficientes"); return; }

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

                if (!permitido(request,citaActual.getIdBarbero())) { responderMensaje(response,403,"Permisos insuficientes"); return; }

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
                        estado, FiltroSeguridad.propietario(request)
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

                    if (!permitido(request,resultado.getIdBarbero())) { responderMensaje(response,403,"Permisos insuficientes"); return; }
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

        } catch (CitaDAO.AccesoDenegadoException e) {
            responderMensaje(response,403,"Permisos insuficientes");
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

            if (!permitido(request,cita.getIdBarbero())) { responderMensaje(response,403,"Permisos insuficientes"); return; }
            if (!"PROGRAMADA".equals(cita.getEstado())) {

                responderMensaje(
                        response, 409,
                        "Solo se pueden cancelar citas programadas"
                );

                return;
            }

            boolean cancelada = citaDAO.cancelarCitaAPI(id, FiltroSeguridad.propietario(request));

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

        } catch (CitaDAO.AccesoDenegadoException e) {
            responderMensaje(response,403,"Permisos insuficientes");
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

        } catch (CitaDAO.AccesoDenegadoException e) {
            responderMensaje(response,403,"Permisos insuficientes");
        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    private boolean permitido(HttpServletRequest r,int idBarbero) {
        Integer propietario=FiltroSeguridad.propietario(r);
        return propietario==null || propietario==idBarbero;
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

}
