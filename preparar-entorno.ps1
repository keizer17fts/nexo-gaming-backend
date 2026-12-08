# Ejecutar con punto: . .\preparar-entorno.ps1
$ErrorActionPreference = 'Stop'
$archivo = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path $archivo)) { Copy-Item (Join-Path $PSScriptRoot '.env.example') $archivo }
foreach ($linea in Get-Content $archivo) {
  if ($linea -match '^([A-Za-z_][A-Za-z_0-9]*)=(.*)$') {
    [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim().Trim('"'), 'Process')
  }
}
if ([string]::IsNullOrWhiteSpace($env:NEXO_JWT_SECRET)) {
  $bytes = New-Object byte[] 32
  $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($bytes); $rng.Dispose()
  $env:NEXO_JWT_SECRET = [Convert]::ToBase64String($bytes)
  $contenido = Get-Content $archivo | Where-Object { $_ -notmatch '^NEXO_JWT_SECRET=' }
  @($contenido; "NEXO_JWT_SECRET=$env:NEXO_JWT_SECRET") | Set-Content $archivo -Encoding UTF8
}
if ($env:JAVA_HOME) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
Write-Host 'Entorno Nexo cargado. Verifica el JDK con mvn -version.'
