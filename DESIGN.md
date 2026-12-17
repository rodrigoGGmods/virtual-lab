# Design do Virtual Lab

Responsável: agente `design`, por instrução explícita do usuário em 16/12/2026. Toda alteração visível — tela, cor, botão, tipografia, ícone, espaçamento, estado e texto de interface — passa por esse agente antes da implementação. A finalidade é manter o aplicativo bonito, consistente, legível e simples de usar.

## Direção aprovada para 0.3.0

Interface Android nativa, escura, com azul profundo e ciano nas ações importantes (paleta substituída em 17/12/2026 por vermelho e preto; ver “Identidade vermelho e preto, logo e tela inicial enxuta”). Uma biblioteca de arquivos com aparência de produto, mantendo explícito que a execução virtual ainda não foi implementada. Não mostrar controles de sessão, botão de jogar ou estados de compatibilidade fictícios.

A estética usa superfícies arredondadas e contraste claro, sem excesso de contornos, emojis ou efeitos decorativos. O conteúdo tem prioridade: nome do aplicativo, versão, estado e ação disponível.

## Tokens de cor

A única fonte de tokens é `UiTheme.java`; evitar cores avulsas nos componentes.

> **Substituída em 17/12/2026.** Os valores abaixo são históricos (paleta azul/ciano). A paleta vigente está em “Identidade vermelho e preto, logo e tela inicial enxuta (17/12/2026)”.

| Uso | Cor |
|---|---|
| Fundo | `#0B1220` |
| Superfície de card | `#142237` |
| Superfície elevada/controle | `#1C2E46` |
| Texto principal | `#F0F5FC` |
| Texto secundário | `#AEBED3` |
| Ação principal | `#66D3F5` |
| Texto sobre ação principal | `#072430` |
| Linha discreta | `#2F4158` |
| Estado importado | `#9CE6C3` |
| Atenção | `#EFCF94` |
| Ação destrutiva | `#FFB1B6` |

A cor acompanha sempre uma palavra de estado. Verde significa somente o estado descrito, por exemplo “Importado”; nunca inferir que GG ou jogo foram executados.

## Tipografia e espaçamento

Fonte Android `sans-serif`, títulos/ações em `sans-serif-medium`. Título de área 28sp; título de card 20sp; texto principal 16sp; metadados 13–15sp. Reservar texto menor a metadados curtos, nunca ao conteúdo principal.

Margem lateral 20dp; espaçamento base 4/8dp; cards com 16dp internos e raio 18–20dp. Botões com altura mínima 52dp, texto em frase e altura adaptável. Não fixar a altura de componentes que contenham texto multilinha.

## Navegação e hierarquia

Cabeçalho compacto “Virtual Lab” com versão. Navegação segmentada Biblioteca/Diagnóstico permanece antes do conteúdo rolável. O item selecionado recebe preenchimento e texto na cor ACCENT (hoje vermelho); não é desabilitado para representar seleção.

Biblioteca tem uma ação principal “Adicionar APK”. Aviso de execução pendente aparece em painel discreto, sem dominar a tela. Cards exibem nome, pacote, versão, tamanho e estado. A ação “Detalhes” é secundária; “Remover” tem menor destaque e tom destrutivo. Remoção sempre exige confirmação e explica que o original não será apagado.

O estado vazio é um card próprio, com símbolo de arquivo, título e instrução curta. Não repetir o mesmo aviso em vários cabeçalhos.

## Estados e mensagens

Carregamento e importação exibem texto próximo à ação. Cancelamento é oferecido somente durante importação. Mensagens de conclusão/falha permanecem visíveis; a rotina técnica decide o estado real. O design não pode substituir falha por sucesso para melhorar a aparência.

Dados técnicos extensos ficam em detalhes ou relatórios expansíveis. O diagnóstico apresenta grupos de aparelho, acesso entre processos e processo isolado. Os botões de testar e salvar relatório devem ficar alcançáveis sem percorrer dezenas de linhas de log.

## Acessibilidade

Alvos mínimos de toque 48dp (padrão visual 52dp). Texto acompanha escala do sistema. Layouts aceitam quebra de linha e rolagem. Respeitar barras do sistema e recortes via insets. Ícones decorativos não são anunciados. Controles usam rótulo ou descrição acessível específica. Validar o contraste, fonte ampliada e TalkBack antes de lançamento.

## Entrega e revisão

O agente de design aprova a direção, implementa/revisa os componentes visíveis e confere uma captura do build real quando disponível. O agente principal valida a lógica e o fluxo funcional. A compilação e a imagem final devem refletir os mesmos fontes; não declarar revisão visual concluída antes da captura.

Nesta alteração: MainActivity.java, CatalogPanel.java e UiTheme.java. Os dados da biblioteca, o motor, a assinatura, o build e os testes continuam sob responsabilidade técnica do agente principal.

### Revisão do build real — 16/12/2026

O agente de design inspecionou a captura no Xiaomi Android 16 com um APK importado. Aprovados: hierarquia de conteúdo, alinhamento/margens, legibilidade, seleção da navegação, destaque da ação principal, aviso de execução pendente e ações Detalhes/Remover sem corte. Não foi necessário ajuste visual adicional nesse estado.

Contrastes calculados dos tokens: principal/fundo 17,09:1; secundário/card 8,45:1; texto do botão principal 9,36:1; estado importado/card 11,05:1; ação destrutiva/card 9,30:1. Todos superam 4,5:1. Isso não substitui validação funcional com TalkBack ou fonte ampliada, ainda pendentes.

## Evolução aprovada para 0.4.0

A biblioteca mantém o visual 0.3.0 e oferece duas origens explícitas: **Do celular** (ação principal) e **Arquivo APK** (secundária). A navegação passa a Biblioteca / Laboratório / Diagnóstico, com rótulos de 14sp e altura adaptável. Não mostrar Executar nos aplicativos comuns da biblioteca.

### Seleção Do celular

Painel de seleção com título, busca local por nome/pacote, contagem e lista de aplicativos com tela inicial que o Android permite consultar. Cada item mostra nome, pacote e versão. Aplicativos com APK único têm ação Adicionar; os divididos mostram “APK dividido · importação ainda indisponível”, sem ação enganosa. O backend precisa validar novamente a condição antes da cópia.

A busca ignora caixa e acentos. Estados vazios diferenciam lista sem aplicativos de busca sem correspondência. A seleção fecha o painel e usa o progresso/cancelamento já existentes da biblioteca. O fluxo copia arquivos; não abre nem altera o aplicativo instalado.

### Carregador de laboratório

Área própria para o APK de teste do projeto. Uma ação real **Testar carregador** chama o backend, que abre o experimento em processo separado. O painel distingue não testado, em andamento, passou e falhou usando resultados efetivamente fornecidos pelo backend; `running` nunca pode ser interpretado como sucesso.

