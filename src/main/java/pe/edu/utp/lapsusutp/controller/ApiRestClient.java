package pe.edu.utp.lapsusutp.controller;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.StringReader;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

@ApplicationScoped
public class ApiRestClient {
    private static final String BASE = System.getenv().getOrDefault("LAPSUS_API", "http://localhost:8585") + "/api/v1";

    public void entrar(HttpSession session, String correo, String clave) throws IOException, InterruptedException {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).cookieHandler(new CookieManager()).build();
        var respuesta = enviar(client, "/auth/csrf");
        try (var reader = Json.createReader(new StringReader(respuesta))) {
            var token = reader.readObject().getString("token");
            var datos = Json.createObjectBuilder().add("correo", correo).add("contrasena", clave).build();
            var request = HttpRequest.newBuilder(URI.create(BASE + "/auth/login")).timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json").header("X-XSRF-TOKEN", token)
                    .POST(HttpRequest.BodyPublishers.ofString(datos.toString())).build();
            validar(client.send(request, HttpResponse.BodyHandlers.ofString()));
        }
        session.setAttribute("clienteApi", client);
    }

    public JsonArray listar(HttpSession session, String recurso) throws IOException, InterruptedException {
        if (session == null || !(session.getAttribute("clienteApi") instanceof HttpClient client))
            throw new IOException("Inicia sesión para consultar los datos.");
        try (var reader = Json.createReader(new StringReader(enviar(client, recurso)))) {
            return reader.readArray();
        }
    }

    public void escribir(HttpSession session, String recurso, String metodo, String datos)
            throws IOException, InterruptedException {
        if (session == null || !(session.getAttribute("clienteApi") instanceof HttpClient client))
            throw new IOException("Inicia sesión como administrador.");
        String token;
        try (var reader = Json.createReader(new StringReader(enviar(client, "/auth/csrf")))) {
            token = reader.readObject().getString("token");
        }
        var request = HttpRequest.newBuilder(URI.create(BASE + recurso)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json").header("X-XSRF-TOKEN", token)
                .method(metodo, datos == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(datos)).build();
        validar(client.send(request, HttpResponse.BodyHandlers.ofString()));
    }

    private String enviar(HttpClient client, String ruta) throws IOException, InterruptedException {
        return validar(client.send(HttpRequest.newBuilder(URI.create(BASE + ruta)).timeout(Duration.ofSeconds(10)).build(),
                HttpResponse.BodyHandlers.ofString()));
    }

    private String validar(HttpResponse<String> respuesta) throws IOException {
        if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300) throw new IOException("La API rechazó la solicitud (" + respuesta.statusCode() + ").");
        return respuesta.body();
    }
}
