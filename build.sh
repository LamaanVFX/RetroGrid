#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set to Java 25 JDK used with OneClient}"
: "${RETROGRID_CP:?Set to Minecraft 1.8.9 Gen2, Fabric Loader, Mixin, Celeritas and LWJGL jars}"
mkdir -p build/out
rm -rf build/classes
mkdir -p build/classes
if [[ -n "${ECJ_JAR:-}" ]]; then
    compiler=("$JAVA_HOME/bin/java" -jar "$ECJ_JAR" -21)
else
    compiler=("$JAVA_HOME/bin/javac" --release 21)
fi
"${compiler[@]}" -proc:none -cp "$RETROGRID_CP" -d build/classes $(find src/main/java -name '*.java' | sort)
cp -R src/main/resources/. build/classes/
python3 - <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZipInfo
path=Path("build/classes")
with ZipFile("build/out/RetroGrid-1.1.5+1.8.9-ornithe.jar","w") as z:
 for f in sorted(path.rglob("*")):
    if f.is_file():
        info=ZipInfo(f.relative_to(path).as_posix())
        info.compress_type=ZIP_DEFLATED
        z.writestr(info,f.read_bytes())
PY
