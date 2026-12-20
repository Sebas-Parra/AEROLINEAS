package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Cuota de la tabla de amortización (sistema francés, 12 % anual). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "cuotaData", propOrder = {"numero", "capital", "interes", "valorCuota", "saldo", "vencimiento", "estado"})
public class CuotaData {

    private int numero;
    private BigDecimal capital;
    private BigDecimal interes;
    private BigDecimal valorCuota;
    private BigDecimal saldo;
    private String vencimiento;
    private String estado;

    public CuotaData() {
    }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public BigDecimal getCapital() { return capital; }
    public void setCapital(BigDecimal capital) { this.capital = capital; }

    public BigDecimal getInteres() { return interes; }
    public void setInteres(BigDecimal interes) { this.interes = interes; }

    public BigDecimal getValorCuota() { return valorCuota; }
    public void setValorCuota(BigDecimal valorCuota) { this.valorCuota = valorCuota; }

    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }

    public String getVencimiento() { return vencimiento; }
    public void setVencimiento(String vencimiento) { this.vencimiento = vencimiento; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