A tela descreve uma Activity real com recursos, Application e JNI próprios, não um virtualizador universal. O resultado técnico fica expansível. Todas as telas mantêm explícito que GG e outros aplicativos ainda não foram validados. Erro de bootstrap usa GuestErrorScreen com detalhes e ação Voltar ao laboratório; não substitui a falha abrindo o app instalado.

### Interface do APK fixture

CounterActivity é uma Activity Android comum, sem dependência de classes/recursos do host e sem interface especial de plugin. Repete somente os tokens visuais aprovados, por ser um módulo independente.

A tela Contador de laboratório tem valor central grande, confirmação de Application/JNI baseada nas chamadas reais, ações Incrementar e Salvar contador, estado salvo/não salvo e retorno ao host. O título e os demais textos vêm de recursos do próprio APK. O valor inicial vem de NativeSeed.value(); valores salvos usam getSharedPreferences("counter",0). Não exibir uma confirmação falsa se o salvamento falhar.

Novos componentes de UI sob responsabilidade do agente de design: InstalledAppsDialog, LaboratoryPanel, GuestErrorScreen e a Activity/strings da fixture. Resultado de build e revisão por captura 0.4.0 ainda pendentes no momento desta implementação.

### Revisão parcial do build real 0.4.0 — 16/12/2026

Captura da fixture no Xiaomi Android 16 revisada pelo agente de design: contador 42, confirmação Application/JNI, textos do recurso próprio e ações sem corte/sobreposição. Aprovadas hierarquia, legibilidade e consistência da paleta. A barra de navegação inferior do host local aparece preta; alinhar ao fundo aprovado é um refinamento opcional, sem alterar o conteúdo da fixture. Revisão do seletor de aplicativos e da tela de resultado ainda pendente.

### Revisão Android 15 e fonte ampliada

O agente de design revisou capturas do Android 15 / 4 KB: biblioteca vazia, biblioteca preenchida, seletor de aplicativos, busca filtrada e seletor com fonte 1.5. Esses estados foram aprovados em hierarquia, contraste, legibilidade e acesso às ações. Os itens parcialmente visíveis no final da lista pertencem ao viewport rolável, sem esconder permanentemente as ações.

A captura da tela principal com fonte 1.5 mostrou uma falha visual: nomes das três abas quebravam no meio das palavras. Foi autorizada e implementada uma correção restrita: com `fontScale > 1.25`, a navegação fica horizontalmente rolável, seus botões usam largura de conteúdo e uma linha. A escala de texto do usuário é preservada. Na escala padrão as três abas continuam dividindo a largura igualmente. A recaptura após a correção foi revisada na aprovação final abaixo.

### Ambiente Google e Play Integrity

Direção aprovada pelo agente de design: um diagnóstico informativo, sem botão para aprovar/corrigir integridade e sem qualquer selo de atestado. A seção expansível **Ambiente Google** fica após os dados do aparelho e recebe apenas o relatório real de GoogleEnvironment.report(Context), também incluído na exportação.

A presença/versão de Play Services e Play Store não significa que Play Integrity foi aprovado. O texto precisa declarar “Play Integrity dos aplicativos convidados: não validado” e explicar a ausência de identidade Android própria dos convidados no runtime atual. Não usar token do host como resultado do aplicativo convidado nem anunciar compatibilidade sem uma integração real e verificada.

### Aprovação visual final 0.4.0 — 16/12/2026

O agente de design revisou as recapturas finais no Android 15:

- Biblioteca preenchida com fonte 1.5: os nomes da navegação não quebram mais no meio das palavras. Com fonte ampliada a terceira aba fica no trecho horizontal rolável, preservando o tamanho de texto escolhido pelo usuário.
- Seletor instalado com fonte 1.5: título, busca, metadados e ações Adicionar/Fechar continuam legíveis e alcançáveis. A lista mantém rolagem própria.
- Diagnóstico Ambiente Google: presença e versões dos serviços não recebem selo de aprovação. “Play Integrity dos aplicativos convidados: não validado” fica explícito, com explicação da limitação de identidade e acesso aos detalhes.
- Fixture no Xiaomi Android 16: contador, estado salvo/restaurado e ações do APK próprio foram revisados nas capturas fornecidas pelo agente principal.

Design aprovado para o escopo 0.4.0, sem outra correção visual bloqueante. A confirmação funcional da rolagem horizontal das abas cabe aos testes conduzidos pelo agente principal. TalkBack, escalas maiores que 1.5 e outras dimensões de tela permanecem como validações futuras; esta revisão não implica suporte universal nem atestado de integridade.

A correção de cor das barras no Window real de GuestHostActivity foi limitada aos setters de statusBarColor/navigationBarColor, sem alterar lifecycle ou carregamento.

## Evolução aprovada para 0.5.0

Escopo em desenvolvimento: copiar aplicativos instalados com o conjunto original de APK base e splits, mostrar seus ícones reais e oferecer um teste experimental de execução por item. Não mesclar, modificar ou reassinar APKs para produzir uma aparência de compatibilidade.

### Ícones reais e estrutura do pacote

Cards e seletor usam ícones reais em área de 48dp, com ajuste FIT_CENTER e margem interna discreta. O ícone é decorativo para acessibilidade porque o nome já é anunciado. Carregamento fora da thread de interface, dois workers e cache limitado; falha mantém o fallback APK anterior sem impedir importação ou teste. Callbacks antigos não podem aplicar ícone ao resultado de uma busca/renderização posterior.

O seletor informa “APK único” ou “Conjunto de APKs · N partes”. Depois da importação concluída, o card informa “Conjunto completo · N partes”, contando o APK base. Esse texto significa o conjunto que foi efetivamente preservado, não um APK universal nem um pacote mesclado. A ação Adicionar fica disponível para os conjuntos que o backend passou a suportar. Arquivo APK ainda seleciona um arquivo individual; os conjuntos instalados completos entram pelo fluxo Do celular.

### Execução experimental por aplicativo

A biblioteca mantém as três áreas e a navegação adaptável. Cada card tem ação **Testar execução**, com linguagem Experimental. Não usar “Abrir original” como substituto de carregamento no processo convidado.

Resultados por identificador do catálogo:

- Ainda não testado: não há evidência de execução.
- Teste em andamento: o backend confirmou uma tentativa pendente; nunca tratar como sucesso.
- Abriu no teste: a abertura foi confirmada, sem garantir funcionamento completo do aplicativo.
- Falhou no teste: erro real, com resumo e detalhes disponíveis.

Ação Ver resultado aparece quando há resultado do backend. Metadados de importação ficam em Detalhes; Remover continua secundário/destrutivo e sujeito a confirmação. O retorno ao host atualiza os resultados na biblioteca; o relatório exportado inclui o último teste por item.

### Loading e falha do processo convidado

GenericErrorScreen apresenta preparação real, nome do aplicativo e progresso indeterminado, sem percentuais inventados. Na falha, apresenta “Não foi possível abrir”, resumo, detalhes expansíveis e **Voltar à biblioteca**, que encerra a Activity de teste. Não lança o aplicativo instalado no sistema.

