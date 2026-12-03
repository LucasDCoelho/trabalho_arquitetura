# Missão Marte Unifor — Relatório Técnico

**Disciplina:** Arquitetura de Software · **Repositório:** `LucasDCoelho/trabalho_arquitetura`, branch `migracao-jogo` · **Data:** 02/12/2026
**Integrantes:** Lucas Coelho (2510461) · João Pedro Carvalho (2510547)

O jogo começou como um exercício de console em Java (nave que resgata passageiros num mapa em grade, desviando de asteroides e inimigos) e foi migrado, em quatro sprints, para um sistema com motor de regras isolado, cliente gráfico libGDX (desktop e Android), API REST com ranking global e uma versão web em three.js com multiplayer.

## 1. Arquitetura e principais decisões técnicas

O projeto é um build Gradle multi-módulo. A regra de dependência aponta sempre para o domínio: nenhum módulo de interface é conhecido pelo `core`.

| Módulo | Responsabilidade | Depende de |
|---|---|---|
| `core` | Domínio e regras (Java puro, sem libGDX nem console) | — |
| `console` | Adaptador de texto (`Scanner`/`System.out`) | `core` |
| `jogo` | Telas libGDX, presenters, cliente HTTP — compartilhado por desktop e Android | `core` |
| `desktop` / `android` | Só os launchers (LWJGL3 / AGP) | `jogo` |
| `servidor` | API REST Spring Boot 4 + JPA (H2 local, PostgreSQL no Render) | nada do cliente; contrato em `docs/api/openapi.yaml` |
| `web` | Versão navegador em three.js, servida como estático pelo `servidor` | API REST + WebSocket |

**Decisão 1 — motor de partida puro.** Na versão original as regras de pontuação, vitória e derrota viviam dentro de `JogoService.jogarPartida`, misturadas com `Scanner` e `System.out`, o que impedia reusar o jogo no libGDX. A Sprint 1 extraiu a classe `Partida`, que recebe um `Comando` e devolve um `ResultadoTurno` com a lista de `Evento`s. Ela não lê teclado e não desenha nada:

```java
public ResultadoTurno executar(Comando comando) {
    ...
    Optional<Direcao> direcao = comando.direcao();
    if (direcao.isPresent()) {
        boolean moveu = missao.getNave().mover(direcao.get(), missao.getLimites());
        eventos.add(moveu ? Evento.NAVE_MOVEU : Evento.NAVE_BLOQUEADA_NA_BORDA);
        pontuacao -= CUSTO_MOVIMENTO;
    } else {
        embarcado = tentarEmbarcar(eventos);
    }
    missao.moverInimigos(movimentoInimigo);
    verificarColisao(eventos);
    verificarCombustivel(eventos);
    verificarVitoria(eventos);
    return new ResultadoTurno(eventos, embarcado, estado);
}
```

O mesmo motor roda no console, no desktop, no Android e nas duas visões gráficas (2D e "Modo Órbita" 3D). O modo 3D (`TelaPartida3D`) foi adicionado sem alterar uma linha do `core`, o que confirmou na prática a separação entre domínio e tela.

**Decisão 2 — `Random` e `Clock` injetados.** `Partida` recebe `Clock` e `MovimentoInimigo` pelo construtor; o gerador de missões recebe `Random`. Isso tornou os testes determinísticos (semente fixa, `Clock.fixed`) e, mais tarde, viabilizou o multiplayer web: todos os navegadores recebem a mesma semente e reproduzem a mesma partida.

**Decisão 3 — presenter entre tela e motor.** No módulo `jogo`, `SessaoPartida` aplica o comando, guarda as mensagens e decide quando salvar no ranking; `TradutorEventos` converte cada evento em texto e som. Assim, o que a interface "conta" ao jogador pode ser testado sem OpenGL:

```java
public static Optional<SomJogo> som(Evento evento) {
    return Optional.ofNullable(switch (evento) {
        case NAVE_MOVEU -> SomJogo.PASSO;
        case PASSAGEIRO_EMBARCOU -> SomJogo.EMBARQUE;
        case COLISAO -> SomJogo.COLISAO;
        case NAVE_DESTRUIDA, SEM_COMBUSTIVEL -> SomJogo.DERROTA;
        ...
    });
}
```

