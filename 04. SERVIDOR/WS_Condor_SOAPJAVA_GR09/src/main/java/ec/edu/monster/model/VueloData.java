package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Vuelo de la tabla VUELOS con los asientos que todavía se pueden vender. Fechas en formato ISO AAAA-MM-DDTHH:MM:SS. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "vueloData", propOrder = {"idVuelo", "numeroVuelo", "ciudadOrigen", "ciudadDestino", "valor", "horaSalida", "capacidad", "disponibles"})
public class VueloData {

    private int idVuelo;
    private String numeroVuelo;
    private String ciudadOrigen;
    private String ciudadDestino;
    private BigDecimal valor;
    private String horaSalida;
    private int capacidad;
    private int disponibles;

    public VueloData() {
    }

    public int getIdVuelo() { return idVuelo; }
    public void setIdVuelo(int idVuelo) { this.idVuelo = idVuelo; }

    public String getNumeroVuelo() { return numeroVuelo; }
    public void setNumeroVuelo(String numeroVuelo) { this.numeroVuelo = numeroVuelo; }

    public String getCiudadOrigen() { return ciudadOrigen; }
    public void setCiudadOrigen(String ciudadOrigen) { this.ciudadOrigen = ciudadOrigen; }

    public String getCiudadDestino() { return ciudadDestino; }
    public void setCiudadDestino(String ciudadDestino) { this.ciudadDestino = ciudadDestino; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public String getHoraSalida() { return horaSalida; }
    public void setHoraSalida(String horaSalida) { this.horaSalida = horaSalida; }

    public int getCapacidad() { return capacidad; }
    public void setCapacidad(int capacidad) { this.capacidad = capacidad; }

    public int getDisponibles() { return disponibles; }
    public void setDisponibles(int disponibles) { this.disponibles = disponibles; }
}
