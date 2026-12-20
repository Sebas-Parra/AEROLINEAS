package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Ciudad a la que vuela Aerolíneas Cóndor (mashup: mapa de rutas). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ciudadData", propOrder = {"codigo", "nombre", "pais", "aeropuerto", "latitud", "longitud"})
public class CiudadData {

    private String codigo;
    private String nombre;
    private String pais;
    private String aeropuerto;
    private double latitud;
    private double longitud;

    public CiudadData() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }

    public String getAeropuerto() { return aeropuerto; }
    public void setAeropuerto(String aeropuerto) { this.aeropuerto = aeropuerto; }

    public double getLatitud() { return latitud; }
    public void setLatitud(double latitud) { this.latitud = latitud; }

    public double getLongitud() { return longitud; }
    public void setLongitud(double longitud) { this.longitud = longitud; }
}
