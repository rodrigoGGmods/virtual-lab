# Espaço virtual para GameGuardian sem root — prova de viabilidade (17/12/2026)

## Decisão do usuário (17/12/2026)

- Objetivo do app: GameGuardian funcionando sem root dentro de um espaço virtual.
- Motor: adaptar um motor aberto (NewBlackbox, Apache-2.0) em vez de escrever um do zero.
- O perfil de trabalho sai do foco: ele isola GG e jogo em UIDs diferentes e não permite leitura de memória.

## Por que o perfil de trabalho não serve

No perfil, cada app é instalado de forma nativa com UID próprio. O GG não enxerga a memória de outro UID sem root. No celular Xiaomi (Android 16) a cópia do GG (`com.v.mvpr`) instalou e abriu, mas sondou `su` (error=13) e não tem acesso ao jogo. Ver TESTES.md.

## Como o espaço virtual resolve

Dentro do hospedeiro, GG e jogo rodam com o **mesmo UID** do app hospedeiro. Duas condições técnicas foram necessárias:

1. **Processo do jogo inspecionável.** O patch do RME (`agent/virtual_env/newblackbox_rme.patch` do projeto RME, copiado para `motor/newblackbox_rme.patch`) chama `prctl(PR_SET_DUMPABLE,1)` no processo convidado (`NativeCore.allowInspection`). Sem isso, nem o mesmo UID lê a memória.
2. **Hospedeiro com targetSdk 28.** O GG executa seu daemon (`files/GG-*/lib05.so`) a partir da pasta de dados. Com targetSdk ≥ 29 o processo fica no domínio SELinux `untrusted_app`, que nega `execute_no_trans` em `app_data_file` (regra W^X do Android 10+). O GG falha com `start daemon failed ... Admission target exec was not confirmed`. Com targetSdk 28 o domínio permite a execução: `avc: granted { execute_no_trans }` e `Daemon process: AdmissionProcess`.

## Prova no emulador Android 15 x86_64 

Build de teste: NewBlackbox LamPPKK commit `6e6d90137213148af5a19df3f3ffd60cbf2700f3` + patch atual do RME + painel/agente do RME, com `targetSdkVersion = 28`, compilado em pasta temporária (nada alterado no projeto RME).

| Etapa | Resultado |
|---|---|
| Hospedeiro original do RME (targetSdk 36) + GG 102.1 | GG abre com Start, mas o daemon falha: `avc: denied { execute_no_trans }` |
| Hospedeiro com targetSdk 28 + GG 102.1 | daemon iniciado (`avc: granted { execute_no_trans }`) |
| Contador de laboratório (`br.com.virtuallab.fixture`) no mesmo espaço | processo com o mesmo UID do hospedeiro (u0_a220) |
| GG → Select process | lista o Contador de laboratório |
| Busca exata Dword 42 | 988 resultados |
| Contador incrementado para 43, refinar 43 | 1 resultado: `140FA794 = 43` |
| Editar `140FA794` pelo GG, depois Incrementar no app | o app mostrou 100 (valor gravado 99 + 1): escrita confirmada |

Só a fixture própria foi lida e escrita. Nenhum jogo de terceiros foi alterado.

## Integração no Virtual Lab 0.15.0 (17/12/2026)

O motor entra como biblioteca pronta (`app/libs/motor-bcore.aar` e `motor-black-reflection.jar`), gerada por `motor/preparar_motor.sh`. Origem, patch e riscos estão em `motor/LEIAME.md`.

Arquivos principais:

- `VirtualLabApplication`: inicia o motor nos processos do Virtual Lab, `:black` (serviço) e `:pN` (convidados). A telemetria fica desligada, sem ocultar root e sem VPN.
- `VirtualSpace`: listar, adicionar app instalado, adicionar APK, abrir e remover. Usa um único usuário virtual (0).
- `VirtualSpacePanel`: a tela inicial "Espaço virtual" (especificação em DESIGN.md). O antigo laboratório fica em "Ferramentas → Laboratório e diagnóstico".
- `app/build.gradle`: `targetSdk 28` (condição para o daemon do GG), versionCode 16, versionName 0.15.0.