**Decisão 4 — servidor desacoplado do cliente.** O `servidor` não importa `core` nem `jogo`; o contrato é o OpenAPI. A autenticação usa token opaco (só o SHA-256 vai para o banco) e senha com BCrypt, via interceptor, sem o Spring Security completo — revogável e sem segredo de assinatura para guardar. O `POST /api/v1/partidas` é idempotente por cabeçalho `Idempotency-Key`, porque o `HttpURLConnection` do Android reenviava o POST e duplicava partidas no ranking:

```java
/** 201 na primeira vez; 200 com a partida original quando a mesma Idempotency-Key é repetida. */
@PostMapping
public ResponseEntity<PartidaResposta> registrar(UsuarioAutenticado autor,
        @RequestHeader(name = CABECALHO_IDEMPOTENCIA, required = false) String chave,
        @Valid @RequestBody NovaPartidaRequisicao corpo) {
    var registro = servico.registrar(autor, corpo.paraDados(), chave);
    return ResponseEntity.status(registro.criada() ? HttpStatus.CREATED : HttpStatus.OK)
            .body(PartidaResposta.de(registro.partida()));
}
```

**Decisão 5 — web e multiplayer.** A versão web (three.js, sem etapa de build) é servida pelo próprio `servidor`, o que dispensa CORS e um segundo serviço no Render. No multiplayer (2 a 4 naves), o servidor só ordena e retransmite comandos por WebSocket (`ServicoSalas`); cada navegador roda `motor-multi.js` com a mesma semente. Voltar de uma queda de conexão é reaplicar a lista de comandos.

**Deploy.** API publicada no Render via Blueprint (`render.yaml`: Docker + PostgreSQL), com Flyway para o esquema; APK distribuído por QR code apontando para a última release do GitHub.

## 2. Padrões e princípios aplicados

| Padrão / princípio | Onde aparece | Por que foi útil |
|---|---|---|
| **SRP** (responsabilidade única) | `Partida` (regras), `SessaoPartida` (orquestra a tela), `TradutorEventos` (texto/som), `MapaConsole` (desenho em texto) | O antigo `JogoService` fazia tudo; separar permitiu testar regras e mensagens isoladamente |
| **DIP** (inversão de dependência) / Ports & Adapters | `RankingRepository` no `core`; implementações `RankingArquivo`, `RankingEmMemoria` e a API REST | O `core` define a porta; trocar arquivo por servidor não mexe nas regras |
| **Strategy** | `MovimentoInimigo` com `MovimentoAleatorio` e `MovimentoCacador` | Dificuldade INSANO ganhou inimigos que perseguem a nave sem alterar `Missao` |
| **OCP** (aberto/fechado) | `MovimentoPorDificuldade` decide pelo atributo `dificuldade.inimigosCacam()`, sem `switch` sobre o enum | Nova dificuldade = novo valor no enum, sem editar a escolha |
| **Factory** | `FabricaPassageiros` / `GeradorMissao` / `CriadorMissao` | Criação da missão isolada e substituível por uma missão montada à mão nos testes |
| **Command + Event** | `Comando` (entrada) → `ResultadoTurno`/`Evento` (saída) | Mesmo motor para teclado, toque, console e rede; no multiplayer o comando é o que trafega |
| **MVP** (presenter) | `SessaoPartida`, `EstadoMenu`, `EstadoConta`, `JoystickDirecional` | Lógica de tela sem OpenGL, testável em JUnit |
| **Injeção de dependência** | `Clock`/`Random` no core; `DependenciasJogo` no cliente; construtores no Spring | Testes determinísticos e troca de implementação por ambiente |
| **Idempotência** | `Idempotency-Key` em `ServicoPartida` | Reenvio de rede não duplica partida |

## 3. Testes realizados e resultados

Execução em 02/12/2026 (`gradlew test` e `npm test` em `web/`), JDK 25, Windows 11:

| Suíte | Testes | Resultado |
|---|---|---|
| `core` — domínio, motor `Partida`, gerador, ranking, movimento caçador | 51 | 51 aprovados |
| `console` — partidas roteirizadas com entrada simulada | 7 | 7 aprovados |
| `jogo` — presenters, teclas, joystick, câmera 3D, cliente HTTP | 183 | 181 aprovados, 2 ignorados |
| `servidor` — autenticação, idempotência, ranking, erros, WebSocket, login Google | 77 | 77 aprovados |
| `web` (Node `node:test`) — motor JS, motor multi, cliente da API | 35 | 35 aprovados |
| **Total** | **353** | **351 aprovados, 0 falhas, 2 ignorados** |

