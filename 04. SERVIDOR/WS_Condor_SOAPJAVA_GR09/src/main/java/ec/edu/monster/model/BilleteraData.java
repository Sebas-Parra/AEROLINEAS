package ec.edu.monster.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Billetera en dólares del viajero (mashup: pagos QR). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "billeteraData", propOrder = {"numero", "saldo"})
public class BilleteraData {

    private String numero;
    private BigDecimal saldo;

    public BilleteraData() {
    }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }
}
