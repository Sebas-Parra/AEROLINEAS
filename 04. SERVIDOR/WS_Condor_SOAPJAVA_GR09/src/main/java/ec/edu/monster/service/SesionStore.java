package ec.edu.monster.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sesiones de Aerolíneas Cóndor en memoria. El token es aleatorio (256 bits) y vence tras 8 horas sin uso.
 * Cada operación que toca datos del viajero recibe el token y obtiene de aquí el usuario: el cliente nunca
 * envía su ID de usuario, así no puede leer compras ajenas.
 */
public final class SesionStore {

    private static final Duration INACTIVIDAD = Duration.ofHours(8);
    private static final SecureRandom AZAR = new SecureRandom();
    private static final Map<String, Sesion> SESIONES = new ConcurrentHashMap<>();

    private record Sesion(int idUsuario, Instant ultimoUso) {
    }

    private SesionStore() {
    }

    public static String crear(int idUsuario) {
        SESIONES.values().removeIf(s -> s.ultimoUso().plus(INACTIVIDAD).isBefore(Instant.now()));
        byte[] bytes = new byte[32];
        AZAR.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SESIONES.put(token, new Sesion(idUsuario, Instant.now()));
        return token;
    }

    /** ID del usuario de la sesión. Lanza SesionInvalidaException si no existe o venció. */
    public static int validar(String token) {
        if (token == null || token.isBlank()) {
            throw new SesionInvalidaException();
        }
        Sesion s = SESIONES.get(token.strip());
        if (s == null || s.ultimoUso().plus(INACTIVIDAD).isBefore(Instant.now())) {
            SESIONES.remove(token.strip());
            throw new SesionInvalidaException();
        }
        SESIONES.put(token.strip(), new Sesion(s.idUsuario(), Instant.now()));
        return s.idUsuario();
    }

    public static boolean cerrar(String token) {
        return token != null && SESIONES.remove(token.strip()) != null;
    }
}
