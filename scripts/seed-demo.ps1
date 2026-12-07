# Fills an empty ShareWise database.
# It goes through the REST API of the backend (like a real user), so balances,
# notifications and the activity log are computed normally.
#
# Usage (backend running, e.g. with docker compose up), from the repository root:
#   powershell -ExecutionPolicy Bypass -File .\scripts\seed-demo.ps1
#
# Result:
#   - accounts Sarah, Chloe and Ben (password: $Password below)
#   - group "Trip Milan" (EUR): Sarah (admin), Chloe (joined with an invitation link),
#     Ben as a GUEST without account -> in the demo, Sarah invites Ben and he takes over his place
#   - 3 expenses in Trip Milan, so that Ben and Chloe owe money to Sarah
#   - group "Flat Hannover" (EUR) with Sarah and Chloe and one expense

param([string]$BackendUrl = "http://localhost:8080")

$ErrorActionPreference = "Stop"
$Password = "ShareWise2026"

function Invoke-Api([string]$Method, [string]$Path, [string]$Token, $Body) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Method = $Method; Uri = "$BackendUrl$Path"; Headers = $headers; ContentType = "application/json; charset=utf-8" }
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 8
        $params["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
    }
    return Invoke-RestMethod @params
}

# Creates the account, or logs in if it already exists. Returns the session token.
function Get-Session([string]$Email, [string]$Name) {
    try {
        $session = Invoke-Api POST "/auth/register" $null @{ email = $Email; displayName = $Name; password = $Password }
        Write-Host "  account created: $Name <$Email>"
    } catch {
        $session = Invoke-Api POST "/auth/login" $null @{ email = $Email; password = $Password }
        Write-Host "  account already there, logged in: $Name <$Email>"
    }
    return $session.token
}

function Add-Expense($Token, $GroupId, [string]$Description, [decimal]$Amount, [string]$Date, [string]$PayerId, [string[]]$ParticipantIds) {
    $participants = @($ParticipantIds | ForEach-Object { @{ memberId = $_; value = $null } })
    $body = @{
        description  = $Description
        amount       = $Amount
        currency     = "EUR"
        date         = $Date
        payments     = @(@{ memberId = $PayerId; amount = $Amount })
        splitMethod  = "EQUAL"
        participants = $participants
    }
    Invoke-Api POST "/groups/$GroupId/expenses" $Token $body | Out-Null
    Write-Host "  expense: $Description ($Amount EUR)"
}

Write-Host "Checking the backend at $BackendUrl ..."
Invoke-RestMethod "$BackendUrl/api/health" | Out-Null

Write-Host "Accounts"
$sarah = Get-Session "sarah@sharewise.demo" "Sarah"
$chloe = Get-Session "chloe@sharewise.demo" "Chloe"
$null  = Get-Session "ben@sharewise.demo" "Ben"

$existing = @(Invoke-Api GET "/groups" $sarah $null) | Where-Object { $_.name -eq "Trip Milan" }
if ($existing) {
    Write-Host "The group 'Trip Milan' already exists: nothing to do."
    Write-Host "To start again from an empty database: docker compose down -v, then docker compose up"
    exit 0
}

Write-Host "Group Trip Milan"
$trip = Invoke-Api POST "/groups" $sarah @{ name = "Trip Milan"; currency = "EUR" }
$sarahId = $trip.myMemberId

# Chloe joins with an invitation link, like a real user
$link = Invoke-Api POST "/groups/$($trip.id)/invitations" $sarah @{ memberId = $null }
$joined = Invoke-Api POST "/invitations/$($link.code)/accept" $chloe $null
$chloeId = $joined.myMemberId
Write-Host "  Chloe joined with an invitation link"

# Ben is only a guest for now: he takes over this place during the demo
$benGuest = Invoke-Api POST "/groups/$($trip.id)/members" $sarah @{ displayName = "Ben" }
$benId = $benGuest.id
Write-Host "  Ben added as a guest (no account linked yet)"

$everyone = @($sarahId, $chloeId, $benId)
Add-Expense $sarah  $trip.id "Train Hannover - Milan"       180.00 "2026-12-02" $chloeId $everyone
Add-Expense $sarah  $trip.id "Hotel Milano Centrale (2 nights)" 360.00 "2026-12-03" $sarahId $everyone
Add-Expense $sarah  $trip.id "Duomo tickets"                 45.00 "2026-12-04" $sarahId $everyone

Write-Host "Group Flat Hannover"
$flat = Invoke-Api POST "/groups" $sarah @{ name = "Flat Hannover"; currency = "EUR" }
$flatLink = Invoke-Api POST "/groups/$($flat.id)/invitations" $sarah @{ memberId = $null }
$flatJoined = Invoke-Api POST "/invitations/$($flatLink.code)/accept" $chloe $null
Add-Expense $chloe $flat.id "Groceries" 64.80 "2026-12-05" $flatJoined.myMemberId @($flat.myMemberId, $flatJoined.myMemberId)

Write-Host ""
Write-Host "Done. Open http://localhost:3000 and log in with:"
Write-Host "  sarah@sharewise.demo / $Password   (normal window)"
Write-Host "  ben@sharewise.demo   / $Password   (private window)"
Write-Host "  chloe@sharewise.demo / $Password"
Write-Host "Expected balances in Trip Milan: Sarah +210.00, Chloe -15.00, Ben -195.00"
