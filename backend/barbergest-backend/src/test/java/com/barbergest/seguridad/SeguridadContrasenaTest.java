package com.barbergest.seguridad;

import org.junit.Test;
import java.util.Base64;
import static org.junit.Assert.*;

/** Verificacion del algoritmo real de contrasenas, usando datos ficticios. */
public class SeguridadContrasenaTest {
    private static final String CLAVE = "ClaveFicticia2027!";

    @Test
    public void aceptaContrasenaCorrecta() {
        String hash = SeguridadContrasena.generarHash(CLAVE);
        assertTrue(SeguridadContrasena.verificarContrasena(CLAVE, hash));
    }

    @Test
    public void rechazaContrasenaIncorrecta() {
        String hash = SeguridadContrasena.generarHash(CLAVE);
        assertFalse(SeguridadContrasena.verificarContrasena("OtraClaveFicticia2027!", hash));
    }

    @Test
    public void generaSalesDiferentes() {
        String hash1 = SeguridadContrasena.generarHash(CLAVE);
        String hash2 = SeguridadContrasena.generarHash(CLAVE);
        assertNotEquals(hash1.split(":")[1], hash2.split(":")[1]);
        assertTrue(SeguridadContrasena.verificarContrasena(CLAVE, hash1));
        assertTrue(SeguridadContrasena.verificarContrasena(CLAVE, hash2));
    }

    @Test
    public void respetaFormatoDelHash() {
        String hash = SeguridadContrasena.generarHash(CLAVE);
        String[] partes = hash.split(":");
        assertEquals(3, partes.length);
        assertEquals("600000", partes[0]);
        assertEquals(16, Base64.getDecoder().decode(partes[1]).length);
        assertEquals(32, Base64.getDecoder().decode(partes[2]).length);
        assertFalse(hash.contains(CLAVE));
        assertFalse(SeguridadContrasena.verificarContrasena(CLAVE, "formato_invalido"));
    }
}
