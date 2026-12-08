package pe.edu.utp.lapsusutp.controller;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import jakarta.servlet.ServletException;
import jakarta.json.JsonObject;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/computadoras")
public class ComputadoraServlet extends HttpServlet {
    @Inject ApiRestClient api;

    public static List<Map<String,Object>> filas(jakarta.json.JsonArray datos) {
        return datos.getValuesAs(JsonObject.class).stream().map(equipo -> Map.<String,Object>of(
                "codigo", equipo.getString("codigo"),
                "descripcion", equipo.isNull("descripcion") ? "" : equipo.getString("descripcion"),
                "habilitada", equipo.getBoolean("habilitada"))).toList();
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        if (req.getSession(false) == null || req.getSession(false).getAttribute("clienteApi") == null) {
            res.sendRedirect(req.getContextPath() + "/acceso.jsp");
            return;
        }
        try {
            req.setAttribute("equipos", filas(api.listar(req.getSession(false), "/computadoras")));
            req.getRequestDispatcher("/WEB-INF/views/equipos-api.jsp").forward(req, res);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            res.sendError(503);
        } catch (IOException e) {
            res.sendError(503, "No se pudo consultar la API.");
        }
    }
}
