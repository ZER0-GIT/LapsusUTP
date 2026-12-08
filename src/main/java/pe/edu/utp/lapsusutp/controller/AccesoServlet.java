package pe.edu.utp.lapsusutp.controller;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/acceso")
public class AccesoServlet extends HttpServlet {
    @Inject ApiRestClient api;
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, jakarta.servlet.ServletException {
        try {
            req.getSession(true);
            req.changeSessionId();
            api.entrar(req.getSession(), req.getParameter("correo"), req.getParameter("clave"));
            res.sendRedirect(req.getContextPath() + "/computadoras");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            res.sendError(503);
        } catch (IOException | IllegalArgumentException e) {
            res.setStatus(401);
            req.setAttribute("error", "No se pudo iniciar sesión. Comprueba el correo y la contraseña.");
            req.getRequestDispatcher("/acceso.jsp").forward(req, res);
        }
    }
}
