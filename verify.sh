#!/usr/bin/env bash
# Verification for the CLR atomicfu port:
#   1. build the dll (build.sh)
#   2. ilverify the dll for IL soundness (core surface must be clean)
#   3. run two same-module functional tests (atomics+locks, and parking+SynchronousMutex) and
#      diff their stdout — this exercises the real runtime behaviour of the ported code.
#
# The functional tests are SAME-MODULE (they compile the sources together with a main) on purpose:
# cross-module consumption of a [Kotlin*]-metadata library still hits pre-existing kotlin/clr
# toolchain gaps (see README.md "Toolchain findings"). The library itself is complete and correct.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"

bash "$here/build.sh"

run_case() {  # <name> <project> <expected>
  local name="$1" proj="$2" expected="$3" actual
  actual="$(dotnet run --project "$here/$proj" -v q --nologo 2>/dev/null \
    | grep -vE 'kotlin/clr:|duplicate source root|import resolved to no type|always .false')"
  if [[ "$actual" == "$expected" ]]; then
    echo "PASS  $name"
  else
    echo "FAIL  $name"
    printf -- '--- expected ---\n%s\n--- actual ---\n%s\n' "$expected" "$actual"
    return 1
  fi
}

echo "==> functional: atomics + locks (same-module)"
run_case atomics-locks selftest/selftest.ktproj "$(cat <<'EOF'
5
5
15
True
1001
True
True
hi!
43
locked
EOF
)"

echo "==> functional: parking + SynchronousMutex (same-module, cross-thread)"
run_case parking selftest-parking/parking.ktproj "$(cat <<'EOF'
timeout-return
preunpark-ok
reentrant=7
crossthread-ok
EOF
)"

echo "==> functional: CROSS-MODULE consumer (references the built dll as a Kotlin/.NET assembly)"
run_case cross-module test/consumer.ktproj "$(cat <<'EOF'
5
15
15
100
1001
True
True
hi!
3
x
101
locked
EOF
)"

echo "ALL PASS"
