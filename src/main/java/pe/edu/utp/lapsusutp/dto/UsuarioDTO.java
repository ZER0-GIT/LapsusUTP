package pe.edu.utp.lapsusutp.dto;

import java.time.LocalDateTime;

public record UsuarioDTO(Long idUsuario, String nombres, String apellidos, String username,
                         String rol, boolean activo, LocalDateTime creadoEn) {
}
