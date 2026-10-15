package pe.edu.utp.lapsusutp.service;

public class ValidacionException extends IllegalArgumentException {

    public ValidacionException(String message) {
        super(message);
    }

    public ValidacionException(String message, Throwable cause) {
        super(message, cause);
    }
}
