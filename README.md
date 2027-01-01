# Virtual GG

App Android sem root com um espaço virtual. Os apps adicionados, como o GameGuardian e o jogo, rodam juntos dentro do Virtual GG com o mesmo UID, e é assim que o GameGuardian consegue ler a memória do jogo.

O motor é o NewBlackbox com patch (`motor/LEIAME.md`). O app usa `targetSdk 28` de propósito, porque é a condição para o daemon do GameGuardian subir. Detalhes e prova: `documentacao/ESPACO_VIRTUAL.md`.

Até a 0.17.0 o app se chamava Virtual Lab. O pacote (`br.com.virtuallab`) e o repositório continuam com o nome antigo, porque a atualização depende deles.

O app não esconde root e não contorna anti-cheat nem Play Integrity. O laboratório antigo (catálogo e carregador da fixture) fica em Ferramentas.

## Baixar

A última versão fica em [Releases](https://github.com/rodrigoGGmods/virtual-lab/releases/latest). Baixe o APK e instale. Para atualizar, instale o APK novo por cima: os apps e dados do espaço virtual continuam (mesma assinatura).

O app avisa quando há versão nova: ao abrir, consulta a última Release pública no máximo a cada 6 horas, sem token e sem enviar dados do aparelho.

## Scripts do GameGuardian

Dentro do espaço, o GameGuardian não vê os arquivos do celular. Em **Scripts**, "Importar arquivos" copia os `.lua` e `.txt` escolhidos para o espaço. A aba **Lua** mostra os scripts; a aba **Txt**, os `.txt` e o que os scripts gravam. Tocar em um arquivo abre o editor. Em **Opções** dá para copiar o caminho para colar no GameGuardian, renomear, exportar e excluir.

## Arquivos grandes dos jogos (OBB)

O Google Play não entrega esses arquivos dentro do espaço. Instale o jogo no celular, abra-o uma vez e espere o download terminar. Com a permissão dada no cartão da tela inicial, o Virtual GG copia `Android/obb` do jogo ao adicionar e ao abrir. No Android 11 ou mais novo, o Android só abre essa pasta a quem pode instalar apps, por isso ele pede também essa permissão. "Arquivo APK" aceita um `.obb` com o nome original. Jogos que usam outra forma de entrega do Google Play podem continuar sem os arquivos.

Só apps de 64 bits funcionam, e o celular precisa ter Android de 64 bits, 8.0 ou mais novo.

## Relatório de erro

Quando algo falha, o app oferece "Enviar erro ao desenvolvedor": depois de um fechamento inesperado (cartão na tela inicial), junto de um erro na linha de estado, e sempre em Ferramentas > "Relatar um problema".

- O usuário vê o relatório inteiro antes. Só o app de e-mail dele envia, quando ele toca em Enviar lá. O Virtual GG não envia nada sozinho.
- Destino: labslabs1299@gmail.com, com o anexo `virtual-gg-report.txt` (em inglês).
- Conteúdo: o erro, a versão do app, o modelo, o Android, a ABI, o idioma, os apps do espaço virtual, de onde cada app veio (loja, partes, processador), os últimos apps abertos e até onde cada um chegou (com o erro dele, se houve), os motivos de encerramento dos processos do app informados pelo Android (Android 11+, com o ponto em que a tela travou), as últimas 500 linhas do registro do próprio app e as últimas 200 do registro de falhas. E-mails e valores de token, senha, sessão, cookie e chave são mascarados (`Redactor.java`, testado em `RedactorTest`). A máscara reduz o risco, mas não garante que nada escape: confira a prévia.
- Não inclui contas, IMEI, número de série, Android ID, telefone, localização nem arquivos.
- Código: `ErrorReport.java` (relatório e captura de fechamento no processo principal e no `:black`) e `ReportDialog.java` (prévia e envio).

## Idiomas

A interface segue o idioma do celular: inglês (também usado para idiomas não suportados), espanhol, hindi e português. No Android 13 ou mais novo também dá para escolher em Configurações > Apps > Virtual GG > Idioma.

- Textos: `app/src/main/res/values*/strings.xml`. O pt-BR (`values-pt`) é a fonte e o `values/` é inglês.
- As telas "Laboratório" e "Diagnóstico" ainda estão só em português.
- O hindi foi traduzido sem revisão de falante nativo.

## Lançar uma versão nova

1. Em `app/build.gradle`, aumente `versionCode` e `versionName`, por exemplo 0.16.0 → 0.16.1.
2. Compile com a mesma chave de teste (`local-signing`, que nunca vai para o git):

   ```bash
   ./gradlew --offline --no-daemon :app:assembleRelease
   ```

3. Faça commit e push.
4. Publique a Release. A tag precisa ser `v` + a `versionName`, e o anexo precisa se chamar `virtual-gg-X.Y.Z.apk` (o aviso dentro do app depende dos dois):

   ```bash
   cp app/build/outputs/apk/release/app-release.apk entregas/virtual-gg-X.Y.Z.apk
   gh release create vX.Y.Z entregas/virtual-gg-X.Y.Z.apk --title "Virtual GG X.Y.Z" --notes "O que mudou"
   ```

5. Quem tem uma versão anterior passa a ver o cartão "Nova versão disponível" ao abrir o app. Rascunhos e pré-lançamentos não geram aviso.

## Build

Requer JDK 17, SDK 36, build-tools 36.0.0, NDK 28.2.13676358, CMake 3.22.1 e o Gradle Wrapper incluído (9.3.1). A primeira compilação pode baixar ferramentas oficiais de build. O wrapper fixa o checksum da distribuição. As bibliotecas do motor já estão em `app/libs`; para regerá-las use `motor/preparar_motor.sh` (JDK 21).

```bash
python3 build.py
```

O helper cria uma chave local de teste, se necessário, e executa o build Gradle. A senha `android` é pública de desenvolvimento. A chave fica em `local-signing/test-key.p12`, fora das pastas de build e do pacote de fontes. Não use essa chave em produção. Para atualizar a instalação de teste existente, preserve sua assinatura; outra chave exige desinstalação e consequente perda dos dados locais.

Também é possível abrir no Android Studio ou usar:

```bash
./gradlew :app:assembleRelease :app:assembleReleaseAndroidTest
```

A fixture é compilada primeiro e seu APK é copiado como `assets/laboratory.apk` do host. Não existe dependência de classes Java do host para o módulo `labfixture`, nem o inverso. O APK principal fica em `app/build/outputs/apk/release/app-release.apk`.

O helper aceita `--offline` quando dependências de build já estão em cache. ANDROID_HOME configura o SDK; o Android Studio também pode criar `local.properties` com `sdk.dir`. SDKs/NDK/Gradle/AGP não são embutidos no aplicativo.

## Testes de integração

```bash
adb -s SERIAL install --no-incremental -r app/build/outputs/apk/release/app-release.apk
adb -s SERIAL install --no-incremental -r -t app/build/outputs/apk/androidTest/release/app-release-androidTest.apk
adb -s SERIAL shell am instrument -w br.com.virtuallab.test/br.com.virtuallab.CatalogChecks
adb -s SERIAL uninstall br.com.virtuallab.test
```

Aceite as confirmações de instalação. O runner próprio usa uma pasta separada da biblioteca real para operações destrutivas. As verificações de conjuntos com partes são executadas quando há um app dividido visível. Os testes abrem a fixture em processo convidado, mas não a instalam no Android. Não instale o APK da fixture antes dessa prova.

Para conferir o que acontece quando um jogo é atualizado no celular (**só em emulador ou aparelho de teste: desinstala o Virtual GG e apaga os dados**):

```bash
motor/testar_atualizacao.sh app-release.apk app-release-androidTest.apk fixture-v1.apk fixture-v2.apk
```

A `fixture-v2.apk` é a `labfixture` compilada com `versionCode 2`.

Para conferir o que os jogos pedem ao motor (internet, retornos, tarefas agendadas, 32/64 bits) e o relatório, com a mesma ressalva:

```bash
./gradlew :app:testReleaseUnitTest :motorfixture:assembleRelease
motor/testar_motor.sh app-release.apk app-release-androidTest.apk motorfixture-release.apk
```

O diagnóstico nativo relata o que o kernel permitiu; um resultado cooperativo não comprova que GG pode acessar um jogo.

## Organização

- `app`: catálogo, consultas locais de aplicativos, UI, P0, runner e host da Activity de laboratório.
- `labfixture`: aplicação Android comum com Application, Activity, strings próprias e biblioteca JNI que retorna42; contador salvo por SharedPreferences.
- `CatalogChecks`: catálogo/recuperação, instalados, P0 e verificação de carregamento real do APK separado.
- `UiTheme` e `DESIGN.md`: fonte única de cores/componentes e revisão visual. `AGENTS.md` exige agente de design antes de mudanças visuais.

## Limites do runtime

`GuestRuntime` usa DexClassLoader e APIs públicas de Instrumentation para criar uma Activity local. Os recursos vêm do APK copiado; o conteúdo real da Activity é exibido por `GuestHostActivity`, declarada no processo privado `:guest`. O host encaminha callbacks básicos de ciclo de vida. Trata-se de uma API de teste local com ligações limitadas ao sistema, não um gerenciador Android completo de componentes.

O convidado usa o UID real do Virtual Lab. Seus arquivos/preferências recebem nomes próprios por contexto, mas isso não cria isolamento de segurança no kernel. Não executar APKs não confiáveis. O carregador aceita somente o pacote e estrutura conhecidos da fixture interna; APKs importados de terceiros permanecem no catálogo sem execução.

Services, providers, broadcasts, permissões, intents e identidade própria de outros convidados continuam pendentes. O método `ready()` da Application é usado como asserção de teste de que seu onCreate ocorreu; não há interface de plugin ou entrypoint privado para a Activity iniciar.

## Dados e origem de arquivos

O catálogo usa `files/catalog-v1`, mantém o formato anterior e publica cada registro após concluir sua pasta temporária. O hash identifica duplicados. A leitura da lista não recalcula todos os hashes a cada abertura. Apps instalados são consultados pela declaração de visibilidade MAIN/LAUNCHER; não usamos QUERY_ALL_PACKAGES. A importação copia somente um APK de programa, nunca os dados privados ou contas do app original.

A fixture interna é copiada para uma área própria, com hash conferido e arquivos somente leitura. Somente sua biblioteca conhecida é extraída para a ABI do processo. O resultado do laboratório usa AtomicFile para comunicação entre processos.

## Google e integridade

`GoogleEnvironment` consulta apenas presença/versão/ativação de Play Services e Play Store. Nenhuma solicitação Play Integrity, token ou veredicto é gerado. A identidade do host não autentica os jogos convidados; não apresentar esse diagnóstico como aprovação de integridade. A análise detalhada acompanha a entrega em PLAY_INTEGRITY.md.

## Licença

Código original sob MIT.

Desde a 0.15.0 o APK inclui o motor NewBlackbox (Apache 2.0), modificado pelo patch em `motor/`, e as dependências dele: Dobby, xDL, FreeReflection, toml4j, AppCompat e Material. Os avisos estão em THIRD_PARTY_NOTICES.md e, dentro do APK, em `assets/licencas/`.

O Gradle Wrapper é ferramenta de build sob Apache 2.0 (gradle/WRAPPER_LICENSE.txt). Nenhum SDK de anúncios foi incluído.
