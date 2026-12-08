param([ValidateSet('Build','Start','Stop')][string]$Action = 'Start')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

function Ejecutar($Programa, [string[]]$Argumentos) {
    & $Programa @Argumentos
    if ($LASTEXITCODE -ne 0) { throw "Falló $Programa ($LASTEXITCODE)." }
}

$estado = Join-Path $PSScriptRoot 'backend/target/backend.pid'
if ($Action -eq 'Stop') {
    if (Test-Path $estado) {
        $proceso = Get-CimInstance Win32_Process -Filter "ProcessId=$(Get-Content $estado)"
        if ($proceso.CommandLine -like "*$PSScriptRoot*backend*jar*") { Stop-Process -Id $proceso.ProcessId }
        Remove-Item -LiteralPath $estado
    }
    Ejecutar docker @('compose','stop','mysql')
    return
}

foreach ($tool in 'java','mvn.cmd','npm.cmd','docker') { Get-Command $tool -ErrorAction Stop | Out-Null }
if (-not (Test-Path .env)) {
    $contenido = (Get-Content -Raw .env.example).Replace('cambiar_clave_local',[guid]::NewGuid().ToString('N'))
    $contenido = $contenido.Replace('cambiar_clave_root_local',[guid]::NewGuid().ToString('N'))
    Set-Content .env $contenido
}
Get-Content .env | ForEach-Object {
    if ($_ -match '^([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
Push-Location frontend
try {
    Ejecutar npm.cmd @('ci','--no-audit','--no-fund')
    Ejecutar npm.cmd @('run','build')
} finally { Pop-Location }
Ejecutar mvn.cmd @('-B','-ntp','-f','backend/pom.xml','package')
Ejecutar mvn.cmd @('-B','-ntp','package')
if ($Action -eq 'Build') { return }

if (-not $env:WILDFLY_HOME) { throw 'Define WILDFLY_HOME con la instalación WildFly EE 10.' }
Ejecutar docker @('compose','up','-d','--wait','mysql')
$port = if ($env:SERVER_PORT) { $env:SERVER_PORT } else { '8585' }
$env:LAPSUS_API = "http://localhost:$port"
$env:SPRING_WEB_RESOURCES_STATIC_LOCATIONS = 'file:./frontend/dist/lapsus/browser/'
$jar = Join-Path $PSScriptRoot 'backend/target/lapsusutp-backend-1.0-SNAPSHOT.jar'
if (-not (Test-NetConnection localhost -Port $port -InformationLevel Quiet)) {
    $runtime = Join-Path $PSScriptRoot "backend/target/lapsusutp-runtime.jar"
    Copy-Item -LiteralPath $jar -Destination $runtime -Force
    $jar = $runtime
    $proceso = Start-Process java -ArgumentList "-jar `"$jar`"" -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -PassThru
    Set-Content $estado $proceso.Id
}
$destino = Join-Path $env:WILDFLY_HOME 'standalone/deployments'
Copy-Item target/lapsusutp.war $destino
if (-not (Test-NetConnection localhost -Port 8080 -InformationLevel Quiet)) {
    Start-Process (Join-Path $env:WILDFLY_HOME 'bin/standalone.bat') -WindowStyle Hidden
}
function EsperarHttp($Url) {
    $limite = (Get-Date).AddSeconds(90)
    do {
        try {
            $null = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3
            return
        } catch {
            Start-Sleep -Seconds 2
        }
    } while ((Get-Date) -lt $limite)
    throw "El servicio no respondió en $Url."
}
EsperarHttp "http://localhost:$port/api/v1/auth/csrf"
EsperarHttp 'http://localhost:8080/lapsusutp/acceso.jsp'
Write-Host "Angular y API: http://localhost:$port"
Write-Host 'Módulo académico: http://localhost:8080/lapsusutp/acceso.jsp'
