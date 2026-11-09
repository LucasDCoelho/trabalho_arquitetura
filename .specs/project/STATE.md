# STATE — Missão Marte Unifor

Atualizado em: 2026-11-09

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
| 2026-11-09 | Sprint 3: `servidor` Spring Boot 4.1.2 + JPA/H2 sem depender de `core`/`jogo`; contrato só via `docs/api/openapi.yaml` | Desacoplamento cliente/servidor | Tipos duplicados dos dois lados | — |
| 2026-11-09 | Token opaco (SHA-256 no banco) + BCrypt via `spring-security-crypto` e interceptor, sem Spring Security completo | Revogável, sem segredo de assinatura | 1 consulta por requisição autenticada; sem rate limit | Sprint 4 (deploy) |
| 2026-11-09 | Cliente `HttpURLConnection` + JSON do libGDX, executor de fundo + `postRunnable` | Compatível com Android, sem lib nova | `sun.net.http.retryPost=false` (Q1) não vale no Android | Sprint 4 |
| 2026-11-09 | Pontuação declarada pelo cliente, validada por faixas; sessão só em memória; sem fila offline | Escopo da sprint | Cliente adulterado pode forjar pontuação | — |

## Bloqueios ativos

| ID | Bloqueio | Impacto | Responsável | Status |
|----|----------|---------|-------------|--------|
| B01 | Repo de entrega e layout | — | Lucas | Resolvido |
| B02 | Maven Central bloqueado no ambiente do Claude e na VM do PC | libGDX/JUnit só resolvem no Windows; Claude valida com stubs (JUnit e API gdx) | Lucas roda no PC | Mitigado 2026-11-09 — Claude rodando direto no Windows resolve dependências e roda `gradlew test`/`bootRun` |
| B05 | Q1 (POST reenviado pelo `HttpURLConnection`) corrigido só via propriedade da JVM | Partida duplicada no ranking no Android | Claude | Aberto — reavaliar na Sprint 4 (chave de idempotência no `POST /partidas`) |
| B04 | Android pode não ter APIs Java 11+ usadas no core (`Stream.toList`, `Files.writeString`, `Optional.isEmpty`, records) | Build Android da Sprint 4 | Claude | Aberto — checar minSdk/desugaring na Sprint 4 |
| B03 | GitHub Project, issues e milestones não criados | Nota de gestão (histórico real) | Lucas | Aberto |

## Lições aprendidas

- 2026-11-04 — Confirmar `java -version` da máquina do operador antes de fixar versão do Gradle.

## Deferred ideas

- Mensagem no console quando a nave bate na borda (evento `NAVE_BLOQUEADA_NA_BORDA` já existe) — motivo: original era silencioso.
- Filtro por dificuldade na aba Global do jogo (API já suporta, Q7) — motivo: requisito era da API; aba hoje mistura dificuldades.

## Preferências do operador

- João Pedro atua como P.O.; Lucas (com Claude) implementa tudo.

## Sessão atual

**Última atividade:** 2026-11-09 — Sprint 3 verificada: 211 testes verdes, E2E real 2/2 contra `bootRun`, Q1–Q6 confirmados
**Feature em progresso:** Sprint 3 — falta roteiro gráfico (`docs/sprint-3-servidor.md` § Roteiro manual) e commits; Sprint 3 inteira está fora do git; 10 commits locais (Sprint 2) não enviados ao remoto
**Próxima ação:** operador roda o roteiro manual → commits da Sprint 3 → push + tags `sprint-1`/`sprint-2`/`sprint-3`; B03 (Project/issues) segue aberto; depois Sprint 4 (Android)
**Contexto a carregar:** `.specs/features/sprint-3/tasks.md`, `docs/sprint-3-servidor.md`
