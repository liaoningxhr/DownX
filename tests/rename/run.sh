#!/bin/sh
# 重命名规则验证台：跑真实源码 RenameRules + PhotoNaming + Namer + HistoryStore.Entry
set -e
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SRC="$ROOT/app/app/src/main/java/com/downx/app"
OUT="$ROOT/tests/rename/out"
mkdir -p "$OUT"

JAVAC="$ROOT/toolchain/jdk/bin/javac"
JAVA="$ROOT/toolchain/jdk/bin/java"
[ -x "$JAVAC" ] || JAVAC=javac
[ -x "$JAVA" ] || JAVA=java

"$JAVAC" -encoding UTF-8 -nowarn -d "$OUT" \
    "$SRC/RenameRules.java" \
    "$SRC/PhotoNaming.java" \
    "$ROOT/tests/rename/RenameTest.java"

"$JAVA" -Dfile.encoding=UTF-8 -cp "$OUT" com.downx.app.RenameTest
