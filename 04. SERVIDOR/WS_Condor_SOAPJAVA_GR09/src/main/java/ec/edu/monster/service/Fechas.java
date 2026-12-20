package ec.edu.monster.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/** Las fechas viajan por SOAP como texto ISO: AAAA-MM-DD y AAAA-MM-DDTHH:MM:SS. */
public final class Fechas {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private Fechas() {
    }

    public static String texto(LocalDateTime fecha) {
        return fecha == null ? null : fecha.format(FECHA_HORA);
    }

    public static String texto(LocalDate fecha) {
        return fecha == null ? null : fecha.toString();
    }

    /** Acepta AAAA-MM-DD o AAAA-MM-DDTHH:MM:SS y devuelve solo el día. */
    public static LocalDate dia(String texto, String campo) {
        try {
            String valor = texto == null ? "" : texto.strip();
            LocalDate fecha = LocalDate.parse(valor.length() > 10 ? valor.substring(0, 10) : valor);
            if (fecha.getYear() <= 2000 || fecha.getYear() >= 2100) {
                throw new NegocioException("La fecha " + campo + " está fuera de rango.");
            }
            return fecha;
        } catch (DateTimeParseException e) {
            throw new NegocioException("La fecha debe tener el formato AAAA-MM-DD (" + campo + ").");
        }
    }

    /** Hora actual sin fracciones de segundo, como se guarda en MySQL. */
    public static LocalDateTime ahora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
