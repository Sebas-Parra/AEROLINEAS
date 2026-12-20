package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Ruta con vuelos futuros, distancia ortodrómica y tiempo estimado de vuelo. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "rutaData", propOrder = {"origen", "destino", "distanciaKm", "minutosVuelo", "valorDesde", "proximaSalida"})
public class RutaData {

    private String origen;
    private String destino;
    private double distanciaKm;
    private int minutosVuelo;
    private BigDecimal valorDesde;
    private String proximaSalida;

    public RutaData() {
    }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }

    public double getDistanciaKm() { return distanciaKm; }
    public void setDistanciaKm(double distanciaKm) { this.distanciaKm = distanciaKm; }

    public int getMinutosVuelo() { return minutosVuelo; }
    public void setMinutosVuelo(int minutosVuelo) { this.minutosVuelo = minutosVuelo; }

    public BigDecimal getValorDesde() { return valorDesde; }
    public void setValorDesde(BigDecimal valorDesde) { this.valorDesde = valorDesde; }

    public String getProximaSalida() { return proximaSalida; }
    public void setProximaSalida(String proximaSalida) { this.proximaSalida = proximaSalida; }
}
