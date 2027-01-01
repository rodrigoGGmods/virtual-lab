# Motor do espaço virtual

O Virtual Lab executa apps convidados (GameGuardian e o jogo) dentro do próprio processo do Virtual Lab, com o mesmo UID. É isso que permite ao GameGuardian ler a memória do jogo sem root. O motor que faz isso não é código do Virtual Lab: é o NewBlackbox com o patch do projeto RME.

## Origem

| Item | Valor |
|---|---|
| Repositório | https://github.com/LamPPKK/NewBlackbox |
| Commit fixo | `6e6d90137213148af5a19df3f3ffd60cbf2700f3` |
| Licença | Apache License 2.0 (`Copyright 2022 BlackBox`) |
| Patch | `motor/newblackbox_rme.patch`, copiado de `agent/virtual_env/newblackbox_rme.patch` do projeto RME (sha256 `0f1071b5…5f14`) |
| Saídas | `app/libs/motor-bcore.aar` e `app/libs/motor-black-reflection.jar`; sha256 em `app/libs/motor.sha256` |

O README do NewBlackbox credita VirtualApp e VirtualAPK como base, Dobby e xDL como hooks nativos e BlackReflection e FreeReflection para reflexão. A origem exata de cada trecho herdado não foi auditada. Esse risco de procedência vale para qualquer distribuição além de testes.

## O que o patch muda

- Desliga o envio de logcat e de dados do aparelho para o Telegram (`logs-sender-api.vercel.app`). `LogSender.send` sai antes de enviar e `getLogSenderChatId` devolve `null`. O Virtual Lab também devolve `null` em `VirtualLabApplication`.
- Remove o ocultamento de root e o código anti-detecção. O Virtual Lab não esconde root e não contorna anti-cheat nem Play Integrity (AGENTS.md).
- Deixa o processo convidado inspecionável: `NativeCore.allowInspection` chama `prctl(PR_SET_DUMPABLE, 1)`. Sem isso o GameGuardian não consegue anexar ao processo `:pN`.
- Ajusta o build nativo (Android.mk/Application.mk) e o app de exemplo do RME, que o Virtual Lab não usa.

O script também aplica duas mudanças próprias em `Bcore/build.gradle`:

- `minifyEnabled false`, porque o motor usa reflexão por nome;
- Java 17 em vez de 21, porque o Virtual Lab compila com JDK 17.

## O que `virtualgg_estabilidade.patch` muda (0.19.0)

O motor é código aberto e compilado aqui, então os defeitos dele são corrigidos neste segundo patch (nosso fork), aplicado depois do patch do RME. As mudanças estão marcadas com `VGG` no código.

| Defeito no original | Correção |
|---|---|
| Qualquer falha ao ler o registro de um app apagava o app do espaço, inclusive quando a loja estava trocando o APK | O registro e os arquivos ficam. O registro ilegível é refeito a partir do APK |
| Jogo atualizado com o Virtual GG fechado ficava ligado a um registro sem usuário e não abria | `refreshFromSystem` mantém id, usuários e dados; `syncWithSystem` confere o APK antes de cada abertura |
| `package.conf` é um Parcel cru, que pode não ser legível depois de uma atualização do Android | Marca por app com a versão do Android; se mudou, o registro é refeito |
| Falha ao iniciar o processo do jogo deixava uma trava fechada, e as aberturas seguintes esperavam sem fim | Espera limitada, registro descartado e novo processo |
| Processo do jogo fechado pelo sistema deixava telas mortas na lista de tarefas | Telas removidas quando o processo morre |
| `:black` reiniciado sozinho perdia os jogos abertos e podia abrir o mesmo jogo duas vezes | O processo que continua vivo é readotado |
| O monitor de falhas engolia a exceção da thread principal: tela congelada, parecendo carregar | O processo termina, como em qualquer app Android |
| Falha na abertura deixava a tela do ícone para sempre | Aviso aos 15 s, encerra na falha ou aos 60 s |
| Dizia sempre "Wi-Fi conectado e com internet", até em modo avião; o jogo podia esperar para sempre | O jogo recebe a resposta real do Android |
| `PendingIntent.send` devolvia "enviado" sem enviar; as ações de um app com o mesmo código se misturavam; serviços não eram iniciados | Entrega de verdade, com identidade própria por ação e com os dados que quem enviou acrescentou (volta de login pelo navegador) |
| Tarefas agendadas (JobScheduler) eram recusadas no Android 14 ou mais novo | Os argumentos são achados pelo tipo, não pela posição |
| A checagem de 32/64 bits guardava a resposta do primeiro APK e só olhava o arquivo base | Sem memória entre arquivos, e olha todas as partes |
| Inventava uma Play Store e dizia que todo app veio dela | Resposta real. Isso contrariava a regra de não simular licença |
| 301 telas, serviços e provedores internos abertos a qualquer app do celular | Só o próprio Virtual GG (`exported="false"`, feito em `preparar_motor.sh`) |
| O processo principal copiava o logcat inteiro para `Download/logs`, sem limite nem mascaramento | Removido. O app apaga as cópias antigas dele |

Para testar: `motor/testar_atualizacao.sh` e `motor/testar_motor.sh`.

Na 0.21.0 entrou também: `BaseInstrumentationDelegate.execStartActivity` devolve o erro original do Android. Antes, `ActivityNotFoundException` e `SecurityException` chegavam ao app embrulhadas em `Exception: Oops!`, que ele não trata, e o app fechava. Acontecia, por exemplo, com um link da Play Store num espaço sem Play Store.

