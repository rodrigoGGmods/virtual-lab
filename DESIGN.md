# Design do Virtual GG (antes Virtual Lab)

> Desde 17/12/2026 o nome do app na interface é **Virtual GG**. As seções antigas ainda citam “Virtual Lab”; leia como “Virtual GG” (regras em “Nome Virtual GG e relatório de erro”, no fim do arquivo).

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
- Não traduzir: Virtual GG (antes Virtual Lab), GameGuardian, Google Play, GitHub, YouTube, APK, root, anti-cheat, Xiaomi, nomes de pacote. Nomes de configurações do sistema (ex.: “Exibir janelas pop-up” da Xiaomi) devem usar o rótulo que o próprio sistema mostra naquele idioma; conferir no aparelho.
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

### Nome Virtual GG e relatório de erro (17/12/2026)

Decisões do usuário: o app passa a se chamar **Virtual GG** e ganha um relatório de erro que o próprio usuário revisa e envia por e-mail ao desenvolvedor (`labslabs1299@gmail.com`). Nenhuma cor nova, nenhum tipo de botão novo: usa a paleta vermelho/preto e os tipos PRIMARY/SECONDARY/QUIET já existentes.

#### 1. Nome “Virtual GG”

- É nome próprio: **não é traduzido** nem transliterado (fica em letras latinas também no hindi). Escrita exata “Virtual GG”: G maiúsculos, sem hífen, sem ponto, nunca “VirtualGG”, “Virtual G.G.” ou “VGG”.
- Recurso único `app_name` = `Virtual GG` com `translatable="false"`, só em `values/strings.xml`. O manifesto usa `android:label="@string/app_name"`: isso muda o rótulo no launcher, em Configurações > Apps, na tela de sobreposição e nos recentes. O nome cabe no rótulo do launcher sem corte.
- O cabeçalho (logo + nome + versão) lê `app_name`; mesmo tamanho e estilo (20sp TEXT medium). A logo continua a mesma (o V de “Virtual” vale para o nome novo).
- Trocar “Virtual Lab” por “Virtual GG” em **todo** texto visível, nos 4 idiomas, sem reescrever o resto da frase: sobreposição (`overlay_text`, `overlay_xiaomi`, `overlay_allowed`, `overlay_manual`), licença (`license_dialog_message`), falha ao abrir (`open_failed`), LaboratoryPanel (“quando você voltar ao Virtual Lab”), Diagnóstico (“processos do Virtual Lab”), GoogleEnvironment (“UID do Virtual Lab”) e a primeira linha dos relatórios (“Virtual GG 0.x.y”). Nome sugerido do arquivo do Diagnóstico: `virtual-gg-relatorio.txt`. Use um marcador (`%1$s` com `app_name`) ou o nome literal; não concatenar.
- **Não muda**: pacote `br.com.virtuallab`, nomes de classes (`VirtualLabApplication`), tag de log, repositório `rodrigoGGmods/virtual-lab` e os links do GitHub mostrados na interface (são endereços reais).
- Textos que ficam estranhos e como tratar:
  - “O GameGuardian roda dentro do Virtual GG…” lê como “GG dentro do GG” para quem conhece a sigla. Aceitável; para não piorar, **nunca abreviar GameGuardian como “GG” na interface** (selo, seletor e textos continuam “GameGuardian” por extenso).
  - O nome não pode sugerir produto oficial do GameGuardian: não usar o ícone, as cores nem o logotipo do GG; a logo atual já é própria.
  - Português: com artigo masculino (“o Virtual GG”, “ao Virtual GG”, “do Virtual GG”). Espanhol: sem artigo, como já era (“Virtual GG no evade…”). Inglês: sem artigo; possessivo “Virtual GG’s permissions”. Hindi: “Virtual GG के अंदर”, “Virtual GG को”.
  - Na sobreposição, “ative Virtual GG” só confere se o rótulo do sistema também for “Virtual GG”: trocar `android:label` na mesma entrega.

#### 2. Relatório de erro — princípios

- O usuário **sempre** vê o relatório inteiro antes. O envio só acontece no app de e-mail dele, quando ele mesmo toca em Enviar lá. Nada é enviado automaticamente, em segundo plano, por rede própria do app ou na próxima abertura.
- Destinatário fixo `labslabs1299@gmail.com` (visível na prévia). Assunto, corpo e anexo `.txt` preenchidos.
- Conteúdo do relatório: erro (mensagem + stack, quando houver), versão do app, modelo/Android/ABI/idioma, apps no espaço virtual e as últimas linhas do registro do próprio app (mesmo UID, então inclui GameGuardian e jogos do espaço).
- O corpo técnico do relatório, o assunto e o corpo do e-mail ficam em **inglês fixo** (não traduzidos), para o desenvolvedor e para usuários de qualquer idioma entenderem a prévia. Só a interface ao redor (cartão, botões, diálogos) é traduzida.

#### 3. Pontos de entrada

**Ordem da tela “Espaço virtual” atualizada**: cabeçalho → linha de estado → **Tentar novamente** (condicional) → **Enviar erro ao desenvolvedor** (condicional, ponto 2) → Adicionar app / Arquivo APK → **cartão de fechamento inesperado** (condicional, ponto 1) → sobreposição → atualização → “No espaço virtual” + contagem → lista/vazio → “Ferramentas”: Laboratório e diagnóstico → **Relatar um problema** (ponto 3) → Apoie o canal no YouTube.

**Ponto 1 — Depois de um fechamento inesperado**
- Captura: `UncaughtExceptionHandler` grava o erro (horário, thread, stack, versão) e repassa ao handler padrão. O cartão só vale para fechamentos dos processos do **próprio app** (processo principal e `:black`). Fechamentos de processos convidados (`:p0`, `:p1`… = jogo/GG dentro do espaço) **não** geram o cartão “O Virtual GG fechou”, porque não foi o Virtual GG que fechou; eles aparecem só no registro, que vai no ponto 3.
- Posição: logo **depois** da linha Adicionar app/Arquivo APK e **antes** do cartão de sobreposição e do de atualização (se os dois existirem, o de erro vem primeiro). A ação principal continua visível sem rolar. Só na tela “Espaço virtual”.
- Cartão (helper `card()`: SURFACE, raio 18, padding 16/14, margens 4/14). **Não** é região viva (não interromper o TalkBack ao abrir o app):
  1. Rótulo 13sp MUTED normal: “Fechamento inesperado”.
  2. Título 16sp TEXT medium, `accessibilityHeading`, 2dp abaixo: “O Virtual GG fechou por um erro”.
  3. Texto 14sp MUTED, 6dp abaixo: “Da última vez, o app fechou sozinho. Envie o erro ao desenvolvedor para ajudar a corrigir. Você confere o relatório antes de enviar.”
  4. Botões **sempre empilhados** (o texto do botão passa de 22 caracteres), 12dp acima: **Enviar erro ao desenvolvedor** (SECONDARY, largura total) e **Descartar** (QUIET, largura total, 4dp abaixo).
- Sem DANGER nem ACCENT no cartão: o fechamento já passou, o tom é de ajuda, não de alarme (mesmo padrão do cartão de atualização).
- Só o fechamento **mais recente** gera cartão (um novo substitui o anterior). Identificador = horário do registro.
- “Descartar” esconde o cartão e grava o identificador como dispensado: **esse fechamento nunca mais gera cartão**. Sem confirmação.
- “Enviar…” abre a prévia. Quando o app de e-mail é aberto com sucesso, o fechamento fica marcado como tratado e o cartão some (o app não sabe se o e-mail foi enviado; não perguntar). Se o usuário cancelar a prévia, o cartão continua.
- O último fechamento, mesmo dispensado, continua no relatório do ponto 3 por 7 dias, na seção “Last crash”; depois é apagado.

**Ponto 2 — Erro na linha de estado**
- Aparece quando a linha de estado mostra um erro de ação: motor não iniciou (`engine_not_started`), não adicionou (`add_failed_named`, `add_file_failed`), não removeu (`remove_failed`), não abriu (`open_failed`, que é WARNING) e falhas de recarregar a lista/achar o GameGuardian (DANGER). **Não** aparece para mensagens de andamento, sucesso, “não foi adicionado” (cancelamento do usuário) nem `overlay_manual` (instrução, não erro). Implementar com um método explícito, ex. `sayError(texto, cor, throwable)`, em vez de deduzir pela cor.
- Componente: botão **QUIET** “Enviar erro ao desenvolvedor”, texto 14sp (como o do YouTube), largura do conteúdo, alinhado à esquerda, 4dp abaixo da linha de estado (ou do **Tentar novamente**, quando ele existir). Aceita 2 linhas.
- Visível **somente enquanto aquela mensagem de erro estiver na tela**; qualquer novo `say()` o esconde. O relatório leva a mensagem mostrada + o stack da exceção que a gerou.
- Não anunciar o botão como região viva (a linha de estado já é POLITE); contentDescription “Enviar este erro ao desenvolvedor. Mostra o relatório antes de enviar.”

**Ponto 3 — Sempre disponível (“Relatar um problema”)**
- Para problemas sem erro técnico (jogo fecha sozinho, GG não vê o jogo). Posição: na área “Ferramentas” da tela “Espaço virtual”, logo abaixo de **Laboratório e diagnóstico** (que mantém 8dp abaixo), botão **SECONDARY** largura total “Relatar um problema”. O botão do YouTube continua o último, 16dp abaixo.
- Não duplicar em Laboratório/Diagnóstico nem em diálogos. O “Salvar relatório” do Diagnóstico continua igual (é outro relatório, salvo em arquivo).
- contentDescription: “Relatar um problema ao desenvolvedor, por exemplo um jogo que fecha sozinho. Mostra o relatório antes de enviar.”

**Preparação**: ao tocar em qualquer dos três botões, ele fica desabilitado com o texto “Preparando o relatório…” enquanto o worker junta os dados (sem ProgressBar extra, sem percentual). Depois volta ao texto normal e a prévia abre. Se o registro não puder ser lido, a prévia abre mesmo assim, com a seção do registro dizendo `(log unavailable: <motivo>)`.

