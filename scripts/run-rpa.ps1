param(
    [switch]$AutoAll,
    [switch]$SkipSelenium,
    [string]$CandidateName = "Geovanni_Villagran"
)

$scriptRoot = if ($PSScriptRoot) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
$projectRoot = Split-Path -Parent $scriptRoot

function Write-Section {
    param([string]$Message)
    Write-Host ""
    Write-Host "============================================================"
    Write-Host $Message
    Write-Host "============================================================"
}

function Test-CommandAvailable {
    param([string]$CommandName)
    return $null -ne (Get-Command $CommandName -ErrorAction SilentlyContinue)
}

function Assert-Prerequisites {
    if (-not (Test-CommandAvailable "java")) {
        throw "No se encontro Java en PATH. Instala JDK 21+ y vuelve a intentar."
    }
    if (-not (Test-CommandAvailable "mvn")) {
        throw "No se encontro Maven en PATH. Instala Maven 3.9+ y vuelve a intentar."
    }
}

function Invoke-Maven {
    param(
        [string]$StepName,
        [string[]]$Arguments
    )

    Write-Section $StepName
    Write-Host ("mvn " + ($Arguments -join " "))

    Push-Location $projectRoot
    try {
        & mvn @Arguments
        if ($LASTEXITCODE -ne 0) {
            throw "El paso fallo con codigo de salida ${LASTEXITCODE}: $StepName"
        }
    } finally {
        Pop-Location
    }
}

function Run-UnitTests {
    Invoke-Maven -StepName "Ejecutando unit tests" -Arguments @("clean", "test")
}

function Run-SeleniumTests {
    Invoke-Maven -StepName "Ejecutando Selenium tests" -Arguments @("test", "-Pselenium")
}

function Run-Bot {
    Invoke-Maven -StepName "Ejecutando bot end-to-end" -Arguments @("-q", "exec:java")
}

function Build-SubmissionZip {
    $zipName = "rpa_challenge_{0}.zip" -f $CandidateName
    $zipPath = Join-Path (Split-Path -Parent $projectRoot) $zipName

    Write-Section "Generando ZIP de entrega"
    Push-Location $projectRoot
    try {
        Compress-Archive -Path @("pom.xml", "run-rpa.bat", "run-rpa.cmd", "src", "scripts", "output", "QA_ANALYSIS.md", "B_TESTS_EVIDENCE.md", "README.md") -DestinationPath $zipPath -Force
    } finally {
        Pop-Location
    }

    Write-Host "ZIP generado en: $zipPath"
}

function Run-All {
    Assert-Prerequisites
    Run-UnitTests
    if (-not $SkipSelenium) {
        Run-SeleniumTests
    }
    Run-Bot
    Build-SubmissionZip
    Write-Section "Ejecucion completada"
}

function Show-Menu {
    Clear-Host
    Write-Host "RPA Challenge Console Runner"
    Write-Host "Proyecto: $projectRoot"
    Write-Host ""
    Write-Host "1) Ejecutar unit tests"
    Write-Host "2) Ejecutar Selenium tests"
    Write-Host "3) Ejecutar bot E2E"
    Write-Host "4) Mostrar estado de CSV generados"
    Write-Host "5) Mostrar vista previa de CSV generados"
    Write-Host "6) Abrir carpeta output"
    Write-Host "0) Salir"
}

function Get-RequestedCsvFiles {
    return @(
        (Join-Path $projectRoot "output\users.csv"),
        (Join-Path $projectRoot "output\filtered_users.csv"),
        (Join-Path $projectRoot "output\users_administrador.csv"),
        (Join-Path $projectRoot "output\consolidated_users.csv")
    )
}

function Show-GeneratedCsvStatus {
    Write-Section "Estado de CSV generados"
    foreach ($csvPath in (Get-RequestedCsvFiles)) {
        if (Test-Path $csvPath) {
            $file = Get-Item $csvPath
            Write-Host ("OK  {0} | {1} bytes | {2}" -f $file.Name, $file.Length, $file.LastWriteTime)
        } else {
            Write-Host ("MISS {0}" -f (Split-Path $csvPath -Leaf)) -ForegroundColor Yellow
        }
    }
}

function Show-GeneratedCsvPreview {
    Write-Section "Vista previa CSV generados"
    foreach ($csvPath in (Get-RequestedCsvFiles)) {
        $fileName = Split-Path $csvPath -Leaf
        Write-Host ""
        Write-Host ("Archivo: {0}" -f $fileName)
        if (-not (Test-Path $csvPath)) {
            Write-Host "No existe" -ForegroundColor Yellow
            continue
        }

        Get-Content $csvPath -TotalCount 5 | ForEach-Object { Write-Host $_ }
        $totalLines = (Get-Content $csvPath | Measure-Object -Line).Lines
        Write-Host ("Lineas totales: {0}" -f $totalLines)
    }
}

function Open-OutputFolder {
    $outputPath = Join-Path $projectRoot "output"
    if (-not (Test-Path $outputPath)) {
        New-Item -Path $outputPath -ItemType Directory | Out-Null
    }
    Start-Process explorer.exe $outputPath
}

function Start-Interactive {
    Assert-Prerequisites
    while ($true) {
        Show-Menu
        $option = Read-Host "Selecciona una opcion"

        try {
            switch ($option) {
                "1" { Run-UnitTests }
                "2" { Run-SeleniumTests }
                "3" { Run-Bot }
                "4" { Show-GeneratedCsvStatus }
                "5" { Show-GeneratedCsvPreview }
                "6" { Open-OutputFolder }
                "0" { return }
                default { Write-Host "Opcion invalida" }
            }
        } catch {
            Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
        }

        if ($option -ne "0") {
            Write-Host ""
            Read-Host "Presiona Enter para continuar"
        }
    }
}

if ($AutoAll) {
    Run-All
} else {
    Start-Interactive
}

