package pe.edu.utp.lapsusutp.backend;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.lapsusutp.dao.UsuarioJdbcDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.facade.LapsusFacade;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.util.PasswordHasher;

@Service
public class LapsusService {
    private final DataSource dataSource;

    public LapsusService(DataSource dataSource) { this.dataSource = dataSource; }

    @FunctionalInterface private interface Operacion<T> { T ejecutar(Connection connection) throws SQLException; }
    private <T> T ejecutar(Operacion<T> operacion) throws SQLException {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try { return operacion.ejecutar(connection); }
        finally { DataSourceUtils.releaseConnection(connection, dataSource); }
    }

    @Transactional(readOnly = true)
    public Usuario autenticar(String correo, char[] clave) throws SQLException {
        return ejecutar(c -> new UsuarioJdbcDAO(c).buscarPorCorreo(correo)
                .filter(u -> u.isActivo() && PasswordHasher.verificar(clave, u.getContrasenaHash())).orElse(null));
    }

    @Transactional(readOnly = true)
    public List<CategoriaPC> categorias() throws SQLException { return ejecutar(c -> new LapsusFacade(c).listarCategoriasPC()); }
    @Transactional(readOnly = true)
    public List<Computadora> computadoras() throws SQLException { return ejecutar(c -> new LapsusFacade(c).listarComputadoras()); }
    @Transactional(rollbackFor = Exception.class)
    public long crearCategoria(CategoriaPCDatosDTO datos) throws SQLException { return ejecutar(c -> new LapsusFacade(c).registrarCategoriaPC(datos)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean actualizarCategoria(long id, CategoriaPCDatosDTO datos) throws SQLException { return ejecutar(c -> new LapsusFacade(c).actualizarCategoriaPC(id, datos)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean desactivarCategoria(long id) throws SQLException { return ejecutar(c -> new LapsusFacade(c).desactivarCategoriaPC(id)); }
    @Transactional(readOnly = true)
    public List<UsuarioDTO> usuarios() throws SQLException { return ejecutar(c -> new LapsusFacade(c).listarUsuarios()); }
    @Transactional(rollbackFor = Exception.class)
    public long crearUsuario(UsuarioDatosDTO datos, char[] clave) throws SQLException { return ejecutar(c -> new LapsusFacade(c).registrarUsuario(datos, clave)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean actualizarUsuario(long id, UsuarioDatosDTO datos) throws SQLException { return ejecutar(c -> new LapsusFacade(c).actualizarUsuario(id, datos)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean cambiarEstadoUsuario(long id, boolean activo) throws SQLException {
        return ejecutar(c -> new UsuarioJdbcDAO(c).cambiarEstado(id, activo));
    }
    @Transactional(rollbackFor = Exception.class)
    public boolean desactivarUsuario(long id) throws SQLException { return ejecutar(c -> new LapsusFacade(c).desactivarUsuario(id)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean cambiarClave(long id, char[] clave) throws SQLException { return ejecutar(c -> new LapsusFacade(c).cambiarContrasenaUsuario(id, clave)); }
    @Transactional(rollbackFor = Exception.class)
    public long crearComputadora(ComputadoraDatosDTO datos) throws SQLException { return ejecutar(c -> new LapsusFacade(c).registrarComputadora(datos)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean actualizarComputadora(long id, ComputadoraDatosDTO datos) throws SQLException { return ejecutar(c -> new LapsusFacade(c).actualizarComputadora(id, datos)); }
    @Transactional(rollbackFor = Exception.class)
    public boolean habilitarComputadora(long id, boolean habilitada) throws SQLException { return ejecutar(c -> new LapsusFacade(c).cambiarEstadoComputadora(id, habilitada)); }
}