#### 4. Prévia antes de enviar

Componente: `AlertDialog` + `UiTheme.dialog`, com `setView` de um **ScrollView** (o diálogo limita a altura e os botões ficam sempre visíveis). Conteúdo do LinearLayout interno, padding 24/8/24/8:
1. Título do diálogo: “Enviar erro ao desenvolvedor” (pontos 1 e 2) ou “Relatar um problema” (ponto 3).
2. Texto 14sp MUTED: “Confira o que vai no relatório. Nada é enviado agora: o relatório abre no seu app de e-mail e só é enviado quando você tocar em Enviar lá.”
3. 8dp abaixo, 13sp MUTED, selecionável: “Para: labslabs1299@gmail.com”.
4. 16dp abaixo, rótulo 14sp TEXT medium “O que você estava fazendo? (opcional)” + `EditText` multilinha logo abaixo (6dp): 16sp TEXT, hint MUTED “Ex.: abri o jogo e ele fechou depois da tela de carregamento”, fundo SURFACE_RAISED raio 13 com contorno LINE, padding 12dp, `minLines` 3, altura adaptável, `inputType` texto multilinha com autocorreção, limite 1000 caracteres, `labelFor` apontando para o campo. Sem foco automático nem teclado aberto ao mostrar o diálogo. No ponto 3 o campo vem primeiro na leitura e é o que mais importa; continua opcional.
5. 12dp abaixo, aviso de privacidade 13sp MUTED: ver texto na tabela (“O relatório tem…”).
6. 16dp abaixo, rótulo 14sp TEXT medium `accessibilityHeading` “Conteúdo do relatório” + caixa SURFACE_RAISED raio 13, padding 12dp, com o relatório completo em `TextView` **monoespaçado** (`Typeface.MONOSPACE`) 13sp MUTED, selecionável, quebra de linha normal (sem rolagem horizontal), sem `maxLines`. Somente leitura: o usuário não edita o relatório; para tirar algo, cancela.
- Botões: positivo **Enviar por e-mail** (ACCENT); negativo **Cancelar** (TEXT). Cancelável por Voltar/toque fora (= Cancelar, nada é enviado; o texto digitado é descartado).
- fontScale 1,5: tudo rola dentro do ScrollView; o AlertDialog empilha os botões sozinho se não couberem; nada truncado.
- O relatório mostrado na prévia é **exatamente** o que vai no anexo (mais a nota digitada, inserida na seção “User note”).

**Envio**
- `Intent.ACTION_SEND`, tipo `text/plain`, com `setSelector(new Intent(ACTION_SENDTO, Uri.parse("mailto:")))` para listar só apps de e-mail; `EXTRA_EMAIL` = {labslabs1299@gmail.com}; `EXTRA_SUBJECT`; `EXTRA_TEXT` (resumo); `EXTRA_STREAM` com o `.txt` via FileProvider (`content://`, `FLAG_GRANT_READ_URI_PERMISSION`), arquivo `virtual-gg-report.txt` no cache, apagado na próxima preparação. Chooser com título “Escolha o app de e-mail”.
- Assunto (fixo, inglês): `Virtual GG {versão} - crash report` (ponto 1), `Virtual GG {versão} - error report` (ponto 2), `Virtual GG {versão} - problem report` (ponto 3).
- Corpo (fixo, inglês, curto): nota do usuário (ou “-”), primeira linha do erro (ou “none”), aparelho e Android, e “Full report attached: virtual-gg-report.txt”. O registro longo vai só no anexo.
- Formato do anexo (inglês, chaves fixas): `Virtual GG report` / `Type: crash | action error | user report` / `When: <ISO 8601 com fuso>` / `App: Virtual GG <versionName> (<versionCode>), br.com.virtuallab` / `Device: <fabricante> <modelo>` / `Android: <release> (API <n>)` / `ABI: <lista>; process 64-bit|32-bit` / `Language: <tag BCP 47>` / `Apps in virtual space (<n>): <nome> - <pacote> - <versão>[ - Google Play license]` / `User note:` / `Error:` (mensagem + stack) / `Last crash:` (só no ponto 3, se houver nos últimos 7 dias) / `Recent app log (last 500 lines):`. Datas aqui são técnicas (ISO), não seguem a regra de data da interface.
- Registro: só o do próprio UID do app, últimas 500 linhas, no máximo ~200 KB. Antes de mostrar, mascarar de forma conservadora endereços de e-mail (`[email]`) e valores após chaves como `token`, `password`, `passwd`, `auth`, `authorization`, `cookie`, `session` (`[redacted]`). O texto mascarado é o mesmo na prévia e no anexo.

**Sem app de e-mail** (`ActivityNotFoundException` ou nenhum resolvedor): fechar a prévia e abrir outro AlertDialog + `UiTheme.dialog`:
- Título “Nenhum app de e-mail encontrado”; mensagem 16sp MUTED “Copie o relatório e envie para o endereço abaixo por qualquer app de e-mail ou pelo navegador.”; abaixo, o endereço 16sp TEXT **selecionável** `labslabs1299@gmail.com`.
- Botões: positivo **Copiar relatório** (copia o relatório completo, com a nota, via ClipboardManager; o diálogo continua aberto) e negativo **Fechar**. Android 13+: o sistema já confirma a cópia; abaixo do 13, toast curto “Relatório copiado.” (única exceção a toast nesta seção).
- Se o anexo não puder ser criado, enviar mesmo assim com o relatório inteiro no corpo, cortado em ~100 KB com a linha `[truncated]`; não mostrar erro ao usuário por isso.

#### 5. Acessibilidade e tamanhos

- Alvos 52dp (botões do app) e 48dp (botões do diálogo), texto em frase, sem caixa alta, até 2 linhas nos botões; nada com `ellipsize`.
- Títulos com `accessibilityHeading` (título do cartão, “Conteúdo do relatório”). Rótulo do campo ligado por `labelFor`. O cartão de fechamento e a prévia não são regiões vivas.
- Contraste: todos os textos novos usam TEXT/MUTED sobre SURFACE/SURFACE_RAISED (≥ 7,30:1) e ACCENT/TEXT nos botões do diálogo, como já validado.
- Hindi: mesma regra de `includeFontPadding` da seção de idiomas; o texto monoespaçado em devanágari usa o fallback do sistema.

#### 6. O que NÃO fazer

- Não enviar nada automaticamente, em segundo plano, por HTTP próprio, na próxima abertura ou “depois de X segundos”; não pré-selecionar envio; não mandar sem a prévia.
- Não coletar contas Google, e-mail do usuário, IMEI, número de série, Android ID, número de telefone, operadora, IP/Wi-Fi, localização, lista de apps do celular fora do espaço virtual, conteúdo de arquivos, área de transferência ou capturas de tela.
- Não repetir o cartão de um fechamento já descartado ou enviado; não mostrar cartão para fechamento de app convidado; não usar diálogo, notificação, toast ou badge para chamar atenção ao erro.
- Não usar DANGER/ACCENT no cartão de fechamento nem no botão do ponto 2; não usar PRIMARY nesses botões (o vermelho cheio continua só para Adicionar app/Abrir/sobreposição).
- Não prometer correção (“será corrigido”, “resposta em 24 h”) nem culpar o usuário/jogo. Não dizer que o relatório é anônimo (ele sai do e-mail do usuário).
- Não traduzir o relatório técnico, o assunto nem o corpo do e-mail; não traduzir “Virtual GG”.

#### 7. Textos (fonte pt-BR; hi *a revisar por falante nativo*)

