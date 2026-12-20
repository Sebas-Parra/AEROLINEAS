package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Resultado de leer un código QR de cobro. Estado: PENDIENTE, PAGADO o EXPIRADO. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "validacionQR", propOrder = {"codigo", "mensaje", "token", "estado", "beneficiario", "concepto", "importe", "expira", "moneda", "importeMoneda"})
public class ValidacionQR {

    private int codigo;
    private String mensaje;
    private String token;
    private String estado;
    private String beneficiario;
    private String concepto;
    private BigDecimal importe;
    private String expira;
    private String moneda;
    private BigDecimal importeMoneda;

    public ValidacionQR() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getBeneficiario() { return beneficiario; }
    public void setBeneficiario(String beneficiario) { this.beneficiario = beneficiario; }

    public String getConcepto() { return concepto; }
    public void setConcepto(String concepto) { this.concepto = concepto; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }

    public String getExpira() { return expira; }
    public void setExpira(String expira) { this.expira = expira; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getImporteMoneda() { return importeMoneda; }
    public void setImporteMoneda(BigDecimal importeMoneda) { this.importeMoneda = importeMoneda; }
}
