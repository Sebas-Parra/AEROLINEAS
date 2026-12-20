# Crea la base de Aerolíneas Cóndor en AWS RDS for MySQL (o la actualiza) con las credenciales de .env.aws.
#   powershell -ExecutionPolicy Bypass -File ".\03. DBB\Inicializar-BaseAws.ps1"
# Usa el cliente mysql.exe: el de MySQL o el que trae MariaDB. Se puede ejecutar varias veces sin duplicar datos.
[CmdletBinding()]
param([string]$EnvFilePath)
$ErrorActionPreference = 'Stop'
if (-not $EnvFilePath) { $EnvFilePath = Join-Path (Split-Path -Parent $PSScriptRoot) '.env.aws' }

if (-not (Test-Path -LiteralPath $EnvFilePath)) {
    throw "No existe $EnvFilePath. Copia .env.aws.example como .env.aws y completa los datos de RDS."
}
$cfg = @{}
foreach ($linea in Get-Content -LiteralPath $EnvFilePath -Encoding UTF8) {
    if ($linea -match '^\s*([A-Za-z_]+)\s*=(.*)$') { $cfg[$Matches[1].ToUpperInvariant()] = $Matches[2].Trim().Trim('"').Trim("'") }
}
foreach ($clave in 'MYSQL_HOST', 'MYSQL_PORT', 'MYSQL_DATABASE', 'MYSQL_USER', 'MYSQL_PASSWORD') {
    if ([string]::IsNullOrWhiteSpace($cfg[$clave])) { throw "Falta $clave en $EnvFilePath" }
}
if ($cfg.MYSQL_DATABASE -notmatch '^[A-Za-z0-9_]+$') { throw 'MYSQL_DATABASE solo admite letras, numeros y guion bajo.' }

$mysql = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
if (-not $mysql) {
    $mysql = Get-ChildItem 'C:\Program Files\MySQL\*\bin\mysql.exe', 'C:\Program Files\MariaDB*\bin\mysql.exe' -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
}
if (-not $mysql) { throw 'No se encontro mysql.exe. Instala MySQL Shell/Client o MariaDB, o agrega su carpeta bin al PATH.' }

if (-not (Test-NetConnection $cfg.MYSQL_HOST -Port ([int]$cfg.MYSQL_PORT) -InformationLevel Quiet)) {
    throw "No hay conexion con $($cfg.MYSQL_HOST):$($cfg.MYSQL_PORT). Revisa en AWS que la instancia sea publica y que el grupo de seguridad permita tu IP en el puerto $($cfg.MYSQL_PORT)."
}

# La clave va en un archivo de opciones temporal: no queda en la linea de comandos ni en el historial.
$opciones = Join-Path $env:TEMP ("condor-" + [guid]::NewGuid().ToString('N') + '.cnf')
Set-Content -LiteralPath $opciones -Encoding ASCII -Value @(
    '[client]', "host=$($cfg.MYSQL_HOST)", "port=$($cfg.MYSQL_PORT)", "user=$($cfg.MYSQL_USER)",
    "password=`"$($cfg.MYSQL_PASSWORD)`"", 'default-character-set=utf8mb4')
try {
    $base = $cfg.MYSQL_DATABASE
    & $mysql "--defaults-extra-file=$opciones" --ssl -e "CREATE DATABASE IF NOT EXISTS ``$base`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
    if ($LASTEXITCODE -ne 0) { throw "mysql termino con codigo $LASTEXITCODE al crear la base." }
    foreach ($script in '01-aerolineascondor-schema.sql', '02-aerolineascondor-data.sql') {
        $ruta = Join-Path $PSScriptRoot "mysql\init\$script"
        Write-Output "Ejecutando $script..."
        Get-Content -LiteralPath $ruta -Raw -Encoding UTF8 | & $mysql "--defaults-extra-file=$opciones" --ssl --database=$base
        if ($LASTEXITCODE -ne 0) { throw "mysql termino con codigo $LASTEXITCODE en $script" }
    }
} finally { Remove-Item -LiteralPath $opciones -Force -ErrorAction SilentlyContinue }
Write-Output "Base $($cfg.MYSQL_DATABASE) lista en AWS RDS for MySQL."
