# Stop Hook: Nhac AI kiem chung build/test khi co thay doi source code Java/TS/JS
$ErrorActionPreference = "Stop"

try {
    $raw = [Console]::In.ReadToEnd()
    if ([string]::IsNullOrWhiteSpace($raw)) {
        Write-Output '{"decision":"allow"}'
        exit 0
    }

    $data = $raw | ConvertFrom-Json

    # Tranh vong lap vo han: chi kiem tra o lan ket thuc binh thuong dau tien
    if ($data.continuationActive -eq $true -or $data.terminationReason -ne "NO_TOOL_CALL") {
        Write-Output '{"decision":"allow"}'
        exit 0
    }

    $cwd = [string]$data.cwd
    if ([string]::IsNullOrWhiteSpace($cwd) -or -not (Test-Path $cwd)) {
        Write-Output '{"decision":"allow"}'
        exit 0
    }

    $changed = git -C $cwd status --porcelain 2>$null
    $codeChanges = @($changed | Where-Object { $_ -match "\.(java|ts|tsx|js|jsx)$" })

    if ($codeChanges.Count -gt 0) {
        @{
            decision = "continue"
            reason   = "Stop Hook: Phat hien $($codeChanges.Count) file source code (.java/.ts/.tsx/.js) dang thay doi. Hay xac nhan ban da chay build/test phu hop (mvnw/yarn/npm) hoac neu ro ly do moi truong khong the chay truoc khi ket thuc."
        } | ConvertTo-Json -Compress
        exit 0
    }

    Write-Output '{"decision":"allow"}'
}
catch {
    Write-Output '{"decision":"allow"}'
}
exit 0
