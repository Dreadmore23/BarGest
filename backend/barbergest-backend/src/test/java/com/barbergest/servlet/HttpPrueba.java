package com.barbergest.servlet;

import com.barbergest.modelo.Usuario;
import com.barbergest.seguridad.FiltroSeguridad;
import com.google.gson.JsonParser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Map;
import static org.junit.Assert.*;

/** Objetos HTTP simulados: no requieren servidor ni base de datos. */
final class HttpPrueba {
    private HttpPrueba() {}

    static final Usuario ADMIN = new Usuario(1, "qa_admin", "hash_ficticio", "ADMIN", null, true);
    static final Usuario BARBERO = new Usuario(2, "qa_barbero", "hash_ficticio", "BARBERO", 7, true);

    static <T> T simular(Class<T> tipo, InvocationHandler handler) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler));
    }

    static HttpServletRequest peticion(String metodo, String ruta, String extra,
            String json, Map<String, String> parametros, Usuario usuario) {
        return peticion(metodo, ruta, extra, json, parametros, usuario, "application/json", null);
    }

    static HttpServletRequest peticion(String metodo, String ruta, String extra,
            String json, Map<String, String> parametros, Usuario usuario,
            String tipoContenido, HttpSession sesion) {
        return simular(HttpServletRequest.class, (proxy, m, args) -> switch (m.getName()) {
            case "getMethod" -> metodo;
            case "getServletPath" -> ruta;
            case "getPathInfo" -> extra;
            case "getContentType" -> tipoContenido;
            case "getReader" -> new BufferedReader(new StringReader(json == null ? "" : json));
            case "getParameter" -> parametros.get((String) args[0]);
            case "getAttribute" -> FiltroSeguridad.USUARIO.equals(args[0]) ? usuario : null;
            case "getSession" -> sesion;
            case "setCharacterEncoding" -> null;
            default -> throw new AssertionError("Metodo de peticion no simulado: " + m.getName());
        });
    }

    static final class Respuesta {
        private final StringWriter cuerpo = new StringWriter();
        private final PrintWriter escritor = new PrintWriter(cuerpo);
        private int estado = 200;
        final HttpServletResponse http = simular(HttpServletResponse.class,
            (proxy, m, args) -> switch (m.getName()) {
                case "setStatus" -> { estado = (Integer) args[0]; yield null; }
                case "getStatus" -> estado;
                case "getWriter" -> escritor;
                case "setHeader", "setContentType", "setCharacterEncoding" -> null;
                default -> throw new AssertionError("Metodo de respuesta no simulado: " + m.getName());
            });

        String cuerpo() { escritor.flush(); return cuerpo.toString(); }

        void comprobar(int esperado, String mensaje) {
            assertEquals("Estado HTTP. Cuerpo: " + cuerpo(), esperado, estado);
            assertEquals(mensaje, JsonParser.parseString(cuerpo()).getAsJsonObject().get("mensaje").getAsString());
        }
    }
}
