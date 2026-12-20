package ec.edu.monster.service;

import ec.edu.monster.dao.LoginRepository;
import ec.edu.monster.dao.LoginRepository.UsuarioAutenticado;
import ec.edu.monster.model.SesionData;
import java.sql.SQLException;

/** Inicio y cierre de sesión. */
public class LoginService {

    private final LoginRepository repository = new LoginRepository();

    public SesionData login(String usuario, String clave) throws SQLException {
        SesionData s = new SesionData();
        if (usuario == null || usuario.isBlank() || clave == null || clave.isEmpty()) {
            s.setCodigo(-1);
            s.setMensaje("Escribe el usuario y la contraseña.");
            return s;
        }
        UsuarioAutenticado u = repository.validar(usuario, clave);
        if (u == null) {
            s.setCodigo(-1);
            s.setMensaje("Usuario o contraseña incorrectos.");
            return s;
        }
        s.setCodigo(1);
        s.setMensaje("Sesión iniciada");
        s.setSesion(SesionStore.crear(u.id()));
        s.setUsuario(u.usuario());
        s.setNombre(u.nombre());
        s.setEmail(u.email());
        return s;
    }

    public boolean logout(String sesion) {
        return SesionStore.cerrar(sesion);
    }
}
