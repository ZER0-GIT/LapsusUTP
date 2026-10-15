package pe.edu.utp.lapsusutp.service;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

final class DAOSimulados {

    private DAOSimulados() {
    }

    static <T> T crear(Class<T> tipo, InvocationHandler handler) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler));
    }

    static <T> T prohibido(Class<T> tipo) {
        return crear(tipo, (proxy, method, args) -> {
            throw new AssertionError("No debe llamarse al DAO: " + method.getName());
        });
    }
}
