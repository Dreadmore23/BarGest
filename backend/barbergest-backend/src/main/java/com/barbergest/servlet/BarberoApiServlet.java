package com.barbergest.servlet;

import com.barbergest.modelo.Barbero;
import com.barbergest.dao.BarberoDAO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataIntegrityViolationException;

import java.io.IOException;

/**
 * API REST para gestionar los barberos de BarberGest.
 * Permite consultar, registrar, actualizar y eliminar barberos.
 */
@WebServlet("/api/barberos/*")
public class BarberoApiServlet extends ApiServletBase {

    private final BarberoDAO barberoDAO = new BarberoDAO();

    // GET - Consultar todos los barberos o uno por su ID.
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
                        barberoDAO.obtenerBarberos()
                );

            } else {

                Barbero barbero = barberoDAO.buscarBarberoPorId(id);

                if (barbero == null) {

                    responderMensaje(
                            response, 404,
                            "Barbero no encontrado"
                    );

                } else {

                    responderJSON(response, 200, barbero);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // POST - Registrar un nuevo barbero.
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            if (obtenerId(request) != null) {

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

            String nombre = obtenerCampo(datos, "nombre");
            String telefono = obtenerCampo(datos, "telefono");

            if (!datosValidos(nombre, telefono)) {

                responderMensaje(
                        response, 400,
                        "Nombre o telefono no valido"
                );

                return;
            }

            barberoDAO.registrarBarberoAPI(
                    nombre.trim(),
                    telefono.trim()
            );

            responderMensaje(
                    response, 201,
                    "Barbero registrado correctamente"
            );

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

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al registrar el barbero"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // PUT - Actualizar los datos de un barbero.
    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID del barbero"
                );

                return;
            }

            JsonObject datos = leerJSON(request, response);

            if (datos == null) {
                return;
            }

            String nombre = obtenerCampo(datos, "nombre");
            String telefono = obtenerCampo(datos, "telefono");

            if (!datosValidos(nombre, telefono)) {

                responderMensaje(
                        response, 400,
                        "Nombre o telefono no valido"
                );

                return;
            }

            boolean actualizado = barberoDAO.actualizarBarberoAPI(
                    id,
                    nombre.trim(),
                    telefono.trim()
            );

            if (actualizado) {

                responderMensaje(
                        response, 200,
                        "Barbero actualizado correctamente"
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Barbero no encontrado"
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

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al actualizar el barbero"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // DELETE - Eliminar un barbero mediante su ID.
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
                        "Debe indicar el ID del barbero"
                );

                return;
            }

            boolean eliminado = barberoDAO.eliminarBarberoAPI(id);

            if (eliminado) {

                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Barbero no encontrado"
                );
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(
                    response, 400,
                    "ID no valido"
            );

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "No se puede eliminar el barbero por sus relaciones existentes"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

}
