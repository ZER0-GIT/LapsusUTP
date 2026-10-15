package pe.edu.utp.lapsusutp.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pe.edu.utp.lapsusutp.config.DatabaseConnection;
import pe.edu.utp.lapsusutp.facade.LapsusFacade;
import pe.edu.utp.lapsusutp.model.CategoriaPC;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/computadoras")
public class ComputadoraServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setReadOnly(true);
            LapsusFacade facade = new LapsusFacade(connection);
            Map<Long, CategoriaPC> categorias = new HashMap<>();
            for (CategoriaPC categoria : facade.listarCategoriasPC()) {
                categorias.put(categoria.getIdCategoriaPC(), categoria);
            }
            request.setAttribute("computadoras", facade.listarComputadoras());
            request.setAttribute("categorias", categorias);
        } catch (SQLException | IllegalStateException exception) {
            getServletContext().log("No se pudo consultar el listado de computadoras.", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("error", "No se pudo cargar el listado. Inténtalo nuevamente en unos momentos.");
        }
        request.getRequestDispatcher("/WEB-INF/views/computadoras.jsp").forward(request, response);
    }
}