Prova de ponta a ponta no emulador Android 15 x86_64, Virtual Lab 0.15.0 instalado com `-r` sobre a 0.14.1 com a mesma assinatura:

| Etapa | Resultado |
|---|---|
| Tela inicial | o motor iniciou e o cartão vazio oferece "Adicionar GameGuardian" |
| Adicionar GameGuardian e Contador de laboratório | os 2 aparecem na lista, com o GG primeiro e o selo "GameGuardian" |
| Sobreposição | o botão abre a lista do sistema (o Android 15 não vai direto ao app). Depois de permitir, o cartão mostra "Sobreposição permitida" |
| Abrir o Contador | processo `br.com.virtuallab.fixture` com o UID do Virtual Lab (u0_a209) |
| Abrir o GG | `avc: granted { execute_no_trans }`. O daemon roda com u0_a209 e o ícone flutuante aparece após Start |
| GG → Select process | lista o Contador de laboratório |
| Busca Dword 42 | 449 resultados |
| Contador incrementado para 43, refinar 43 | 1 resultado: `140C3E54 = 43` |
| Editar `140C3E54` para 500 no GG, depois Incrementar | o contador mostrou 501: escrita confirmada |
| CatalogChecks (regressão) | PASSED 25 checks |

Observações:

- **App adicionado pela lista de instalados:** fica ligado ao APK instalado no Android (modo "system" do motor) e acompanha as atualizações dele. Até a 0.18.0, se o original fosse desinstalado, o motor também removia o app do espaço virtual. Desde a 0.19.0 o app e os dados dele ficam no espaço; enquanto o original não volta, "Abrir" explica que é preciso reinstalá-lo. Para manter uma cópia independente, use "Arquivo APK", que copia o APK para dentro do Virtual Lab.
- **Falha ao abrir:** o estado "Não abriu" usa a linha de status da tela e não a tela genérica de erro da especificação.
- **Sem verificação ainda:**
  - APKs divididos (split) no motor;
  - jogos só armeabi-v7a (o APK leva arm64-v8a e x86_64);
  - celular físico Android 16.
- **Perfil de trabalho:** removido do app na 0.15.1 e dos aparelhos de teste.
- **Jogos com licença do Google Play (PairIP):** dentro do espaço virtual o Play Services recusa o pacote do convidado, a verificação `com.pairip.licensecheck` falha e o jogo fecha. Isso aconteceu com o Online Strike 1.4.23. O app não contorna essa verificação. Desde a 0.15.2 o Virtual Lab avisa antes de adicionar e no cartão, porque detecta `com.pairip.licensecheck.*` no manifesto.

## Riscos e limites conhecidos

- **Procedência do código:** NewBlackbox declara Apache-2.0, mas credita VirtualApp como base; as versões abertas antigas do VirtualApp tinham licença mais restritiva. O repositório original do BlackBox (FBlackBox) foi esvaziado.
- **Envio de dados no original:** o NewBlackbox original enviava logcat e dados do aparelho a um chat do Telegram (`logs-sender-api.vercel.app`). O patch do RME desliga isso; usar somente a versão com patch.
- **Evasão:** o patch do RME remove ocultação de root/Xposed e anti-detecção. Jogos que detectam espaço virtual ou GG podem recusar; não contornar anti-cheat nem Play Integrity.
- **targetSdk 28:** o Android 15/16 aceita instalação (bloqueio só abaixo de 24), mas pode avisar que o app é para versão antiga. Não publicável na Play Store; distribuição por APK.
- **GG com nome de pacote padrão:** o GG avisa que jogos podem detectá-lo e recomenda instalar a cópia de nome aleatório fora e adicioná-la ao espaço.
- **Não testado ainda em arm64 / celular físico Android 16** (o GG funcionou no celular Android 16 com a 0.15.1, por relato do usuário e pelo log do daemon).
- **Perfil de trabalho no celular:** removido a pedido do usuário em 17/12/2026 (`pm remove-user 10`). Com ele foram apagados os apps e dados do perfil, incluindo a cópia `com.v.mvpr` do GG e o Online Strike. O emulador ainda tem o perfil de teste (usuário 11).
