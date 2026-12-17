# Virtual Lab — instruções do projeto

## Design obrigatório

Por instrução explícita do usuário em 16/12/2026, toda decisão de interface deve passar pelo agente de design ANTES da implementação: telas, cores, tipografia, espaçamento, ícones, navegação, botões, rótulos e estados visuais.

O agente `/root/design` é o responsável nesta conversa. Consultá-lo antes de qualquer alteração visual e seguir os padrões que ele registrar em DESIGN.md. Se ele não estiver disponível em uma sessão futura, criar/consultar um agente de design antes de editar a interface. Essa delegação está autorizada pelo usuário para este projeto.

O critério central é uma interface bonita, bem acabada e consistente, mantendo legibilidade, acessibilidade, clareza e funcionamento real. Não anunciar recursos ainda inexistentes.

## Trabalho técnico

Preservar o catálogo e os dados locais ao atualizar o aplicativo. Nunca confundir importação com execução virtual ou o teste cooperativo P0 com compatibilidade real de GameGuardian.

Decisão do usuário em 17/12/2026: o foco do app é o GameGuardian sem root dentro de um espaço virtual, adaptando o NewBlackbox (Apache-2.0) somente com o patch do RME, que desliga o envio de logs e a evasão. Ver documentacao/ESPACO_VIRTUAL.md. Não ocultar root, não contornar anti-cheat nem Play Integrity. Testes de leitura e escrita usam a fixture própria. O perfil de trabalho foi removido do celular e do app (0.15.1) a pedido do usuário em 17/12/2026.

Usar Serena para navegação semântica quando disponível e RTK para comandos compatíveis, conforme as instruções do usuário. Não incluir chaves privadas locais nos entregáveis.


## Agente de novidades

Em cada rodada de compatibilidade, delegar ao agente `novidades` uma revisão das fontes oficiais, lacunas e critérios de teste. Ele pode trabalhar em correções aprovadas dentro do escopo do usuário e deve registrar o que verificou. Alterações de interface passam pelo agente de design. Priorizar instalação nativa no perfil, jogos testados individualmente, isolamento das contas e diagnóstico cooperativo da fixture própria. O agente é acionado nas rodadas do projeto.
