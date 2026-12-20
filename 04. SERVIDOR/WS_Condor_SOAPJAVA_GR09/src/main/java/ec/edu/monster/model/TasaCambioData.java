package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Tasa con la que Aerolíneas Cóndor cobra en otra moneda: 1 USD = tasa unidades de moneda (Frankfurter). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "tasaCambioData", propOrder = {"codigo", "mensaje", "moneda", "tasa", "fecha"})
public class TasaCambioData {

    private int codigo;
    private String mensaje;
    private String moneda;
    private BigDecimal tasa;
    private String fecha;

    public TasaCambioData() {
    }

    public int getCodigo() { return codigo; }
    public void setCodigo(int codigo) { this.codigo = codigo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public BigDecimal getTasa() { return tasa; }
    public void setTasa(BigDecimal tasa) { this.tasa = tasa; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}