Uma abertura experimental não comprova GameGuardian, Play Integrity ou compatibilidade universal. A presença de aplicativos Google continua sendo apenas diagnóstico local. A UI não cria veredictos nem contorna proteções para fazer o estado parecer aprovado.

Arquivos de UI desta etapa: CatalogPanel, InstalledAppsDialog, MainActivity, UiTheme e GenericErrorScreen. Backend de importação/schema 2, ícones, runtime e persistência de resultados pertencem ao agente principal. Build, testes reais e revisão de capturas 0.5 ainda precisam acontecer para aprovação final.

## Espaço virtual (17/12/2026)

Decisão do usuário: o foco do app passa a ser o GameGuardian sem root dentro de um espaço virtual (motor NewBlackbox com o patch do RME). Esta seção substitui, na tela principal, a Biblioteca, o cartão do perfil de trabalho, “Enviar ao perfil de trabalho”, “Testar execução” e “Ver resultado”. Tokens, tipografia, botões e acessibilidade continuam os das seções anteriores; nenhuma cor nova.

### Estrutura da tela principal (rolável, margem lateral 20dp)

1. Cabeçalho compacto atual: “Virtual Lab” (20sp, TEXT, medium) + selo de versão. Sem navegação segmentada.
2. ~~Título “Espaço virtual” (28sp, TEXT) e frase (16sp, MUTED, 8dp abaixo): “Apps adicionados aqui rodam juntos dentro do Virtual Lab. É assim que o GameGuardian consegue ver o jogo sem root.”~~ **Removido em 17/12/2026** (tela inicial enxuta).
3. Linha de estado do motor (14sp, perto das ações, `accessibilityLiveRegion` POLITE).
4. Ações (16dp acima): linha com **Adicionar app** (PRIMARY, peso 1) e **Arquivo APK** (SECONDARY, peso 1, 8dp entre eles). “Arquivo APK” só aparece se o backend instalar de fato o APK no espaço; senão, omitir.
5. Cartão de sobreposição (condicional, ver abaixo).
6. Rótulo de seção “No espaço virtual” (20sp, TEXT, medium; título acessível) + contagem 14sp MUTED “1 app” / “N apps”, 18dp acima e 14dp abaixo.
7. Lista de cartões ou estado vazio.
8. ~~Aviso de compatibilidade (cartão compacto).~~ **Removido em 17/12/2026.**
9. Rodapé discreto: texto 13sp MUTED “Ferramentas” e botão SECONDARY **Laboratório e diagnóstico**, que abre as áreas Laboratório/Diagnóstico existentes com botão **Voltar ao espaço virtual**.

### Cartão de app

SURFACE, raio 20, padding 16/16/16/12, margem inferior 14. Linha de identidade: `UiTheme.appIcon` 48dp (decorativo) + nome 20sp TEXT medium + pacote 13sp MUTED. Para o GG, selo 13sp ACCENT medium “GameGuardian” acima do nome; o GG fica primeiro na lista, os demais em ordem alfabética. Ações (12dp acima): **Abrir** (PRIMARY, peso 1) e **Remover** (QUIET_DANGER, largura do conteúdo, 8dp à esquerda). Descrições: “Abrir {nome} no espaço virtual”, “Remover {nome} do espaço virtual”. Enquanto abre: botão desabilitado com texto “Abrindo…”.

Confirmação (AlertDialog + `UiTheme.dialog`, botão positivo recolorido para DANGER):
- Título: “Remover {nome} do espaço virtual?”
- Mensagem: “Os dados desse app dentro do espaço virtual serão apagados, como progresso, configurações e logins. O app instalado no celular não muda.”
- Botões: “Remover” / “Cancelar”.

### Estado vazio

Cartão SURFACE raio 20, padding 20: título 20sp “Nenhum app no espaço virtual”; texto 16sp MUTED “Adicione o GameGuardian e o jogo que você quer usar com ele. Os dois precisam estar aqui dentro.” Se o GG estiver instalado no celular e fora do espaço: botão PRIMARY **Adicionar GameGuardian** (descrição “Adicionar GameGuardian ao espaço virtual”).

### Seletor “Adicionar app” (InstalledAppsDialog)

Título “Adicionar app”; descrição “Escolha um app instalado. No espaço virtual ele terá dados próprios; o app do celular continua como está.” Botão do item: **Adicionar ao espaço** (descrição “Adicionar {nome} ao espaço virtual”). GG detectado pelo pacote `catch_.me_.if_.you_.can_` ou rótulo contendo “GameGuardian” (sem caixa/acentos): fica no topo, recebe o selo ACCENT “GameGuardian” e o botão vira PRIMARY. Cópias de nome aleatório sem esse rótulo aparecem como app comum. Item já presente: texto 13sp MUTED “Já está no espaço virtual” e botão desabilitado “Adicionado”.

### Estados

- Motor iniciando: ProgressBar indeterminado 24dp (tinta ACCENT) + “Preparando o espaço virtual…” (MUTED desde 17/12/2026; antes ACCENT); Abrir/Adicionar desabilitados.
- Motor falhou: cartão SURFACE com “O espaço virtual não iniciou” (18sp TEXT) + mensagem do motor (14sp MUTED, selecionável, 6 linhas + “Ver detalhes”) + **Tentar novamente** (SECONDARY).
- Adicionando: ProgressBar 24dp + “Adicionando {nome} ao espaço virtual…”; ações desabilitadas; sem percentual inventado; cancelar só se o motor suportar.
- Adicionado: “{nome} foi adicionado ao espaço virtual.” (14sp SUCCESS), visível até a próxima ação.
- Erro de instalação: cartão “Não foi possível adicionar {nome}” + mensagem real do motor (mesmo padrão de detalhes). Nunca trocar falha por sucesso.
- Não abriu: GenericErrorScreen com rótulo superior “ESPAÇO VIRTUAL”; carregando “Abrindo app” / “Iniciando {nome} dentro do espaço virtual.”; falha “Não foi possível abrir” + resumo + detalhes + **Voltar ao espaço virtual** + linha WARNING “Alguns jogos recusam abrir em espaço virtual ou com o GameGuardian presente. O Virtual Lab não contorna essas proteções.”

### Sobreposição

Mostrar somente quando o GG está no espaço e `Settings.canDrawOverlays` é falso. Cartão SURFACE raio 16, padding 16/12: título 16sp “Permitir o botão do GameGuardian”; texto 14sp MUTED “O GameGuardian roda dentro do Virtual Lab, então a permissão de sobrepor a outros apps precisa ser dada ao Virtual Lab. Toque abaixo e ative Virtual Lab.” Botão SECONDARY **Permitir sobreposição** (`ACTION_MANAGE_OVERLAY_PERMISSION` com `package:` do app). Em Xiaomi, acrescentar: “Na Xiaomi, ative também “Exibir janelas pop-up” nas permissões do Virtual Lab.” Ao voltar com a permissão, substituir o cartão por “Sobreposição permitida ao Virtual Lab.” (13sp SUCCESS), sem bloquear o uso.