Os 2 ignorados são o `FluxoServidorRealE2ETest`, que só roda com um servidor real no ar; ele é desligado por padrão para a suíte não depender de rede.

**Como o determinismo foi obtido:** `new Random(seed)`, `Clock.fixed`, `MovimentoInimigo` fixo (`i -> new int[]{0,0}`) e missões montadas à mão. No servidor, testes de integração com `@SpringBootTest` sobre H2 e um `RelogioMutavel` para expirar sessões.

**Testes manuais:** multiplayer com dois navegadores locais (corrida completa, revanche, queda e retorno, saída do anfitrião, celular emulado); APK instalado via QR; ranking global consultado no deploy do Render.

## 4. Dificuldades, limitações e melhorias futuras

**Dificuldades encontradas**

- **Versão do JDK:** a máquina de desenvolvimento usa JDK 25, que o Gradle 8.14 não suporta. Foi preciso subir o wrapper para o Gradle 9 e usar `options.release = 17` no lugar de toolchain.
- **POST duplicado no Android:** o `HttpURLConnection` reenvia o POST após falha de leitura; a propriedade da JVM que desliga isso não vale no Android. Resolvido com `Idempotency-Key`.
- **Deploy:** o Render entrega a URL do banco no formato `postgres://`, não JDBC (resolvido em `UrlBancoDados`); um módulo novo no `settings.gradle` quebrou o `docker build` sem ninguém perceber.
- **Fonte sem acentos** no libGDX: foi gerada uma fonte própria (DejaVu, Latin-1) por script.

**Limitações conhecidas**

- A pontuação é declarada pelo cliente e só validada por faixas no servidor: um cliente adulterado pode forjar pontuação.
- As regras estão duplicadas em Java (`core`) e JavaScript (`motor.js`); qualquer mudança de regra exige mexer nos dois.
- As salas multiplayer ficam só em memória, numa instância: um novo deploy derruba as partidas em andamento.
- O plano gratuito do Render hiberna após 15 minutos (a primeira requisição demora) e o PostgreSQL gratuito expira em 30 dias.
- Login com Google existe só na web; contas de senha e Google não se unem.
- A jogabilidade é por turnos; o modo 3D é visual, não tempo real.

**Melhorias futuras**

1. Validar a partida no servidor reexecutando os comandos com a semente (o motor já é determinístico), eliminando pontuação forjada.
2. Gerar o motor JS a partir de uma única especificação de regras, ou compilar o `core` para a web, removendo a duplicação.
3. Persistir salas (Redis ou banco) para sobreviver a deploys e permitir mais de uma instância.
4. Rate limit nos endpoints de autenticação e filtro por dificuldade na aba de ranking global.
5. Testes E2E automatizados do fluxo completo no CI.

## 5. Participação dos integrantes

| Integrante | Papel | Contribuições principais |
|---|---|---|
| **Lucas Coelho** | Desenvolvimento | Build Gradle multi-módulo, módulo `jogo` (telas libGDX, ciclo de vida, recursos, modo 3D, controles de toque), módulos `desktop` e `android`, `servidor` Spring Boot (autenticação, ranking, idempotência, PostgreSQL/Flyway, Docker, deploy no Render), versão web em three.js, multiplayer por WebSocket e login com Google |
| **João Pedro Carvalho** | Product Owner e desenvolvimento | Exercícios originais e refatoração SOLID, mapeamento do codebase e planejamento das Sprints 1, 2 e 4, extração do motor `Partida` e do domínio puro, gerador de missões e ranking por porta, testes JUnit do `core` e dos presenters, dificuldade INSANO com inimigos caçadores, lógica do modo 3D e do joystick sem OpenGL |

O histórico completo de commits está na branch `migracao-jogo`, com mensagens no padrão Conventional Commits e decisões registradas em `.specs/project/STATE.md`.

## 6. Acesso ao jogo

| Navegador | Android (APK) |
|---|---|
| ![QR code da versão web](docs/qrcode-web.png) | ![QR code do APK Android](docs/qrcode-apk.png) |
| `missao-marte-servidor-rtfm.onrender.com` | Última release do GitHub |
