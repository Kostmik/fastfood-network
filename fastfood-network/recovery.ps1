$ErrorActionPreference = "Stop"
$base = "http://127.0.0.1:8085/api"
function Invoke-FoodCommand([string] $Path) {
    Invoke-RestMethod -Method Post -Uri "$base/$Path"
}
Invoke-FoodCommand 'sync' | Out-Null
$day = (Invoke-RestMethod "$base/state").today
$url = "$base/report?from=$day&to=$day"
$before = Invoke-RestMethod $url
try {
    docker compose stop clickhouse
    if ($LASTEXITCODE) { throw "Cannot stop ClickHouse" }
    $id = Invoke-FoodCommand 'orders'
    foreach ($action in 'edit?code=cola&quantity=1','submit','start','ready?code=cola','complete') {
        Invoke-FoodCommand "orders/$id/$action" | Out-Null
    }
    Start-Sleep -Seconds 6
    $state = Invoke-RestMethod "$base/state"
    if ($state.pending -lt 1 -or $state.orders."$id".stage -ne "COMPLETED") {
        throw "Missing completion or pending event"
    }
    Write-Output "Order $id completed during outage, pending $($state.pending)"
} finally {
    docker compose up -d --wait clickhouse
}
foreach ($attempt in 1..20) {
    Start-Sleep -Seconds 2
    if ((Invoke-RestMethod "$base/state").pending -eq 0) {
        $after = Invoke-RestMethod $url
        if ($after.orders -ne ($before.orders+1) -or $after.amount -ne ($before.amount+110)) {
            throw "Wrong projection after recovery"
        }
        Write-Output "Recovered automatically. Orders $($after.orders), amount $($after.amount)"
        return
    }
}
throw "Delivery timeout"
