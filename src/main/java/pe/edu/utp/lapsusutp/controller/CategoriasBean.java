package pe.edu.utp.lapsusutp.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.FacesContext;
import jakarta.faces.application.FacesMessage;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@Named
@ViewScoped
public class CategoriasBean implements Serializable {
    @Inject ApiRestClient api;
    private List<Fila> filas = List.of();
    private Long id;
    private String nombre;
    private BigDecimal tarifa;
    public record Fila(long id, String nombre, BigDecimal tarifa, boolean activa) implements Serializable {
        public String getNombre() { return nombre; }
        public BigDecimal getTarifa() { return tarifa; }
        public boolean isActiva() { return activa; }
    }
    public List<Fila> getFilas() { return filas; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getTarifa() { return tarifa; }
    public void setTarifa(BigDecimal tarifa) { this.tarifa = tarifa; }

    @jakarta.annotation.PostConstruct
    public void cargar() { ejecutar(this::listar); }
    public void nuevo() { id = null; nombre = null; tarifa = null; }
    public void editar(Fila fila) { id = fila.id(); nombre = fila.nombre(); tarifa = fila.tarifa(); }
    public void guardar() {
        ejecutar(() -> {
            api.escribir(sesion(), id == null ? "/categorias" : "/categorias/" + id,
                    id == null ? "POST" : "PUT", Json.createObjectBuilder()
                            .add("nombre", nombre).add("tarifaHora", tarifa).build().toString());
            nuevo();
            listar();
        });
    }
    public void desactivar(Fila fila) {
        ejecutar(() -> { api.escribir(sesion(), "/categorias/" + fila.id(), "DELETE", null); listar(); });
    }
    private void listar() throws IOException, InterruptedException {
        filas = api.listar(sesion(), "/categorias").getValuesAs(JsonObject.class).stream()
                .map(j -> new Fila(j.getJsonNumber("idCategoriaPC").longValueExact(), j.getString("nombre"),
                        j.getJsonNumber("tarifaHora").bigDecimalValue(), j.getBoolean("activa"))).toList();
    }
    private HttpSession sesion() {
        return (HttpSession) FacesContext.getCurrentInstance().getExternalContext().getSession(false);
    }
    private void ejecutar(Accion accion) {
        try { accion.run(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        catch (IOException e) { FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(
                FacesMessage.SEVERITY_ERROR, e.getMessage(), null)); }
    }
    private interface Accion { void run() throws IOException, InterruptedException; }
}
