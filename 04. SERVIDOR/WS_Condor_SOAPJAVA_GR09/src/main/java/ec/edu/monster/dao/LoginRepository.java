package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import java.security.MessageDigest;
import java.security.spec.KeySpec;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Validación de credenciales contra la tabla USUARIOS. */
public class LoginRepository {

    /** Usuario autenticado: su ID queda en el servidor y nunca viaja al cliente. */
    public record UsuarioAutenticado(int id, String usuario, String nombre, String email) {
    }

    /** Devuelve el usuario si existe, está ACTIVO y la clave coincide; si no, null. */
    public UsuarioAutenticado validar(String usuario, String clave) throws SQLException {
        String sql = "SELECT ID_USUARIO, USUARIO, NOMBRE, EMAIL, CLAVE_HASH FROM USUARIOS WHERE USUARIO = ? AND ESTADO = 'ACTIVO'";
        try (Connection cn = AccesoDB.getConnection(); PreparedStatement ps = Sql.preparar(cn, sql, usuario.strip()); ResultSet rs = ps.executeQuery()) {
            if (!rs.next() || !claveCorrecta(clave, rs.getString("CLAVE_HASH"))) {
                return null;
            }
            return new UsuarioAutenticado(rs.getInt("ID_USUARIO"), rs.getString("USUARIO"), rs.getString("NOMBRE"), rs.getString("EMAIL"));
        }
    }

    /** CLAVE_HASH = iteraciones.sal.hash (PBKDF2-SHA256 en Base64). La comparación es de tiempo constante. */
    static boolean claveCorrecta(String clave, String guardada) {
        try {
            String[] partes = guardada.split("\\.");
            byte[] sal = Base64.getDecoder().decode(partes[1]);
            byte[] esperado = Base64.getDecoder().decode(partes[2]);
            KeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, Integer.parseInt(partes[0]), esperado.length * 8);
            byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(calculado, esperado);
        } catch (Exception e) {
            return false;
        }
    }
}
