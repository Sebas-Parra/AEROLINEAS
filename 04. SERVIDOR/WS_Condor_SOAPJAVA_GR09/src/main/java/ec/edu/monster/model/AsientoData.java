package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Asiento de un vuelo. Estado: DISPONIBLE, PENDIENTE (reservado por un cobro QR sin pagar) u OCUPADO. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "asientoData", propOrder = {"asiento", "estado"})
public class AsientoData {

    private String asiento;
    private String estado;

    public AsientoData() {
    }

    public String getAsiento() { return asiento; }
    public void setAsiento(String asiento) { this.asiento = asiento; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