### Aviso de compatibilidade

> **Removido em 17/12/2026** a pedido do usuário. O cartão “Antes de usar” não aparece mais; o aviso de licença por app e a linha de falha ao abrir continuam.

~~Cartão SURFACE raio 16, padding 16/12, título 15sp TEXT medium “Antes de usar”, texto 14sp MUTED: “Jogos que detectam espaço virtual ou o GameGuardian podem se recusar a abrir. O Virtual Lab não esconde root nem contorna anti-cheat. Teste cada jogo.”~~

### Acessibilidade

Ícones decorativos; títulos com `accessibilityHeading`; linha de estado com região viva POLITE; alvos 52dp; textos com quebra; com fonte > 1.25 a linha Adicionar app/Arquivo APK empilha verticalmente. A revisão por captura (vazio, lista com GG, adicionando, erro, sobreposição, fonte 1.5) é obrigatória antes de declarar a interface aprovada.

### Aviso de licença do Google Play (17/12/2026)

Contexto: apps protegidos pela verificação de licença do Google Play (detectada pela activity `com.pairip.licensecheck.LicenseActivity` no manifesto) mostram a tela de licença e fecham dentro do espaço virtual, porque o Google Play não reconhece o app convidado. Exemplo: Online Strike 1.4.23. O Virtual Lab **avisa antes**, mas não bloqueia e não contorna. Nenhuma cor nova: o aviso usa WARNING (`#EFCF94`; contraste ≈10,7:1 sobre SURFACE e ≈9,2:1 sobre SURFACE_RAISED). O nome técnico “PairIP” não aparece na interface; pode aparecer só no relatório de diagnóstico/logcat.

**Texto único do aviso** (o mesmo nos três lugares, para o usuário reconhecer): “Usa a verificação de licença do Google Play e fecha no espaço virtual.”

**Diálogo de confirmação compartilhado** (AlertDialog + `UiTheme.dialog`, botões nas cores padrão do diálogo — desde 17/12/2026 positivo ACCENT e negativo TEXT; não recolorir para DANGER, porque não é ação destrutiva; cancelável por toque fora/Voltar, que equivale a Cancelar):
- Título: “{nome} fecha no espaço virtual” (sem nome conhecido: “Este app fecha no espaço virtual”).
- Mensagem: “Este app usa a verificação de licença do Google Play. No espaço virtual essa verificação não passa, então ele mostra uma tela de licença e fecha. O Virtual Lab não contorna essa proteção.” + linha em branco + “Adicione só se quiser testar mesmo assim.”
- Botões: positivo “Adicionar mesmo assim” (segue o fluxo normal de adicionar) / negativo “Cancelar”.

#### 1. Seletor “Adicionar app” (InstalledAppsDialog, modo virtual)

- A detecção roda no mesmo worker que carrega a lista, antes de publicá-la; a linha só aparece quando a detecção concluiu com resultado positivo. Falha de leitura = sem aviso (nunca mostrar “verificando” nem palpite).
- Linha do aviso: TextView 13sp WARNING, sem negrito e sem `accessibilityHeading`, inserida no card logo após a linha “APK único”/“Conjunto de APKs” e antes de “Já está no espaço virtual” (padding 0/0/0/8dp, quebra livre, sem `maxLines`).
- Botão continua **habilitado** com o texto “Adicionar ao espaço”, sempre SECONDARY (mesmo que o item também fosse detectado como GG). Toque → fecha o seletor e abre o diálogo de confirmação; só “Adicionar mesmo assim” chama `addInstalled`.
- contentDescription do botão: “Adicionar {nome} ao espaço virtual. Atenção: fecha no espaço virtual.”
- Item já adicionado e protegido: mostra o aviso e “Já está no espaço virtual”; botão desabilitado “Adicionado” (como hoje).
- Não reordenar nem esconder itens protegidos; o filtro de busca não muda.

#### 2. Fluxo “Arquivo APK” (VirtualSpacePanel.addApk)

- Status ao copiar/verificar: “Lendo o arquivo…” (MUTED, com ProgressBar). Depois da cópia, verificar o arquivo (`getPackageArchiveInfo` com GET_ACTIVITIES; nome via `applicationInfo.loadLabel` com `sourceDir`/`publicSourceDir` apontando para a cópia).
- Sem proteção (ou leitura inconclusiva): seguir direto, status “Adicionando {nome} ao espaço virtual…” (sem nome: o texto atual “Adicionando arquivo ao espaço virtual…”).
- Com proteção: esconder o ProgressBar, limpar o status, manter as ações desabilitadas e mostrar o diálogo compartilhado.
  - “Adicionar mesmo assim” → status “Adicionando {nome} ao espaço virtual…” e fluxo normal (sucesso/erro como já especificado).
  - “Cancelar”/Voltar/toque fora → apagar a cópia temporária, liberar as ações e mostrar no status (MUTED, região viva POLITE já existente) “{nome} não foi adicionado.” (sem nome: “O arquivo não foi adicionado.”).
  - A cópia temporária também é apagada se o painel fechar com o diálogo aberto.

#### 3. Cartão de app já no espaço virtual (VirtualSpacePanel.appCard)

- Detecção feita no worker de `list()`/`reloadList()` antes do `render()`, para o cartão não “pular” depois de desenhado.
- Linha do aviso: 14sp WARNING, entre a linha de identidade e os botões (topMargin 12dp; os botões mantêm 12dp acima). Sem caixa, ícone ou cor de fundo extra.
- **Abrir** continua habilitado, mesmo texto e descrição de estados (“Abrindo…”), mas passa de PRIMARY para **SECONDARY**: a hierarquia visual não deve sugerir que vai funcionar. Nenhuma confirmação ao abrir (o usuário já confirmou ao adicionar; não insistir).
- contentDescription de Abrir: “Abrir {nome} no espaço virtual. Atenção: usa a verificação de licença do Google Play e fecha no espaço virtual.” Remover não muda.
- Apps adicionados antes desta versão recebem o aviso normalmente (a detecção lê o app instalado no espaço/no celular).

#### O que NÃO fazer

- Não usar DANGER, ACCENT (vermelho), emoji, ícone de alerta nem a palavra “erro”: não é falha do usuário nem do Virtual Lab.
- Não desabilitar “Adicionar ao espaço” nem “Abrir”, não esconder nem rebaixar o app na lista.
- Não oferecer “contornar”, “remover proteção”, links para tutoriais, APKs modificados ou loja.
- Não culpar o jogo nem o usuário (“o jogo bloqueia você”, “cópia pirata”, “jogo incompatível com o Virtual Lab”).
- Não repetir o diálogo a cada “Abrir”; não usar toast; não mostrar “PairIP” ou o nome da activity na interface principal.
- Não mostrar o aviso sem detecção confirmada nem trocar o aviso por veredicto de sucesso.

Revisão por captura obrigatória: seletor com item protegido, diálogo (fonte 1.0 e 1.5), cartão protegido e TalkBack lendo o botão Abrir com o aviso.

