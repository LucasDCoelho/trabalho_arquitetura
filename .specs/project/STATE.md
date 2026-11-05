# STATE — Missão Marte Unifor

Atualizado em: 2026-11-04

## Decisões técnicas

| Data | Decisão | Justificativa | Trade-off | Revisar em |
|------|---------|---------------|-----------|------------|
| 2026-11-04 | Entrega no repo `LucasDCoelho/trabalho_arquitetura`, branch `migracao-jogo` | Definido pelo operador | — | — |
| 2026-11-04 | Projeto Gradle único na raiz evoluindo; tag por sprint; `src/missao` e `src/solidexercicio10` intactos | Histórico preservado sem duplicar código | Ver fase antiga exige checkout de tag | — |
| 2026-11-04 | Base da migração = `src/solidexercicio10` | Já separa model/repository/presentation | — | — |
| 2026-11-04 | Motor `Partida` puro (Comando → ResultadoTurno/Evento), `Random`/`Clock` injetados | Reuso console/libGDX/Android + testes determinísticos | Mais classes | Sprint 2 |
| 2026-11-04 | Config Java compartilhada em `gradle/java-module.gradle` aplicada por módulo (não `subprojects{}`) | Módulo android futuro não pode receber plugin `java` | — | Sprint 4 |
| 2026-11-04 | `options.release = 17` em vez de toolchain | Compila com qualquer JDK ≥ 17 sem baixar JDK | — | — |
| 2026-11-04 | Wrapper Gradle 8.14.3 → 9.1.0 | PC do operador usa JDK 25 (class file 69); Gradle 8.14 só roda até JDK 24 | Checar compatibilidade do Android Gradle Plugin na Sprint 4 | Sprint 4 |
| 2026-11-04 | Sprint 2: módulos `jogo` (libGDX compartilhado) e `desktop` (LWJGL3); `core` segue sem libGDX | Requisito + reuso no Android | Um módulo a mais que o template | Sprint 4 |
| 2026-11-04 | Presenter `SessaoPartida` + `TradutorEventos` entre tela e motor | Testar mensagens/sons/ranking sem OpenGL | Indireção | — |
| 2026-11-04 | libGDX 1.13.1; fonte própria (DejaVu, Latin-1) | Fonte padrão sem acentos | Assets gerados por script | — |
| 2026-11-04 | Alterações intencionais A01–A06 (ver `.specs/features/sprint-1/spec.md`) | Bugs/robustez | Comportamento difere da versão SOLID | — |

## Bloqueios ativos

| ID | Bloqueio | Impacto | Responsável | Status |
|----|----------|---------|-------------|--------|
| B01 | Repo de entrega e layout | — | Lucas | Resolvido |
| B02 | Maven Central bloqueado no ambiente do Claude e na VM do PC | libGDX/JUnit só resolvem no Windows; Claude valida com stubs (JUnit e API gdx) | Lucas roda no PC | Aberto |
| B04 | Android pode não ter APIs Java 11+ usadas no core (`Stream.toList`, `Files.writeString`, `Optional.isEmpty`, records) | Build Android da Sprint 4 | Claude | Aberto — checar minSdk/desugaring na Sprint 4 |
| B03 | GitHub Project, issues e milestones não criados | Nota de gestão (histórico real) | Lucas | Aberto |

## Lições aprendidas

- 2026-11-04 — Confirmar `java -version` da máquina do operador antes de fixar versão do Gradle.

## Deferred ideas

- Mensagem no console quando a nave bate na borda (evento `NAVE_BLOQUEADA_NA_BORDA` já existe) — motivo: original era silencioso.

## Preferências do operador

- João Pedro atua como P.O.; Lucas (com Claude) implementa tudo.

## Sessão atual

**Última atividade:** 2026-11-04 — Sprint 2 implementada (jogo + desktop + 22 testes novos, 66 no total)
**Feature em progresso:** Sprint 2 — validar `desktop:run` no Windows; pendências da Sprint 1: GitHub Project, tag `sprint-1`
**Próxima ação:** `gradlew.bat test` + `gradlew.bat desktop:run` no PC e reportar erros; criar Project/issues; depois Sprint 3 (servidor)
**Contexto a carregar:** `.specs/features/sprint-2/spec.md`, `docs/sprint-2-libgdx.md`