| Chave sugerida | pt-BR | en | es | hi (a revisar) |
|---|---|---|---|---|
| `app_name` (não traduzível) | Virtual GG | Virtual GG | Virtual GG | Virtual GG |
| `crash_label` | Fechamento inesperado | Unexpected close | Cierre inesperado | अचानक बंद हुआ |
| `crash_title` | O Virtual GG fechou por um erro | Virtual GG closed because of an error | Virtual GG se cerró por un error | Virtual GG एक एरर की वजह से बंद हो गया |
| `crash_text` | Da última vez, o app fechou sozinho. Envie o erro ao desenvolvedor para ajudar a corrigir. Você confere o relatório antes de enviar. | Last time, the app closed on its own. Send the error to the developer to help fix it. You can review the report before sending. | La última vez, la app se cerró sola. Envía el error al desarrollador para ayudar a corregirlo. Revisas el informe antes de enviarlo. | पिछली बार ऐप अपने-आप बंद हो गया था। इसे ठीक करने में मदद के लिए एरर डेवलपर को भेजें। भेजने से पहले आप रिपोर्ट देख सकते हैं। |
| `send_error` (botão e título da prévia) | Enviar erro ao desenvolvedor | Send error to developer | Enviar error al desarrollador | एरर डेवलपर को भेजें |
| `crash_dismiss` | Descartar | Dismiss | Descartar | छोड़ें |
| `crash_send_desc` | Enviar o erro ao desenvolvedor. Mostra o relatório antes de enviar. | Send the error to the developer. Shows the report before sending. | Enviar el error al desarrollador. Muestra el informe antes de enviarlo. | एरर डेवलपर को भेजें। भेजने से पहले रिपोर्ट दिखाता है। |
| `crash_dismiss_desc` | Descartar o aviso deste erro | Dismiss the notice for this error | Descartar el aviso de este error | इस एरर की सूचना छिपाएँ |
| `status_send_desc` | Enviar este erro ao desenvolvedor. Mostra o relatório antes de enviar. | Send this error to the developer. Shows the report before sending. | Enviar este error al desarrollador. Muestra el informe antes de enviarlo. | यह एरर डेवलपर को भेजें। भेजने से पहले रिपोर्ट दिखाता है। |
| `report_problem` (botão e título da prévia) | Relatar um problema | Report a problem | Reportar un problema | समस्या बताएँ |
| `report_problem_desc` | Relatar um problema ao desenvolvedor, por exemplo um jogo que fecha sozinho. Mostra o relatório antes de enviar. | Report a problem to the developer, for example a game that closes on its own. Shows the report before sending. | Reportar un problema al desarrollador, por ejemplo un juego que se cierra solo. Muestra el informe antes de enviarlo. | डेवलपर को समस्या बताएँ, जैसे कोई गेम जो अपने-आप बंद हो जाता है। भेजने से पहले रिपोर्ट दिखाता है। |
| `report_preparing` | Preparando o relatório… | Preparing the report… | Preparando el informe… | रिपोर्ट तैयार हो रही है… |
| `report_intro` | Confira o que vai no relatório. Nada é enviado agora: o relatório abre no seu app de e-mail e só é enviado quando você tocar em Enviar lá. | Check what goes in the report. Nothing is sent now: the report opens in your email app and is only sent when you tap Send there. | Revisa lo que va en el informe. No se envía nada ahora: el informe se abre en tu app de correo y solo se envía cuando tocas Enviar allí. | देखें कि रिपोर्ट में क्या जाएगा। अभी कुछ नहीं भेजा जाता: रिपोर्ट आपके ईमेल ऐप में खुलेगी और वहाँ भेजें पर टैप करने पर ही जाएगी। |
| `report_to` | Para: %1$s | To: %1$s | Para: %1$s | किसे: %1$s |
| `report_note_label` | O que você estava fazendo? (opcional) | What were you doing? (optional) | ¿Qué estabas haciendo? (opcional) | आप क्या कर रहे थे? (वैकल्पिक) |
| `report_note_hint` | Ex.: abri o jogo e ele fechou depois da tela de carregamento | E.g.: I opened the game and it closed after the loading screen | Ej.: abrí el juego y se cerró después de la pantalla de carga | जैसे: मैंने गेम खोला और लोडिंग स्क्रीन के बाद वह बंद हो गया |
| `report_privacy` | O relatório tem o erro (se houver), a versão do app, o modelo do celular, a versão do Android, o idioma, os apps do espaço virtual e as últimas linhas do registro do app. O registro pode ter nomes e mensagens dos apps do espaço virtual. O Virtual GG não inclui contas, senhas, número de telefone, IMEI nem seus arquivos. | The report has the error (if any), the app version, the phone model, the Android version, the language, the apps in the virtual space and the last lines of the app's log. The log may contain names and messages from apps in the virtual space. Virtual GG doesn't include accounts, passwords, phone number, IMEI or your files. | El informe tiene el error (si hay), la versión de la app, el modelo del teléfono, la versión de Android, el idioma, las apps del espacio virtual y las últimas líneas del registro de la app. El registro puede tener nombres y mensajes de las apps del espacio virtual. Virtual GG no incluye cuentas, contraseñas, número de teléfono, IMEI ni tus archivos. | रिपोर्ट में एरर (अगर हो), ऐप का वर्शन, फ़ोन का मॉडल, Android वर्शन, भाषा, वर्चुअल स्पेस के ऐप और ऐप लॉग की आख़िरी लाइनें होती हैं। लॉग में वर्चुअल स्पेस के ऐप के नाम और संदेश हो सकते हैं। Virtual GG अकाउंट, पासवर्ड, फ़ोन नंबर, IMEI या आपकी फ़ाइलें शामिल नहीं करता। |
| `report_content` | Conteúdo do relatório | Report content | Contenido del informe | रिपोर्ट की सामग्री |
| `report_send` | Enviar por e-mail | Send by email | Enviar por correo | ईमेल से भेजें |
| `cancel` (existente) | Cancelar | Cancel | Cancelar | रद्द करें |
| `report_chooser` | Escolha o app de e-mail | Choose an email app | Elige una app de correo | ईमेल ऐप चुनें |
| `no_email_title` | Nenhum app de e-mail encontrado | No email app found | No se encontró una app de correo | कोई ईमेल ऐप नहीं मिला |
| `no_email_message` | Copie o relatório e envie para o endereço abaixo por qualquer app de e-mail ou pelo navegador. | Copy the report and send it to the address below from any email app or from the browser. | Copia el informe y envíalo a la dirección de abajo desde cualquier app de correo o desde el navegador. | रिपोर्ट कॉपी करें और किसी भी ईमेल ऐप या ब्राउज़र से नीचे दिए पते पर भेजें। |
| `copy_report` | Copiar relatório | Copy report | Copiar informe | रिपोर्ट कॉपी करें |
| `close` | Fechar | Close | Cerrar | बंद करें |
| `report_copied` (toast < Android 13) | Relatório copiado. | Report copied. | Informe copiado. | रिपोर्ट कॉपी हो गई। |

Glossário acrescentado: relatório = report / informe / रिपोर्ट; erro = error / error / एरर; desenvolvedor = developer / desarrollador / डेवलपर; registro (log) = log / registro / लॉग.

**Revisão por captura obrigatória**: cartão de fechamento (1,0 e 1,5), linha de estado com erro + botão QUIET, rodapé com “Relatar um problema”, prévia (topo e fim rolado, 1,0 e 1,5, hindi), diálogo sem app de e-mail, rótulo “Virtual GG” no launcher e em Configurações > Apps, cabeçalho, e o e-mail aberto no Gmail com destinatário, assunto e anexo. TalkBack: cartão, campo opcional e botões da prévia.


### Abertura confiável e uso contínuo (0.19.0)

Cobre só textos e estados; não anuncia correção nem compatibilidade. Sem cores, tamanhos de botão ou componentes novos. **Proibido** em qualquer texto desta seção: “funciona com todos os jogos”, “nunca mais fecha”, “resolve”, “garante”, “mais rápido”, e qualquer menção a passar por anti-cheat ou Play Integrity.

#### 1. Tela de abertura (motor: `LauncherActivity`, `activity_launcher.xml`)

O motor não acessa `UiTheme`; repetir os valores em XML.

- Fundo `#0B0B0C` (BACKGROUND) no layout, no `windowBackground` e nas barras do sistema de `LauncherTheme`, com ícones claros nas barras. O branco atual some (evita o clarão entre a tela inicial e o jogo).
- Estrutura: `ScrollView` (`fillViewport`) com `LinearLayout` vertical centralizado, padding 24dp: ícone 96dp; nome 20sp `#F6F1F1` `sans-serif-medium`, centralizado, 16dp acima; `ProgressBar` indeterminado 24dp, tinta `#FF4D4F`, 20dp acima, desde o início; dica 14sp `#BCB2B3` centralizada, largura máxima 320dp, 16dp acima.
- **0 a 15 s**: dica `INVISIBLE` (reserva o espaço; nada pula). **Aos 15 s**: `launch_slow_hint` aparece com alfa de 200 ms. Sem percentual, contador ou botão; Voltar continua funcionando.
- **Falha**: assim que o motor devolver erro, fechar a tela + Toast `launch_failed`. **60 s sem o app aparecer**: fechar + Toast `launch_timeout` (texto diferente, porque o app ainda pode estar carregando). Ambos `LENGTH_LONG` e só um Toast por abertura. Toast é exceção aqui: a tela já fechou. Textos curtos, pois o Android 12+ corta Toast em 2 linhas.
- `onPause`/`onDestroy` cancelam os dois tempos: se o app abriu ou o usuário saiu, não mostrar Toast. O tempo conta do início da abertura e não recomeça ao girar a tela.
- fontScale > 1,25: nada é truncado (sem `maxLines`); em paisagem a tela rola.
- Acessibilidade: ícone `importantForAccessibility="no"` (remover “default icon”); nome é título; ProgressBar com `contentDescription` = `launch_opening_desc`; dica com `accessibilityLiveRegion="polite"`. Sem ícone disponível, deixar o espaço vazio.
- Strings: padrão em inglês no motor (`values/`), com as mesmas chaves nas quatro pastas do app, que sobrescrevem as do motor.

#### 2. App original ausente ou em atualização (ao tocar em Abrir)

- Posição: linha de estado existente, via `say(texto, UiTheme.WARNING)`; **não** usar `sayError`: são situações esperadas, sem “Enviar erro ao desenvolvedor”. Também não usar `open_failed`, que culparia proteções do jogo.
- Removido/não encontrado: `open_original_missing`. Atualização confirmada (há instalação em andamento desse pacote): `open_original_updating`. Na dúvida, usar o primeiro. Não se aplica a apps vindos de Arquivo APK com cópia própria no espaço.
- O botão volta de “Abrindo…” para **Abrir**, habilitado; não abrir a tela do item 1, não tentar sozinho, não remover o cartão nem os dados. Nenhum botão novo. O texto afirma que os dados continuam guardados: só publicar se o motor realmente os preservar.
- Como a linha fica no topo e o cartão pode estar fora da tela, rolar suavemente até ela ao mostrar a mensagem.
- fontScale > 1,25: a mensagem quebra livremente; remover `setMaxLines(6)` para estes dois textos (ou conferir que cabem a 1,5). Região viva POLITE já existente anuncia o texto; sem `contentDescription` extra.

#### 3. Cartão “segundo plano” (`VirtualSpacePanel`)

