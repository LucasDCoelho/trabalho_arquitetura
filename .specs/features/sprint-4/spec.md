# Sprint 4 — Android + melhoria própria (23/11–29/11)

## Enquadramento
- **Problema real:** o jogo só roda no desktop, e o servidor só sobe com H2 local e `ddl-auto=update`. Falta também a melhoria própria que vale nota (evolução livre).
- **Urgência × impacto:** não urgente pelo calendário (a sprint oficial começa 23/11; estamos adiantados), impacto alto: Android 10 pts, evolução livre 10 pts e parte de servidor/arquitetura. Fazer agora.
- **Solução mínima eficaz:** módulo `android` só como plataforma (como o `desktop`), controles por toque no `jogo`, nova dificuldade INSANO com inimigos caçadores no `core` e servidor com perfil `prod` (PostgreSQL + Flyway + Docker) testado localmente.
- **Trade-offs aceitos:** sem publicação real (decisão do operador); sem HTTPS (fica para quem publicar); só APK debug; o balanceamento do INSANO é ajustado por playtest, não por simulação.

## Decisões do operador (2026-11-09)
- Melhoria própria: **inimigos caçadores** (nova dificuldade INSANO).
- Deploy: **pronto, sem publicar** (perfil prod + Docker + doc; nada sai da máquina).

## Requisitos

| ID | Requisito | Prioridade |
|----|-----------|------------|
| R01 | Módulo `android` de plataforma: depende de `jogo` + backend Android; nenhuma regra nem tela nova nele | Must |
| R02 | `gradlew android:assembleDebug` gera APK que instala e roda no emulador Pixel_9a | Must |
| R03 | Jogar só com toque: menu, partida (direções, embarcar, abortar), resultado, ranking (abas) e conta (teclado na tela) | Must |
| R04 | Mapeamento toque → ação em classes sem OpenGL, com testes | Must |
| R05 | URL do servidor configurável no Android por propriedade Gradle; padrão `http://10.0.2.2:8080` (emulador); HTTP em texto só para hosts de desenvolvimento | Must |
| R06 | Ranking local no Android em armazenamento interno do app; `core` sem APIs que o Android minSdk 26 não tem | Must |
| R07 | Dificuldade INSANO: inimigos perseguem a nave (nova estratégia `MovimentoInimigo`), escolhida por dificuldade sem `if` na tela | Must |
| R08 | Comportamento dos inimigos em FACIL/MEDIO/DIFICIL inalterado | Must |
| R09 | INSANO aceito em todo lugar: console, menu gráfico, ranking local/global, contrato OpenAPI e servidor | Must |
| R10 | Testes determinísticos do caçador (perseguição, empate, raio de detecção, bordas) | Must |
| R11 | Servidor com perfil `prod`: PostgreSQL por variáveis de ambiente, nenhum segredo no repositório | Must |
| R12 | Esquema por migração Flyway (dev H2 e prod Postgres); `ddl-auto=validate` | Must |
| R13 | `Dockerfile` + `docker-compose.yml` (servidor + Postgres) sobem e atendem o fluxo da Sprint 3 | Must |
| R14 | `POST /partidas` idempotente por cabeçalho `Idempotency-Key` (fecha B05: reenvio do HttpURLConnection no Android) | Must |
| R15 | Health check para o container | Should |
| R16 | `docs/sprint-4-android.md`: módulos, como gerar/instalar APK, toque, INSANO, deploy | Must |

## Fora do escopo
Publicação do servidor, HTTPS, APK release assinado, iOS, filtro por dificuldade na aba Global (Q7), fila offline, balanceamento fino por simulação.

## Critérios de aceite
- [ ] `gradlew test` verde em todos os módulos (o Android não entra no `test` dos módulos Java)
- [ ] `gradlew android:assembleDebug` gera o APK; ele instala no Pixel_9a e abre o menu
- [ ] No emulador: partida completa só com toque; cadastro/login com teclado na tela; partida enviada ao servidor local
- [ ] Com o servidor desligado, o Android joga como convidado sem travar
- [ ] INSANO: testes do caçador verdes; FACIL/MEDIO/DIFICIL com os mesmos testes de antes
- [ ] `docker compose up` sobe Postgres + servidor; o E2E da Sprint 3 passa contra ele
- [ ] Mesmo `Idempotency-Key` enviado duas vezes grava uma partida só
- [ ] `servidor` continua sem referência a `core`/`jogo`/libGDX; `core` continua sem libGDX/Android
