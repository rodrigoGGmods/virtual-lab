# Continuar a 0.23.0 no PC

Escrito em 02/01/2027. Branch `claude/estabilidade-0.19.0`. Versão 0.23.0, versionCode 27, **sem Release**.

## Regras
- Não publicar Release, tag nem mudança na `main` sem ordem do usuário: o aviso de atualização chega a todos.
- No celular, só `adb install -r`. Nunca desinstalar nem limpar dados. Nunca rodar `motor/testar_*.sh` nele: apagam tudo.
- APK final com `./gradlew` e a chave original (SHA-256 do certificado começa com `871a1f90`). `local-signing` não entra em commit.
- Não contornar licença do Google Play, Play Integrity nem anti-cheat.

## Pronto
- Motor: ver "Na 0.23.0" em `motor/LEIAME.md`. Os `.aar` de `app/libs` já estão gerados; não é preciso recompilar o motor.
- Cartão "fechou sozinho" e relatório com o motivo: `GuestExits`, `ExitPolicy`, `Tombstone`, `ErrorReport`.
- OBB: `ObbFiles`, `RestartActivity`, cartão em `VirtualSpacePanel`. Telas em `DESIGN.md`, seção 0.23.0.
- Resultados por versão do Android: fim de `documentacao/TESTES.md`.

## Falta, nesta ordem
1. Gerar o APK, conferir a assinatura e a versão, instalar por cima no celular.
2. Conferir se os apps e dados do espaço continuam lá e se o GameGuardian e um jogo que já funcionava ainda abrem.
3. Android 16 real: abrir um jogo com anúncios (WebView). No emulador o app de teste caiu (SIGTRAP no Chromium), sem conclusão. Se cair, guardar `adb logcat -b crash -d`.
4. Warface e Gangstar Vegas: com o jogo instalado e aberto uma vez no celular, ver `adb shell pm list packages`, `adb shell pm path PACOTE` e `adb shell ls -la /sdcard/Android/obb/PACOTE`. Sem OBB nessa pasta, o jogo usa outra entrega e a cópia não resolve. Depois testar pelo cartão "Permitir acesso".
5. Tela real "instalar apps desconhecidos" e a reabertura única do app ao voltar dela.
6. Repetir `motor/testar_motor.sh` em emulador Android 14 e 16. Use `settings put global hide_error_dialogs 1` e adb sem root.
7. Ainda não testados: fonte 1,5, TalkBack, hindi.
8. Pendente de antes: o que dispara o aviso "não optimizada" do GameGuardian, sem modificar o GameGuardian.

Off The Road 2 (`com.dogbytegames.otrnext`): causa desconhecida. Precisa do relatório do testador feito com a 0.23.0.
