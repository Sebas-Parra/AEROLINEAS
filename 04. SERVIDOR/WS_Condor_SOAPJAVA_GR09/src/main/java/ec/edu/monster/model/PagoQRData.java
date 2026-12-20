package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Pago QR del historial del viajero. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "pagoQRData", propOrder = {"referencia", "fecha", "billetera", "concepto", "importe"})
public class PagoQRData {

    private String referencia;
    private String fecha;
    private String billetera;
    private String concepto;
    private BigDecimal importe;

    public PagoQRData() {
    }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getBilletera() { return billetera; }
    public void setBilletera(String billetera) { this.billetera = billetera; }

    public String getConcepto() { return concepto; }
    public void setConcepto(String concepto) { this.concepto = concepto; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }
}