- **Quando**: motor pronto, ao menos um app no espaço, `isIgnoringBatteryOptimizations` falso e não dispensado. No máximo um pedido por vez: fica oculto enquanto o cartão de fechamento, o pedido de sobreposição ou o de atualização estiver visível (a linha “Sobreposição permitida” não conta). Reavaliar em `render()`, em `onResume()` e quando esses cartões mudarem.
- **Posição**: depois de `updateCard` e antes de “No espaço virtual”.
- **Componentes**: `card(this)`; `background_label` 13sp MUTED; `background_title` 16sp TEXT medium (2dp acima, título acessível); `background_text` 14sp MUTED (6dp acima). Se `Build.MANUFACTURER` for “xiaomi” (sem diferenciar caixa), `background_xiaomi` em outro `label` 14sp MUTED, 6dp acima. Sem ícone, WARNING ou vermelho.
- **Botões** (12dp acima, igual ao cartão de atualização): **Abrir configurações** SECONDARY, peso 1; **Agora não** QUIET, largura do conteúdo, 8dp à esquerda. fontScale > 1,25: empilhados, largura total, 4dp entre eles.
- **Abrir configurações**: `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`; não usar o pedido direto nem a permissão `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Se a tela não existir, mostrar `background_open_failed` 13sp WARNING no cartão, 8dp abaixo dos botões. Ao voltar isento, o cartão some sem mensagem de sucesso; se não, continua.
- **Agora não**: grava em `SharedPreferences` e oculta para sempre, inclusive após atualizar o app. Reaproveitar `update_not_now` no rótulo; a descrição diz que o aviso não volta.
- Não é região viva e não rouba o foco.

#### 4. Textos (fonte pt-BR; hi *a revisar por falante nativo*)

`%1$s` = nome do app. Em `strings.xml`, escapar apóstrofos e aspas.

| Chave | pt | en | es | hi (a revisar) |
|---|---|---|---|---|
| `launch_opening_desc` (descrição) | Abrindo %1$s | Opening %1$s | Abriendo %1$s | %1$s खुल रहा है |
| `launch_slow_hint` | A primeira abertura pode demorar, principalmente em jogos grandes. Aguarde. | The first launch can take a while, especially for large games. Please wait. | La primera apertura puede tardar, sobre todo en juegos grandes. Espera. | पहली बार खुलने में समय लग सकता है, ख़ासकर बड़े गेम में। इंतज़ार करें। |
| `launch_failed` (Toast) | Não foi possível abrir %1$s. | Couldn't open %1$s. | No se pudo abrir %1$s. | %1$s नहीं खुल सका। |
| `launch_timeout` (Toast) | %1$s ainda não abriu. Tente de novo. | %1$s hasn't opened yet. Try again. | %1$s aún no se abrió. Inténtalo de nuevo. | %1$s अभी तक नहीं खुला। फिर से कोशिश करें। |
| `open_original_missing` | O app %1$s não foi encontrado no celular. Instale-o de novo e toque em Abrir. Seus dados no espaço virtual continuam guardados. | %1$s wasn't found on the phone. Install it again and tap Open. Your data in the virtual space is still saved. | No se encontró la app %1$s en el teléfono. Instálala de nuevo y toca Abrir. Tus datos del espacio virtual siguen guardados. | %1$s फ़ोन में नहीं मिला। इसे फिर से इंस्टॉल करें और खोलें पर टैप करें। वर्चुअल स्पेस में आपका डेटा सुरक्षित रखा है। |
| `open_original_updating` | O app %1$s está sendo atualizado no celular. Espere terminar e toque em Abrir. Seus dados no espaço virtual continuam guardados. | %1$s is being updated on the phone. Wait for it to finish and tap Open. Your data in the virtual space is still saved. | La app %1$s se está actualizando en el teléfono. Espera a que termine y toca Abrir. Tus datos del espacio virtual siguen guardados. | %1$s फ़ोन में अपडेट हो रहा है। पूरा होने दें, फिर खोलें पर टैप करें। वर्चुअल स्पेस में आपका डेटा सुरक्षित रखा है। |
| `background_label` | Segundo plano | Background | Segundo plano | बैकग्राउंड |
| `background_title` | Manter funcionando em segundo plano | Keep running in the background | Mantener en segundo plano | बैकग्राउंड में चालू रखें |
| `background_text` | Alguns celulares fecham o Virtual GG para economizar bateria. Para reduzir isso, abra as configurações, procure Virtual GG em todos os apps e desative a otimização de bateria. Pode gastar mais bateria. | Some phones close Virtual GG to save battery. To reduce this, open settings, find Virtual GG under all apps and turn off battery optimization. It may use more battery. | Algunos teléfonos cierran Virtual GG para ahorrar batería. Para reducirlo, abre los ajustes, busca Virtual GG en todas las apps y desactiva la optimización de batería. Puede gastar más batería. | कुछ फ़ोन बैटरी बचाने के लिए Virtual GG को बंद कर देते हैं। इसे कम करने के लिए सेटिंग खोलें, सभी ऐप में Virtual GG ढूँढें और बैटरी ऑप्टिमाइज़ेशन बंद करें। बैटरी ज़्यादा खर्च हो सकती है। |
| `background_xiaomi` | Na Xiaomi, ative também “Início automático” nas configurações do app Virtual GG. | On Xiaomi, also turn on “Autostart” in Virtual GG's app settings. | En Xiaomi, activa también “Inicio automático” en los ajustes de la app Virtual GG. | Xiaomi पर, Virtual GG की ऐप सेटिंग में “ऑटोस्टार्ट” भी चालू करें। |
| `background_open_settings` | Abrir configurações | Open settings | Abrir ajustes | सेटिंग खोलें |
| `background_open_settings_desc` (descrição) | Abrir as configurações de otimização de bateria do celular | Open the phone's battery optimization settings | Abrir los ajustes de optimización de batería del teléfono | फ़ोन की बैटरी ऑप्टिमाइज़ेशन सेटिंग खोलें |
| `update_not_now` (existente) | Agora não | Not now | Ahora no | अभी नहीं |
| `background_dismiss_desc` (descrição) | Agora não. Oculta este aviso e não mostra de novo. | Not now. Hides this notice and doesn't show it again. | Ahora no. Oculta este aviso y no lo vuelve a mostrar. | अभी नहीं। यह सूचना छिप जाएगी और फिर नहीं दिखेगी। |
| `background_open_failed` | Não foi possível abrir essa tela. Procure Virtual GG nas configurações de bateria do celular. | Couldn't open that screen. Look for Virtual GG in the phone's battery settings. | No se pudo abrir esa pantalla. Busca Virtual GG en los ajustes de batería del teléfono. | वह स्क्रीन नहीं खुल सकी। फ़ोन की बैटरी सेटिंग में Virtual GG ढूँढें। |

**Revisão por captura obrigatória**: abertura antes e depois de 15 s (retrato e paisagem), Toasts com nome longo, as duas mensagens da linha de estado e o cartão (com e sem Xiaomi), em 1,0 e 1,5, incluindo hindi. TalkBack: dica aos 15 s, linha de estado e botões do cartão. Conferir o rótulo “Início automático” no aparelho.

### Cartão Google Play Services (0.20.0)

Prioridade: fechamento, sobreposição pendente, atualização, Play Services, segundo plano. Os dois últimos nunca aparecem junto de outro pedido. O do Play Services aparece com motor pronto e livre, um app além do GameGuardian, suporte no celular e serviço ausente no espaço. Botões no padrão do cartão “segundo plano”; “Agora não” (`gms_dismiss_desc`) vale até adicionar outro app. Durante a instalação, o segundo plano continua oculto. Não citar jogos pelo nome sem teste registrado. Hindi a revisar por falante nativo.

### Scripts, editor .lua e um aviso por vez (0.21.0)

Especificação do agente de design. Implementada na 0.21.0; capturas em 1,0 conferidas em retrato e paisagem, faltam as de 1,5 e com teclado. Na faixa de ferramentas do editor, os botões não têm fundo e os desligados usam LINE: o estilo desligado comum parecia mais forte que o ligado. Pedido do usuário: importar scripts `.lua` do celular para o espaço virtual, ler e editar dentro do app, explicar o aviso do GameGuardian sobre espaço “não optimizado” e mostrar um aviso por vez na tela inicial. O Virtual GG guarda e edita o arquivo; **quem executa o script é o GameGuardian**.

#### 1. Entrada, volta e estrutura

- **Tela inicial**: botão **Scripts** (SECONDARY, largura total), 8dp abaixo da linha Adicionar app / Arquivo APK; a linha passa a ter margem inferior 0 e o botão 14dp. Não depende da lista de apps e continua habilitado durante uma instalação.
- **Duas Activities novas**, `ScriptsActivity` e `ScriptEditorActivity`, ambas `exported="false"`, no processo principal, com barras e fundo BACKGROUND. Não usar o `ScrollView` da MainActivity: o editor precisa da própria rolagem.
- **Voltar**: botão **Voltar** (QUIET) no canto superior esquerdo e o Voltar do sistema fazem o mesmo. Editor → Scripts → tela inicial, com a posição da lista preservada.
- Insets: `systemBars`, `displayCutout` e, nestas telas, também `ime`. Abaixo da API 30, `adjustResize`.
- Girar a tela não pode interromper a importação nem perder texto, cursor, rolagem ou histórico de desfazer.

#### 2. Tela Scripts

Margem lateral 20dp. De cima para baixo, com cabeçalho fixo e o restante rolável:

1. Linha com **Voltar** + título “Scripts” (20sp TEXT medium, título acessível, 8dp à esquerda).
2. **Importar scripts** (PRIMARY, largura total, 12dp acima). É o único PRIMARY da tela.
3. Linha de estado (14sp, 12dp acima, região viva POLITE, GONE quando vazia), com `ProgressBar` 24dp ACCENT à esquerda durante a importação.
4. Cartão “Onde achar no GameGuardian” (SURFACE, raio 18, padding 16/14, 14dp acima): título 16sp TEXT medium; texto 14sp MUTED 6dp abaixo; caminho `/sdcard/Scripts` em 14sp TEXT monoespaçado, selecionável, 8dp abaixo; nota do caminho longo em 13sp MUTED, 6dp abaixo. Sempre visível, inclusive com a lista vazia.
5. “Seus scripts” (20sp TEXT medium, título acessível, 18dp acima) + contagem 14sp MUTED, 4dp abaixo.
6. Lista em ordem alfabética, sem diferenciar maiúsculas. Só arquivos `.lua` diretamente na pasta; não listar subpastas. Reler em `onResume`, porque o GameGuardian também pode gravar ali.

**Cartão de script**: SURFACE, raio 18, padding 16/12/8/12, margem inferior 10dp, altura mínima 72dp. À esquerda (peso 1), nome 16sp TEXT medium, com quebra livre, e 4dp abaixo “{tamanho} · {data}” 13sp MUTED (`Formatter.formatShortFileSize` e `DateFormat` do sistema). À direita, **Excluir** (QUIET_DANGER, largura do conteúdo). O cartão inteiro, fora do Excluir, abre o script e tem o ripple padrão. Com fontScale > 1,25, Excluir desce para a linha de baixo, alinhado à esquerda.

**Ações por script**: abrir (toque no cartão) e excluir. Exportar fica no editor. Renomear, duplicar, compartilhar e criar script novo ficam fora desta versão.

**Excluir**: diálogo `scripts_delete_title`, positivo recolorido para DANGER, negativo Cancelar. Depois, estado `scripts_deleted` (SUCCESS). Falha: `scripts_delete_failed` (DANGER) e o cartão permanece.

#### 3. Importação e estados

- `ACTION_OPEN_DOCUMENT`, `CATEGORY_OPENABLE`, tipo `*/*`, `EXTRA_ALLOW_MULTIPLE` verdadeiro; tratar `getClipData()` e `getData()`. `.lua` não tem tipo MIME confiável: não filtrar no seletor, conferir a extensão (sem diferenciar maiúsculas) depois da escolha. Sem seletor: `file_picker_unavailable`, que já existe.
- Cada arquivo é gravado em temporário e só depois recebe o nome final. Um erro não interrompe os demais. O original no celular não muda.

| Situação | O que aparece |
|---|---|
| Carregando a lista | `ProgressBar` + `scripts_loading` (MUTED) |
| Vazio | Cartão SURFACE raio 20, padding 20: `scripts_empty_title` 20sp + `scripts_empty_text` 14sp MUTED. Sem segundo botão de importar |
| Seleção cancelada | Nada muda, nenhuma mensagem |
| Importando | Botão desabilitado; `ProgressBar` + `scripts_importing` com a contagem real de arquivos, sem percentual |
| Concluído | `scripts_imported` (SUCCESS), visível até a próxima ação; lista atualizada |
| Parte ou todos falharam | A linha de sucesso, se houver, e abaixo uma linha 14sp DANGER por arquivo: “{nome}: {motivo}” |
| Extensão diferente de `.lua` | Motivo `scripts_reason_not_lua` |
| Maior que 20 MB | Motivo `scripts_reason_too_big`; conferir também durante a cópia, pois o tamanho informado pode faltar |
| Leitura ou gravação falhou | Motivo `scripts_reason_read` ou `scripts_reason_space`, conforme a causa real |
| Pasta indisponível | `scripts_folder_failed` (DANGER) + **Tentar novamente** (SECONDARY); Importar desabilitado |

**Nome repetido**: se o conteúdo for idêntico, contar como importado, sem regravar. Se for diferente, um só diálogo para todos os repetidos, antes de gravar esses arquivos: título `scripts_conflict_title`; mensagem com os nomes (até 5 e “e mais N”). Positivo **Manter os dois** (ACCENT; grava `nome (2).lua`, próximo número livre), neutro **Substituir** (recolorido para DANGER) e negativo **Pular repetidos** (TEXT). Voltar ou toque fora = pular. Substituir nunca é o padrão. Dois arquivos com o mesmo nome na mesma seleção são numerados.

**Script compilado ou binário** (começa com `1B 4C 75 61` ou contém byte `00`): importar normalmente, pois o GameGuardian pode aceitá-lo. No cartão, a segunda linha ganha “· Compilado”. Tocar abre um diálogo informativo (`scripts_binary_*`, botão Fechar), não o editor. Não tentar descompilar.

**Texto maior que 256 KB**: importar normalmente; tocar abre o diálogo `scripts_large_*`. O limite evita travar o editor e deve ser medido em celular real antes de subir.

#### 4. Editor

**Abre em modo de leitura**, sem teclado e sem cursor: dá para rolar, selecionar e copiar sem mudar nada por engano. **Editar** libera a escrita e mostra o teclado. Depois disso o mesmo botão vira **Salvar**, desabilitado quando não há mudanças.

**Retrato**
1. Barra superior BACKGROUND, padding 8/4, altura mínima 56dp: **Voltar** (QUIET); nome (16sp TEXT medium, peso 1, até 2 linhas, corte no meio, nome completo na `contentDescription`; exceção à regra de não truncar) com o estado 13sp logo abaixo; **Editar** (SECONDARY) ou **Salvar** (PRIMARY).
2. Faixa de ferramentas SURFACE, padding 4/0, em `HorizontalScrollView`, botões QUIET 14sp: **Desfazer** e **Refazer** (só ao editar, desabilitados quando não há o que fazer), **Quebrar linhas** e **Exportar**.
3. Área de código com todo o espaço restante.

**Paisagem**: barra e faixa viram uma linha só, na ordem Voltar, nome e estado, ferramentas (roláveis), Editar/Salvar; o nome fica com 1 linha. Com o teclado aberto, sobram pelo menos 3 linhas de código a 1,0; se faltar altura, ocultar a linha de estado, nunca Salvar. Usar `IME_FLAG_NO_EXTRACT_UI` e `IME_FLAG_NO_FULLSCREEN`.

**Área de código**
- Um único `EditText` próprio, que desenha a coluna de números; não sincronizar dois componentes. `Typeface.MONOSPACE`, 14sp, entrelinha 1,3, sem ligaduras, fundo BACKGROUND, padding 12dp à direita e 8dp em cima e embaixo.
- Números: 12sp monoespaçado `#A3999B`, à direita da coluna, largura do maior número + 8dp de cada lado, separador de 1dp LINE. A coluna fica fixa na rolagem horizontal. Linha do cursor (só ao editar): fundo SURFACE e número em TEXT.
- **Rolagem horizontal por padrão**, para preservar a indentação; **Quebrar linhas** alterna, usa `setSelected` (texto ACCENT quando ligado) e fica gravado como preferência. Com fontScale > 1,25, ligada por padrão. Na linha quebrada, o número aparece só no primeiro trecho.
- Rolagem vertical e horizontal com inércia; o `EditText` padrão não tem. O cursor fica sempre visível acima do teclado.
- `TYPE_CLASS_TEXT | TYPE_TEXT_FLAG_MULTI_LINE | TYPE_TEXT_FLAG_NO_SUGGESTIONS`: sem correção, maiúscula automática ou aspas curvas. Enter repete a indentação da linha anterior.
- Desfazer/refazer: agrupar digitação contínua, guardar até 100 passos e restaurar o cursor. Aplicar cor não conta como edição.

**Realce** (tokens novos `SYNTAX_*` em `UiTheme`, de uso exclusivo do editor; exceção à regra de não criar cores)

| Token | Cor | Sobre o fundo `#0B0B0C` | Sobre a linha atual `#1C191A` | Sobre a seleção `#4A2529` |
|---|---|---|---|---|
| Texto comum, operadores (TEXT) | `#F6F1F1` | 17,59 | 15,60 | 11,82 |
| `SYNTAX_KEYWORD`: `local`, `function`, `if`, `end`… | `#FF8A8C` | 8,68 | 7,70 | 5,84 |
| `SYNTAX_GG`: `gg.` e o nome seguinte, em negrito | `#7FD6E8` | 11,89 | 10,54 | 7,99 |
| `SYNTAX_STRING`: `"…"`, `'…'`, `[[…]]` | `#9CE6C3` | 13,60 | 12,07 | 9,14 |
| `SYNTAX_NUMBER`: números, `true`, `false`, `nil` | `#EFCF94` | 13,14 | 11,65 | 8,83 |
| `SYNTAX_COMMENT`: `--` e `--[[…]]`; números de linha | `#A3999B` | 7,11 | 6,31 | 4,78 |
| `SYNTAX_SELECTION`: só fundo da seleção | `#4A2529` | – | – | – |

- Todos passam de 4,5:1. Vale para qualquer nome depois de `gg.`, inclusive constantes; o realce não verifica se a função existe nem aponta erro.
- `gg.` dentro de texto ou comentário não é realçado. Blocos longos com `=` (`[==[…]==]`) e aspas escapadas contam.
- Analisar fora da thread de interface, 200 ms depois da última tecla, e colorir só o trecho visível com folga. Resultado de texto antigo é descartado. Se houver linha com mais de 2.000 caracteres, abrir sem realce e mostrar `editor_no_highlight` no estado.

**Estados da linha sob o nome** (13sp, região viva POLITE, anunciar só quando mudar)

| Quando | Texto e cor |
|---|---|
| Leitura | `editor_reading` MUTED |
| Editando sem mudanças | `editor_editing` MUTED |
| Com mudanças | `editor_unsaved` WARNING |
| Salvando | `editor_saving` MUTED; Salvar desabilitado |
| Salvo | `editor_saved` SUCCESS, até a próxima mudança |

**Mensagens longas** aparecem em uma faixa SURFACE entre as ferramentas e o código, 14sp, padding 12dp, com **Fechar** (QUIET): `editor_saved_hint` (MUTED, só no primeiro salvamento de cada abertura), `editor_save_failed` (DANGER), `editor_recovered` (WARNING), `editor_encoding` (WARNING) e resultado da exportação. Uma por vez; erro tem prioridade.

**Salvar**
- Gravação atômica, sem perder o arquivo anterior em caso de falha; o texto continua no editor. Preservar fim de linha (`LF`/`CRLF`) e BOM.
- Texto que não é UTF-8 válido abre só para leitura, lido como ISO-8859-1, com `editor_encoding` e sem **Editar**: regravar poderia trocar caracteres.
- Se o arquivo mudou ou sumiu desde a abertura (o GameGuardian também pode gravar), perguntar com `editor_changed_*`: **Substituir** (DANGER) / **Cancelar**.

**Sair com mudanças** (Voltar do app ou do sistema, já com o teclado fechado): diálogo `editor_exit_*` com positivo **Salvar**, neutro **Descartar** (DANGER) e negativo **Continuar editando**. Sai depois de salvar com sucesso; se falhar, permanece. Sem mudanças, sai direto.

**App fechado pelo Android**: em `onStop` com mudanças, gravar rascunho em `getFilesDir()`, fora da pasta Scripts e nunca no `Bundle`. Ao reabrir o script, restaurar em edição com `editor_recovered`. Apagar ao salvar, descartar ou excluir o script. O arquivo real só muda quando a pessoa toca em Salvar.

**Exportar**: `ACTION_CREATE_DOCUMENT` com o mesmo nome; grava uma cópia no celular. Desabilitado com mudanças não salvas. Existe porque a versão editada fica só dentro do Virtual GG. Não precisa de FileProvider.

#### 5. Aviso “versão não optimizada” do GameGuardian

Avaliação: vale uma explicação curta, porque a pessoa pode achar que o Virtual GG falhou. O diálogo é do GameGuardian; o app não pode removê-lo, fechá-lo nem prever quando aparece.

- **Onde**: só no cartão do GameGuardian, na tela inicial, entre a identidade e os botões: `gg_space_notice` 13sp MUTED, 12dp acima. Não é cartão novo, não entra na fila do item 6 e não tem botão. **Abrir** continua PRIMARY.
- Antes de publicar, confirmar no aparelho que o diálogo permite continuar. Se não permitir, retirar “Você pode continuar”.
- Não usar WARNING/DANGER, não copiar a tela do GameGuardian, não indicar outro espaço virtual e não dizer “ignore”, “sem problema”, “otimizado” ou “será corrigido”.

#### 6. Um aviso por vez na tela inicial

Substitui a prioridade da 0.20.0 e a regra que permitia fechamento, sobreposição e atualização juntos. Um único lugar, depois do botão Scripts e antes de “No espaço virtual”; mostrar o primeiro da fila que estiver pendente:

1. **Atualização**
2. **Sobreposição** (GameGuardian no espaço e permissão ausente)
3. **Fechamento inesperado**
4. **Google Play Services**
5. **Segundo plano**

- **Por que atualização primeiro**: a sobreposição não tem “Agora não” e poderia escondê-la para sempre; uma versão nova também pode corrigir o fechamento. Ela não trava a fila: **Agora não** dispensa aquela versão e **Baixar no GitHub**, se o navegador abrir, cede a vez até a próxima abertura do app (depois disso volta ao topo, se a versão ainda for antiga).
- Ao resolver ou dispensar um aviso, o próximo entra no mesmo lugar. Se a consulta de atualização terminar com outro cartão já visível, não trocar sob o dedo: ela assume no próximo `onResume`. Na abertura, ler primeiro a versão já guardada.
- Falha de rede não pode apagar uma versão nova já conhecida. Hoje `UpdateChecker.newer` devolve `null` tanto para “sem novidade” quanto para falha, e `checkUpdate` grava vazio nos dois casos: separar os resultados.
- A linha “Sobreposição permitida” deixa de ficar fixa: aparece na linha de estado (SUCCESS) só ao voltar com a permissão recém-dada.
- A linha de estado, com seus erros e **Enviar erro ao desenvolvedor**, não é cartão e continua independente. Uma única função decide a fila e a visibilidade dos cinco cartões; nenhum cartão se mostra sozinho.
- Não mostrar “1 de 3”, carrossel, contador ou selo de avisos pendentes.

#### 7. Textos (fonte pt-BR)

Traduzir para en, es e hi na mesma entrega, pelas regras e glossário existentes (hi *a revisar por falante nativo*). Acrescentar ao glossário: script = script / script / स्क्रिप्ट; pasta = folder / carpeta / फ़ोल्डर; salvar = save / guardar / सेव करें. Não traduzir `/sdcard/Scripts`, `.lua` nem o código. Reaproveitar `close`, `cancel`, `retry` e `file_picker_unavailable`.

| Chave | pt-BR |
|---|---|
| `scripts` (botão e título) | Scripts |
| `scripts_open_desc` (descrição do botão inicial) | Scripts do GameGuardian. Importar, ver e editar. |
| `back` | Voltar |
| `scripts_import` | Importar scripts |
| `scripts_import_desc` (descrição) | Importar scripts .lua do celular. Abre o seletor de arquivos. |
| `scripts_where_title` | Onde achar no GameGuardian |
| `scripts_where_text` | No GameGuardian, escolha executar um script e procure a pasta Scripts neste caminho: |
| `scripts_where_long` | Se aparecer um caminho longo, é a mesma pasta. Ele termina em storage/emulated/0/Scripts. |
| `scripts_list_title` | Seus scripts |
| `scripts_count` (plural) | %d script / %d scripts |
| `scripts_loading` | Carregando scripts… |
| `scripts_empty_title` | Nenhum script importado |
| `scripts_empty_text` | O GameGuardian não vê os arquivos do celular de dentro do espaço virtual. Importe os scripts .lua para usá-los aqui. Os originais não mudam. |
| `scripts_importing` | Importando %1$d de %2$d… |
| `scripts_imported` (plural) | %d script importado. / %d scripts importados. |
| `scripts_reason` | %1$s: %2$s |
| `scripts_reason_not_lua` | não é um arquivo .lua. |
| `scripts_reason_too_big` | passa do limite de 20 MB. |
| `scripts_reason_read` | não foi possível ler ou gravar o arquivo. |
| `scripts_reason_space` | não há espaço livre no celular. |
| `scripts_folder_failed` | Não foi possível abrir a pasta de scripts. |
| `scripts_conflict_title` (plural) | Já existe um script com este nome / Já existem %d scripts com estes nomes |
| `scripts_conflict_more` (plural) | e mais %d / e mais %d |
| `scripts_conflict_message` | %1$s\n\nSubstituir apaga a versão que está no espaço virtual, com as suas mudanças. |
| `scripts_keep_both` | Manter os dois |
| `scripts_replace` | Substituir |
| `scripts_skip` | Pular repetidos |
| `scripts_compiled` | Compilado |
| `scripts_item_desc` (descrição) | Abrir o script %1$s, %2$s |
| `scripts_delete` | Excluir |
| `scripts_delete_desc` (descrição) | Excluir o script %1$s |
| `scripts_delete_title` | Excluir %1$s? |
| `scripts_delete_message` | O script será apagado do espaço virtual, com as mudanças feitas aqui. O arquivo original no celular não muda. |
| `scripts_deleted` | %1$s foi excluído. |
| `scripts_delete_failed` | Não foi possível excluir %1$s. |
| `scripts_binary_title` | Este script não pode ser editado |
| `scripts_binary_text` | O arquivo está compilado ou não é texto, então não há código para mostrar. Ele continua na pasta Scripts para o GameGuardian. |
| `scripts_large_title` | Script grande demais para o editor |
| `scripts_large_text` | O editor abre scripts de até 256 KB. O arquivo continua na pasta Scripts para o GameGuardian. |
| `editor_open_failed` (linha de estado de Scripts, DANGER) | Não foi possível abrir %1$s. |
| `editor_edit` / `editor_save` | Editar / Salvar |
| `editor_undo` / `editor_redo` | Desfazer / Refazer |
| `editor_wrap` / `editor_export` | Quebrar linhas / Exportar |
| `editor_export_desc` (descrição) | Exportar uma cópia do script para o celular |
| `editor_code_desc` (nome acessível do campo) | Código do script %1$s |
| `editor_reading` | Somente leitura |
| `editor_editing` | Editando |
| `editor_unsaved` | Alterações não salvas |
| `editor_saving` | Salvando… |
| `editor_saved` | Salvo |
| `editor_no_highlight` | Sem cores: linhas muito longas |
| `editor_saved_hint` | Para usar a mudança, execute o script de novo no GameGuardian. |
| `editor_save_failed` | Não foi possível salvar. Suas mudanças continuam nesta tela. |
| `editor_recovered` | Recuperamos mudanças que não tinham sido salvas. Toque em Salvar para manter. |
| `editor_encoding` | Este arquivo não está em UTF-8. Ele abre só para leitura, para não trocar caracteres. |
| `editor_changed_title` | O arquivo mudou fora do editor |
| `editor_changed_message` | Outro app alterou ou apagou este script depois que você o abriu. Substituir grava a versão que está nesta tela. |
| `editor_exit_title` | Salvar as alterações? |
| `editor_exit_message` | %1$s tem mudanças que ainda não foram salvas. |
| `editor_discard` / `editor_keep` | Descartar / Continuar editando |
| `editor_exported` | Cópia salva no celular. |
| `editor_export_failed` | Não foi possível salvar a cópia no celular. |
| `gg_space_notice` | O GameGuardian pode avisar que este espaço virtual não é otimizado. O aviso é do GameGuardian, e o Virtual GG não pode removê-lo. Você pode continuar, mas algumas funções podem não funcionar. |

Conferir no GameGuardian em português o nome real do comando antes de colocá-lo entre aspas em `scripts_where_text`.

#### 8. TalkBack e fonte grande

- Cada cartão de script tem dois focos: o cartão (papel de botão, `scripts_item_desc` com nome e metadados) e **Excluir**. Os textos internos não são focos separados.
- Ao excluir, mover o foco para o próximo script ou para “Seus scripts”. Ao abrir o editor, foco inicial no nome, não no código.
- Editor: campo com `editor_code_desc`; os números de linha são desenhados e não são lidos. As cores são só apoio e não são anunciadas. **Quebrar linhas** informa ligado/desligado; no modo de leitura o campo não é anunciado como editável.
- Código em sp, acompanhando a fonte do sistema, sem limite. Com fontScale > 1,25 em retrato, a barra superior vira duas linhas: Voltar e Editar/Salvar em cima, nome e estado abaixo. As ferramentas continuam em rolagem horizontal, uma linha por botão.
- Alvos de 52dp. Atalhos com teclado físico: Ctrl+S, Ctrl+Z e Ctrl+Shift+Z.

#### 9. O que NÃO fazer

- Não pôr botão **Executar**, não simular a API `gg` e não dizer que o script funciona, é seguro ou é compatível.
- Não pedir permissão de armazenamento, não varrer o celular e não sincronizar com o original: importar é copiar.
- Não baixar scripts, oferecer catálogo, exemplos prontos ou links.
- Não descompilar, desofuscar ou decifrar scripts.
- Não salvar automaticamente no arquivo real, não formatar ao salvar e não mostrar erro de sintaxe.
- Não incluir nesta versão autocompletar, busca, abas, minimapa, temas, tamanho de fonte próprio ou barra de símbolos.
- Não usar WebView nem biblioteca de editor; não usar as cores `SYNTAX_*` fora do código.
- Não incluir nomes nem conteúdo de scripts no relatório de erro ou no logcat.
- Não criar notificação, aba ou selo “novo” para Scripts.

**Revisão obrigatória antes de aprovar**: capturas em 1,0 e 1,5 de Scripts vazio, com lista, importando, com falha parcial e repetidos; editor em leitura e edição, retrato e paisagem, com e sem teclado, com e sem quebra; diálogo de saída; tela inicial com cada aviso e com todos pendentes. Testar arquivo de 256 KB em celular real, CRLF, ISO-8859-1, compilado, giro durante a importação, app encerrado com mudanças pendentes e o GameGuardian achando e executando o script editado em `/sdcard/Scripts`. TalkBack em todo o fluxo.

### Abas Lua e Txt, opções do arquivo e editor de texto (0.22.0)

Especificação do agente de design a pedido do usuário (30/12/2026). Muda a seção da 0.21.0 onde houver diferença.

- **Abas**: dois botões `UiTheme.TAB` de largura igual, em contêiner SURFACE raio 13, padding 4. Retrato: abaixo do título, fora da rolagem, margem lateral 20dp. Paisagem com fonte até 1,25: na linha do título, 280dp. A contagem fica no rótulo ("Lua (3)", "Txt (2)"); a linha de contagem saiu. Abre em Lua; giro e recriação mantêm a aba. Trocar de aba volta ao topo e não relê a pasta.
- **Lua**: só `.lua`, sem diferenciar maiúsculas, com o cartão de caminho. **Txt**: todos os outros arquivos não ocultos, sem o cartão. Pastas não abrem; uma linha 13sp MUTED no fim diz quantas são.
- **Importar**: `.lua` e `.txt`. Se nada entrou na aba atual, muda para a outra. Em importação mista, o resultado traz a divisão.
- **Opções** (QUIET) no lugar de Excluir: Copiar caminho (só `.lua`), Renomear, Exportar, Excluir (DANGER).
- **Caminho**: o cartão mostra o que o motor entrega ao GameGuardian (`ScriptStore.guestPath`), nunca um texto fixo. Nome que passa de 120 caracteres com a pasta: aviso WARNING no item. Não encurtar nomes sozinho.
- **Renomear**: base do nome selecionada; sem extensão, mantém a original; nome existente é recusado no próprio diálogo.
- **Editor de texto**: tudo que não é `.lua`. Sem cores, sem repetir indentação no Enter, quebra de linha ligada por padrão, em preferência separada. A dica ao salvar lembra que um script pode gravar por cima.
- **Voltar ao editor**: se o arquivo mudou e não há mudanças pendentes, abre a versão nova com a faixa `editor_reloaded`. Com mudanças, não mexe; ao salvar, pergunta, com **Abrir versão nova** como opção neutra.
- **Fora desta versão**: buscar no texto (candidata à próxima), abrir pastas, criar arquivo, duplicar, excluir em lote, salvar sozinho e botão Executar.


## 0.23.0: jogo que fechou e avisos de compatibilidade

Especificação do agente de design (01/01/2027). Substitui a regra de “Nome Virtual GG e relatório de erro” que impedia qualquer cartão para processos convidados. Nenhum componente, cor ou ícone novo.

### 1. Cartão “{app} fechou sozinho”

- **Lugar**: o mesmo espaço e a mesma posição na fila do cartão de fechamento (CRASH). Mesmo visual de `showCrash`: rótulo `crash_label`, título `guest_crash_title` (16sp, `accessibilityHeading`) e **uma** linha de motivo 14sp MUTED. Sem DANGER, WARNING ou ACCENT. Não é região viva.
- **Nome**: o que aparece na lista do espaço virtual. Sem nome conhecido, usar `guest_crash_unnamed`; nunca mostrar o nome do pacote.
- **Motivo**:

| Tipo | Quando | Texto |
|---|---|---|
| ERROR | erro Java ou nativo dentro do app | `guest_crash_error` |
| ANR | parou de responder | `guest_crash_anr` |
| MEMORY | o Android fechou por falta de memória RAM | `guest_crash_memory` |
| EARLY_EXIT | fechou a si mesmo logo após abrir; causa desconhecida | `guest_crash_early` |
| ENGINE | o espaço virtual falhou | `guest_crash_engine` |

- **Botões**, empilhados como hoje: **Enviar erro ao desenvolvedor** (`send_error`, SECONDARY, mesma preparação e prévia) e **Descartar** (`crash_dismiss`, QUIET). Descrições: `crash_send_desc` e `crash_dismiss_desc`. Cancelar a prévia mantém o cartão; abrir o e-mail ou descartar encerra aquele fechamento para sempre.
- **Relatório**: o bloco `Error:` começa com o app convidado e o tipo, em inglês, para não parecer erro do Virtual GG.
- **Quando não mostrar**: o usuário fechou o app; o app foi removido ou atualizado; o Android encerrou o app em segundo plano. Só o fechamento mais recente gera cartão. Se o app for removido do espaço, o cartão pendente some.

**Prioridade do Virtual GG**: se houver também um fechamento do próprio Virtual GG, mostrar primeiro o cartão dele (`crash_title`). O do app entra no mesmo lugar depois que o primeiro for enviado ou descartado. Exceção: um ENGINE pendente junto com o fechamento do Virtual GG é o mesmo problema; mostrar só o do Virtual GG. Na troca, redesenhar o cartão: `renderCards` não o refaz quando o espaço CRASH já está visível.

**App com aviso de licença do Google Play** (`playLicense`): o fechamento é esperado e não é erro do Virtual GG. Em qualquer tipo, a linha de motivo passa a ser `license_notice` e o cartão tem só **Descartar**. “Relatar um problema” continua disponível na tela.

### 2. Avisos ao adicionar

Na linha de estado, com o prefixo que já existe (`add_file_failed` ou `add_failed_named`) e cor WARNING. Usar `say`, não `sayError`: é um limite conhecido, então não aparece **Enviar erro ao desenvolvedor**. Sem diálogo e sem “Adicionar mesmo assim”.

- **App só de 32 bits** (`err_only_32bit`): vale para “Adicionar app” e “Arquivo APK”. App sem código nativo não recebe este aviso.
- **APK que é só uma parte do app** (`err_split_missing`): vale para “Arquivo APK”. O nome entre aspas deve ser igual a `add_app` em cada idioma.

### 3. O que não fazer

- Não prometer correção, não pedir para “tentar até funcionar” e não afirmar a causa em EARLY_EXIT.
- Não sugerir contornar verificações, licença ou anti-cheat, nem indicar sites para baixar APK.
- Não mostrar sinal, código de saída, stack ou nome de processo no cartão.

### 4. Textos

Apóstrofos já escapados para `strings.xml`. Hindi: *não revisado por falante nativo*.

| Chave | values (en) | values-pt | values-es | values-hi |
|---|---|---|---|---|
| `guest_crash_title` | %1$s closed on its own | %1$s fechou sozinho | %1$s se cerró inesperadamente | %1$s अपने-आप बंद हो गया |
| `guest_crash_error` | An error happened inside the app. | Ocorreu um erro dentro do app. | Ocurrió un error dentro de la app. | ऐप के अंदर एक एरर आया। |
| `guest_crash_anr` | The app stopped responding. | O app parou de responder. | La app dejó de responder. | ऐप ने जवाब देना बंद कर दिया। |
| `guest_crash_memory` | The phone ran out of RAM and Android closed the app. | O celular ficou sem memória RAM e o Android fechou o app. | El teléfono se quedó sin memoria RAM y Android cerró la app. | फ़ोन की RAM कम पड़ गई और Android ने ऐप बंद कर दिया। |
| `guest_crash_early` | The app closed itself right after opening. We don\'t know why; it may be a check by the app itself. | O app se fechou logo depois de abrir. Não sabemos a causa; pode ser uma verificação do próprio app. | La app se cerró justo después de abrirse. No sabemos la causa; puede ser una verificación de la propia app. | ऐप खुलते ही खुद बंद हो गया। वजह पता नहीं है; यह ऐप की अपनी जाँच हो सकती है। |
| `guest_crash_engine` | The virtual space failed while the app was open. | O espaço virtual falhou enquanto o app estava aberto. | El espacio virtual falló mientras la app estaba abierta. | ऐप खुला होने के दौरान वर्चुअल स्पेस में गड़बड़ी हुई। |
| `guest_crash_unnamed` | An app | Um app | Una app | कोई ऐप |
| `err_only_32bit` | This app is 32-bit only, and Virtual GG runs only 64-bit apps. Look for a 64-bit version of the app. | Este app é só de 32 bits, e o Virtual GG roda apenas apps de 64 bits. Procure uma versão de 64 bits do app. | Esta app es solo de 32 bits, y Virtual GG ejecuta únicamente apps de 64 bits. Busca una versión de 64 bits de la app. | यह ऐप सिर्फ़ 32-बिट है, और Virtual GG सिर्फ़ 64-बिट ऐप चलाता है। ऐप का 64-बिट वर्शन ढूँढें। |
| `err_split_missing` | This file is incomplete: it\'s only one part of the app. Install the app on the phone and add it with “Add app”. | Este arquivo está incompleto: é só uma parte do app. Instale o app no celular e adicione por “Adicionar app”. | Este archivo está incompleto: es solo una parte de la app. Instala la app en el teléfono y agrégala con “Agregar app”. | यह फ़ाइल अधूरी है: यह ऐप का सिर्फ़ एक हिस्सा है। ऐप को फ़ोन में इंस्टॉल करें और “ऐप जोड़ें” से जोड़ें। |

**Revisão por captura obrigatória**: cada tipo, app com licença, app sem nome, troca do cartão do Virtual GG para o do app, e os dois avisos ao adicionar; em 1,0 e 1,5, incluindo hindi, e com TalkBack.

### 5. Arquivos grandes do jogo (OBB)

Pedido do usuário para a 0.23.0. O Google Play não entrega esses arquivos dentro do espaço virtual. O Virtual GG copia o que o jogo já baixou no celular. Nunca prometer que isso resolve todos os jogos: alguns usam outra forma de entrega, que não dá para copiar. Nenhum componente ou cor novos.

**Cartão de acesso**
- **Fila**: atualização, sobreposição, fechamento, **arquivos do jogo**, Google Play Services, segundo plano. Continua um aviso por vez.
- **Quando**: há pelo menos um app vindo do celular que não é o GameGuardian, falta acesso e o aviso não foi dispensado. Sem acesso não dá para saber se o jogo tem esses arquivos; o texto diz “alguns jogos” e não cita o nome do jogo.
- **Visual**: o do cartão “segundo plano”, sem o rótulo de 13sp: título `obb_card_title` (16sp, `accessibilityHeading`), texto `obb_card_text` (14sp MUTED), **Permitir acesso** (`obb_allow`, SECONDARY, descrição `obb_allow_desc`) e **Agora não** (`update_not_now`, QUIET, descrição `obb_dismiss_desc`). Mesma regra de empilhar com fonte acima de 1,25. Não é região viva.
- **Permitir acesso**: pedir primeiro o armazenamento; depois, no Android 11 ou mais recente, abrir a tela “instalar apps desconhecidos” do Virtual GG. Pedir só o que falta. Se o usuário recusar, o cartão continua, sem mensagem de erro e sem insistir.
- **Volta**: no Android 11 ou mais recente, o processo que já estava aberto não enxerga a pasta. Ao voltar com o acesso completo, o Virtual GG se reabre sozinho uma vez (`RestartActivity`), sem mensagem; os jogos abertos continuam. O cartão é decidido pelo acesso real em cada `onResume`, não por memória da tela. Com o acesso completo, ele some; a cópia acontece ao abrir o jogo.
- **Agora não** vale até adicionar outro app, como no cartão do Google Play Services.

**Andamento** (linha de estado, MUTED, com o indicador de andamento que já existe)
- `obb_copying` ao adicionar e ao abrir, só se houver algo para copiar. Ao abrir, o jogo abre quando a cópia terminar. Os botões ficam desabilitados como nas outras operações.
- TalkBack: anunciar o início e o resultado, não cada porcentagem.
- Se o tamanho do arquivo escolhido for desconhecido, usar `adding_file`; nunca mostrar porcentagem inventada.

**Resultado** (linha de estado)
- **Concluída**: `obb_done`, SUCCESS. Sem arquivos para copiar: não dizer nada.
- **Sem espaço**: `obb_no_space`, WARNING, com `say` (sem botão de enviar erro). O tamanho é o espaço livre necessário, formatado por `Formatter.formatFileSize`.
- **Falha**: `obb_failed`, WARNING, com `sayError`.
- Sem espaço ou com falha, o app continua adicionado e o jogo abre mesmo assim. A mensagem continua na tela quando o usuário voltar.

**Arquivo .obb pelo botão “Arquivo APK”**
- O botão e os textos dele não mudam. Aceita `main.N.pacote.obb` e `patch.N.pacote.obb`; não exige o acesso do cartão.
- Importado: `obb_imported`, SUCCESS. Jogo fora do espaço: `obb_no_game`, WARNING. Nome não reconhecido: `obb_bad_name`, WARNING. Os dois avisos usam `say`. Falta de espaço e falha usam os mesmos textos acima.

**Não fazer**: não alterar os arquivos do celular, não oferecer download de OBB, não indicar sites e não dizer que o jogo vai funcionar depois da cópia.

Apóstrofos e `%%` já escapados para `strings.xml`. Hindi: *não revisado por falante nativo*.

| Chave | values (en) | values-pt | values-es | values-hi |
|---|---|---|---|---|
| `obb_card_title` | Copy large game files | Copiar arquivos grandes dos jogos | Copiar archivos grandes de los juegos | गेम की बड़ी फ़ाइलें कॉपी करें |
| `obb_card_text` | Some games need large files that Google Play doesn\'t deliver inside the virtual space. Open the game on the phone, wait for its download to finish and allow access: Virtual GG copies the files, using extra space. It may not work for every game.\n\nOn Android 11 or newer, Android only opens this folder to apps allowed to install apps; Virtual GG uses that permission only to read the folder. | Alguns jogos precisam de arquivos grandes que o Google Play não entrega dentro do espaço virtual. Abra o jogo no celular, espere o download dele terminar e permita o acesso: o Virtual GG copia os arquivos, usando espaço extra. Pode não resolver em todos os jogos.\n\nNo Android 11 ou mais recente, o Android só abre essa pasta para quem pode instalar apps; o Virtual GG usa essa permissão só para ler a pasta. | Algunos juegos necesitan archivos grandes que Google Play no entrega dentro del espacio virtual. Abre el juego en el teléfono, espera a que termine su descarga y permite el acceso: Virtual GG copia los archivos y usa espacio extra. Puede no funcionar con todos los juegos.\n\nEn Android 11 o posterior, Android solo abre esta carpeta a las apps que pueden instalar apps; Virtual GG usa ese permiso solo para leer la carpeta. | कुछ गेम को बड़ी फ़ाइलें चाहिए जो Google Play वर्चुअल स्पेस के अंदर नहीं देता। फ़ोन में गेम खोलें, उसका डाउनलोड पूरा होने दें और एक्सेस की अनुमति दें: Virtual GG फ़ाइलें कॉपी करता है, जिसमें अतिरिक्त जगह लगती है। हो सकता है कि यह हर गेम में काम न करे।\n\nAndroid 11 या नए वर्शन में Android यह फ़ोल्डर सिर्फ़ उन ऐप के लिए खोलता है जिन्हें ऐप इंस्टॉल करने की अनुमति है; Virtual GG इस अनुमति का इस्तेमाल सिर्फ़ फ़ोल्डर पढ़ने के लिए करता है। |
| `obb_allow` | Allow access | Permitir acesso | Permitir acceso | एक्सेस दें |
| `obb_allow_desc` | Allow access to the game files. Opens the Android permission requests. | Permitir o acesso aos arquivos dos jogos. Abre os pedidos de permissão do Android. | Permitir el acceso a los archivos de los juegos. Abre las solicitudes de permiso de Android. | गेम की फ़ाइलों का एक्सेस दें। Android के अनुमति अनुरोध खोलता है। |
| `obb_dismiss_desc` | Not now. Hides this notice until you add another app. | Agora não. Oculta este aviso até você adicionar outro app. | Ahora no. Oculta este aviso hasta que agregues otra app. | अभी नहीं। दूसरा ऐप जोड़ने तक यह सूचना छिपी रहेगी। |
| `obb_copying` | Copying the files for %1$s… %2$d%% | Copiando os arquivos de %1$s… %2$d%% | Copiando los archivos de %1$s… %2$d%% | %1$s की फ़ाइलें कॉपी हो रही हैं… %2$d%% |
| `obb_done` | The files for %1$s were copied to the virtual space. | Os arquivos de %1$s foram copiados para o espaço virtual. | Los archivos de %1$s se copiaron al espacio virtual. | %1$s की फ़ाइलें वर्चुअल स्पेस में कॉपी हो गईं। |
| `obb_no_space` | Not enough space to copy the files for %1$s. The phone needs %2$s free. | Não há espaço para copiar os arquivos de %1$s. O celular precisa ter %2$s livres. | No hay espacio para copiar los archivos de %1$s. El teléfono necesita %2$s libres. | %1$s की फ़ाइलें कॉपी करने के लिए जगह कम है। फ़ोन में %2$s खाली जगह चाहिए। |
| `obb_failed` | Couldn\'t copy the files for %1$s\n%2$s\nYou can still open the game, but it may ask for these files. | Não foi possível copiar os arquivos de %1$s\n%2$s\nVocê ainda pode abrir o jogo, mas ele pode pedir esses arquivos. | No se pudieron copiar los archivos de %1$s\n%2$s\nAún puedes abrir el juego, pero puede pedir estos archivos. | %1$s की फ़ाइलें कॉपी नहीं हो सकीं\n%2$s\nआप फिर भी गेम खोल सकते हैं, पर वह ये फ़ाइलें माँग सकता है। |
| `obb_imported` | The file was added to %1$s in the virtual space. | O arquivo foi adicionado a %1$s no espaço virtual. | El archivo se agregó a %1$s en el espacio virtual. | फ़ाइल वर्चुअल स्पेस में %1$s में जोड़ दी गई। |
| `obb_no_game` | The game for this file isn\'t in the virtual space (%1$s). Add the game first, then choose the file again. | O jogo deste arquivo não está no espaço virtual (%1$s). Adicione o jogo primeiro e depois escolha o arquivo de novo. | El juego de este archivo no está en el espacio virtual (%1$s). Agrega primero el juego y luego elige el archivo de nuevo. | इस फ़ाइल का गेम वर्चुअल स्पेस में नहीं है (%1$s)। पहले गेम जोड़ें, फिर फ़ाइल दोबारा चुनें। |
| `obb_bad_name` | Couldn\'t tell which game this .obb file belongs to. Use the file with its original name, like main.12.com.example.game.obb. | Não foi possível saber de qual jogo é este arquivo .obb. Use o arquivo com o nome original, como main.12.com.example.game.obb. | No se pudo saber de qué juego es este archivo .obb. Usa el archivo con su nombre original, como main.12.com.example.game.obb. | पता नहीं चल सका कि यह .obb फ़ाइल किस गेम की है। मूल नाम वाली फ़ाइल इस्तेमाल करें, जैसे main.12.com.example.game.obb। |
| `obb_open_failed` | Couldn\'t open that screen. In the phone settings, open Virtual GG and allow storage and “Install unknown apps”. | Não foi possível abrir essa tela. Nas configurações do celular, abra o Virtual GG e permita o armazenamento e “Instalar apps desconhecidos”. | No se pudo abrir esa pantalla. En los ajustes del teléfono, abre Virtual GG y permite el almacenamiento e “Instalar apps desconocidas”. | वह स्क्रीन नहीं खुल सकी। फ़ोन की सेटिंग में Virtual GG खोलें और स्टोरेज तथा “अज्ञात ऐप इंस्टॉल करें” की अनुमति दें। |

**Revisão por captura obrigatória**: cartão (1,0 e 1,5, nos quatro idiomas), cópia ao adicionar e ao abrir, sem espaço, falha e os três resultados do `.obb` escolhido. Testar recusa de cada permissão e reinício do app após a permissão.
