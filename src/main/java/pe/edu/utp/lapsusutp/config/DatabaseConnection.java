package pe.edu.utp.lapsusutp.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String host = requiredEnvironmentVariable("DB_HOST");
        String port = requiredEnvironmentVariable("DB_PORT");
        String database = requiredEnvironmentVariable("DB_NAME");
        Properties properties = new Properties();
        properties.setProperty("user", requiredEnvironmentVariable("DB_USER"));
        properties.setProperty("password", requiredEnvironmentVariable("DB_PASSWORD"));
        properties.setProperty("connectTimeout", "5000");

        try {
            int portNumber = Integer.parseInt(port);
            if (portNumber < 1 || portNumber > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("DB_PORT debe ser un entero entre 1 y 65535.");
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("No se encontró el controlador JDBC de MySQL.", exception);
        }

        String url = "jdbc:mysql://" + host + ":" + port + "/" + database;
        return DriverManager.getConnection(url, properties);
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno " + name + ".");
        }
        return value;
    }

    public static void main(String[] args) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1");
             ResultSet result = statement.executeQuery()) {
            if (!result.next() || result.getInt(1) != 1) {
                throw new SQLException("La verificación JDBC no devolvió el resultado esperado.");
            }
            System.out.println("Conexión JDBC a MySQL verificada.");
        }
    }
}
