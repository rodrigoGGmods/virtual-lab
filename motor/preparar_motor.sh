#!/usr/bin/env bash
# Compila o motor do espaço virtual (NewBlackbox + patch do RME) e copia as bibliotecas para app/libs.
# O código de terceiros fica em ~/.cache/virtual-lab/motor, fora das fontes do Virtual Lab. Veja motor/LEIAME.md.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
PROJECT="$(cd "$HERE/.." && pwd)"
REPO=https://github.com/LamPPKK/NewBlackbox
COMMIT=6e6d90137213148af5a19df3f3ffd60cbf2700f3
# ndk-build rejects paths with spaces ("Virtual Lab"), so the third-party tree lives in the user cache.
SRC="${VIRTUAL_LAB_MOTOR_DIR:-${XDG_CACHE_HOME:-$HOME/.cache}/virtual-lab/motor/NewBlackbox}"
LIBS="$PROJECT/app/libs"

is21() { [ -x "$1/bin/java" ] && "$1/bin/java" -version 2>&1 | grep -q 'version "21'; }
JDK=""
for c in "${JAVA_HOME_21:-}" "${JAVA_HOME:-}" /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk; do
    if [ -n "$c" ] && is21 "$c"; then JDK="$c"; break; fi
done
[ -n "$JDK" ] || { echo "Precisa do JDK 21 (defina JAVA_HOME_21=...)."; exit 1; }

# Some shells export GIT_CONFIG_* without values; git refuses to run with them.
GIT=(env -u GIT_CONFIG_COUNT -u GIT_CONFIG_KEY_0 -u GIT_CONFIG_VALUE_0 git)
mkdir -p "$(dirname "$SRC")"
[ -d "$SRC/.git" ] || "${GIT[@]}" clone -q "$REPO" "$SRC"
cd "$SRC"
"${GIT[@]}" fetch -q origin "$COMMIT" 2>/dev/null || true
"${GIT[@]}" checkout -q --force "$COMMIT"
"${GIT[@]}" clean -qfdx -e local.properties -e .gradle -e build -e '*/build'
"${GIT[@]}" apply --whitespace=nowarn "$HERE/newblackbox_rme.patch"
# Virtual GG: apps survive updates and service restarts; failed launches end instead of hanging. See LEIAME.md.
"${GIT[@]}" apply --whitespace=nowarn "$HERE/virtualgg_estabilidade.patch"
# Virtual GG: foreground-service fix so guest apps (e.g. Real City) are not killed ~30 s after a
# service start: the proxy's startForeground() reaches the real system, on a channel that exists.
"${GIT[@]}" apply --whitespace=nowarn "$HERE/proxyservice_foreground.patch"
# The proxy screens, services and providers are only for our own UID. Exported, any app on the phone could make them open
# private screens of the Virtual GG. Android itself (jobs, PendingIntents) reaches them without it.
sed -i 's/android:exported="true"/android:exported="false"/' Bcore/src/main/AndroidManifest.xml
if grep -q 'android:exported="true"' Bcore/src/main/AndroidManifest.xml; then echo "Sobrou componente exportado no motor."; exit 1; fi
# The library is consumed by reflection-heavy code: keep class and member names intact.
sed -i 's/minifyEnabled true/minifyEnabled false/' Bcore/build.gradle
grep -q 'minifyEnabled false' Bcore/build.gradle
# The Virtual Lab app builds with JDK 17 (class file 61); emit Java 17 bytecode instead of 21.
sed -i 's/JavaVersion.VERSION_21/JavaVersion.VERSION_17/g' Bcore/build.gradle

SDK="$(grep '^sdk.dir=' "$PROJECT/local.properties" | cut -d= -f2-)"
echo "sdk.dir=$SDK" > local.properties
JAVA_HOME="$JDK" ./gradlew --no-daemon -q :Bcore:assembleRelease :black-reflection:jar

mkdir -p "$LIBS"
cp Bcore/build/outputs/aar/Bcore-release.aar "$LIBS/motor-bcore.aar"
cp black-reflection/build/libs/black-reflection.jar "$LIBS/motor-black-reflection.jar"
( cd "$LIBS" && sha256sum motor-bcore.aar motor-black-reflection.jar > motor.sha256 )
echo "OK: $LIBS/motor-bcore.aar e motor-black-reflection.jar (commit $COMMIT + newblackbox_rme.patch + virtualgg_estabilidade.patch + proxyservice_foreground.patch)"