Na 0.21.1: o GameGuardian recebe o armazenamento por um atalho curto (`sd0` na pasta de dados, link simbólico para `getExternalUserDir`), porque corta o caminho do script em 120 caracteres. Quem decide é o app, em `ClientConfiguration.useShortStoragePath`; os outros convidados não mudam. Um link, e não o caminho virtual `/storage/emulated/0`, porque o redirecionamento do motor só vale para chamadas Java.

Na 0.22.0: para o GameGuardian, `File.isFile()` e `File.isDirectory()` também passam pelo redirecionamento (`NativeCore.enableFileAttributes`, gancho de `UnixFileSystem.getBooleanAttributes0`). O projeto original deixou esse gancho escrito e desligado, sem dizer o motivo; nos jogos ele continua desligado.

Na 0.23.0 (compatibilidade entre celulares e jogos):

- Android 9: as restrições de API oculta eram ignoradas (`hidden_api.cpp`) e o motor não recebia nenhum app. `java.io` dessa versão abre arquivos por função própria; agora ela também passa pelo redirecionamento.
- Android 12 ou mais novo: a tela já aberta recebe o novo pedido (`handleNewIntent`), e AppOps responde no tipo que o método espera.
- Android 12L: a abertura usa o mesmo caminho do 12. Android 13 ou mais novo: o motor volta a saber quando uma tela fecha (`checkActivityClient`).
- Tela `singleTask` pedida de novo enquanto a anterior ainda fecha: abre outra, em vez de entregar o pedido à que está saindo (`ActivityStack`).
- O app recebe a exceção que o sistema lançou, não a da reflexão (`ClassInvocationStub`), e a resposta segura tem o tipo do método (`IActivityManagerProxy`).
- `PackageInfo.splitNames` traz as partes do app instalado no celular.
- Provedores iniciam por `initOrder`, e a falha de um deles vai para o log.
- `File.getUsableSpace()` declarado com 64 bits. Chamadas a provedores trocam só o nome de quem chama. WebView atual do celular visível aos apps.
- `canRequestPackageInstalls()` responde falso para os apps do espaço: a permissão é do Virtual GG, só para ler `Android/obb`.

## O que `proxyservice_foreground.patch` muda (0.19.0)

Aplicado depois de `virtualgg_estabilidade.patch`. O `startForeground()` do `ProxyService` chega ao sistema real, em um canal de notificação que existe, com nova tentativa sem tipo quando o Android recusa o tipo. O objetivo é evitar que jogos como o Real City sejam fechados cerca de 30 s depois de iniciar um serviço. No emulador Android 14 (28/12/2026) o defeito não se reproduziu com um app de laboratório: falta confirmar no celular, com o jogo.

## Como recompilar

```
motor/preparar_motor.sh
```

Requisitos e comportamento:

- Precisa do JDK 21, da rede na primeira vez (para baixar o AGP 8.13.2 do NewBlackbox) e do SDK/NDK indicados em `local.properties`.
- O código de terceiros fica em `~/.cache/virtual-lab/motor/NewBlackbox`, ou em `VIRTUAL_LAB_MOTOR_DIR` se essa variável estiver definida. Ele fica fora desta pasta porque o `ndk-build` falha em caminhos com espaço ("Virtual Lab").
- O script faz checkout forçado e limpeza nessa árvore. Não guarde mudanças manuais lá.

Depois de recompilar, confira `app/libs/motor.sha256` e rode o teste de ponta a ponta descrito em `documentacao/ESPACO_VIRTUAL.md`.

## Condição do `targetSdk 28`

O Virtual Lab usa `targetSdk 28` de propósito.

Com `targetSdk` 29 ou mais, o processo roda no domínio SELinux `untrusted_app`, que nega `execute_no_trans` em `app_data_file` (a regra W^X). Nesse caso o daemon do GameGuardian (`files/GG-*/lib05.so`) não sobe, e o GameGuardian mostra "start daemon failed".

Com 28, o log mostra `avc: granted { execute_no_trans }`. Não suba o `targetSdk` sem repetir esse teste.

Consequências:

- a Play Store não aceita o APK (`ExpiredTargetSdkVersion` está desligado no lint);
- o Android mostra o aviso de app feito para versão antiga.

## Riscos conhecidos

- **Procedência:** o código herdado do VirtualApp não foi auditado (veja Origem).
- **Telemetria do original:** o build depende do patch. Sem ele o motor envia logs a terceiros. O script sempre aplica o patch e falha se ele não entrar.
- **Escopo testado:** só o emulador Android 15 x86_64 foi testado, e só com o GameGuardian e o Contador de laboratório. APKs divididos (split) e o celular Xiaomi com Android 16 ainda não foram verificados.
- **ABIs:** o APK leva só arm64-v8a e x86_64 (`abiFilters`). Jogos apenas 32-bit (armeabi-v7a) não rodam.
- **Dados:** cada app convidado guarda os dados dentro do Virtual Lab. Desinstalar o Virtual Lab apaga os apps do espaço virtual e os dados deles.
- **Permissões:** o manifesto do motor declara cerca de 300 permissões (câmera, microfone, localização, contas, Bluetooth etc.), porque o hospedeiro precisa ter o que os apps convidados pedem. Permissões perigosas continuam sendo pedidas em tempo de execução (targetSdk 28 ≥ 23). O Virtual Lab não as pede sozinho.
