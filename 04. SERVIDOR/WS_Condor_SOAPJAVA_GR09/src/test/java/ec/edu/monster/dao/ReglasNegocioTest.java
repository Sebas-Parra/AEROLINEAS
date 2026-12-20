package ec.edu.monster.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.model.CuotaData;
import ec.edu.monster.service.TasasCambio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reglas que no necesitan base de datos. */
class ReglasNegocioTest {

    @Test
    void validaLasClavesDeLosUsuariosDePrueba() {
        assertTrue(LoginRepository.claveCorrecta("Monster9", "100000.Y29uZG9yLW1vbnN0ZXItMQ==.HS7T277LM36lW4dMnrNs+KIXXcm1eZPKCX4/WUKdsxM="));
        assertTrue(LoginRepository.claveCorrecta("Viajero9", "100000.Y29uZG9yLXZpYWplcm8tMg==.Pc/XEtHv5K7bqQbJq3Yk/ps9QoUd1gWzFw9vmuD9dtk="));
        assertFalse(LoginRepository.claveCorrecta("monster9", "100000.Y29uZG9yLW1vbnN0ZXItMQ==.HS7T277LM36lW4dMnrNs+KIXXcm1eZPKCX4/WUKdsxM="));
    }

    @Test
    void laAmortizacionTerminaEnCeroYSumaElMonto() {
        BigDecimal monto = new BigDecimal("138.58");
        List<CuotaData> tabla = ComprasRepository.calcularAmortizacion(monto, 7, LocalDate.of(2026, 7, 11));
        assertEquals(7, tabla.size());
        assertEquals(0, tabla.getLast().getSaldo().signum());
        assertEquals(0, monto.compareTo(tabla.stream().map(CuotaData::getCapital).reduce(BigDecimal.ZERO, BigDecimal::add)));
        assertEquals("2026-08-11", tabla.getFirst().getVencimiento());
    }

    @Test
    void convierteARedondeoDeCentavos() {
        assertEquals(new BigDecimal("128.40"), TasasCambio.convertir(new BigDecimal("137.53"), new BigDecimal("0.933610")));
        assertEquals("USD", TasasCambio.normalizar(""));
    }

    @Test
    void leeElContenidoDelCodigoQr() {
        String token = "0f8fad5b-d9cb-469f-a165-70867728950e";
        assertEquals(token, MashupRepository.normalizarToken("CONDOR|PAY|" + token.toUpperCase()));
        assertEquals(token, MashupRepository.normalizarToken("https://viajecitos.example/qr?token=" + token));
        assertNull(MashupRepository.normalizarToken("otro texto"));
    }
}