### Atualização, apoio ao canal e idiomas (17/12/2026)

Decisões do usuário: o projeto fica público no GitHub (`rodrigoGGmods/virtual-lab`), o app avisa quando há versão nova, ganha um botão discreto de apoio ao canal do YouTube e passa a seguir o idioma do celular (inglês, espanhol, hindi e português). Nenhuma cor nova. Esta seção acrescenta um único tipo de botão aos tokens.

#### Novo tipo de botão: QUIET (neutro discreto)

`UiTheme.QUIET = 5`: mesmas dimensões e padding de `UiTheme.button` (altura mínima 52dp, texto em frase, `sans-serif-medium`), fundo transparente, texto MUTED, ripple padrão (`0x1FFFFFFF` desde 17/12/2026; antes `0x2266D3F5`), sem contorno. Desabilitado: texto MUTED com fundo SURFACE_RAISED (padrão atual). Usado só para ações de baixa prioridade não destrutivas (“Agora não”, apoio ao canal). Não usar TAB nem QUIET_DANGER para isso.

#### 1. Aviso de nova versão

**Comportamento**
- Consulta em segundo plano `GET https://api.github.com/repos/rodrigoGGmods/virtual-lab/releases/latest` (sem token) ao abrir o app (`onCreate`), no máximo uma vez a cada 6 horas; reutilizar o último resultado guardado dentro desse intervalo. Timeout de 8 s.
- Versão publicada = `tag_name` sem o “v” inicial; comparar número a número (0.15.10 > 0.15.9). Mostrar o aviso só se: a versão publicada for maior que a `versionName` instalada, a Release não for rascunho nem pré-lançamento e tiver ao menos um asset `.apk`.
- Sem rede, timeout, limite da API (403/429), JSON inválido ou versão igual/menor: **não mostrar nada** — nem erro, nem toast, nem “verificando”.
- Enquanto consulta: nada visível. O resultado só aparece quando concluído.
- O aviso mostrado não depende de rede depois; se a consulta seguinte falhar, o último resultado válido (dentro de 6 h) continua valendo.

**Posição**: somente na tela “Espaço virtual”, como cartão logo **depois do cartão de sobreposição e antes do rótulo “No espaço virtual”** (entre os itens 5 e 6 da estrutura). Ele aparece abaixo das ações principais, então nunca empurra “Adicionar app” nem fica no lugar de um toque em andamento. Não aparece em Laboratório/Diagnóstico. O selo de versão do cabeçalho não muda (continua só “0.15.2”, cinza, sem ponto, sem cor, vindo de `versionName`).

**Cartão** (helper `card()` atual: SURFACE, raio 18, padding 16/14, margens 4/14):
1. Rótulo 13sp MUTED (desde 17/12/2026; antes ACCENT, que agora é vermelho e daria tom de alarme), normal, sem título acessível: “Atualização”.
2. Título 16sp TEXT medium, `accessibilityHeading`, 2dp abaixo do rótulo: “Nova versão disponível”.
3. Texto 14sp MUTED, 6dp abaixo: “A versão {nova} já está no GitHub. Você está usando a {atual}. Baixe o APK e instale por cima: seus apps e dados no espaço virtual continuam.”
4. Linha de botões (12dp acima), mesmo padrão de Abrir/Remover: **Baixar no GitHub** (SECONDARY, peso 1) + **Agora não** (QUIET, largura do conteúdo, 8dp à esquerda). Com fontScale > 1,25, empilhar: Baixar em largura total e Agora não em largura total 4dp abaixo.
- “Baixar no GitHub” abre o `html_url` da Release com `ACTION_VIEW` (navegador do sistema). Não baixa nem instala nada pelo app. O cartão continua visível depois do toque (o usuário pode voltar sem ter baixado).
- Se não houver navegador (`ActivityNotFoundException`): linha 13sp WARNING, selecionável, 8dp abaixo dos botões, dentro do cartão: “Não foi possível abrir o navegador. Acesse github.com/rodrigoGGmods/virtual-lab/releases.”
- “Agora não” esconde o cartão e grava a versão dispensada; o cartão só volta quando surgir uma Release **maior** que a dispensada. Sem confirmação.
- contentDescription: Baixar “Baixar a versão {nova} no GitHub. Abre o navegador.”; Agora não “Ocultar o aviso da versão {nova}”.
- Acessibilidade: o cartão **não** é região viva (não interromper o TalkBack na abertura); fica encontrável pelo título. Números de versão nunca são traduzidos nem localizados.

**Não fazer**: não bloquear o uso (sem diálogo, sem tela cheia, sem botão desabilitado), não baixar/instalar sozinho, não usar notificação, toast, badge vermelho ou ponto no selo de versão, não repetir o aviso de uma versão dispensada, não mostrar notas da Release em Markdown, não dizer “obrigatório”/“desatualizado”, não mostrar falha de consulta. A frase “seus apps e dados… continuam” só vale enquanto as Releases forem assinadas com a mesma chave; se a chave mudar, o texto precisa ser revisto antes.

#### 2. Botão “Apoie o canal no YouTube”

- Posição: último elemento da tela “Espaço virtual”, abaixo de **Laboratório e diagnóstico**, 16dp acima, 8dp abaixo (o padding inferior de 24dp do conteúdo continua). Centralizado horizontalmente, largura do conteúdo.
- Componente: botão QUIET, texto 14sp MUTED (sobrescrever os 15sp padrão), sem ícone, sem logo, sem vermelho do YouTube.
- Texto: “Apoie o canal no YouTube”. contentDescription: “Apoie o canal @rodrigogg3019 no YouTube. Abre o YouTube.”
- Ação: `ACTION_VIEW` com `https://www.youtube.com/@rodrigogg3019` (o Android escolhe o app do YouTube ou o navegador). Sem `setPackage` forçado.
- Falha (`ActivityNotFoundException`): texto 13sp MUTED, selecionável, centralizado, 4dp abaixo do botão: “Não foi possível abrir o link. Acesse youtube.com/@rodrigogg3019.” Não usar a linha de estado do topo (fica fora da vista).
- Não fazer: sem pop-up, diálogo ou lembrete pedindo apoio; sem repetir em outras telas, no cartão de atualização ou em diálogos; sem contador de inscritos; sem logo/ícone de marca de terceiros copiado; sem PRIMARY/SECONDARY; sem “Inscreva-se” ou urgência. Não aparece em Laboratório/Diagnóstico.

#### 3. Idiomas

**Regra de idioma**: a interface segue o idioma do celular. Suportados: português (`values-pt`, usa os textos pt-BR também em pt-PT), espanhol (`values-es`), hindi (`values-hi`); qualquer outro idioma usa inglês, que é o `values/` padrão. Não criar seletor de idioma na interface. Enquanto não houver idioma da direita para a esquerda suportado, usar `android:supportsRtl="false"` (hoje está `true`: num celular em árabe o layout espelharia com texto em inglês).

