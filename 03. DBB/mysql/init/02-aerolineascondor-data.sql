-- =====================================================================
-- Aerolíneas Cóndor: datos de prueba. INSERT IGNORE permite ejecutarlo varias veces sin duplicar.
-- =====================================================================

INSERT IGNORE INTO CIUDADES (CODIGO, NOMBRE, PAIS, AEROPUERTO, LATITUD, LONGITUD) VALUES
('UIO', 'Quito',            'Ecuador',        'Mariscal Sucre',                  -0.129200,  -78.357500),
('GYE', 'Guayaquil',        'Ecuador',        'José Joaquín de Olmedo',          -2.157400,  -79.883600),
('CUE', 'Cuenca',           'Ecuador',        'Mariscal La Mar',                 -2.889500,  -78.984400),
('MEC', 'Manta',            'Ecuador',        'Eloy Alfaro',                     -0.946100,  -80.678800),
('LOH', 'Loja',             'Ecuador',        'Ciudad de Catamayo',              -3.995900,  -79.371900),
('GPS', 'Galápagos',        'Ecuador',        'Seymour, isla Baltra',            -0.453800,  -90.265900),
('BOG', 'Bogotá',           'Colombia',       'El Dorado',                        4.701600,  -74.146900),
('LIM', 'Lima',             'Perú',           'Jorge Chávez',                   -12.021900,  -77.114300),
('PTY', 'Ciudad de Panamá', 'Panamá',         'Tocumen',                          9.071400,  -79.383500),
('MIA', 'Miami',            'Estados Unidos', 'Miami International',             25.793200,  -80.290600),
('MAD', 'Madrid',           'España',         'Adolfo Suárez Madrid-Barajas',    40.471900,   -3.562600);

-- Itinerario diario (MINUTO_SALIDA: 510 = 08:30). UIO-GYE tiene tres vuelos para probar el de mayor valor.
INSERT IGNORE INTO ITINERARIOS (NUMERO_VUELO, CIUDAD_ORIGEN, CIUDAD_DESTINO, VALOR, MINUTO_SALIDA, CAPACIDAD) VALUES
('CN101', 'UIO', 'GYE',  120.50,  510, 150), ('CN103', 'UIO', 'GYE',  150.75,  840, 180),
('CN105', 'UIO', 'GYE',   98.90, 1170, 150),
('CN102', 'GYE', 'UIO',  118.00,  630, 150), ('CN104', 'GYE', 'UIO',  145.25,  990, 180),
('CN201', 'UIO', 'CUE',   89.90,  465, 120), ('CN202', 'CUE', 'UIO',   92.40,  585, 120),
('CN211', 'UIO', 'MEC',   85.00,  720, 120), ('CN212', 'MEC', 'UIO',   87.50,  840, 120),
('CN221', 'UIO', 'LOH',   99.00,  420, 120), ('CN222', 'LOH', 'UIO',   97.30,  540, 120),
('CN301', 'GYE', 'GPS',  245.00,  570, 150), ('CN302', 'GPS', 'GYE',  238.60,  780, 150),
('CN303', 'UIO', 'GPS',  289.90,  480, 150),
('CN401', 'UIO', 'BOG',  265.30,  660, 180), ('CN402', 'BOG', 'UIO',  259.80,  900, 180),
('CN411', 'UIO', 'LIM',  310.75,  750, 180), ('CN412', 'LIM', 'UIO',  305.20, 1020, 180),
('CN421', 'GYE', 'PTY',  342.10,  405, 180), ('CN422', 'PTY', 'GYE',  338.40,  690, 180),
('CN501', 'UIO', 'MIA',  489.99,  435, 180), ('CN503', 'UIO', 'MIA',  562.50, 1380, 180),
('CN502', 'MIA', 'UIO',  495.00,  960, 180),
('CN601', 'UIO', 'MAD',  980.00, 1050, 240), ('CN602', 'MAD', 'UIO', 1015.40,  720, 240);

-- Usuarios de prueba: Monster / Monster9 y Viajero / Viajero9 (PBKDF2-SHA256, 100 000 iteraciones).
INSERT IGNORE INTO USUARIOS (USUARIO, CLAVE_HASH, NOMBRE, EMAIL) VALUES
('Monster', '100000.Y29uZG9yLW1vbnN0ZXItMQ==.HS7T277LM36lW4dMnrNs+KIXXcm1eZPKCX4/WUKdsxM=', 'Monster Viajecitos', 'monster@viajecitos.example'),
('Viajero', '100000.Y29uZG9yLXZpYWplcm8tMg==.Pc/XEtHv5K7bqQbJq3Yk/ps9QoUd1gWzFw9vmuD9dtk=', 'Viajero de Prueba',  'viajero@viajecitos.example');

INSERT IGNORE INTO BILLETERAS (NUMERO, ID_USUARIO, SALDO)
SELECT v.NUMERO, u.ID_USUARIO, v.SALDO
FROM (SELECT '00100001' AS NUMERO, 'Monster' AS USUARIO, 5000.00 AS SALDO
      UNION ALL SELECT '00100002', 'Monster', 100.00
      UNION ALL SELECT '00200001', 'Viajero', 2500.00) v
JOIN USUARIOS u ON u.USUARIO = v.USUARIO;

-- Vuelos de los próximos 60 días. El servidor vuelve a llamarlo al arrancar.
CALL SP_PROGRAMAR_VUELOS(CURDATE(), 60);
SELECT COUNT(*) AS VUELOS, COUNT(DISTINCT CONCAT(CIUDAD_ORIGEN, CIUDAD_DESTINO)) AS RUTAS FROM VUELOS;
