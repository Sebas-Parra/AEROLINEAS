$ErrorActionPreference = 'Stop'
$workspacePath = Join-Path $PSScriptRoot 'SOAP_JAVA_AEREOLINEAS_GR09.sws'
$diagramDirectory = Join-Path $PSScriptRoot '01. UML\03. DIAGRAMAS'
$diagramFiles = @(Get-ChildItem -LiteralPath $diagramDirectory -Recurse -File |
    Where-Object { $_.Extension -in '.oom', '.eam' } |
    Sort-Object FullName)

if (!(Test-Path -LiteralPath $workspacePath) -or $diagramFiles.Count -eq 0) {
    throw 'No se encontró el workspace o sus diagramas.'
}

try {
    $powerDesigner = [System.Runtime.InteropServices.Marshal]::GetActiveObject('PowerDesigner.Application')
} catch {
    $powerDesigner = New-Object -ComObject PowerDesigner.Application
}

$workspace = $powerDesigner.ActiveWorkspace
if (!$workspace.Load($workspacePath)) {
    throw "PowerDesigner no pudo cargar $workspacePath"
}

$failedFiles = @()
foreach ($diagramFile in $diagramFiles) {
    try {
        $model = $powerDesigner.OpenModel($diagramFile.FullName)
        if ($null -eq $model) { throw 'PowerDesigner no devolvió un modelo.' }
        Write-Host "Abierto: $($diagramFile.Name)"
    } catch {
        $failedFiles += $diagramFile.Name
        Write-Warning "No se pudo abrir $($diagramFile.Name): $_"
    }
}
if ($failedFiles.Count -gt 0) {
    throw "No se pudieron abrir $($failedFiles.Count) modelos: $($failedFiles -join ', ')"
}
