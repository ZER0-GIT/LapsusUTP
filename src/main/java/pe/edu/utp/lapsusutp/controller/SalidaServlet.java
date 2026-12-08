package pe.edu.utp.lapsusutp.controller;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/salir")
public class SalidaServlet extends HttpServlet {
    @Inject ApiRestClient api;

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        var sesion = req.getSession(false);
        if (sesion != null) {
            try {
                if (sesion.getAttribute("clienteApi") != null) api.escribir(sesion, "/auth/logout", "POST", null);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                getServletContext().log("La API no respondió al cerrar la sesión académica.", e);
            } finally {
                sesion.invalidate();
            }
        }
        res.sendRedirect(req.getContextPath() + "/acceso.jsp");
    }
}
