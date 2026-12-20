package ec.edu.monster

import ec.edu.monster.ui.components.convertir
import ec.edu.monster.ui.components.dinero
import ec.edu.monster.ui.components.fechaHora
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FormatoTest {
    @Test
    fun formateaDineroYFechas() {
        assertEquals("$1,234.50", dinero(BigDecimal("1234.5")))
        assertEquals("EUR 128.40", dinero(convertir(BigDecimal("137.53"), BigDecimal("0.93361")), "EUR"))
        assertEquals("21/12/2026 07:30", fechaHora("2026-12-21T07:30:00"))
    }
}
