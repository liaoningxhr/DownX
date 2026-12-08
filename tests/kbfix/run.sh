#!/bin/sh
# 键盘遮挡补偿算法验证台（纯 Java，无 Android 依赖）
set -e
ROOT="F:/DownX-Studio/toolchain/jdk/bin"
"$ROOT/javac" -encoding UTF-8 -d "$(dirname "$0")/out" "$(dirname "$0")/KBFix.java"
"$ROOT/java" -Dfile.encoding=UTF-8 -cp "$(dirname "$0")/out" KBFix
