# Tasks — Sprint 4

## Status geral
[ ] Em planejamento | [x] Em execução | [ ] Concluído

Escopo: **Grande** (4 frentes: core, servidor, jogo, android). Equipe via `Agent`, cada dev em worktree próprio; o orquestrador faz o merge na `migracao-jogo`.

## Onda 1 (paralela — arquivos disjuntos)

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T01 Caçadores + INSANO | `core/**`, `console/**`, `jogo/**` exceto `jogo/.../rede/**`, `desktop/**` | principal | `gradlew :core:test :console:test :jogo:test :desktop:classes` | ⏳ |
| T02 Servidor prod + idempotência + INSANO | `servidor/**`, `Dockerfile`, `docker-compose.yml`, `.env.exemplo`, `.dockerignore`, `docs/api/openapi.yaml` | sonnet | `gradlew :servidor:test` + `docker compose up` | ⏳ |
| T03 Cliente: `Idempotency-Key` | `jogo/src/*/java/missaomarte/jogo/rede/**` | sonnet | `gradlew :jogo:test --tests 'missaomarte.jogo.rede.*'` | ⏳ |

## Onda 2 (paralela, depois do merge da onda 1)

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T04 Toque | `jogo/.../telas/**`, `jogo/.../apresentacao/**` (novos), `DependenciasJogo`, `desktop` (flag) | principal | `gradlew :jogo:test :desktop:classes` | ⏳ |
| T05 Módulo Android | `android/**`, `settings.gradle`, `build.gradle`, `gradle.properties`, wrapper, `.gitignore`, `core/.../infra/RankingArquivo`, `toList()` em `core`/`jogo` | principal | `gradlew test android:assembleDebug` | ⏳ |

Conflito previsto: T04 e T05 tocam `DependenciasJogo` (T04 adiciona `controlesNaTela`; T05 cria o `AndroidLauncher`). T04 é dono do record; T05 constrói com `controlesNaTela = true` depois do merge do T04.

## Onda 3
| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T06 QA das ondas 1–2 | leitura (`git diff ff9a37a..`) | principal | só reporta | ⏳ |

## Onda 4
| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T07 Correções + E2E (APK no Pixel_9a contra `docker compose`) + `docs/sprint-4-android.md` + STATE | orquestrador | — | critérios de aceite do spec | ⏳ |

## Findings de QA
| # | Sev. | Finding | Decisão |
|---|------|---------|---------|
