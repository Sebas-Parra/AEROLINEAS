package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Comprobante de un pago con código QR. Importe en dólares (lo que se debita de la billetera). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "resultadoPagoQR", propOrder = {"codigo", "mensaje", "referencia", "fecha", "billetera", "beneficiario", "importe", "moneda", "importeMoneda"})
public class ResultadoPagoQR {

    private int codigo;
    private String mensaje;
    private String referencia;
    private String fecha;
    private String billetera;
    private String beneficiario;
    private BigDecimal importe;
    private String moneda;
    private BigDecimal importeMoneda;

    public ResultadoPagoQR() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getBilletera() { return billetera; }
    public void setBilletera(String billetera) { this.billetera = billetera; }

    public String getBeneficiario() { return beneficiario; }
    public void setBeneficiario(String beneficiario) { this.beneficiario = beneficiario; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getImporteMoneda() { return importeMoneda; }
    public void setImporteMoneda(BigDecimal importeMoneda) { this.importeMoneda = importeMoneda; }
}