**Fonte dos textos**: as especificações deste DESIGN.md continuam escritas em pt-BR e são a fonte. Cada texto vira um recurso em `strings.xml`; en/es/hi são traduções dessa fonte. Ao mudar um texto aqui, atualizar as quatro línguas na mesma entrega. Todos os textos visíveis, contentDescriptions e diálogos são traduzidos, inclusive Laboratório/Diagnóstico. Mensagens cruas do motor, logcat e o conteúdo técnico dos relatórios salvos não são traduzidos.

**Regras de layout e tipografia**
- Nunca truncar: sem `ellipsize`/`singleLine` em texto de interface; a única exceção continua sendo a mensagem do motor (6 linhas + “Ver detalhes”). Botões aceitam até 2 linhas e altura adaptável.
- Pares de botões lado a lado (Adicionar app/Arquivo APK, Abrir/Remover, Baixar/Agora não) mantêm a regra atual de empilhar com fontScale > 1,25. Textos de botão traduzidos devem caber em ~22 caracteres; se uma tradução quebrar em 3 linhas a 1,0, encurtar a tradução, não diminuir a fonte.
- Sem maiúsculas forçadas: nada de `setAllCaps(true)`/`toUpperCase()` em tempo de execução. O rótulo “ESPAÇO VIRTUAL” da tela de erro vira recurso já escrito em maiúsculas por idioma (en “VIRTUAL SPACE”, es “ESPACIO VIRTUAL”, hi “वर्चुअल स्पेस” — o hindi não tem maiúsculas).
- Hindi: fonte do sistema (`sans-serif` → Noto Sans Devanagari por fallback), mesmos tamanhos, nunca menores. Não desligar `setFallbackLineSpacing` (padrão ligado com targetSdk 28). Como `UiTheme.text` usa `includeFontPadding(false)`, conferir na captura se matras e conjuntos são cortados; se forem, usar `includeFontPadding(true)` quando o idioma for hindi.
- Frases com nome ou número: recurso com marcadores posicionais (`%1$s`, `%2$s`), nunca concatenar pedaços (a ordem muda: hindi coloca o verbo no fim). Contagem “N apps” com `getQuantityString` (plurals).
- Numerais: algarismos 0–9 em todas as línguas, inclusive hindi. Versões (`0.15.2`) e endereços (github.com/…, youtube.com/@…) são literais, nunca formatados por locale.
- Datas (se algum dia aparecerem): `DateFormat` do sistema com o locale atual; nunca `dd/MM/yyyy` fixo.
- Não traduzir: Virtual Lab, GameGuardian, Google Play, GitHub, YouTube, APK, root, anti-cheat, Xiaomi, nomes de pacote. Nomes de configurações do sistema (ex.: “Exibir janelas pop-up” da Xiaomi) devem usar o rótulo que o próprio sistema mostra naquele idioma; conferir no aparelho.
- Espanhol neutro latino-americano, tratamento “tú”, verbo “agregar”. Inglês simples, sem gírias. Hindi coloquial com termos de tecnologia em transliteração (ऐप, वर्शन, डाउनलोड).

**Glossário**: espaço virtual = virtual space / espacio virtual / वर्चुअल स्पेस; adicionar = add / agregar / जोड़ें; app = app / app / ऐप; versão = version / versión / वर्शन; sobreposição = display over other apps / mostrar sobre otras apps / दूसरे ऐप के ऊपर दिखाएँ.

**Traduções de referência** (hindi: *a revisar por falante nativo* antes de publicar como definitivo)

| Chave / texto pt-BR | en | es | hi (a revisar) |
|---|---|---|---|
| Espaço virtual (aba “Voltar ao espaço virtual”/navegação; o título da tela foi removido em 17/12/2026) | Virtual space | Espacio virtual | वर्चुअल स्पेस |
| ~~Apps adicionados aqui rodam juntos dentro do Virtual Lab. É assim que o GameGuardian consegue ver o jogo sem root.~~ (removido em 17/12/2026) | Apps added here run together inside Virtual Lab. That's how GameGuardian can see the game without root. | Las apps que agregas aquí se ejecutan juntas dentro de Virtual Lab. Así GameGuardian puede ver el juego sin root. | यहाँ जोड़े गए ऐप Virtual Lab के अंदर एक साथ चलते हैं। इसी तरह GameGuardian बिना रूट के गेम को देख पाता है। |
| Adicionar app | Add app | Agregar app | ऐप जोड़ें |
| Arquivo APK | APK file | Archivo APK | APK फ़ाइल |
| No espaço virtual | In the virtual space | En el espacio virtual | वर्चुअल स्पेस में |
| 1 app / %d apps | 1 app / %d apps | 1 app / %d apps | 1 ऐप / %d ऐप |
| Abrir | Open | Abrir | खोलें |
| Abrindo… | Opening… | Abriendo… | खुल रहा है… |
| Remover | Remove | Quitar | हटाएँ |
| Usa a verificação de licença do Google Play e fecha no espaço virtual. | Uses Google Play license verification and closes in the virtual space. | Usa la verificación de licencias de Google Play y se cierra en el espacio virtual. | Google Play लाइसेंस जाँच का इस्तेमाल करता है और वर्चुअल स्पेस में बंद हो जाता है। |
| %1$s fecha no espaço virtual | %1$s closes in the virtual space | %1$s se cierra en el espacio virtual | %1$s वर्चुअल स्पेस में बंद हो जाता है |
| Este app fecha no espaço virtual | This app closes in the virtual space | Esta app se cierra en el espacio virtual | यह ऐप वर्चुअल स्पेस में बंद हो जाता है |
| Este app usa a verificação de licença do Google Play. No espaço virtual essa verificação não passa, então ele mostra uma tela de licença e fecha. O Virtual Lab não contorna essa proteção.\n\nAdicione só se quiser testar mesmo assim. | This app uses Google Play license verification. In the virtual space this check doesn't pass, so it shows a license screen and closes. Virtual Lab doesn't bypass this protection.\n\nAdd it only if you want to test it anyway. | Esta app usa la verificación de licencias de Google Play. En el espacio virtual esta verificación no pasa, así que muestra una pantalla de licencia y se cierra. Virtual Lab no evade esta protección.\n\nAgrégala solo si quieres probarla de todos modos. | यह ऐप Google Play लाइसेंस जाँच का इस्तेमाल करता है। वर्चुअल स्पेस में यह जाँच पास नहीं होती, इसलिए यह लाइसेंस स्क्रीन दिखाकर बंद हो जाता है। Virtual Lab इस सुरक्षा को बायपास नहीं करता।\n\nइसे सिर्फ़ तभी जोड़ें जब आप फिर भी टेस्ट करना चाहें। |
| Adicionar mesmo assim | Add anyway | Agregar de todos modos | फिर भी जोड़ें |
| Cancelar | Cancel | Cancelar | रद्द करें |
| Atualização | Update | Actualización | अपडेट |
| Nova versão disponível | New version available | Nueva versión disponible | नया वर्शन उपलब्ध है |
| A versão %1$s já está no GitHub. Você está usando a %2$s. Baixe o APK e instale por cima: seus apps e dados no espaço virtual continuam. | Version %1$s is available on GitHub. You're using %2$s. Download the APK and install it over this one: your apps and data in the virtual space stay. | La versión %1$s ya está en GitHub. Estás usando la %2$s. Descarga el APK e instálalo encima: tus apps y datos del espacio virtual se conservan. | वर्शन %1$s GitHub पर उपलब्ध है। आप %2$s इस्तेमाल कर रहे हैं। APK डाउनलोड करें और इसी के ऊपर इंस्टॉल करें: वर्चुअल स्पेस में आपके ऐप और डेटा बने रहेंगे। |
| Baixar no GitHub | Download on GitHub | Descargar en GitHub | GitHub से डाउनलोड करें |
| Agora não | Not now | Ahora no | अभी नहीं |
| Baixar a versão %1$s no GitHub. Abre o navegador. (descrição) | Download version %1$s on GitHub. Opens the browser. | Descargar la versión %1$s en GitHub. Abre el navegador. | GitHub से वर्शन %1$s डाउनलोड करें। ब्राउज़र खुलेगा। |
| Ocultar o aviso da versão %1$s (descrição) | Hide the notice for version %1$s | Ocultar el aviso de la versión %1$s | वर्शन %1$s की सूचना छिपाएँ |
| Não foi possível abrir o navegador. Acesse github.com/rodrigoGGmods/virtual-lab/releases. | Couldn't open the browser. Go to github.com/rodrigoGGmods/virtual-lab/releases. | No se pudo abrir el navegador. Visita github.com/rodrigoGGmods/virtual-lab/releases. | ब्राउज़र नहीं खुल सका। github.com/rodrigoGGmods/virtual-lab/releases पर जाएँ। |
| Apoie o canal no YouTube | Support the channel on YouTube | Apoya el canal en YouTube | YouTube पर चैनल को सपोर्ट करें |
| Apoie o canal @rodrigogg3019 no YouTube. Abre o YouTube. (descrição) | Support the @rodrigogg3019 channel on YouTube. Opens YouTube. | Apoya el canal @rodrigogg3019 en YouTube. Abre YouTube. | YouTube पर @rodrigogg3019 चैनल को सपोर्ट करें। YouTube खुलेगा। |
| Não foi possível abrir o link. Acesse youtube.com/@rodrigogg3019. | Couldn't open the link. Go to youtube.com/@rodrigogg3019. | No se pudo abrir el enlace. Visita youtube.com/@rodrigogg3019. | लिंक नहीं खुल सका। youtube.com/@rodrigogg3019 पर जाएँ। |

