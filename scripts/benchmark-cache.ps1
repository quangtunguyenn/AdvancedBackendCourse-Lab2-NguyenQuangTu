param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('No cache', 'Caffeine cache')]
    [string]$Mode,

    [string]$Url = 'http://localhost:8080/api/v1/books/search-by-title?title=Test&page=0&size=20',

    [int]$Workers = 20,

    [int]$RequestsPerWorker = 5,

    [string]$SqlLogPath,

    [string]$CsvPath = '.\cache-benchmark.csv'
)

$ErrorActionPreference = 'Stop'

if ($Workers -lt 1 -or $RequestsPerWorker -lt 1) {
    throw 'Workers and RequestsPerWorker must both be positive.'
}

$initialLogLines = 0
if ($SqlLogPath) {
    if (-not (Test-Path -LiteralPath $SqlLogPath)) {
        throw "SQL log not found: $SqlLogPath"
    }

    $initialLogLines = (Get-Content -LiteralPath $SqlLogPath).Count
}

$benchmarkSource = @'
using System;
using System.Collections.Concurrent;
using System.Diagnostics;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Threading.Tasks;

public static class LibraryCacheBenchmark
{
    public static double[] Run(string url, int workers, int requestsPerWorker)
    {
        ServicePointManager.DefaultConnectionLimit = 100;
        var latencies = new ConcurrentBag<double>();

        using (var client = new HttpClient())
        {
            client.Timeout = TimeSpan.FromSeconds(60);
            var total = Stopwatch.StartNew();

            Parallel.For(0, workers, worker =>
            {
                for (var i = 0; i < requestsPerWorker; i++)
                {
                    var timer = Stopwatch.StartNew();
                    using (var response = client.GetAsync(url).GetAwaiter().GetResult())
                    {
                        response.EnsureSuccessStatusCode();
                        response.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult();
                    }
                    timer.Stop();
                    latencies.Add(timer.Elapsed.TotalMilliseconds);
                }
            });

            total.Stop();
            var values = latencies.ToArray();
            var result = new double[values.Length + 1];
            result[0] = total.Elapsed.TotalSeconds;
            Array.Copy(values, 0, result, 1, values.Length);
            return result;
        }
    }
}
'@

Add-Type -TypeDefinition $benchmarkSource -ReferencedAssemblies 'System.Net.Http.dll'

try {
    Invoke-WebRequest -Uri $Url -TimeoutSec 60 -UseBasicParsing | Out-Null
}
catch {
    throw "Warm-up request failed for '$Url': $($_.Exception.Message)"
}

$result = [LibraryCacheBenchmark]::Run($Url, $Workers, $RequestsPerWorker)
$latencies = @($result | Select-Object -Skip 1 | Sort-Object)
$requestCount = $latencies.Count
$middle = [int][math]::Floor($requestCount / 2)

if ($requestCount % 2 -eq 0) {
    $medianMs = ($latencies[$middle - 1] + $latencies[$middle]) / 2
}
else {
    $medianMs = $latencies[$middle]
}

$meanMs = ($latencies | Measure-Object -Average).Average
$throughput = $requestCount / $result[0]
$sqlStatements = 'Not measured'

if ($SqlLogPath) {
    $logLines = @(Get-Content -LiteralPath $SqlLogPath)
    $newLogLines = @($logLines | Select-Object -Skip $initialLogLines)
    $sqlStatements = @($newLogLines | Where-Object { $_ -match '^\s*Hibernate:' }).Count
}

$row = [PSCustomObject]@{
    Mode                 = $Mode
    Requests             = $requestCount
    Workers              = $Workers
    MeanResponseMs       = [math]::Round($meanMs, 2)
    MedianResponseMs     = [math]::Round($medianMs, 2)
    ThroughputRequestsS  = [math]::Round($throughput, 2)
    HibernateStatements = $sqlStatements
}

$row | Format-Table -AutoSize
$row | Export-Csv -LiteralPath $CsvPath -NoTypeInformation -Append
Write-Output "Results appended to: $((Resolve-Path -LiteralPath $CsvPath).Path)"
