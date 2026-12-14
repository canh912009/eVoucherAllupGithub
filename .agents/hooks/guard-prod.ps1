# PreToolUse Hook: Chan lenh nguy hiem va yeu cau xac nhan khi sua file prod/secret
$ErrorActionPreference = "Stop"

try {
    $raw = [Console]::In.ReadToEnd()
    if ([string]::IsNullOrWhiteSpace($raw)) {
        Write-Output '{"decision":"allow"}'
        exit 0
    }

    $data = $raw | ConvertFrom-Json
    $toolName = ""
    if ($null -ne $data.toolCall -and $null -ne $data.toolCall.name) {
        $toolName = [string]$data.toolCall.name
    }

    # 1. Chan cac lenh terminal co nguy co gay mat du lieu / pha production
    if ($toolName -eq "run_command") {
        $cmd = ""
        if ($null -ne $data.toolCall.args -and $null -ne $data.toolCall.args.CommandLine) {
            $cmd = [string]$data.toolCall.args.CommandLine
        }

        if ($cmd -match "(?i)(git\s+push\s+(--force|-f)\b|DROP\s+(TABLE|DATABASE)\b|TRUNCATE\s+TABLE\b|kubectl\s+delete\b|rm\s+-rf\s+[/\\])") {
            @{
                decision = "deny"
                reason   = "Guardrail Hook: Chan lenh nguy hiem. Vui long tu kiem tra va chay thu cong neu thuc su can thiet."
            } | ConvertTo-Json -Compress
            exit 0
        }
    }

    # 2. Yeu cau nguoi dung xac nhan truc tiep (force_ask) khi sua file prod hoac secret
    if ($toolName -in @("edit_file", "write_file")) {
        $targetPath = ""
        if ($null -ne $data.toolCall.args -and $null -ne $data.toolCall.args.Path) {
            $targetPath = [string]$data.toolCall.args.Path
        }

        if ($targetPath -match "(?i)(overlays[\\/]prod[\\/]|[\\/]\.env\.production$|[\\/]sa\.json$|[\\/]ss\.json$)") {
            @{
                decision = "force_ask"
                reason   = "Guardrail Hook: File thuoc cau hinh Production/Secret ($targetPath). Can nguoi dung xac nhan truc tiep."
            } | ConvertTo-Json -Compress
            exit 0
        }
    }

    Write-Output '{"decision":"allow"}'
}
catch {
    # Fail-safe: khong lam vo phien lam viec neu payload ngoai du kien
    Write-Output '{"decision":"allow"}'
}
exit 0
