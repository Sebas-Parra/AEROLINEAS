# Publica el servidor SOAP (Payara, puerto 8080) en Internet con ngrok,
# para usar los clientes con datos móviles o desde otra red.
# Antes: Payara iniciado (asadmin start-domain) y WS_Condor_SOAPJAVA_GR09 desplegado.
# Para detenerlo: Ctrl+C en esta ventana.

$dominio = "drinking-devoutly-situation.ngrok-free.dev"
$ngrok = "$env:LOCALAPPDATA\Programs\ngrok\ngrok.exe"
if (-not (Test-Path $ngrok)) { $ngrok = "ngrok" }

Write-Host "Servidor SOAP publico: https://$dominio/WS_Condor_SOAPJAVA_GR09"
Write-Host "Clientes de escritorio/consola/web:  set CONDOR_SERVIDOR=https://$dominio/WS_Condor_SOAPJAVA_GR09"
Write-Host ""
& $ngrok http 8080 --url "https://$dominio"
