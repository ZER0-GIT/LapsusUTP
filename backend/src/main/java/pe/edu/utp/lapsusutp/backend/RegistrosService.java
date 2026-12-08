package pe.edu.utp.lapsusutp.backend;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.stereotype.Service;

@Service

public class RegistrosService {
    private final JdbcTemplate jdbc;

    public RegistrosService(JdbcTemplate jdbc) { this.jdbc = jdbc; }



    public ResponseEntity<Void> estadoCategoria(long id, boolean activo) {
        return respuesta(jdbc.update("UPDATE categoria_pc SET activa=? WHERE id_categoria_pc=?", activo, id));
    }

    public ResponseEntity<Void> estadoPromocion(long id, boolean activo) {
        return respuesta(jdbc.update("UPDATE promocion SET activo=? WHERE id_promocion=?", activo, id));
    }

    public ResponseEntity<?> eliminarUsuario(long id, long administrador) {
        if (administrador == id) return conflicto("No puedes eliminar la cuenta con la que iniciaste sesión.");
        try {
            int filas = jdbc.update("DELETE FROM usuario WHERE id_usuario=? AND saldo=0", id);
            if (filas == 0 && !jdbc.queryForList("SELECT id_usuario FROM usuario WHERE id_usuario=?", Long.class, id).isEmpty()) {
                return conflicto("La cuenta todavía tiene saldo. Puedes desactivarla para conservarlo.");
            }
            return respuesta(filas);
        } catch (DataIntegrityViolationException e) {
            return conflicto("La cuenta tiene historial asociado. Puedes desactivarla.");
        }
    }

    public ResponseEntity<?> eliminarCategoria(long id) {
        return eliminar("DELETE FROM categoria_pc WHERE id_categoria_pc=?", id, "La categoría tiene computadoras asignadas.");
    }

    public ResponseEntity<?> eliminarComputadora(long id) {
        return eliminar("DELETE FROM computadora WHERE id_computadora=?", id, "La computadora tiene historial de uso.");
    }

    public ResponseEntity<?> eliminarPromocion(long id) {
        return eliminar("DELETE FROM promocion WHERE id_promocion=?", id, "La promoción ya figura en una recarga.");
    }

    private ResponseEntity<?> eliminar(String sql, long id, String mensaje) {
        try {
            return respuesta(jdbc.update(sql, id));
        } catch (DataIntegrityViolationException e) {
            return conflicto(mensaje);
        }
    }

    private ResponseEntity<Void> respuesta(int filas) {
        return filas > 0 ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    private ResponseEntity<Map<String, String>> conflicto(String mensaje) {
        return ResponseEntity.status(409).body(Map.of("error", mensaje));
    }
}
