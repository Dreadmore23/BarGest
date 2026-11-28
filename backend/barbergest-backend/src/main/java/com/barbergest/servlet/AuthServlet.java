package com.barbergest.servlet;

import com.barbergest.Usuario;
import com.barbergest.UsuarioDAO;
import com.barbergest.SeguridadContrasena;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;

// API encargada del registro y autenticación de usuarios.

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {

    private final Gson gson = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .create();

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    // Recibe las peticiones HTTP de tipo POST.

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");

        String ruta = request.getPathInfo();

        // Verifica que el endpoint exista.

        if (!"/registro".equals(ruta)
                && !"/login".equals(ruta)) {

            responder(response, 404, "Endpoint no encontrado");
            return;
        }

        // Verifica que la petición contenga JSON.

        String tipoContenido = request.getContentType();

        if (tipoContenido == null
                || !tipoContenido.split(";")[0].trim()
                        .equalsIgnoreCase("application/json")) {

            responder(response, 415, "Se requiere formato JSON");
            return;
        }

        try {

            // Convierte el JSON recibido en un objeto Java.

            JsonObject datos = gson.fromJson(
                    request.getReader(),
                    JsonObject.class
            );

            if (datos == null) {
                responder(response, 400, "Datos requeridos");
                return;
            }

            String usuario = obtenerCampo(datos, "usuario");
            String contrasena = obtenerCampo(datos, "contrasena");

            // Valida los campos obligatorios.

            if (usuario == null || usuario.isBlank()
                    || usuario.length() > 50
                    || contrasena == null || contrasena.isBlank()
                    || contrasena.length() > 128) {

                responder(response, 400, "Credenciales no validas");
                return;
            }

            usuario = usuario.trim();

            // Identifica la operación solicitada.

            if ("/registro".equals(ruta)) {

                registrar(usuario, contrasena, response);

            } else {

                autenticar(usuario, contrasena, response);
            }

        } catch (JsonParseException e) {

            responder(response, 400, "Formato JSON incorrecto");

        } catch (DuplicateKeyException e) {

            responder(response, 409, "El usuario ya existe");

        } catch (RuntimeException e) {

            // Evita exponer detalles internos al cliente.

            log("Error interno en el servicio de autenticacion");

            responder(response, 500, "Error interno del servidor");
        }
    }

    // Extrae un campo de texto del JSON.

    private String obtenerCampo(JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isString()) {

            return null;
        }

        return valor.getAsString();
    }

    // Registra un usuario con su contraseña protegida.

    private void registrar(
            String usuario,
            String contrasena,
            HttpServletResponse response) throws IOException {

        if (contrasena.length() < 15) {

            responder(response, 400,
                    "La contrasena debe tener minimo 15 caracteres");

            return;
        }

        String hash = SeguridadContrasena.generarHash(contrasena);

        usuarioDAO.registrarUsuario(usuario, hash);

        responder(response, 201, "Usuario registrado correctamente");
    }

    // Comprueba las credenciales del usuario.

    private void autenticar(
            String usuario,
            String contrasena,
            HttpServletResponse response) throws IOException {

        Usuario usuarioEncontrado =
                usuarioDAO.buscarUsuario(usuario);

        if (usuarioEncontrado != null
                && SeguridadContrasena.verificarContrasena(
                        contrasena,
                        usuarioEncontrado.getContrasenaHash())) {

            responder(response, 200, "Autenticacion satisfactoria");

        } else {

            responder(response, 401, "Error en la autenticacion");
        }
    }

    // Construye una respuesta HTTP en formato JSON.
    
    private void responder(
            HttpServletResponse response,
            int codigo,
            String mensaje) throws IOException {

        response.setStatus(codigo);

        String json = gson.toJson(Map.of("mensaje", mensaje));

        response.getWriter().write(json);
    }
}