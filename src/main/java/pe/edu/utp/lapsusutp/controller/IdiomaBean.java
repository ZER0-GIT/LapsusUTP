package pe.edu.utp.lapsusutp.controller;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.Locale;

@Named
@SessionScoped
public class IdiomaBean implements Serializable {
    private String idioma = "es";
    public String getIdioma() { return idioma; }
    public void setIdioma(String idioma) { this.idioma = "en".equals(idioma) ? "en" : "es"; }
    public void aplicar() {
        FacesContext.getCurrentInstance().getViewRoot().setLocale(Locale.forLanguageTag(idioma));
    }
}
