param([string]$Repo='Sharmapank-j/tenda-launcher')
$ErrorActionPreference='Stop'
Set-Location (Join-Path $PSScriptRoot '..')
function Check { if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE)" } }
if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Install Git first: winget install --id Git.Git -e' }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Install GitHub CLI first: winget install --id GitHub.cli -e; then reopen PowerShell.' }
# No credentials are stored in the project. GitHub CLI uses the authenticated user's credential store.
gh auth status --hostname github.com; if ($LASTEXITCODE -ne 0) { gh auth login --hostname github.com --git-protocol https --web; Check }
$login=(gh api user --jq '.login'); Check
if ($Repo.Split('/')[0] -ine $login) { throw "Authenticated as $login, not the requested owner." }
if (Test-Path .git) { throw 'Existing Git repository detected. Inspect its history/remotes and publish manually; nothing overwritten.' }
# Refuse to accidentally modify an existing remote. The create operation itself also refuses collisions.
git init -b main; Check
git add --all; Check
git diff --cached --stat; Check
git commit -m 'Initialize Tenda Android and Rust developer preview'; Check
gh auth setup-git --hostname github.com; Check
gh repo create $Repo --public --source=. --remote=origin --push --description 'Offline-first modular Android launcher with a portable Rust core (developer preview).'; Check
gh repo view $Repo --json url,visibility,defaultBranchRef; Check
