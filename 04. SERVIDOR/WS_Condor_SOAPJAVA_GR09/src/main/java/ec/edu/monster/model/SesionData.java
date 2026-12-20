package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Resultado del inicio de sesión. Codigo 1 = éxito, -1 = usuario o clave incorrectos. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "sesionData", propOrder = {"codigo", "mensaje", "sesion", "usuario", "nombre", "email"})
public class SesionData {

    private int codigo;
    private String mensaje;
    private String sesion;
    private String usuario;
    private String nombre;
    private String email;

    public SesionData() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getSesion() { return sesion; }
    public void setSesion(String sesion) { this.sesion = sesion; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
