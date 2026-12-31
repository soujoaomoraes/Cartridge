# Cartridge: barra de progresso do CI (GitHub Actions) no terminal do VS Code.
# O GitHub não diz quanto falta; a barra estima pelo tempo das últimas rodadas que compilaram.
# Uso:  pwsh scripts/ci-progresso.ps1            (a rodada mais recente do Checkstyle)
#       pwsh scripts/ci-progresso.ps1 -Branch x  (a mais recente de um branch)
#       pwsh scripts/ci-progresso.ps1 -Workflow publish.yml
# Precisa do GitHub CLI (gh) logado. Ver docs/arquitetura/ci.md.
param(
    [string]$Workflow = 'checkstyle.yml',
    [string]$Branch = ''
)

$repo = 'soujoaomoraes/Cartridge'

function Get-Duracao($run) {
    ([datetime]$run.updatedAt - [datetime]$run.startedAt).TotalSeconds
}

# Estimativa: mediana das últimas rodadas com sucesso que compilaram (mais de 2 minutos).
$antigas = gh run list -R $repo -w $Workflow -s success -L 30 --json startedAt,updatedAt | ConvertFrom-Json
$tempos = @($antigas | ForEach-Object { Get-Duracao $_ } | Where-Object { $_ -gt 120 } | Sort-Object)
$estimativa = if ($tempos.Count -gt 0) { $tempos[[int][math]::Floor($tempos.Count / 2)] } else { 420 }

$filtro = @('-R', $repo, '-w', $Workflow, '-L', '1', '--json', 'databaseId,status,conclusion,startedAt,displayTitle,headBranch,url')
if ($Branch) { $filtro += @('-b', $Branch) }
$run = (gh run list @filtro | ConvertFrom-Json)[0]
if (-not $run) { Write-Host 'Nenhuma rodada encontrada.'; exit 1 }

Write-Host "Rodada: $($run.displayTitle) ($($run.headBranch))"
Write-Host "Link:   $($run.url)"
Write-Host ("Estimativa: {0:mm\:ss} (mediana das últimas que compilaram)" -f [timespan]::FromSeconds($estimativa))

$etapa = ''
$ultimaConsulta = [datetime]::MinValue
while ($true) {
    if (([datetime]::Now - $ultimaConsulta).TotalSeconds -ge 10) {
        $info = gh run view $run.databaseId -R $repo --json status,conclusion,startedAt,jobs | ConvertFrom-Json
        $ultimaConsulta = [datetime]::Now
        $passo = $info.jobs | ForEach-Object { $_.steps } | Where-Object { $_.status -eq 'in_progress' } | Select-Object -First 1
        $etapa = if ($passo) { $passo.name } elseif ($info.status -eq 'queued') { 'na fila, esperando uma máquina do GitHub' } else { $info.status }
        if ($info.status -eq 'completed') { break }
    }
    $decorrido = if ($info.startedAt) { ([datetime]::UtcNow - ([datetime]$info.startedAt).ToUniversalTime()).TotalSeconds } else { 0 }
    $pct = [math]::Min(99, [int](100 * $decorrido / $estimativa))
    $falta = [math]::Max(0, $estimativa - $decorrido)
    Write-Progress -Activity "CI do Cartridge: $($run.displayTitle)" `
        -Status ("{0}%  |  {1:mm\:ss} de ~{2:mm\:ss}  |  {3}" -f $pct, [timespan]::FromSeconds($decorrido), [timespan]::FromSeconds($estimativa), $etapa) `
        -PercentComplete $pct -SecondsRemaining ([int]$falta)
    Start-Sleep -Seconds 1
}

Write-Progress -Activity 'CI do Cartridge' -Completed
$total = ([datetime]::UtcNow - ([datetime]$info.startedAt).ToUniversalTime())
$cor = if ($info.conclusion -eq 'success') { 'Green' } else { 'Red' }
Write-Host ("Terminou: {0} em {1:mm\:ss}" -f $info.conclusion, $total) -ForegroundColor $cor
[console]::Beep(880, 300)
