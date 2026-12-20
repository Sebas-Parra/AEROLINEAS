package ec.edu.monster.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Conexiones JDBC a AWS RDS for MySQL. Los datos de conexión salen, en este orden, de:
 * <ol>
 *   <li>las variables de entorno MYSQL_HOST, MYSQL_PORT, MYSQL_DATABASE, MYSQL_USER y MYSQL_PASSWORD;</li>
 *   <li>el archivo indicado en la propiedad del sistema {@code condor.env.file} o en la variable CONDOR_ENV_FILE;</li>
 *   <li>un archivo .env.aws en la carpeta de trabajo o en alguna carpeta superior, o en %USERPROFILE%\.condor\.env.aws.</li>
 * </ol>
 * Si no hay configuración, el servidor no usa otra base en silencio: informa qué falta.
 */
public final class AccesoDB {

    private static final List<String> CLAVES = List.of("MYSQL_HOST", "MYSQL_PORT", "MYSQL_DATABASE", "MYSQL_USER", "MYSQL_PASSWORD");
    private static volatile ConnectionSettings settings;

    private AccesoDB() {
    }

    /** Abre una conexión con hasta tres intentos. Es seguro repetir porque aún no se ejecutó ningún comando. */
    public static Connection getConnection() throws SQLException {
        ConnectionSettings s = settings();
        try {
            // Payara no siempre descubre los drivers JDBC empaquetados en WEB-INF/lib.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontró el driver JDBC de MySQL.", e);
        }
        for (int intento = 1; ; intento++) {
            try {
                return DriverManager.getConnection(s.url(), s.user(), s.password());
            } catch (SQLException e) {
                // 1045: usuario o clave incorrectos; 1049: la base no existe. Repetir no lo arregla.
                if (intento == 3 || e.getErrorCode() == 1045 || e.getErrorCode() == 1049) {
                    throw e;
                }
                try {
                    Thread.sleep(500L * intento);
                } catch (InterruptedException interrumpido) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    /** Servidor y base de datos, sin credenciales, para el registro del servidor. */
    public static String descripcion() {
        ConnectionSettings s = settings();
        return s.url().replaceFirst("\\?.*$", "");
    }

    private static ConnectionSettings settings() {
        ConnectionSettings actual = settings;
        if (actual == null) {
            synchronized (AccesoDB.class) {
                if (settings == null) {
                    settings = connectionSettings(leerConfiguracion());
                }
                actual = settings;
            }
        }
        return actual;
    }

    static ConnectionSettings connectionSettings(Map<String, String> cfg) {
        for (String clave : CLAVES) {
            if (cfg.getOrDefault(clave, "").isBlank()) {
                throw new IllegalStateException("Falta " + clave + " en la configuración de AWS RDS. Copia .env.aws.example como .env.aws, "
                        + "complétalo y arranca Payara con -Dcondor.env.file=<ruta de .env.aws>.");
            }
        }
        // RDS exige TLS: sslMode=REQUIRED cifra el canal sin pedir la CA de AWS instalada en Windows.
        // fallbackToSystemKeyStore=false: Payara define javax.net.ssl.keyStore con su certificado propio (s1as);
        // si el driver lo presenta como certificado de cliente, RDS corta el saludo TLS con "unknown_ca".
        String url = ("jdbc:mysql://%s:%s/%s?sslMode=REQUIRED&fallbackToSystemKeyStore=false&fallbackToSystemTrustStore=false"
                + "&connectTimeout=10000&socketTimeout=60000&characterEncoding=UTF-8")
                .formatted(cfg.get("MYSQL_HOST"), cfg.get("MYSQL_PORT"), cfg.get("MYSQL_DATABASE"));
        return new ConnectionSettings(url, cfg.get("MYSQL_USER"), cfg.get("MYSQL_PASSWORD"));
    }

    private static Map<String, String> leerConfiguracion() {
        Map<String, String> cfg = new HashMap<>();
        if (CLAVES.stream().allMatch(c -> !Objects.requireNonNullElse(System.getenv(c), "").isBlank())) {
            CLAVES.forEach(c -> cfg.put(c, System.getenv(c).trim()));
            return cfg;
        }
        Path archivo = buscarArchivo();
        if (archivo == null) {
            throw new IllegalStateException("No se encontró .env.aws. Copia .env.aws.example como .env.aws y arranca Payara con "
                    + "-Dcondor.env.file=<ruta de .env.aws>, o define las variables MYSQL_HOST, MYSQL_PORT, MYSQL_DATABASE, MYSQL_USER y MYSQL_PASSWORD.");
        }
        try {
            for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
                String texto = linea.strip();
                int igual = texto.indexOf('=');
                if (texto.isEmpty() || texto.startsWith("#") || igual < 1) {
                    continue;
                }
                cfg.put(texto.substring(0, igual).strip().toUpperCase(), sinComillas(texto.substring(igual + 1).strip()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + archivo + ": " + e.getMessage(), e);
        }
        return cfg;
    }

    private static Path buscarArchivo() {
        for (String indicado : new String[]{System.getProperty("condor.env.file"), System.getenv("CONDOR_ENV_FILE")}) {
            if (indicado != null && !indicado.isBlank() && Files.isRegularFile(Paths.get(indicado.strip()))) {
                return Paths.get(indicado.strip());
            }
        }
        for (Path carpeta = Paths.get(System.getProperty("user.dir")).toAbsolutePath(); carpeta != null; carpeta = carpeta.getParent()) {
            if (Files.isRegularFile(carpeta.resolve(".env.aws"))) {
                return carpeta.resolve(".env.aws");
            }
        }
        Path enUsuario = Paths.get(System.getProperty("user.home"), ".condor", ".env.aws");
        return Stream.of(enUsuario).filter(Files::isRegularFile).findFirst().orElse(null);
    }

    private static String sinComillas(String valor) {
        if (valor.length() >= 2 && valor.charAt(0) == valor.charAt(valor.length() - 1) && (valor.charAt(0) == '"' || valor.charAt(0) == '\'')) {
            return valor.substring(1, valor.length() - 1);
        }
        return valor;
    }

    record ConnectionSettings(String url, String user, String password) {
        @Override
        public String toString() {
            return "ConnectionSettings[url=" + url + ", user=" + user + "]"; // nunca la clave
        }
    }
}
