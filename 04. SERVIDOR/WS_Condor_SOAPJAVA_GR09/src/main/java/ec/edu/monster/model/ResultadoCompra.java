package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Resultado de registrar una compra. Total en dólares; TotalMoneda en la moneda de cobro con 1 USD = TasaCambio. Con EFECTIVO, codigoEfectivo es la orden de pago y expiraQR su vencimiento. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "resultadoCompra", propOrder = {"codigo", "mensaje", "idCompra", "estado", "total", "numeroFactura", "tokenQR", "expiraQR", "moneda", "tasaCambio", "totalMoneda", "codigoEfectivo"})
public class ResultadoCompra {

    private int codigo;
    private String mensaje;
    private Integer idCompra;
    private String estado;
    private BigDecimal total;
    private String numeroFactura;
    private String tokenQR;
    private String expiraQR;
    private String moneda;
    private BigDecimal tasaCambio;
    private BigDecimal totalMoneda;
    private String codigoEfectivo;

    public ResultadoCompra() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public Integer getIdCompra() { return idCompra; }
    public void setIdCompra(Integer idCompra) { this.idCompra = idCompra; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public String getNumeroFactura() { return numeroFactura; }
    public void setNumeroFactura(String numeroFactura) { this.numeroFactura = numeroFactura; }

    public String getTokenQR() { return tokenQR; }
    public void setTokenQR(String tokenQR) { this.tokenQR = tokenQR; }

    public String getExpiraQR() { return expiraQR; }
    public void setExpiraQR(String expiraQR) { this.expiraQR = expiraQR; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTasaCambio() { return tasaCambio; }
    public void setTasaCambio(BigDecimal tasaCambio) { this.tasaCambio = tasaCambio; }

    public BigDecimal getTotalMoneda() { return totalMoneda; }
    public void setTotalMoneda(BigDecimal totalMoneda) { this.totalMoneda = totalMoneda; }

    public String getCodigoEfectivo() { return codigoEfectivo; }
    public void setCodigoEfectivo(String codigoEfectivo) { this.codigoEfectivo = codigoEfectivo; }
}
