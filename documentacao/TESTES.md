# Testes de jogos no Virtual Lab

- **Online Strike 1.4.23, celular Android 16:** o botão da biblioteca abriu a Activity Unity no perfil 10. O jogo abriu a Activity de licenciamento e encaminhou para o Play Pass na Play Store do perfil, sem conta conectada. A partida não iniciou. O log não comprova um veredito do Play Integrity.
- **Mindustry 8-fdroid-160.8, emulador Android 15:** importado e instalado pela biblioteca no perfil 11, aberto pelo botão e validado até a primeira fase da campanha, Ground Zero. O APK externo veio do F-Droid e não faz parte do Virtual Lab.
- **GameGuardian 102.1, emulador Android 15:** iniciou o assistente no perfil 11. Em “Choose an install mode”, ofereceu apenas Standard, com aviso de root para edição de memória. A configuração completa e o botão Start não foram alcançados. O GameGuardian não leu a memória do contador.
- **GameGuardian 102.1, celular Android 16 (17/12/2026):** a cópia `com.v.mvpr` foi instalada no perfil 10 pelo instalador do sistema e abriu. Encerrou após a sonda de root e a falta de navegador no perfil. Retentativa no original: `committed APK identity check failed: binding-mismatch`. Start e leitura de memória não alcançados.
- **Virtual Lab 0.15.0, espaço virtual, emulador Android 15 (17/12/2026):** GG 102.1 e o Contador de laboratório adicionados ao espaço virtual.
  - O GG iniciou o daemon (targetSdk 28) e selecionou o processo do Contador.
  - Fluxo: busca 42 (449 resultados), refino 43 (1 resultado), edição para 500. Depois de Incrementar, o Contador mostrou 501.
  - Leitura e escrita confirmadas só na fixture própria. Jogos de terceiros ainda não foram testados no espaço virtual.
- **Online Strike 1.4.23, espaço virtual, celular Android 16 (17/12/2026):**
  - O jogo foi adicionado pela lista de instalados (APK dividido: base, config.arm64_v8a, config.xxhdpi e o pacote de recursos gpdeku). A Unity e o IL2CPP carregaram.
  - Em seguida o jogo abriu a verificação de licença do Google Play (`com.pairip.licensecheck.LicenseActivity`) e saiu (`System.exit`).
  - Causa: o Play Services não reconhece o pacote do convidado ("Unknown calling package name"), então a licença falha.
  - Não será contornado. Jogos com essa proteção do Play não rodam no espaço virtual.
- **GameGuardian 102.1, espaço virtual, celular Xiaomi Android 16 arm64 (Virtual Lab 0.15.1, 17/12/2026):**
  - O GG ficou só dentro do Virtual Lab.
  - O log mostra o daemon `[rctbnj]` rodando com o UID do Virtual Lab (u0_a444) e o painel flutuante criado.
  - O GG pede para instalar uma cópia fora. É só uma recomendação dele contra detecção: o usuário tocou em Ignore e o GG funcionou (relato do usuário: "deu certo").
- **Aviso de licença do Google Play, Virtual Lab 0.15.2, emulador Android 15 (17/12/2026):**
  - O APK de teste `br.com.virtuallab.licensefixture` (sem código, declara `com.pairip.licensecheck.LicenseActivity`) foi instalado no Android e também copiado para Download.
  - Lista "Adicionar app": mostrou a linha de aviso e um botão secundário.
  - Adicionar: abriu o diálogo "Teste licença Play fecha no espaço virtual". Com "Adicionar mesmo assim", o app entrou no espaço e o cartão mostrou o aviso com "Abrir" secundário.
  - "Arquivo APK" com o mesmo arquivo: o diálogo apareceu. Com "Cancelar", o status mostrou "Teste licença Play não foi adicionado." e os botões foram liberados.
  - Fonte 1.5: o cartão ficou legível, sem corte.
  - TalkBack (rótulo do botão Abrir): "Abrir Teste licença Play no espaço virtual. Atenção: usa a verificação de licença do Google Play e fecha no espaço virtual."
  - O APK de teste foi removido do emulador depois.
- **Idiomas e apoio, Virtual Lab 0.16.0, emulador Android 15 (17/12/2026):**
  - Com `cmd locale set-app-locales`, a tela inicial apareceu em en, es e hi. No hindi não houve corte de matras.
  - O botão "Apoie o canal no YouTube" abriu o link no navegador (o emulador não tem o app do YouTube).
  - CatalogChecks: PASSED 25 checks.
