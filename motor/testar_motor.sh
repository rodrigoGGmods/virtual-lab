#!/usr/bin/env bash
# Confere, de dentro do espaço virtual, o que os jogos pedem ao motor: internet, retornos (PendingIntent), tarefas
# agendadas, loja, 32/64 bits e o relatório de erro. Uso: testar_motor.sh APP.apk APP-androidTest.apk MOTORFIXTURE.apk
# ATENÇÃO: desinstala o Virtual GG do aparelho ligado, com os dados. Use só em emulador ou aparelho de teste.
set -uo pipefail
ADB="${ADB:-adb}"; HOST=br.com.virtuallab
case "$($ADB get-serialno)" in emulator-*) ;; *) [ "${APARELHO_DE_TESTE:-}" = sim ] || { echo "Defina APARELHO_DE_TESTE=sim para usar um aparelho real (apaga os dados do Virtual GG)."; exit 1; } ;; esac
$ADB uninstall $HOST >/dev/null 2>&1
for apk in "$@"; do $ADB install -r -g "$apk" >/dev/null || { echo "Não instalou: $apk"; exit 1; }; done
result=0
for step in engine crash; do
    text="$($ADB shell am instrument -w -e step $step $HOST.test/$HOST.CatalogChecks | grep -v -e '^INSTRUMENTATION' -e '^$')"
    echo "$text"; echo "$text" | grep -q "^$step: PASSED" || result=1
done
# Outro app do celular (aqui, o shell) não pode abrir as telas internas do motor.
outside="$($ADB shell am start -n "$HOST/top.niunaijun.blackbox.proxy.ProxyActivity\\\$P0" 2>&1)"
if grep -q "Permission Denial" <<< "$outside"; then echo "ok   telas internas fechadas para outros apps"
else echo "FAIL telas internas abertas para outros apps"; result=1; fi
exit $result
