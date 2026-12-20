package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Orden de pago en efectivo. Estado: PENDIENTE, PAGADO o EXPIRADO. importeMoneda es lo que se cobra en caja. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "cobroEfectivoData", propOrder = {"codigo", "mensaje", "codigoPago", "estado", "idCompra", "pasajero", "vuelos", "importe", "moneda", "tasaCambio", "importeMoneda", "expira"})
public class CobroEfectivoData {

    private int codigo;
    private String mensaje;
    private String codigoPago;
    private String estado;
    private int idCompra;
    private String pasajero;
    private String vuelos;
    private BigDecimal importe;
    private String moneda;
    private BigDecimal tasaCambio;
    private BigDecimal importeMoneda;
    private String expira;

    public CobroEfectivoData() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getCodigoPago() { return codigoPago; }
    public void setCodigoPago(String codigoPago) { this.codigoPago = codigoPago; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public int getIdCompra() { return idCompra; }
    public void setIdCompra(int idCompra) { this.idCompra = idCompra; }

    public String getPasajero() { return pasajero; }
    public void setPasajero(String pasajero) { this.pasajero = pasajero; }

    public String getVuelos() { return vuelos; }
    public void setVuelos(String vuelos) { this.vuelos = vuelos; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTasaCambio() { return tasaCambio; }
    public void setTasaCambio(BigDecimal tasaCambio) { this.tasaCambio = tasaCambio; }

    public BigDecimal getImporteMoneda() { return importeMoneda; }
    public void setImporteMoneda(BigDecimal importeMoneda) { this.importeMoneda = importeMoneda; }

    public String getExpira() { return expira; }
    public void setExpira(String expira) { this.expira = expira; }
}