Os demais textos já especificados neste arquivo são traduzidos pelo implementador seguindo o glossário e estas regras; os de hindi ficam marcados como a revisar.

**Revisão por captura obrigatória**: cartão de atualização (1,0 e 1,5), botão do YouTube no fim da tela, e a tela “Espaço virtual” + diálogo de licença em en, es e hi (hindi a 1,0 e 1,5, conferindo corte de matras), além de TalkBack lendo os botões do cartão de atualização.

### Identidade vermelho e preto, logo e tela inicial enxuta (17/12/2026)

Pedido do usuário: tirar da tela inicial o título/introdução e o cartão “Antes de usar”, criar uma logo para o app e adotar vermelho e preto como cores padrão. Esta subseção **substitui**: a tabela “Tokens de cor” e a direção “azul profundo e ciano” (0.3.0); o item 2 (título “Espaço virtual” + frase) e o item 8/“Aviso de compatibilidade” da estrutura do espaço virtual; o ripple `0x2266D3F5`; a cor ACCENT do rótulo “Atualização” e da linha “Preparando o espaço virtual…”. O restante (tipografia, espaçamentos, tipos de botão, acessibilidade, textos) continua valendo.

#### 1. Paleta (fonte única: `UiTheme.java`)

| Token | Hex | `Color.rgb` | Uso |
|---|---|---|---|
| BACKGROUND | `#0B0B0C` | 11, 11, 12 | Fundo das telas, barras do sistema, fundo do ícone |
| SURFACE | `#1C191A` | 28, 25, 26 | Cartões, selo de versão, diálogos |
| SURFACE_RAISED | `#2A2527` | 42, 37, 39 | Botão SECONDARY, aba selecionada, desabilitado, slot de ícone |
| TEXT | `#F6F1F1` | 246, 241, 241 | Texto principal |
| MUTED | `#BCB2B3` | 188, 178, 179 | Texto secundário, QUIET, desabilitado |
| ACCENT | `#FF4D4F` | 255, 77, 79 | Vermelho da marca: botão PRIMARY, aba selecionada, selo GameGuardian, rótulos superiores, ProgressBar, botão positivo de diálogo, fallback “APK”, logo |
| ACCENT_INK | `#140506` | 20, 5, 6 | Texto sobre o botão vermelho (preto avermelhado) |
| LINE | `#433A3D` | 67, 58, 61 | Contorno do SECONDARY e linhas discretas |
| SUCCESS | `#9CE6C3` | 156, 230, 195 | Continua verde, sem mudança |
| WARNING | `#EFCF94` | 239, 207, 148 | Continua âmbar, sem mudança |
| DANGER | `#FFB1C1` | 255, 177, 193 | Rosa claro: erros e ações destrutivas (só texto) |

Neutros com leve tom quente para combinar com o vermelho; nada de azul. Ripple de todos os botões: `0x1FFFFFFF` (branco 12%), neutro e visível tanto no vermelho quanto no preto (substitui `0x2266D3F5`). Barras de status e navegação: `BACKGROUND` `#0B0B0C` em todas as Activities (MainActivity, GenericHostActivity, GuestHostActivity, GenericErrorScreen, GuestErrorScreen), ícones claros do tema Material escuro. No Android 15+ com edge-to-edge a cor vem do fundo do root, também BACKGROUND.

**Texto do botão vermelho**: preto (`ACCENT_INK`), não branco. Um único vermelho não consegue ter contraste ≥ 4,5:1 com texto branco *e* ao mesmo tempo como texto sobre o fundo escuro (branco sobre `#FF4D4F` = 3,27:1, reprovado). Preto sobre vermelho é também o par da identidade.

**Contraste WCAG (texto normal, mínimo 4,5:1)**

| Texto | sobre BACKGROUND | sobre SURFACE | sobre SURFACE_RAISED |
|---|---|---|---|
| TEXT | 17,59 | 15,60 | 13,48 |
| MUTED | 9,52 | 8,44 | 7,30 |
| ACCENT | 6,02 | 5,34 | 4,62 |
| SUCCESS | 13,60 | 12,07 | 10,43 |
| WARNING | 13,14 | 11,65 | 10,07 |
| DANGER | 11,53 | 10,23 | 8,84 |

