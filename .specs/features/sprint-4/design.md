# Design — Sprint 4

## D1 Caçadores (core)
- `MovimentoInimigo.proximoPasso(Inimigo inimigo, Posicao nave)` — a estratégia precisa do alvo. `Missao.moverInimigos` passa `nave.getPosicao()`. `MovimentoAleatorio` ignora o alvo.
- `MovimentoCacador(Random random, int raioDeteccao)`: se a distância de Manhattan até a nave ≤ raio, dá **um passo ortogonal** no eixo de maior distância (empate → eixo escolhido pelo `Random`); fora do raio, passo aleatório como o original. Ortogonal = mesma velocidade da nave, então dá para fugir (diagonal tornaria o jogo impossível).
- `EscolhaMovimento` (interface em `missaomarte.aplicacao`): `MovimentoInimigo para(Dificuldade d)`. Implementação `MovimentoPorDificuldade(Random)`: INSANO → caçador raio 4; demais → aleatório (R08).
- `Dificuldade.INSANO(6, 3, 3, 15)` + atributo `boolean inimigosCacam`; `deTexto("insano")`. Valores ajustáveis por playtest.
- `DependenciasJogo`: troca `MovimentoInimigo movimentoInimigo` por `EscolhaMovimento movimentos`. Telas chamam `deps.movimentos().para(dificuldade)`.
- Nome de exibição da dificuldade centralizado em `TextoTela.nome(Dificuldade)` (hoje duplicado em `TelaBase` e `EstadoAbasRanking`).

## D2 Servidor prod
- `application.properties` (dev): H2 arquivo, `ddl-auto=validate`, Flyway ligado.
- `application-prod.properties`: `spring.datasource.url=${DATABASE_URL}`, usuário/senha por `${DATABASE_USERNAME}`/`${DATABASE_PASSWORD}`, sem valores padrão.
- Flyway `db/migration/V1__esquema_inicial.sql` em SQL portátil (H2 em `MODE=PostgreSQL` nos testes e no dev). Banco dev antigo em `servidor/data` é descartável (documentar: apagar a pasta).
- `Dockerfile` multi-stage (JDK 21 build → JRE 21 run; bytecode 17), usuário não-root. `docker-compose.yml` na raiz: `postgres:17` + servidor, segredos via `.env` (ignorado), `.env.exemplo` versionado.
- Actuator só `health` exposto (R15).

## D3 Idempotência (B05)
- Cabeçalho opcional `Idempotency-Key` em `POST /api/v1/partidas`, formato UUID (senão 400 `DADOS_INVALIDOS`).
- Coluna `chave_idempotencia` em `partida`, única por (usuario_id, chave). Mesma chave + mesmo usuário → **200** com a partida já gravada (primeira vez → 201). Corpo diferente com a mesma chave → também devolve a original (simples; documentado).
- Cliente: `ClienteHttp.registrarPartida` gera um UUID por chamada; o reenvio automático do transporte repete o mesmo cabeçalho. Sem mudança em `ClienteApi`.
- Contrato: `docs/api/openapi.yaml` ganha o header, a resposta 200 e INSANO no enum.

## D4 Toque (jogo)
- Viewport fixa 1280×720 (D10 da Sprint 2) → as áreas de toque são retângulos em coordenadas do mundo.
- `ControlesToque` (apresentação, sem OpenGL): lista de botões `(Retangulo, Acao)`; `acaoEm(x, y)` → `Optional<Acao>`. Layouts por tela (menu, partida, resultado, ranking, conta). Testado puro.
- Telas convertem `screenX/screenY` com `viewport.unproject` e despacham a mesma ação que a tecla equivalente (um caminho só).
- Botões desenhados só quando `DependenciasJogo.controlesNaTela` = true (Android); desktop continua igual.
- Conta: toque no campo abre `Gdx.input.setOnscreenKeyboardVisible(true)`; o `keyTyped` existente recebe o texto.

## D5 Android
- AGP 9.x compatível com o wrapper (subir wrapper se o AGP exigir; ambos já no cache do operador). `minSdk 26`, `targetSdk/compileSdk 36`, Java 17.
- `android/` com `AndroidLauncher` (monta `DependenciasJogo` como o desktop), `AndroidManifest` (INTERNET, landscape), `network_security_config` liberando texto claro só para `10.0.2.2` e `localhost`.
- Assets: `android` usa `../assets` como `assets.srcDirs` (sem cópia).
- `BuildConfig.SERVIDOR_URL` vem de `-Pmissaomarte.servidor=` (padrão `http://10.0.2.2:8080`).
- Ranking local: `RankingArquivo` com `context.getFilesDir()`; trocar `Files.writeString` por `Files.write` e `Stream.toList()` por `collect(...)` em `core`/`jogo` (B04).
- `local.properties` (sdk.dir) ignorado pelo git.