- **Aviso de nova versão, emulador (17/12/2026):** a Release v0.16.0 foi publicada no GitHub. Uma cópia local temporária (versionName 0.15.99, sem o intervalo de 6 h, não distribuída) mostrou o cartão "Nova versão disponível / A versão 0.16.0 já está no GitHub. Você está usando a 0.15.99…".
  - "Baixar no GitHub" abriu o navegador.
  - "Agora não" escondeu o cartão, que não voltou ao reabrir o app.
  - Logo depois da publicação, a API pode demorar cerca de 1 minuto para listar a Release nova.
  - O emulador voltou para a 0.16.0 oficial.
- **Relatório de erro, Virtual GG 0.18.0, emulador Android 15 (17/12/2026):**
  - Um build temporário com um gatilho de teste (não distribuído) fechou o app com `IllegalStateException`. Ao reabrir a 0.18.0 oficial, apareceu o cartão "O Virtual GG fechou por um erro" logo abaixo de Adicionar app.
  - A prévia mostrou o relatório inteiro sem abrir o teclado. A nota digitada entrou em "User note".
  - "Enviar por e-mail" abriu o Gmail direto: `SEND text/plain`, `ComposeActivityGmailExternal`, anexo `content://` com permissão de leitura. O cartão sumiu depois disso.
  - "Relatar um problema" trouxe a seção "Last crash". Com o Gmail desativado, apareceu "Nenhum app de e-mail encontrado", e "Copiar relatório" manteve o diálogo aberto. O Gmail foi reativado.
  - O botão da linha de estado não foi provocado por um erro real; o código usa o mesmo fluxo de prévia.
  - CatalogChecks: PASSED 25 checks.
- **Atualização do jogo, Virtual GG 0.18.0 e 0.19.0, emulador Android 11 x86_64 (28/12/2026):** `motor/testar_atualizacao.sh` com o Contador de laboratório, que não é um jogo real.

  | Cenário | 0.18.0 | 0.19.0 |
  | --- | --- | --- |
  | 1. Atualizado com o serviço ativo | passou | passou |
  | 2. Atualizado com o Virtual GG fechado | não abriu (`NullPointerException`) | passou |
  | 3. Original removido e reinstalado | saiu do espaço e não abriu | passou |
  | 4. Processo do jogo encerrado | passou | passou |
  | 5. Registro ilegível | saiu do espaço e não abriu | passou |

  - O arquivo de dados do app foi mantido em todos os cenários da 0.19.0.
  - Troca da 0.18.0 pela 0.19.0 por cima, com o app já atualizado no Android: abriu e manteve os dados.
  - CatalogChecks na 0.19.0: PASSED 21 checks; as checagens de app dividido foram puladas porque não havia nenhum instalado.
  - A imagem ATD do emulador não desenha a tela. Os textos e botões da tela inicial foram conferidos só pela hierarquia (uiautomator); a aparência não foi conferida.
- **Motor visto por dentro do espaço, emuladores Android 11 e 14 x86_64 (28/12/2026):** `motor/testar_motor.sh` com o app de teste `motorfixture`, não com jogos reais. "Antes" é o motor do commit `23887b8`.

  | Checagem | Antes | Agora |
  | --- | --- | --- |
  | Internet igual à do celular em modo avião | dizia conectado e validado | igual |
  | Ações com o mesmo código | misturadas | separadas |
  | Aviso de entrega, serviço e volta com resposta (PendingIntent) | não chegavam | chegam |
  | Tarefa agendada no Android 11 | roda | roda |
  | Tarefa agendada no Android 14 | recusada | roda |
  | APK de 64 bits depois de um de 32 com o mesmo nome | recusado | aceito |
  | Parte dividida só de 32 bits | não percebida | recusada |
  | Play Store dentro do espaço | inventada | ausente |
  | Outro app abrindo tela interna (shell) | abria | negado pelo Android |
  | Erro do jogo no relatório | não havia | nome, etapas e erro |

  - `RedactorTest`: 4 testes passaram no computador.
  - Não testado: GameGuardian, login, notificações e jogos reais com estas mudanças; Android 15 e 16; arm64. O trecho do relatório para tela travada (ANR) também não foi provocado.
  - `motor/testar_atualizacao.sh` repetido no Android 11 com estas mudanças: os 5 cenários passaram, com os dados mantidos.
  - CatalogChecks: PASSED 21 checks na maioria das vezes, com falha intermitente por tempo esgotado no carregador antigo do laboratório ("Aguardando o processo convidado"). A versão `23887b8` falha do mesmo jeito (1 em 8). Não envolve o espaço virtual; causa ainda não investigada.
