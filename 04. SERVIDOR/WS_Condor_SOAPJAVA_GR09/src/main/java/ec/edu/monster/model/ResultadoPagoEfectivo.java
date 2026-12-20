package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Comprobante del pago en efectivo: recibido y vuelto en la moneda de la compra; importe en dólares. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "resultadoPagoEfectivo", propOrder = {"codigo", "mensaje", "referencia", "fecha", "idCompra", "numeroFactura", "importe", "moneda", "importeMoneda", "recibido", "vuelto"})
public class ResultadoPagoEfectivo {

    private int codigo;
    private String mensaje;
    private String referencia;
    private String fecha;
    private int idCompra;
    private String numeroFactura;
    private BigDecimal importe;
    private String moneda;
    private BigDecimal importeMoneda;
    private BigDecimal recibido;
    private BigDecimal vuelto;

    public ResultadoPagoEfectivo() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public int getIdCompra() { return idCompra; }
    public void setIdCompra(int idCompra) { this.idCompra = idCompra; }

    public String getNumeroFactura() { return numeroFactura; }
    public void setNumeroFactura(String numeroFactura) { this.numeroFactura = numeroFactura; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getImporteMoneda() { return importeMoneda; }
    public void setImporteMoneda(BigDecimal importeMoneda) { this.importeMoneda = importeMoneda; }

    public BigDecimal getRecibido() { return recibido; }
    public void setRecibido(BigDecimal recibido) { this.recibido = recibido; }

    public BigDecimal getVuelto() { return vuelto; }
    public void setVuelto(BigDecimal vuelto) { this.vuelto = vuelto; }
}
