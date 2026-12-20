package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Compra del usuario para la pantalla Mis compras. codigoEfectivo: orden de pago en efectivo vigente. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "compraData", propOrder = {"idCompra", "fecha", "pasajero", "vuelos", "metodoPago", "estado", "total", "numeroFactura", "tokenQR", "moneda", "totalMoneda", "codigoEfectivo"})
public class CompraData {

    private int idCompra;
    private String fecha;
    private String pasajero;
    private String vuelos;
    private String metodoPago;
    private String estado;
    private BigDecimal total;
    private String numeroFactura;
    private String tokenQR;
    private String moneda;
    private BigDecimal totalMoneda;
    private String codigoEfectivo;

    public CompraData() {
    }

    public int getIdCompra() { return idCompra; }
    public void setIdCompra(int idCompra) { this.idCompra = idCompra; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getPasajero() { return pasajero; }
    public void setPasajero(String pasajero) { this.pasajero = pasajero; }

    public String getVuelos() { return vuelos; }
    public void setVuelos(String vuelos) { this.vuelos = vuelos; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public String getNumeroFactura() { return numeroFactura; }
    public void setNumeroFactura(String numeroFactura) { this.numeroFactura = numeroFactura; }

    public String getTokenQR() { return tokenQR; }
    public void setTokenQR(String tokenQR) { this.tokenQR = tokenQR; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTotalMoneda() { return totalMoneda; }
    public void setTotalMoneda(BigDecimal totalMoneda) { this.totalMoneda = totalMoneda; }

    public String getCodigoEfectivo() { return codigoEfectivo; }
    public void setCodigoEfectivo(String codigoEfectivo) { this.codigoEfectivo = codigoEfectivo; }
}
