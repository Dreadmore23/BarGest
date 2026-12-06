package com.barbergest.seguridad;
import java.io.Console;
import java.util.Arrays;
/** Herramienta local para preparar el primer administrador; no es un endpoint. */
public final class GenerarHashLocal {
    public static void main(String[] args) {
        Console consola = System.console();
        if (consola == null) throw new IllegalStateException("Ejecutar desde una terminal real");
        char[] clave = consola.readPassword("Contrasena nueva (15-128 caracteres): ");
        if (clave == null) return;
        try {
            if (clave.length < 15 || clave.length > 128) throw new IllegalArgumentException("Longitud no valida");
            System.out.println(SeguridadContrasena.generarHash(new String(clave)));
        } finally { Arrays.fill(clave, '\0'); }
    }
}
