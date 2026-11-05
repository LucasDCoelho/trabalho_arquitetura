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
| 2026-11-04 | `options.release = 17` em vez de toolchain | Compila com qualquer JDK 17–24 sem baixar JDK | — | — |
| 2026-11-04 | Alterações intencionais A01–A06 (ver `.specs/features/sprint-1/spec.md`) | Bugs/robustez | Comportamento difere da versão SOLID | — |

## Bloqueios ativos

| ID | Bloqueio | Impacto | Responsável | Status |
|----|----------|---------|-------------|--------|
| B01 | Repo de entrega e layout | — | Lucas | Resolvido |
| B02 | Maven Central/services.gradle.org bloqueados no ambiente do Claude | `gradlew test` não roda lá; testes validados com stub JUnit | Lucas roda no PC | Aberto |
| B03 | GitHub Project, issues e milestones não criados | Nota de gestão (histórico real) | Lucas | Aberto |

## Lições aprendidas

## Deferred ideas

- Mensagem no console quando a nave bate na borda (evento `NAVE_BLOQUEADA_NA_BORDA` já existe) — motivo: original era silencioso.

## Preferências do operador

- João Pedro atua como P.O.; Lucas (com Claude) implementa tudo.

## Sessão atual

**Última atividade:** 2026-11-04 — Sprint 1 implementada (core + console + 44 testes + docs)
**Feature em progresso:** Sprint 1 — validar no PC, commit, GitHub Project, tag `sprint-1`
**Próxima ação:** rodar `gradlew.bat test` no PC; criar Project/issues; depois spec da Sprint 2 (libGDX)
**Contexto a carregar:** `.specs/features/sprint-1/spec.md`, `docs/sprint-1-arquitetura.md`
