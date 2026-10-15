package pe.edu.utp.lapsusutp.service;

import pe.edu.utp.lapsusutp.dao.UsuarioDAO;
import pe.edu.utp.lapsusutp.dto.UsuarioDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.util.PasswordHasher;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class UsuarioService {

    private final UsuarioDAO usuarioDAO;

    public UsuarioService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = Objects.requireNonNull(usuarioDAO);
    }

    public long registrar(UsuarioDatosDTO datos, char[] contrasena) throws SQLException {
        Usuario usuario = validarDatos(datos);
        validarContrasena(contrasena);
        comprobarUsernameDisponible(usuario.getCorreo(), null);
        usuario.setContrasenaHash(PasswordHasher.hash(contrasena));
        try {
            return usuarioDAO.registrar(usuario);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El username ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public Optional<UsuarioDTO> buscarPorId(long idUsuario) throws SQLException {
        Validaciones.id(idUsuario);
        return usuarioDAO.buscarPorId(idUsuario).map(this::toDTO);
    }

    public List<UsuarioDTO> listar() throws SQLException {
        return usuarioDAO.listar().stream().map(this::toDTO).toList();
    }

    public boolean actualizar(long idUsuario, UsuarioDatosDTO datos) throws SQLException {
        Validaciones.id(idUsuario);
        Usuario usuario = validarDatos(datos);
        if (usuarioDAO.buscarPorId(idUsuario).isEmpty()) {
            return false;
        }
        comprobarUsernameDisponible(usuario.getCorreo(), idUsuario);
        usuario.setIdUsuario(idUsuario);
        try {
            return usuarioDAO.actualizar(usuario);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El username ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public boolean cambiarContrasena(long idUsuario, char[] contrasena) throws SQLException {
        Validaciones.id(idUsuario);
        validarContrasena(contrasena);
        if (usuarioDAO.buscarPorId(idUsuario).isEmpty()) {
            return false;
        }
        return usuarioDAO.actualizarContrasena(idUsuario, PasswordHasher.hash(contrasena));
    }

    public boolean desactivar(long idUsuario) throws SQLException {
        Validaciones.id(idUsuario);
        return usuarioDAO.desactivar(idUsuario);
    }

    private Usuario validarDatos(UsuarioDatosDTO datos) {
        if (datos == null) {
            throw new ValidacionException("Los datos del usuario son obligatorios.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombres(Validaciones.texto(datos.nombres(), 100, "Nombres"));
        usuario.setApellidos(Validaciones.texto(datos.apellidos(), 100, "Apellidos"));
        String username = datos.username() == null ? null : datos.username().toLowerCase(Locale.ROOT);
        username = Validaciones.texto(username, 254, "Username");
        if (!username.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new ValidacionException("El username debe ser un correo válido.");
        }
        usuario.setCorreo(username);
        String rol = Validaciones.texto(datos.rol(), 8, "Rol").toUpperCase(Locale.ROOT);
        if (!List.of("ADMIN", "OPERADOR", "CLIENTE").contains(rol)) {
            throw new ValidacionException("El rol debe ser ADMIN, OPERADOR o CLIENTE.");
        }
        usuario.setRol(rol);
        return usuario;
    }

    private void validarContrasena(char[] contrasena) {
        if (contrasena == null || contrasena.length < 12 || contrasena.length > 128) {
            throw new ValidacionException("La contraseña debe tener entre 12 y 128 caracteres.");
        }
    }

    private void comprobarUsernameDisponible(String username, Long idActual) throws SQLException {
        Optional<Usuario> encontrado = usuarioDAO.buscarPorCorreo(username);
        if (encontrado.isPresent() && !Objects.equals(encontrado.get().getIdUsuario(), idActual)) {
            throw new ValidacionException("El username ya está registrado.");
        }
    }

    private UsuarioDTO toDTO(Usuario usuario) {
        return new UsuarioDTO(usuario.getIdUsuario(), usuario.getNombres(), usuario.getApellidos(),
                usuario.getCorreo(), usuario.getRol(), usuario.isActivo(), usuario.getCreadoEn());
    }
}
