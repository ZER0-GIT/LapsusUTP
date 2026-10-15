package pe.edu.utp.lapsusutp.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordHasher {

    private static final int ITERACIONES = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PREFIJO = "pbkdf2-sha256$" + ITERACIONES + "$";

    private PasswordHasher() {
    }

    public static String hash(char[] contrasena) {
        if (contrasena == null || contrasena.length == 0) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIJO + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(derivar(contrasena, salt));
    }

    public static boolean verificar(char[] contrasena, String hash) {
        if (contrasena == null || hash == null || !hash.startsWith(PREFIJO)) {
            return false;
        }
        String[] partes = hash.split("\\$", -1);
        if (partes.length != 4) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            return salt.length == 16 && esperado.length == 32
                    && MessageDigest.isEqual(esperado, derivar(contrasena, salt));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static byte[] derivar(char[] contrasena, byte[] salt) {
        PBEKeySpec specification = new PBEKeySpec(contrasena, salt, ITERACIONES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo calcular el hash de contraseña.", exception);
        } finally {
            specification.clearPassword();
        }
    }
}