ACCENT_INK sobre ACCENT: 6,10:1. MUTED desabilitado sobre SURFACE_RAISED: 7,30:1. Separação não textual: SURFACE/BACKGROUND 1,13; SURFACE_RAISED/BACKGROUND 1,30; LINE/SURFACE 1,59 (cartões dependem também do raio e do espaçamento, como antes). ACCENT sobre SURFACE_RAISED (aba selecionada) passa com folga pequena: não escurecer ACCENT nem clarear SURFACE_RAISED sem recalcular.

**Perigo distinto do vermelho da marca** — três regras juntas, nunca só a cor:
1. Tom: ACCENT é vermelho saturado (luminância 0,27); DANGER é rosa claro (luminância 0,57). Contraste entre os dois 1,92:1, distinguíveis por claridade e saturação.
2. Papel: ACCENT é marca/ação e **nunca** colore mensagem de estado ou erro. DANGER é **só texto** (QUIET_DANGER sem preenchimento, botão destrutivo de diálogo, mensagens de falha), nunca preenchimento. Logo, “botão vermelho cheio” = ação principal; “texto rosa sem fundo” = destrutivo/erro.
3. Palavra: toda falha/ação destrutiva já tem verbo explícito (“Remover”, “Não foi possível…”).

Consequências para o implementador:
- `UiTheme.dialog`: botão positivo ACCENT; negativo e neutro **TEXT** (antes ACCENT). No diálogo de remoção, o positivo continua recolorido para DANGER, então “Remover” (rosa) e “Cancelar” (branco) não competem. No diálogo de licença, “Adicionar mesmo assim” ACCENT e “Cancelar” TEXT.
- Estados em andamento usam MUTED, não ACCENT: “Preparando o espaço virtual…” (VirtualSpacePanel), “Abrindo teste…” e “Teste em andamento” (LaboratoryPanel). O ProgressBar continua com tinta ACCENT.
- Rótulo “Atualização” do cartão de nova versão: MUTED (vermelho daria tom de urgência, contra a regra do cartão).
- Mantêm ACCENT: aba selecionada, selo “GameGuardian” (seletor e cartão), rótulos superiores “EXECUÇÃO EXPERIMENTAL”/“LABORATÓRIO”/“ESPAÇO VIRTUAL”, fallback “APK” do ícone, ProgressBar, botão PRIMARY.
- O aviso de licença do Google Play continua WARNING (agora 11,65:1 sobre SURFACE e 10,07:1 sobre SURFACE_RAISED). Não passa para vermelho.
- Fixture (`labfixture/.../CounterActivity.java`): por regra ela repete os tokens aprovados; atualizar TEXT, MUTED, ACCENT, fundo/superfícies e ripple para os valores acima na mesma entrega (baixa prioridade, não bloqueia).
- Nenhuma outra cor avulsa. Se ACCENT mudar, atualizar também as cores fixas dos vetores da logo.

#### 2. Tela inicial enxuta

- Remover o título grande “Espaço virtual” (28sp) e a frase “Apps adicionados aqui rodam juntos…”. Remover o cartão “Antes de usar” inteiro. Apagar as strings órfãs correspondentes nos quatro idiomas, se existirem. (No código-fonte desta pasta em 17/12/2026 esses elementos já não aparecem em VirtualSpacePanel nem em `strings.xml`; conferir no build que vai para o celular.)
- Nada precisa migrar: o “por que” está no estado vazio (“Adicione o GameGuardian e o jogo… Os dois precisam estar aqui dentro.”); o risco de jogo recusar aparece no momento certo — antes de adicionar (aviso de licença) e ao falhar (“Alguns jogos recusam abrir em espaço virtual ou com o GameGuardian presente. O Virtual Lab não contorna essas proteções.”). Não criar substituto, tooltip ou rodapé com o texto removido.
- Nova ordem do topo: cabeçalho (logo + “Virtual Lab” + versão) → espaçador 12dp → linha de estado (só ocupa espaço quando tem texto; com texto vazio fica GONE) → ações **Adicionar app / Arquivo APK** (14dp acima) → sobreposição → atualização → “No espaço virtual” + contagem → lista/vazio → Ferramentas → apoio ao canal. A ação principal fica visível sem rolar.

#### 3. Logo

Conceito original: **moldura arredondada aberta** (o espaço virtual) com um **V** maciço no centro (Virtual) e um **bloco branco** no canto aberto (o app entrando no espaço). Vermelho `#FF4D4F` sobre preto `#0B0B0C`; bloco `#F6F1F1`. Sem relação com logos de GameGuardian, Android, YouTube ou outras marcas. Sem texto dentro do ícone.

Geometria (grade 108): moldura = traço 5 com pontas redondas, cantos raio 12, de (30,30) a (78,78), aberta entre (60,30) e (78,48); V = polígono (40,42)(47,5,42)(54,56,86)(60,5,42)(68,42)(57,5,66)(50,5,66); bloco = quadrado 10×10 em (67,31), raio 2,5. Tudo dentro do círculo seguro de 66dp (ponto mais distante ≈ 32,5dp do centro). Referência: `documentacao/logo.svg`.

Arquivos (validados com `xml.etree` e `aapt2 compile`):
- `app/src/main/res/drawable/ic_launcher_foreground.xml` — vector 108dp.
- `app/src/main/res/drawable/ic_launcher_background.xml` — vector 108dp preenchido com `#0B0B0C`.
- `app/src/main/res/drawable/ic_launcher_monochrome.xml` — mesmas formas em uma cor (ícone temático do Android 13+).
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml` — `adaptive-icon` com background, foreground e monochrome. minSdk 26: não há PNG por densidade.
- `app/src/main/res/drawable/logo_mark.xml` — recorte 54×54 da grade (27..81), 28dp, sem fundo, para o cabeçalho.

Manifesto: em `<application>`, `android:icon="@mipmap/ic_launcher"` e `android:roundIcon="@mipmap/ic_launcher_round"`.

**Cabeçalho**: `ImageView` com `R.drawable.logo_mark`, 28×28dp, à esquerda de “Virtual Lab”, centralizado verticalmente na linha (`brand` já usa `CENTER_VERTICAL`), margem direita 10dp, sem fundo, sem tint, `scaleType` FIT_CENTER. Decorativa: `setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO)` e `contentDescription` nulo (o nome “Virtual Lab” já é lido logo ao lado). Padding do cabeçalho inalterado (20/16/20/4); “Virtual Lab” continua 20sp TEXT medium com peso 1; selo de versão inalterado (12sp MUTED sobre SURFACE, raio 8). A logo não é tocável. Não colocar a logo em outras telas, diálogos ou cartões.

**Revisão por captura obrigatória**: ícone no launcher (máscara redonda e squircle da Xiaomi), ícone temático ligado no Android 13+, cabeçalho com a logo, tela inicial vazia e com lista na nova paleta, aba selecionada em Laboratório/Diagnóstico, diálogo de remoção (Remover rosa × Cancelar branco), diálogo de licença, cartão de atualização e fonte 1,5.
