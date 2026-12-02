# Tasks — Sprint 4

## Status geral
[ ] Em planejamento | [x] Em execução | [ ] Concluído

Escopo: **Grande** (4 frentes: core, servidor, jogo, android). Equipe via `Agent`, cada dev em worktree próprio; o orquestrador faz o merge na `migracao-jogo`.

## Onda 1 (paralela — arquivos disjuntos)

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T01 Caçadores + INSANO | `core/**`, `console/**`, `jogo/**` exceto `jogo/.../rede/**`, `desktop/**` | principal | `gradlew :core:test :console:test :jogo:test :desktop:classes` | ✅ dd2ccbc (core 51, console 7, jogo 125) |
| T02 Servidor prod + idempotência + INSANO | `servidor/**`, `Dockerfile`, `docker-compose.yml`, `.env.exemplo`, `.dockerignore`, `docs/api/openapi.yaml` | sonnet | `gradlew :servidor:test` + `docker compose up` | ✅ 1926065 (52 testes; Docker: 201→200 mesmo id, Flyway V1+V2 no Postgres 17) |
| T03 Cliente: `Idempotency-Key` | `jogo/src/*/java/missaomarte/jogo/rede/**` | sonnet | `gradlew :jogo:test --tests 'missaomarte.jogo.rede.*'` | ✅ 23bb627 (feito pelo orquestrador) |

## Onda 2 (paralela, depois do merge da onda 1)

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T04 Toque | `jogo/.../telas/**`, `jogo/.../apresentacao/**` (novos), `DependenciasJogo`, `desktop` (flag) | principal | `gradlew :jogo:test :desktop:classes` | ✅ d3e11dd (jogo 147, 2 E2E pulados) |
| T05 Módulo Android | `android/**`, `settings.gradle`, `build.gradle`, `gradle.properties`, wrapper, `.gitignore`, `core/.../infra/RankingArquivo`, `toList()` em `core`/`jogo` | principal | `gradlew test android:assembleDebug` | ✅ b989ae4 (AGP 9.2.1, wrapper 9.4.1; menu abriu no Pixel_9a API 37) |

Conflito resolvido antes da onda: o orquestrador adicionou `controlesNaTela` ao `DependenciasJogo` (818a8b5); T04 e T05 partem desse commit.

Lição: o `isolation: worktree` criou os worktrees a partir de `main`; todo brief começa com `git reset --hard <base>`.

## Onda 3
| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T06 QA das ondas 1–2 | leitura (`git diff 8595905..`) | principal | só reporta | 🔄 |

## Onda 4
| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T07 Correções + E2E (APK no Pixel_9a contra `docker compose`) + `docs/sprint-4-android.md` + STATE | orquestrador | — | critérios de aceite do spec | ⏳ |

## Findings de QA
| # | Sev. | Finding | Decisão |
|---|------|---------|---------|
