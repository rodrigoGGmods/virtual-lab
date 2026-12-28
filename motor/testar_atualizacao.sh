#!/usr/bin/env bash
# Regressão do espaço virtual quando o app original muda no celular (o que a Play Store faz ao atualizar um jogo).
# Uso: testar_atualizacao.sh APP.apk APP-androidTest.apk FIXTURE_v1.apk FIXTURE_v2.apk   (um aparelho no adb)
# ATENÇÃO: desinstala o Virtual GG e a fixture do aparelho ligado, com os dados. Use só em emulador ou aparelho de teste.
set -uo pipefail
ADB="${ADB:-adb}"; APP=$1; TEST=$2; V1=$3; V2=$4; HOST=br.com.virtuallab; GUEST=$HOST.fixture
case "$($ADB get-serialno)" in emulator-*) ;; *) [ "${APARELHO_DE_TESTE:-}" = sim ] || { echo "Defina APARELHO_DE_TESTE=sim para usar um aparelho real (apaga os dados do Virtual GG)."; exit 1; } ;; esac
step() { $ADB shell am instrument -w -e step "$1" $HOST.test/$HOST.CatalogChecks | grep -v -e '^INSTRUMENTATION' -e '^$'; }
fresh() {
    $ADB uninstall $HOST >/dev/null 2>&1; $ADB uninstall $GUEST >/dev/null 2>&1
    $ADB install -g "$APP" >/dev/null; $ADB install -r "$TEST" >/dev/null; $ADB install "$V1" >/dev/null; step add
}
echo "== 1. atualização com o serviço do motor vivo"; fresh; $ADB logcat -c
step update > /tmp/vgg-step.$$ & run=$!
for _ in $(seq 120); do $ADB logcat -d -s SpaceChecks | grep -q "waiting for update" && break; sleep 2; done
$ADB install -r "$V2" >/dev/null; wait $run; cat /tmp/vgg-step.$$; rm -f /tmp/vgg-step.$$; $ADB logcat -c
echo "== 2. atualização com o Virtual GG fechado"; $ADB shell am force-stop $HOST; $ADB install -r "$V2" >/dev/null; step open
echo "== 3. original removido e reinstalado"; $ADB shell am force-stop $HOST; $ADB uninstall $GUEST >/dev/null; step state; $ADB install "$V2" >/dev/null; step open
echo "== 4. processo do jogo fechado pelo sistema"; fresh; step reopen
echo "== 5. registro ilegível (atualização do Android)"; step damage; step open