- **Junção que virou a 0.20.0, emulador Android 14 x86_64 com Play Store (28/12/2026):** código da 0.20.0 antes da troca do número da versão e do ajuste dos cartões da tela inicial.
  - `RedactorTest`: 4 testes. `motor/testar_motor.sh`: `engine` e `crash` passaram, telas internas fechadas. `motor/testar_atualizacao.sh`: os 5 cenários passaram, com os dados mantidos. CatalogChecks: PASSED 25 checks.
  - Play Services pelo cartão, com um app de laboratório que usa `play-services-base`: antes, `SERVICE_INVALID`; depois, `SUCCESS`, com as versões reais. Login do Google não testado.
  - Serviço em primeiro plano: o app de laboratório ficou aberto por 60 s. Sem o patch também ficou, então isso não prova a correção.
  - Não testado: GameGuardian e jogos reais.
- **Virtual GG 0.20.0, build final, emulador Android 14 x86_64 (28/12/2026):**
  - `testar_atualizacao.sh` (5 cenários), `testar_motor.sh` e `RedactorTest` passaram.
  - 0.18.0 trocada pela 0.20.0 por cima: o app de laboratório continuou no espaço, com os dados, e abriu.
  - Cartões: Play Services e segundo plano aparecem um de cada vez, e "Agora não" passa ao próximo. Tela conferida por captura em inglês, fonte 1,0 e 1,5.
  - CatalogChecks: PASSED 25 checks em 5 de 7 execuções; 2 falhas por tempo esgotado no carregador antigo do laboratório, a intermitência já registrada acima.
  - Celular Xiaomi arm64: instalou e a tela inicial abriu sem erro no registro. GameGuardian e jogos reais ainda não testados.
- **Virtual GG 0.21.0, emulador Android 14 x86_64 (29/12/2026), APK com chave de laboratório:**
  - Aviso de atualização contra o GitHub real: a 0.18.0 pública mostrou "0.20.0 disponível"; o código novo, com versão de laboratório 0.19.9, também; a 0.21.0 não mostrou. O caminho pelo site (sem a API) foi conferido só por `curl` e teste de unidade.
  - `motor/testar_motor.sh`: PASSED, 14 checagens do motor. Novas: um app do espaço lê o script em `/sdcard/Scripts`, e um link sem app chega como `ActivityNotFoundException`.
  - Importação com o seletor de teste do `motorfixture` (`PickerActivity`), porque a imagem não tem o do Android: 3 `.lua` importados, `.txt` recusado, nome repetido perguntado e mantido como `(2)`.
  - Editor: `adb shell am instrument -w -e step scripts br.com.virtuallab.test/br.com.virtuallab.CatalogChecks`, PASSED. Cobre leitura, edição, desfazer, rascunho, salvar com CRLF, arquivo alterado por fora, 250 KB e giro. Imagens em `files/script-checks`.
  - Arquivo de 250 KB: 46 ms por tecla. O tempo de abertura anotado aqui (cerca de 8 s) estava medido errado: contado desde o toque, são cerca de 40 s neste emulador sem aceleração, na 0.21.1 e na 0.22.0. Um `EditText` puro levou 5 a 7 s. Falta medir em celular.
  - RedactorTest 4 e ScriptsTest 7; CatalogChecks PASSED 21.
  - **Não testado:** GameGuardian executando o script importado, seletor real do Android, teclado na tela, celular arm64, Exportar, texto do cartão do GameGuardian, fonte grande, TalkBack, revisão do hindi e `testar_atualizacao.sh` nesta versão.
- **Virtual GG 0.21.1, emulador Android 14 x86_64 (30/12/2026), APK com chave de laboratório:**
  - Primeira tentativa (`536a57f`): o atalho funcionou, mas em uma de duas rodadas o convidado ficou sem `/sdcard`. O motor dependia de `getExternalCacheDir()`, e o Android recusou criar essa pasta pelo atalho; por que recusou só às vezes não foi esclarecido. Corrigido em `7919894`.
  - Depois da correção: `testar_motor.sh` PASSED em 4 de 4 rodadas com instalação limpa. O app de teste lê e grava pelo atalho, também de um processo filho sem os ganchos do motor.
  - Instalação por cima do APK de laboratório 0.19.9: `codigo_com.ta.strike.ops.lua` continuou na pasta, e o caminho entregue passou de comprido para curto.
  - ScriptChecks PASSED. CatalogChecks PASSED 21 na terceira execução; as duas anteriores pararam esperando telas do Laboratório, em pontos diferentes. Provável lentidão do emulador, sem prova.
  - **Não testado:** o GameGuardian real abrindo o script pelo atalho, celular arm64 e outras versões do Android.
