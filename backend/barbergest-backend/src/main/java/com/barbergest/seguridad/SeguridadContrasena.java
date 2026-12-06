package com.barbergest.seguridad;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

//Clase encargada de proteger y verificar las contraseñas.//
public class SeguridadContrasena {

    private static final int ITERACIONES = 600000;
    private static final int LONGITUD_SAL = 16;
    private static final int LONGITUD_HASH = 256;

    // Genera una representación segura de la contraseña.
    public static String generarHash(String contrasena) {

        byte[] sal = new byte[LONGITUD_SAL];
        new SecureRandom().nextBytes(sal);

        byte[] hash = calcularHash(contrasena, sal, ITERACIONES);

        return ITERACIONES + ":"
                + Base64.getEncoder().encodeToString(sal) + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    // Comprueba si la contraseña coincide con el hash almacenado.
    public static boolean verificarContrasena(
            String contrasena, String hashAlmacenado) {

        String[] partes = hashAlmacenado.split(":");

        if (partes.length != 3) {
            return false;
        }

        int iteraciones = Integer.parseInt(partes[0]);

        byte[] sal = Base64.getDecoder().decode(partes[1]);

        byte[] hashOriginal = Base64.getDecoder().decode(partes[2]);

        byte[] hashCalculado = calcularHash(
                contrasena, sal, iteraciones
        );

        return MessageDigest.isEqual(hashOriginal, hashCalculado);
    }

    // Aplica el algoritmo PBKDF2 a la contraseña.
    private static byte[] calcularHash(
            String contrasena, byte[] sal, int iteraciones) {

        PBEKeySpec especificacion = new PBEKeySpec(
                contrasena.toCharArray(),
                sal,
                iteraciones,
                LONGITUD_HASH
        );

        try {
            SecretKeyFactory fabrica =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            return fabrica.generateSecret(especificacion).getEncoded();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Error al procesar la contraseña", e
            );

        } finally {
            especificacion.clearPassword();
        }
    }
}