package com.barbergest.servlet;

import com.barbergest.modelo.Cliente;
import com.barbergest.dao.ClienteDAO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataIntegrityViolationException;

import java.io.IOException;
import java.sql.SQLException;

//API REST para gestionar los clientes de BarberGest. Permite consultar, registrar, actualizar y eliminar clientes.

@WebServlet("/api/clientes/*")
public class ClienteApiServlet extends ApiServletBase {

    private final ClienteDAO clienteDAO = new ClienteDAO();

    // GET - Consultar todos los clientes o uno por su ID.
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
                        clienteDAO.obtenerClientes()
                );

            } else {

                Cliente cliente = clienteDAO.buscarClientePorId(id);

                if (cliente == null) {

                    responderMensaje(
                            response, 404,
                            "Cliente no encontrado"
                    );

                } else {

                    responderJSON(response, 200, cliente);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (SQLException | RuntimeException e) {

            responderError(response, e);
        }
    }

    // POST - Registrar un nuevo cliente.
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

            clienteDAO.registrarClienteAPI(
                    nombre.trim(),
                    telefono.trim()
            );

            responderMensaje(
                    response, 201,
                    "Cliente registrado correctamente"
            );

        } catch (JsonParseException e) {

            responderMensaje(
                    response, 400,
                    "Formato JSON incorrecto"
            );

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "Solicitud no valida");

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al registrar el cliente"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // PUT - Actualizar los datos de un cliente.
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
                        "Debe indicar el ID del cliente"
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

            boolean actualizado = clienteDAO.actualizarClienteAPI(
                    id,
                    nombre.trim(),
                    telefono.trim()
            );

            if (actualizado) {

                responderMensaje(
                        response, 200,
                        "Cliente actualizado correctamente"
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Cliente no encontrado"
                );
            }

        } catch (JsonParseException e) {

            responderMensaje(
                    response, 400,
                    "Formato JSON incorrecto"
            );

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "Solicitud no valida");

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al actualizar el cliente"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // DELETE - Eliminar un cliente mediante su ID.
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
                        "Debe indicar el ID del cliente"
                );

                return;
            }

            boolean eliminado = clienteDAO.eliminarClienteAPI(id);

            if (eliminado) {

                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Cliente no encontrado"
                );
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "No se puede eliminar el cliente por sus relaciones existentes"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

}
