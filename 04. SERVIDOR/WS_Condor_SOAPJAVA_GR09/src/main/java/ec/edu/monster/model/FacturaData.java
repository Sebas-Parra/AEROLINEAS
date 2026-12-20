package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Factura de una compra confirmada. Valores en dólares; moneda, tasa y total en la moneda de cobro. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "facturaData", propOrder = {"numero", "idCompra", "fecha", "estado", "metodoPago", "pasajero", "email", "subtotal", "iva", "total", "detalle", "moneda", "tasaCambio", "totalMoneda"})
public class FacturaData {

    private String numero;
    private int idCompra;
    private String fecha;
    private String estado;
    private String metodoPago;
    private String pasajero;
    private String email;
    private BigDecimal subtotal;
    private BigDecimal iva;
    private BigDecimal total;
    private List<DetalleFactura> detalle = new ArrayList<>();
    private String moneda;
    private BigDecimal tasaCambio;
    private BigDecimal totalMoneda;

    public FacturaData() {
    }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public int getIdCompra() { return idCompra; }
    public void setIdCompra(int idCompra) { this.idCompra = idCompra; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getPasajero() { return pasajero; }
    public void setPasajero(String pasajero) { this.pasajero = pasajero; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public List<DetalleFactura> getDetalle() { return detalle; }
    public void setDetalle(List<DetalleFactura> detalle) { this.detalle = detalle; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTasaCambio() { return tasaCambio; }
    public void setTasaCambio(BigDecimal tasaCambio) { this.tasaCambio = tasaCambio; }

    public BigDecimal getTotalMoneda() { return totalMoneda; }
    public void setTotalMoneda(BigDecimal totalMoneda) { this.totalMoneda = totalMoneda; }
}
