#!/usr/bin/env bash
# Build kotlinx-atomicfu for the CLR as a real MPP library via the DotKt.Sdk.Mpp SDK.
# Output: dist/dotktx.atomicfu.dll (dll only; no klib).
#
# The project is Sdk-based (src/dotktx.atomicfu.ktproj, Sdk="DotKt.Sdk.Mpp"); SDK versions are pinned
# in ./global.json and the local package feed is ./NuGet.config. `dotnet build` restores + builds.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"

echo "==> building dotktx.atomicfu.dll (MPP via DotKt.Sdk.Mpp)"
dotnet build "$here/src/dotktx.atomicfu.ktproj" -c Release -v q --nologo

mkdir -p "$here/dist"
cp "$here"/src/bin/Release/net10.0/dotktx.atomicfu.dll "$here/dist/"
echo "built: $here/dist/dotktx.atomicfu.dll"
