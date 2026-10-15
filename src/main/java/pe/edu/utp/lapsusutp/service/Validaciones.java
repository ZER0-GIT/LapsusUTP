package pe.edu.utp.lapsusutp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Validaciones {

    private Validaciones() {
    }

    static void id(Long id) {
        if (id == null || id <= 0) {
            throw new ValidacionException("El identificador debe ser positivo.");
        }
    }

    static String texto(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo + " es obligatorio.");
        }
        String texto = valor.strip();
        if (texto.codePointCount(0, texto.length()) > maximo) {
            throw new ValidacionException(campo + " admite hasta " + maximo + " caracteres.");
        }
        return texto;
    }

    static BigDecimal tarifa(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0 || valor.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ValidacionException("La tarifa debe ser positiva y no superar 99999999.99 soles.");
        }
        try {
            return valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ValidacionException("La tarifa admite hasta dos decimales.");
        }
    }
}
