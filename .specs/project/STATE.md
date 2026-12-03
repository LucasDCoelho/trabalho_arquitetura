# STATE — Missão Marte Unifor

Atualizado em: 2026-12-02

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
| 2026-11-25 | Modo Órbita 3D como visão extra (`TelaPartida3D`, libGDX g3d) sobre o mesmo motor; 2D continua padrão | Impacto visual na apresentação sem mexer no `core` testado; prova a separação domínio/tela | Jogabilidade segue por turnos; tempo real adiado | 28/11 (congelar) |
| 2026-11-25 | Toque: D-pad → joystick próprio (`JoystickDirecional`) com repetição e trava na borda; botões redondos/arredondados | D-pad exigia um toque por passo e era feio; trava evita gastar ponto segurando contra a parede | Não usa o `Touchpad` do scene2d (exigiria Stage/Skin e a lógica de direção de qualquer jeito) | — |
| 2026-11-30 | API pública no Render (Blueprint `render.yaml`: Docker + Postgres free, `virginia`) e APK distribuído por QR fixo em `releases/latest/download/missao-marte.apk` | APK no celular real não alcança `10.0.2.2`; ranking global precisa aparecer na demo. Reverte o "pronto, sem publicar" da Sprint 4 | Serviço dorme após 15 min (aquecer `/actuator/health` antes; cliente espera 3 s/5 s); Postgres free expira em 30 dias | Após a apresentação |
| 2026-12-02 | Versão web em `web/` (three.js 0.187 no repo, sem build), servida pelo `servidor` como estático | Joga em iPhone e PC sem instalar; mesma origem dispensa CORS e outro serviço no Render | Regras duplicadas em JS (`motor.js` espelha o `core`; mudança de regra exige mexer nos dois) | Após a apresentação |
| 2026-12-02 | Multiplayer web: corrida de 2 a 4 naves; servidor só ordena e retransmite comandos por WebSocket, cada navegador roda `motor-multi.js` com a mesma semente | Regras seguem só no cliente (W08); voltar de uma queda é reaplicar os comandos; não depende do navegador do anfitrião | Sala só em memória e instância única (deploy derruba salas); um passo espera a ida e volta da rede; fora do ranking | Após a apresentação |
| 2026-12-02 | Login com Google só na web, ao lado de nome e senha: ID token validado no servidor (`spring-security-oauth2-jose`) e trocado pelo mesmo token opaco; conta achada pelo `sub`, sem guardar e-mail | Escolha do operador na véspera da entrega; partidas, ranking e APK publicado não mudam | APK/desktop não abrem conta Google; contas de senha e Google não se juntam; página carrega script externo ao abrir a conta | Após a apresentação |

## Bloqueios ativos

| ID | Bloqueio | Impacto | Responsável | Status |
|----|----------|---------|-------------|--------|
| B01 | Repo de entrega e layout | — | Lucas | Resolvido |
| B02 | Maven Central bloqueado no ambiente do Claude e na VM do PC | libGDX/JUnit só resolvem no Windows; Claude valida com stubs (JUnit e API gdx) | Lucas roda no PC | Mitigado 2026-11-09 — Claude rodando direto no Windows resolve dependências e roda `gradlew test`/`bootRun` |
| B05 | Q1 (POST reenviado pelo `HttpURLConnection`) corrigido só via propriedade da JVM | Partida duplicada no ranking no Android | Claude | Resolvido — `Idempotency-Key` no `POST /partidas` (Sprint 4, T02/T03) |
| B04 | Android pode não ter APIs Java 11+ usadas no core (`Stream.toList`, `Files.writeString`, `Optional.isEmpty`, records) | Build Android da Sprint 4 | Claude | Aberto — checar minSdk/desugaring na Sprint 4 |
| B03 | GitHub Project, issues e milestones não criados | Nota de gestão (histórico real) | Lucas | Aberto |

## Lições aprendidas

- 2026-11-04 — Confirmar `java -version` da máquina do operador antes de fixar versão do Gradle.
- 2026-11-30 — Provedor de nuvem entrega URL de banco `postgres://`, não JDBC: checar o formato antes de assumir que o perfil `prod` sobe lá.
- 2026-11-30 — Módulo novo no `settings.gradle` quebrou o `docker build` (Gradle 9 exige a pasta de todo projeto incluído) e ninguém viu: refazer o `docker build` sempre que mexer em `settings.gradle`.

## Deferred ideas

- Mensagem no console quando a nave bate na borda (evento `NAVE_BLOQUEADA_NA_BORDA` já existe) — motivo: original era silencioso.
- Filtro por dificuldade na aba Global do jogo (API já suporta, Q7) — motivo: requisito era da API; aba hoje mistura dificuldades.

## Preferências do operador

- João Pedro atua como P.O.; Lucas (com Claude) implementa tudo.

## Sessão atual

**Última atividade:** 2026-12-02 — Login com Google na web implementado (servidor e página, testes verdes); falta testar com Client ID real.
**Antes:** 2026-12-02 — Multiplayer web pronto e testado com dois navegadores locais (corrida completa, revanche, queda e volta, saída do anfitrião, celular emulado). 34 testes Node + 69 do servidor verdes.
**Feature em progresso:** Versão web — código pronto, publicada pelo Render a partir da `migracao-jogo`. Deploy Render no ar (`https://missao-marte-servidor-rtfm.onrender.com`) e release `v0.4.0` publicada com o APK (link do QR baixa). Sprint 4: T06 (QA) 🔄 e T07 ⏳.
**Pendências de gestão (bloqueiam nota, não código):** só a tag `v0.4.0`, faltam as `sprint-N`; B03 — issues/milestones/Project; README atualizado em 2026-12-02 (links para RELATORIO-TECNICO.md/.pdf, commitados juntos); `desktop/bin/` e `servidor/bin/` fora do `.gitignore`
**Próxima ação:** criar o Client ID e pôr `GOOGLE_CLIENT_ID` no Render (`docs/deploy-render.md`); dar push do multiplayer (publica no Render) e jogar em dois aparelhos reais; testar APK (QR) e página num celular real → README, relatório, retrospectiva
**Contexto a carregar:** `docs/deploy-render.md`, `.specs/features/sprint-4/tasks.md`
