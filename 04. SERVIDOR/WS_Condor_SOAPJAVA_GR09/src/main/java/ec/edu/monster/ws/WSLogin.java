package ec.edu.monster.ws;

import ec.edu.monster.model.SesionData;
import ec.edu.monster.service.LoginService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/** Servicio SOAP de autenticación de Aerolíneas Cóndor. */
@WebService(serviceName = "WSLogin")
public class WSLogin {

    private final LoginService service = new LoginService();

    /** Valida usuario y clave. Si son correctos devuelve el token de sesión que piden las demás operaciones. */
    @WebMethod(operationName = "login")
    @WebResult(name = "sesion")
    public SesionData login(@WebParam(name = "usuario") String usuario, @WebParam(name = "clave") String clave) {
        return Errores.soap("login", () -> service.login(usuario, clave));
    }

    @WebMethod(operationName = "logout")
    @WebResult(name = "cerrada")
    public boolean logout(@WebParam(name = "sesion") String sesion) {
        return service.logout(sesion);
    }
}
