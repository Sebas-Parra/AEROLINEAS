package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Línea del registro de actividad: compra (CONTADO, CREDITO o QR), PAGO QR o CONVERSION, con la moneda y la tasa usadas. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "registroData", propOrder = {"fecha", "tipo", "referencia", "detalle", "importeUsd", "moneda", "tasaCambio", "importeMoneda", "estado"})
public class RegistroData {

    private String fecha;
    private String tipo;
    private String referencia;
    private String detalle;
    private BigDecimal importeUsd;
    private String moneda;
    private BigDecimal tasaCambio;
    private BigDecimal importeMoneda;
    private String estado;

    public RegistroData() {
    }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public BigDecimal getImporteUsd() { return importeUsd; }
    public void setImporteUsd(BigDecimal importeUsd) { this.importeUsd = importeUsd; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTasaCambio() { return tasaCambio; }
    public void setTasaCambio(BigDecimal tasaCambio) { this.tasaCambio = tasaCambio; }

    public BigDecimal getImporteMoneda() { return importeMoneda; }
    public void setImporteMoneda(BigDecimal importeMoneda) { this.importeMoneda = importeMoneda; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