- **Virtual GG 0.22.0, emulador Android 14 x86_64 (30/12/2026), APK com chave de laboratório:**
  - Defeito do `/sdcard` reproduzido: na 0.21.1 publicada, `isFile()`/`isDirectory()` erram em `/sdcard` e em `/storage/emulated/0`; na 0.22.0 acertam nos três caminhos (`attributes=` em `testar_motor.sh`, PASSED). Falta repetir com o GameGuardian real.
  - Colar dentro do espaço um caminho copiado no Virtual GG: PASSED com o app de teste (`paste=`).
  - `-e step files`: abas, contagem, giro, caminho mostrado, aviso de nome longo, `.txt` sem cores e sem indentação, CRLF, arquivo regravado por fora, "Substituir" sobre arquivo de mais de 256 KB e recusa de texto acima do limite. PASSED.
  - `-e step scripts` PASSED; testes de unidade 12; CatalogChecks PASSED 21, com falhas intermitentes em execuções seguidas, à espera de telas do Laboratório, como na 0.21.1.
  - À mão, em português: importação de `.lua` + `.txt` + `.png` recusado, copiar caminho, renomear (nome existente, novo, com `.lua` repetido) e exportar pela lista, com o seletor de teste.
  - `testar_motor.sh` precisa do adb sem root: com `adb root`, a checagem de telas internas acusa falha que não existe.
  - **Não testado:** GameGuardian real, celular arm64, seletor real do Android, teclado na tela, fonte 1,5, TalkBack e revisão do hindi.
- **Virtual GG 0.23.0 em desenvolvimento, emuladores x86_64 (01/01/2027), APK com chave de laboratório.** `testar_motor.sh` com o app de teste, 0.22.0 publicada contra 0.23.0:

  | Android | 0.22.0 | 0.23.0 |
  |---|---|---|
  | 9 (28) | nenhum app entra no espaço | PASSED |
  | 12 (31) | 4 falhas: recusa do sistema derruba o app, AppOps, ordem dos provedores, tela aberta sem o novo pedido | PASSED |
  | 12L (32) | app de teste não respondeu em uma rodada; causa não investigada | PASSED |
  | 13 (33) | app de teste não respondeu na primeira abertura | PASSED 3 de 3 (`f5239a8`) |
  | 14 (34) | não repetido nesta rodada | **inconclusivo**: em uma rodada só `paste=` falhou, com a janela de erro do sistema do emulador à frente; em outra o app de teste não iniciou em 10 s |
  | 16 (36) | não repetido nesta rodada | **incompleto**: o app de teste caiu ao abrir a WebView; queda registrada e OBB PASSED |

  - Os testes do 9, 12 e 12L são anteriores à correção de `f5239a8` (tela pedida enquanto fecha); só o 13 a tem testada.
  - Regressões no 13 com `f5239a8`: `-e step scripts`, `-e step files` e CatalogChecks (21) PASSED.

  - OBB (`-e step obb`): no 12, 12L, 13 e 16 a pasta do jogo só abre com "instalar apps desconhecidos" permitido. Cópia PASSED no 9, 12, 12L, 13 e 16.
  - OBB pela tela, Android 12: cartão, pedido de armazenamento, reabertura única do app (o processo antigo não enxergava a pasta) e cópia de 40 MB com o mesmo SHA-256. A tela "instalar apps desconhecidos" não existe nesse emulador; a permissão foi dada por comando.
  - Cartão "fechou sozinho", Android 12: erro do app e "parou de responder", ambos mostrados.
  - Jogo de teste com Firebase, AdMob, Play Games e Billing, sem Google Play no espaço, Android 12: abriu. Em outras duas aberturas parou de responder; a thread principal estava livre no registro, compatível com lentidão do emulador, sem prova.
  - Android 16, WebView dentro do espaço: o app de teste caiu uma vez (SIGTRAP no Chromium). Fora do espaço o sistema do emulador também cai ao abrir a WebView. Não conclusivo; conferir em celular real.
  - Os emuladores rodam sem aceleração. Uma janela de erro do próprio sistema tira o foco e faz `paste=` falhar: `settings put global hide_error_dialogs 1`.
  - **Não testado:** Off The Road 2, Warface, Gangstar Vegas, celular arm64, tela de 1,5 de fonte, TalkBack e revisão do hindi.
