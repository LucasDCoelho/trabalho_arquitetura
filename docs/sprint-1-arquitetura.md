# Sprint 1 — Arquitetura: antes e depois

> Fases 0, 1 e 2 do Projeto Integrador: compreensão do sistema, refatoração e Gradle.

## 1. Como o jogo funciona (versão console)

O jogador pilota uma nave num mapa quadrado centrado em (0,0). Precisa resgatar todos os passageiros e voltar à plataforma `L` em (0,0).

| Item | Regra |
|------|-------|
| Mapa | Raio informado pelo jogador (padrão 5 → coordenadas de -5 a 5) |
| Dificuldade | FÁCIL: 4 passageiros, 2 asteroides, 2 inimigos, 30 pontos · MÉDIO: 5/2/2/20 · DIFÍCIL: 6/3/3/15 |
| Nave | Nasce em (0,0), 3 vidas, capacidade = nº de passageiros |
| `w` `s` `a` `d` | Move 1 célula; custa 1 ponto, mesmo se a borda bloquear |
| `c` | Embarca o passageiro da célula: Professor +15, Engenheiro +20, Astronauta +10 |
| `q` | Aborta a missão |
| Turno | Depois de cada comando os inimigos andam de -1 a 1 em cada eixo |
| Colisão | Asteroide ou inimigo na célula da nave: -1 vida |
| Derrota | 0 vidas, ou pontuação ≤ 0 |
| Vitória | Todos resgatados **e** nave em (0,0) → entra no ranking local (top 5 por pontuação) |

## 2. Antes: `src/solidexercicio10`

```
Main ──► JogoService ──► Missao, Nave, Passageiro…   (model)
              │ ├──────► MapaRenderer                  (presentation, System.out)
              │ └──────► RankingRepository ◄─ RankingService (arquivo)
              └── Scanner / System.out
```

Problemas encontrados:

| Problema | Onde | Consequência |
|----------|------|--------------|
| Regras e I/O no mesmo método | `JogoService.jogarPartida` (~90 linhas) | Impossível reaproveitar no libGDX; impossível testar sem digitar |
| Aleatoriedade fixa | `new Random()` no serviço, `Math.random()` em `Missao` | Testes não reproduzíveis |
| Parâmetros de dificuldade em `if` | `criarNovaMissao`, `definirPontuacaoInicial` | Regra espalhada |
| Tipo de passageiro decidido por `indice % 3` dentro do serviço | `posicionarPassageiros` | Novo tipo exige editar o serviço (OCP) |
| Renderer decide símbolo por `getTipo().equals("Engenheiro")` | `MapaRenderer` | String mágica |
| Sem build tool e sem testes | — | Nada garante que a refatoração preserva o comportamento |

## 3. Depois: Gradle multi-módulo

```
missao-marte-unifor (Gradle)
├── core     ← domínio + aplicação + infra pura Java. Sem console, sem libGDX.
└── console  ← adaptador de texto. Depende de core.
             (Sprint 2: lwjgl3 · Sprint 4: android — também só dependem de core)
```

```
core/src/main/java/missaomarte/
├── dominio/            Posicao, Limites, Direcao, EntidadeMapa, Nave, Missao,
│                       Passageiro ► Professor | Engenheiro | Astronauta,
│                       Asteroide, Inimigo, Dificuldade, MovimentoInimigo (porta)
├── dominio/partida/    Partida (motor), Comando, Evento, ResultadoTurno, EstadoPartida, ResumoPartida
├── aplicacao/          CriadorMissao (porta), GeradorMissao, FabricaPassageiros(+Padrao),
│                       MovimentoAleatorio, ServicoRanking, RankingRepository (porta), RegistroRanking
└── infra/              RankingArquivo, RankingEmMemoria
console/src/main/java/missaomarte/console/
└── Main (composição), JogoConsole, MapaConsole, ComandoConsole
```

### Fluxo de um turno

```
teclado "d" ─► ComandoConsole ─► Comando.DIREITA ─► Partida.executar()
                                                     │ 1. aplica comando
                                                     │ 2. missao.moverInimigos(estratégia)
                                                     │ 3. colisão → vidas
                                                     │ 4. pontuação ≤ 0
                                                     │ 5. vitória?
JogoConsole.narrar() ◄── ResultadoTurno [eventos] ◄──┘
   └─ imprime mensagens; MISSAO_CUMPRIDA → ServicoRanking.registrar()
```

O libGDX vai fazer exatamente o mesmo: tecla/toque → `Comando`; `Evento` → som, animação, HUD.

## 4. Decisões

