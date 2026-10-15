package pe.edu.utp.lapsusutp.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void generaHashConSalAleatoriaYVerificaContrasena() {
        char[] contrasena = "Clave de prueba segura".toCharArray();
        String primero = PasswordHasher.hash(contrasena);
        String segundo = PasswordHasher.hash(contrasena);
        assertNotEquals(primero, segundo);
        assertFalse(primero.contains(new String(contrasena)));
        assertTrue(primero.length() <= 255);
        assertTrue(PasswordHasher.verificar(contrasena, primero));
        assertFalse(PasswordHasher.verificar("Otra clave incorrecta".toCharArray(), primero));
        assertEquals("Clave de prueba segura", new String(contrasena));
    }

    @Test
    void rechazaHashesInvalidosSinExponerErroresDeFormato() {
        char[] contrasena = "Clave de prueba segura".toCharArray();
        assertFalse(PasswordHasher.verificar(contrasena, null));
        assertFalse(PasswordHasher.verificar(null, "dato"));
        assertFalse(PasswordHasher.verificar(contrasena, "texto-plano"));
        assertFalse(PasswordHasher.verificar(contrasena, "pbkdf2-sha256$600000$!$!"));
        assertFalse(PasswordHasher.verificar(contrasena, "pbkdf2-sha256$600000$AA==$AA=="));
    }

    @Test
    void requiereContrasenaParaGenerarHash() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(new char[0]));
    }
}
