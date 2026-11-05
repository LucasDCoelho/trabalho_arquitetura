# Sprint 1 — Compreensão, arquitetura e Gradle (03/11–08/11)

## Contexto
Base: `src/solidexercicio10` (console). Regras de jogo vivem em `JogoService.jogarPartida`, misturadas com `Scanner`/`System.out`. Sem build tool e sem testes.

## Problema real
Regras presas no console impedem reuso no libGDX/Android (Sprints 2 e 4) e impedem teste automatizado.

## Requisitos

| ID | Requisito | Prioridade |
|----|-----------|------------|
| R01 | Build Gradle multi-módulo com Wrapper, Java 17 (`options.release = 17`) | Must |
| R02 | Módulo `core` sem nenhuma dependência de I/O de console nem de libGDX | Must |
| R03 | Motor `Partida`: recebe `Comando`, devolve `ResultadoTurno` com eventos; sem `System.out`/`Scanner` | Must |
| R04 | `Random` e `Clock` injetados → testes determinísticos | Must |
| R05 | Módulo `console` jogável via Gradle com o mesmo menu, comandos, mensagens e regras da versão SOLID | Must |
| R06 | Ranking atrás de interface `RankingRepository`; implementação em arquivo + em memória | Must |
| R07 | Testes JUnit 5 cobrindo regras de domínio, geração de missão e ranking | Must |
| R08 | Doc de arquitetura: como o jogo funciona, antes × depois, decisões | Must |
| R09 | Pontos de extensão para Sprint 4: fábrica de passageiros e estratégia de movimento de inimigo | Should |
| R10 | `src/missao` e `src/solidexercicio10` intactos | Must |

## Regras preservadas (contrato de comportamento)
- Dificuldade → passageiros/asteroides/inimigos/score inicial: FÁCIL 4/2/2/30 · MÉDIO 5/2/2/20 · DIFÍCIL 6/3/3/15
- Nave nasce em (0,0), 3 vidas, capacidade = nº de passageiros; mapa = raio informado (padrão 5)
- Mover: −1 ponto e +1 movimento mesmo se bater na borda; borda bloqueia
- Embarcar: soma pontos do tipo (Professor 15, Engenheiro 20, Astronauta 10)
- Sequência de passageiros: Professor, Engenheiro, Professor, repete
- Após cada comando: inimigos andam (−1..1 em x e y); colisão com asteroide/inimigo → −1 vida
- Ordem de checagem: colisão → score ≤ 0 → todos embarcados (vitória só em (0,0))
- Vitória grava ranking (piloto, score, dificuldade, passageiros, data/hora, tempo); ranking ordena por score desc, exibe top 5

## Alterações intencionais (documentadas)
| ID | Antes | Depois | Por quê |
|----|-------|--------|---------|
| A01 | Inimigos podiam sair do mapa | Movimento que sairia do mapa é descartado (inimigo fica parado) | Bug: inimigo sumia do grid |
| A02 | Comando inválido ainda movia inimigos | Comando inválido não consome turno | Comando inválido é erro de entrada, não jogada; libGDX não terá esse caso |
| A03 | `q` ainda movia inimigos e podia contar colisão | `q` encerra na hora | Abortar não deve gerar efeito colateral |
| A04 | Mapa pequeno demais → `IllegalStateException` derrubava o jogo | Validação antes de gerar; console avisa e usa o tamanho mínimo | Robustez |
| A06 | "fácil"/"difícil" com acento caíam em MÉDIO | Acento e maiúsculas aceitos | Entrada natural em PT-BR |
| A05 | Arquivo `ranking-solid-exercicio10.json` (formato `|`) | `ranking-local.txt`, mesmo formato, ignorado no git | Nome honesto, não versionar dados |

## Fora do escopo
libGDX, servidor, Android, nova mecânica.

## Critérios de aceite
- [ ] R01: `gradlew build` verde a partir de clone limpo (pendente: rodar no PC — Maven Central bloqueado no ambiente do Claude)
- [x] R02: `core/build.gradle` sem dependência além de JUnit; nenhum `System.out` em `core/src/main`
- [x] R03/R04: testes de `Partida` usam seed/estratégia fixa e passam sempre
- [x] R05: `gradlew :console:run` abre o menu e completa uma partida
- [ ] R07: `gradlew test` verde (44/44 validados com stub JUnit; falta rodar no PC)
- [x] R08: `docs/sprint-1-arquitetura.md` no repo
- [x] R10: `git diff` não toca `src/`