| # | Decisão | Por quê | Trade-off |
|---|---------|---------|-----------|
| D1 | Motor `Partida` recebe `Comando` e devolve `ResultadoTurno` com `Evento`s | Interface única para console, desktop e Android; testável sem I/O | Mais classes que antes |
| D2 | `Random` e `Clock` injetados | Testes determinísticos (`new Random(seed)`, relógio manual) | Construtores com mais parâmetros |
| D3 | `Dificuldade` carrega seus parâmetros | Regra num lugar só (Information Expert) | — |
| D4 | Portas `CriadorMissao`, `MovimentoInimigo`, `FabricaPassageiros`, `RankingRepository` | Pontos de extensão para Sprints 3–4 (ranking remoto, novo inimigo, nova mecânica) | Indireção |
| D5 | Domínio sem símbolos de tela: `TipoPassageiro` enum; o adaptador escolhe `P`/`E`/`T` | Apresentação não vaza para o domínio | — |
| D6 | Projeto único evoluindo, com tag Git por sprint; `src/missao` e `src/solidexercicio10` intactos | Histórico preservado sem duplicar código | Para ver a fase antiga é preciso o checkout da tag |
| D7 | `options.release = 17` em vez de toolchain | Compila para Java 17 com qualquer JDK ≥ 17, sem baixar JDK | Não impede uso acidental de JDK mais novo para rodar |

## 5. Princípios aplicados

| Princípio | Onde aparece |
|-----------|--------------|
| **SRP** | `Partida` = regras; `JogoConsole` = I/O; `MapaConsole` = desenho; `GeradorMissao` = montagem; `ServicoRanking` = política do ranking; `RankingArquivo` = persistência |
| **OCP** | Novo passageiro: nova subclasse + nova `FabricaPassageiros`. Novo inimigo: nova `MovimentoInimigo`. Nada no motor muda |
| **LSP** | Qualquer `Passageiro` é embarcado e pontuado pelo motor sem `instanceof` |
| **ISP** | Portas pequenas, de um método (`CriadorMissao`, `MovimentoInimigo`, `FabricaPassageiros`) |
| **DIP** | `core` define as portas; `console/Main` escolhe as implementações (composition root) |
| **GRASP Information Expert** | `Missao` sabe se há colisão; `Nave` sabe se tem espaço; `Dificuldade` sabe seus números |
| **GRASP Controller** | `Partida` é o controlador de caso de uso do turno |
| **GRASP Creator** | `GeradorMissao` cria a `Missao` e suas entidades |
| **Strategy / Factory Method** | `MovimentoInimigo` / `FabricaPassageiros` |

## 6. Alterações intencionais de comportamento

| ID | Antes | Depois | Teste |
|----|-------|--------|-------|
| A01 | Inimigos podiam sair do mapa e sumir | Passo que sairia do mapa é descartado | `MissaoTest.inimigoNaoSaiDoMapa` |
| A02 | Comando inválido movia inimigos | Comando inválido não consome turno | `JogoConsoleTest.comandoInvalidoNaoConsomeTurno` |
| A03 | `q` ainda movia inimigos e podia contar colisão | `q` encerra na hora | `PartidaTest.abortarEncerraSemMoverInimigos` |
| A04 | Mapa pequeno → `IllegalStateException` derrubava o jogo | Console avisa e usa o raio mínimo | `GeradorMissaoTest.mapaPequenoDemais…`, `JogoConsoleTest.tamanhoInvalido…` |
| A05 | `ranking-solid-exercicio10.json` (não era JSON) | `ranking-local.txt`, mesmo formato, fora do git | `RankingArquivoTest.leFormatoDaVersaoSolid…` |
| A06 | "fácil"/"difícil" com acento viravam MÉDIO | Acento e maiúsculas aceitos | `DificuldadeTest.converteTextoComTolerancia` |

## 7. Testes

44 testes JUnit 5 (`gradlew test`):

| Classe | Cobre |
|--------|-------|
| `NaveTest` | movimento, borda, capacidade, vidas |
| `MissaoTest` | embarque, colisão, inimigo dentro do mapa |
| `DificuldadeTest` | parâmetros originais, conversão de texto |
| `PartidaTest` | custo de movimento, pontos por tipo, colisão, derrota por vidas/pontuação, prioridade entre derrotas, vitória só em (0,0), abortar, tempo |
| `GeradorMissaoTest` | quantidades, posições distintas/válidas (50 sementes), reprodutibilidade, fábrica injetada, mapa pequeno |
| `ServicoRankingTest` | só vitórias, ordenação/top 5/empate, limpar |
| `RankingArquivoTest` | ida e volta, formato antigo, linhas corrompidas, `|` no nome |
| `JogoConsoleTest` | partida completa roteirizada até o ranking, comando inválido, nome vazio, fim da entrada, tamanho inválido |

Nenhum teste do `core` abre console, janela ou rede — é a prova de que as regras não dependem da interface.
