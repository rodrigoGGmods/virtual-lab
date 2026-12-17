# Auditoria e plano de compatibilidade

A ajuda oficial do GameGuardian cita Parallel Space, VirtualXposed, Parallel Space Lite, GO Multiple e 2Face na seção sobre uso sem root. A menção não confirma compatibilidade dessas versões com Android 15/16, com os jogos atuais ou com o perfil de trabalho do Virtual Lab. A análise abaixo usa documentação pública. Não houve instalação desses virtualizadores nem incorporação de código.

| Referência | Evidência | Decisão para o Virtual Lab |
|---|---|---|
| Parallel Space | O fabricante anuncia múltiplas contas e oferece uma extensão de 32 bits. | Validar contas e separar falhas por arquitetura, em vez de prometer que todo APK roda. |
| Parallel Space Lite | A listagem do fabricante descreve suporte de 32 bits como extensão. | Testar apps de 32 e 64 bits e indicar quando o aparelho ou o pacote não suporta a arquitetura. |
| VirtualXposed | O projeto público declara GPL-3.0 e lista Android 5 a 10 no README. | Manter o carregador e o fluxo nativo originais, sem incorporar essa base ao APK. |
| GO Multiple e 2Face | Citados na ajuda do GameGuardian. A auditoria não confirmou uma fonte primária atual que identifique com segurança as versões específicas. | Usar apenas como referência histórica. Nenhum código incluído. |

Fontes: [Ajuda do GameGuardian](https://docs.gameguardian.net/help.html), [Parallel Space](https://play.google.com/store/apps/details?id=com.lbe.parallel.intl), [extensão 32 bits](https://play.google.com/store/apps/details?id=com.lbe.parallel.intl.arm32), [Parallel Space Lite](https://play.google.com/store/apps/details?id=com.parallel.space.lite.arm32), [VirtualXposed](https://github.com/android-hacker/VirtualXposed).

## Ordem dos testes

1. Confirmar instalação e abertura nativas em Android 15 e no celular Android 16. Incluir um jogo dividido e registrar versão, número de partes, perfil de destino e tela alcançada.
2. Verificar se um jogo baixa os recursos necessários no perfil e se duas contas mantêm dados independentes após fechar e reabrir. Registrar separadamente bloqueios de login, armazenamento, gráficos e arquitetura.
3. Corrigir interrupções no instalador. Testar rotação, cancelamento, perfil pausado e tentativa de reenvio.
4. Registrar a abertura do GameGuardian e o ponto de parada. Testar leitura somente com o contador próprio e um leitor autorizado pela fixture. O perfil de trabalho, por si, mantém a separação de memória entre apps. A abertura do GameGuardian não valida Start nem leitura.

O agente `novidades` revisa essas prioridades nas próximas rodadas. Alterações visuais continuam passando pelo agente de design.

## Início da validação na versão 0.13.0

- No emulador Android 15, [Shattered Pixel Dungeon 4.0.4](https://github.com/00-Evan/shattered-pixel-dungeon/releases/tag/v4.0.4) foi importado, enviado ao perfil e instalado pelo fluxo do Virtual Lab. Abriu a primeira fase jogável. O botão do cartão reabriu a cópia do perfil depois que o processo foi encerrado. A retomada da partida do tutorial não foi confirmada.
- O botão de envio agora exige um perfil de destino e uma rota que o Android consiga resolver. No perfil que o Virtual Lab administra, APKs de terceiros são abertos pela instalação nativa. O carregador experimental fica indisponível nesse perfil.
- O celular recebeu a versão 0.13.0 e o Android confirmou a criação do perfil. A confirmação de instalação e abertura de um jogo no celular não foi concluída antes de transferir os testes para o emulador.
- GameGuardian 102.1 já havia aberto até seu assistente no perfil. Não foi validada a leitura de memória por ele.
