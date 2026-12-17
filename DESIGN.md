# Design do Virtual Lab

Responsável: agente `design`, por instrução explícita do usuário em 16/12/2026. Toda alteração visível — tela, cor, botão, tipografia, ícone, espaçamento, estado e texto de interface — passa por esse agente antes da implementação. A finalidade é manter o aplicativo bonito, consistente, legível e simples de usar.

## Direção aprovada para 0.3.0

Interface Android nativa, escura, com azul profundo e ciano nas ações importantes. Uma biblioteca de arquivos com aparência de produto, mantendo explícito que a execução virtual ainda não foi implementada. Não mostrar controles de sessão, botão de jogar ou estados de compatibilidade fictícios.

A estética usa superfícies arredondadas e contraste claro, sem excesso de contornos, emojis ou efeitos decorativos. O conteúdo tem prioridade: nome do aplicativo, versão, estado e ação disponível.

## Tokens de cor

A única fonte de tokens é `UiTheme.java`; evitar cores avulsas nos componentes.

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

Cabeçalho compacto “Virtual Lab” com versão. Navegação segmentada Biblioteca/Diagnóstico permanece antes do conteúdo rolável. O item selecionado recebe preenchimento e texto ciano; não é desabilitado para representar seleção.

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
2. Título “Espaço virtual” (28sp, TEXT) e frase (16sp, MUTED, 8dp abaixo): “Apps adicionados aqui rodam juntos dentro do Virtual Lab. É assim que o GameGuardian consegue ver o jogo sem root.”
3. Linha de estado do motor (14sp, perto das ações, `accessibilityLiveRegion` POLITE).
4. Ações (16dp acima): linha com **Adicionar app** (PRIMARY, peso 1) e **Arquivo APK** (SECONDARY, peso 1, 8dp entre eles). “Arquivo APK” só aparece se o backend instalar de fato o APK no espaço; senão, omitir.
5. Cartão de sobreposição (condicional, ver abaixo).
6. Rótulo de seção “No espaço virtual” (20sp, TEXT, medium; título acessível) + contagem 14sp MUTED “1 app” / “N apps”, 18dp acima e 14dp abaixo.
7. Lista de cartões ou estado vazio.
8. Aviso de compatibilidade (cartão compacto).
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

- Motor iniciando: ProgressBar indeterminado 24dp (tinta ACCENT) + “Preparando o espaço virtual…” (ACCENT); Abrir/Adicionar desabilitados.
- Motor falhou: cartão SURFACE com “O espaço virtual não iniciou” (18sp TEXT) + mensagem do motor (14sp MUTED, selecionável, 6 linhas + “Ver detalhes”) + **Tentar novamente** (SECONDARY).
- Adicionando: ProgressBar 24dp + “Adicionando {nome} ao espaço virtual…”; ações desabilitadas; sem percentual inventado; cancelar só se o motor suportar.
- Adicionado: “{nome} foi adicionado ao espaço virtual.” (14sp SUCCESS), visível até a próxima ação.
- Erro de instalação: cartão “Não foi possível adicionar {nome}” + mensagem real do motor (mesmo padrão de detalhes). Nunca trocar falha por sucesso.
- Não abriu: GenericErrorScreen com rótulo superior “ESPAÇO VIRTUAL”; carregando “Abrindo app” / “Iniciando {nome} dentro do espaço virtual.”; falha “Não foi possível abrir” + resumo + detalhes + **Voltar ao espaço virtual** + linha WARNING “Alguns jogos recusam abrir em espaço virtual ou com o GameGuardian presente. O Virtual Lab não contorna essas proteções.”

### Sobreposição

Mostrar somente quando o GG está no espaço e `Settings.canDrawOverlays` é falso. Cartão SURFACE raio 16, padding 16/12: título 16sp “Permitir o botão do GameGuardian”; texto 14sp MUTED “O GameGuardian roda dentro do Virtual Lab, então a permissão de sobrepor a outros apps precisa ser dada ao Virtual Lab. Toque abaixo e ative Virtual Lab.” Botão SECONDARY **Permitir sobreposição** (`ACTION_MANAGE_OVERLAY_PERMISSION` com `package:` do app). Em Xiaomi, acrescentar: “Na Xiaomi, ative também “Exibir janelas pop-up” nas permissões do Virtual Lab.” Ao voltar com a permissão, substituir o cartão por “Sobreposição permitida ao Virtual Lab.” (13sp SUCCESS), sem bloquear o uso.

### Aviso de compatibilidade

Cartão SURFACE raio 16, padding 16/12, título 15sp TEXT medium “Antes de usar”, texto 14sp MUTED: “Jogos que detectam espaço virtual ou o GameGuardian podem se recusar a abrir. O Virtual Lab não esconde root nem contorna anti-cheat. Teste cada jogo.”

### Acessibilidade

Ícones decorativos; títulos com `accessibilityHeading`; linha de estado com região viva POLITE; alvos 52dp; textos com quebra; com fonte > 1.25 a linha Adicionar app/Arquivo APK empilha verticalmente. A revisão por captura (vazio, lista com GG, adicionando, erro, sobreposição, fonte 1.5) é obrigatória antes de declarar a interface aprovada.

### Aviso de licença do Google Play (17/12/2026)

Contexto: apps protegidos pela verificação de licença do Google Play (detectada pela activity `com.pairip.licensecheck.LicenseActivity` no manifesto) mostram a tela de licença e fecham dentro do espaço virtual, porque o Google Play não reconhece o app convidado. Exemplo: Online Strike 1.4.23. O Virtual Lab **avisa antes**, mas não bloqueia e não contorna. Nenhuma cor nova: o aviso usa WARNING (`#EFCF94`; contraste ≈10,7:1 sobre SURFACE e ≈9,2:1 sobre SURFACE_RAISED). O nome técnico “PairIP” não aparece na interface; pode aparecer só no relatório de diagnóstico/logcat.

**Texto único do aviso** (o mesmo nos três lugares, para o usuário reconhecer): “Usa a verificação de licença do Google Play e fecha no espaço virtual.”

**Diálogo de confirmação compartilhado** (AlertDialog + `UiTheme.dialog`, botões na cor padrão ACCENT; não recolorir para DANGER, porque não é ação destrutiva; cancelável por toque fora/Voltar, que equivale a Cancelar):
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

- Não usar DANGER/vermelho, emoji, ícone de alerta nem a palavra “erro”: não é falha do usuário nem do Virtual Lab.
- Não desabilitar “Adicionar ao espaço” nem “Abrir”, não esconder nem rebaixar o app na lista.
- Não oferecer “contornar”, “remover proteção”, links para tutoriais, APKs modificados ou loja.
- Não culpar o jogo nem o usuário (“o jogo bloqueia você”, “cópia pirata”, “jogo incompatível com o Virtual Lab”).
- Não repetir o diálogo a cada “Abrir”; não usar toast; não mostrar “PairIP” ou o nome da activity na interface principal.
- Não mostrar o aviso sem detecção confirmada nem trocar o aviso por veredicto de sucesso.

Revisão por captura obrigatória: seletor com item protegido, diálogo (fonte 1.0 e 1.5), cartão protegido e TalkBack lendo o botão Abrir com o aviso.
