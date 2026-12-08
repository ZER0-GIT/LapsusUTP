package pe.edu.utp.lapsusutp.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {CatalogoController.class, AdministracionController.class})
@Import(Seguridad.class)
class PermisosTest {
    @Autowired MockMvc mvc;
    @MockitoBean LapsusService service;

    @Test void exigeInicioDeSesion() throws Exception {
        mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
    }
    @Test void operadorNoAdministraUsuarios() throws Exception {
        mvc.perform(get("/api/v1/usuarios").with(user("operador").roles("OPERADOR"))).andExpect(status().isForbidden());
    }
    @Test void clienteNoConsultaComputadoras() throws Exception {
        mvc.perform(get("/api/v1/computadoras").with(user("cliente").roles("CLIENTE"))).andExpect(status().isForbidden());
    }
    @Test void escrituraExigeCsrf() throws Exception {
        mvc.perform(post("/api/v1/categorias").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
    }
    @Test void operadorNoModificaCategorias() throws Exception {
        mvc.perform(post("/api/v1/categorias").with(user("operador").roles("OPERADOR")).with(csrf())).andExpect(status().isForbidden());
    }
}
