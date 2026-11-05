# Preocupações e Dívida Técnica

## Riscos ativos
| Área | Risco | Severidade | Observação |
|------|-------|------------|------------|
| JogoService | ~~Regras misturadas com console~~ → motor `Partida` no core | Resolvido | Bloqueia reuso no libGDX e testes. Enunciado penaliza "regras em telas/controllers" |
| Testes | ~~Zero testes~~ → 44 testes (Sprint 1) | Resolvido | |
| Aleatoriedade | ~~`Random` fixo~~ → injetado | Resolvido | Impede teste determinístico; injetar `Random` com seed |
| Prazo | Sprint 1 termina 08/11 (4 dias) | **Alta** | Gradle + refatoração + testes + doc de arquitetura + Kanban |
| Missao.moverInimigos | ~~Inimigos saem do mapa~~ → corrigido (A01) | Resolvido | Podem sair do grid e sumir; bug de comportamento — decidir se corrige ou preserva |
| Plágio | Enunciado proíbe copiar o código do repo base | Média | Usar só como referência |
| Kanban | Enunciado exige histórico real de issues/PRs | Média | Começar o Project agora, não no fim |
| README | ~~Diz JDK 8~~ → atualizado (JDK 17–24) | Resolvido | |
| Ranking | ~~Nome `.json` enganoso~~ → `ranking-local.txt` no .gitignore (A05) | Resolvido | |

## Dívida conhecida
- Fábrica de passageiros por `indice % 3` (OCP) — já apontado em REVISAO-SOLID.md.
- `Astronauta` existe mas nunca é instanciado.
- `RankingService` engole `IOException` na leitura.
