package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Resultado del conversor de moneda: 1 monedaOrigen = tasa monedaDestino (Frankfurter). Queda en el registro. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "conversionData", propOrder = {"codigo", "mensaje", "idConversion", "fecha", "monedaOrigen", "monedaDestino", "monto", "tasa", "resultado"})
public class ConversionData {

    private int codigo;
    private String mensaje;
    private Integer idConversion;
    private String fecha;
    private String monedaOrigen;
    private String monedaDestino;
    private BigDecimal monto;
    private BigDecimal tasa;
    private BigDecimal resultado;

    public ConversionData() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public Integer getIdConversion() { return idConversion; }
    public void setIdConversion(Integer idConversion) { this.idConversion = idConversion; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getMonedaOrigen() { return monedaOrigen; }
    public void setMonedaOrigen(String monedaOrigen) { this.monedaOrigen = monedaOrigen; }

    public String getMonedaDestino() { return monedaDestino; }
    public void setMonedaDestino(String monedaDestino) { this.monedaDestino = monedaDestino; }

    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }

    public BigDecimal getTasa() { return tasa; }
    public void setTasa(BigDecimal tasa) { this.tasa = tasa; }

    public BigDecimal getResultado() { return resultado; }
    public void setResultado(BigDecimal resultado) { this.resultado = resultado; }
}
