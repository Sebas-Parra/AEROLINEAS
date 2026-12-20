package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Vuelo que se compra y sus asientos separados por coma, por ejemplo 3A,3B. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "itemCompra", propOrder = {"idVuelo", "asientos"})
public class ItemCompra {

    private int idVuelo;
    private String asientos;

    public ItemCompra() {
    }

    public int getIdVuelo() { return idVuelo; }
    public void setIdVuelo(int idVuelo) { this.idVuelo = idVuelo; }

    public String getAsientos() { return asientos; }
    public void setAsientos(String asientos) { this.asientos = asientos; }
}
