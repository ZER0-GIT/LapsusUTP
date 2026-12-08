package pe.edu.utp.lapsusutp.controller;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Named
@RequestScoped
public class EquiposBean {
    @Inject ApiRestClient api;
    private List<Map<String,Object>> equipos = List.of();
    public List<Map<String,Object>> getEquipos() { return equipos; }

    public void cargar() {
        var context = FacesContext.getCurrentInstance();
        try {
            equipos = ComputadoraServlet.filas(api.listar(
                    (HttpSession) context.getExternalContext().getSession(false), "/computadoras"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            context.addMessage(null, new FacesMessage("Inicia sesión en el módulo académico para consultar."));
        }
    }
}
