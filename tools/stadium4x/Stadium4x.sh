#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if ! python3 -c 'import sys; sys.exit(sys.version_info < (3, 11))'; then
    echo "Python 3.11 or newer is required." >&2
    exit 1
fi
if ! python3 -c 'from PIL import Image' 2>/dev/null; then
    if [ -d "$root/vendor" ] && [ "$(python3 -c 'import platform,sys; print(sys.implementation.cache_tag, platform.machine())')" = 'cpython-313 x86_64' ]; then
        export PYTHONPATH="$root/vendor${PYTHONPATH:+:$PYTHONPATH}"
    fi
    if ! python3 -c 'from PIL import Image' 2>/dev/null; then
        echo 'Install Pillow first. Debian/Ubuntu: sudo apt install python3-pil' >&2
        exit 1
    fi
fi
exec python3 "$root/builder.py" "$@"
