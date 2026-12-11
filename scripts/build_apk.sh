#!/data/data/com.termux/files/usr/bin/bash
# Compatibility entry point. The complete build is rooted at the workspace.
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
exec bash "$SCRIPT_DIR/../build.sh"
