# Sprint 2 — libGDX e interface gráfica

> Fases 3 e 4: introdução ao libGDX e interface gráfica desktop.

## 1. Módulos

```
core     regras (Partida, Missao, Ranking…)     Java puro — sem libGDX
console  adaptador de texto                     → core
jogo     cliente libGDX compartilhado           → core + gdx      (telas, recursos, presenters)
desktop  módulo de PLATAFORMA (LWJGL3)          → jogo + backend-lwjgl3 + natives
android  (Sprint 4) módulo de PLATAFORMA        → jogo + backend-android
```

O **módulo de plataforma** só sabe abrir a janela/atividade e escolher implementações (`DependenciasJogo`). Todo o jogo gráfico está em `jogo`, para o Android reutilizar sem cópia.

## 2. Ciclo de vida da aplicação libGDX

```
DesktopLauncher.main
  └─ new Lwjgl3Application(new MissaoMarteGame(deps), config)
       ├─ create()      contexto OpenGL pronto → cria SpriteBatch, ShapeRenderer, Recursos (AssetManager), abre TelaMenu
       ├─ resize(w,h)   repassado à tela → viewport.update
       ├─ render()      ~60x/s; Game chama screen.render(delta)
       ├─ pause()/resume()   janela minimizada / app em segundo plano (crítico no Android)
       └─ dispose()     fecha a janela → libera batch, formas, recursos, tela atual
```

Telas (`Screen`): `show()` registra o `InputProcessor`; `hide()` o remove; `render(delta)` desenha; `dispose()` ao ser trocada (`MissaoMarteGame.trocarTela`, porque o `Game` do libGDX não descarta a tela antiga sozinho).

| Tela | Faz | Teclas |
|------|-----|--------|
| `TelaMenu` | nome, dificuldade, tamanho | digitar · ←/→ · ↑/↓ · ENTER · F1 · ESC |
| `TelaPartida` | mapa, HUD, mensagens, sons, animação | WASD/setas · C/Espaço · M · ESC/Q |
| `TelaResultado` | estatísticas, aviso de ranking | ENTER · F1 |
| `TelaRanking` | top 5, apagar com confirmação | R R · ENTER/ESC |

## 3. Onde está cada responsabilidade

```
tecla ─► TeclasJogo ─► Comando ─► SessaoPartida.processar ─► Partida.executar (core)
                                         │
                                         ├─ TradutorEventos: Evento → mensagem, SomJogo
                                         ├─ ServicoRanking.registrar (vitória)
                                         └─ flag de colisão
TelaPartida.desenhar ◄─ lê Partida/Missao + SessaoPartida (nunca altera)
```

| Camada | Classe | GL? | Testada |
|--------|--------|-----|---------|
| Regras | `core/*` | não | `PartidaTest` etc. |
| Presenter | `SessaoPartida`, `EstadoMenu` | não | `SessaoPartidaTest`, `EstadoMenuTest` |
| Mapeamentos | `TeclasJogo`, `TradutorEventos` | não (só constantes de `Keys`) | `TeclasJogoTest`, `TradutorEventosTest` |
| Geometria/animação | `GradeTela`, `Interpolador` | não | `GradeTelaTest`, `InterpoladorTest` |
| Desenho/entrada | `Tela*` | sim | manual (jogar) |
| Recursos | `Recursos` | sim | manual |

Nenhum teste abre janela: o `gdx.jar` só entra no classpath de teste por causa das constantes `Input.Keys`.

## 4. Recursos e liberação

| Recurso | Criado em | Liberado em |
|---------|-----------|-------------|
| `SpriteBatch`, `ShapeRenderer` | `MissaoMarteGame.create` | `MissaoMarteGame.dispose` |
| 9 texturas, 6 sons, 2 fontes | `Recursos.carregar` via `AssetManager` | `Recursos.dispose` → `AssetManager.dispose` |
| Viewport/câmera das telas | construtor da tela | não usam memória nativa |

As telas **nunca** criam `Texture`/`Sound`/`BitmapFont`; só pedem emprestado a `Recursos`. Isso evita vazamento de memória de GPU ao trocar de tela.

Recursos são autorais (`ferramentas/gerar_assets.py`); a fonte é gerada a partir da DejaVu Sans com Latin-1, porque a fonte padrão do libGDX não tem acentos ("Missão", "Difícil").

## 5. Decisões

| # | Decisão | Por quê | Trade-off |
|---|---------|---------|-----------|
| D8 | Módulo `jogo` separado de `core` | `core` continua sem libGDX (requisito); `jogo` é o "core" do libGDX compartilhado com Android | Um módulo a mais que o template padrão |
| D9 | Presenter `SessaoPartida` entre tela e motor | Mensagens, sons e ranking testáveis sem GL | Indireção |
| D10 | Viewport fixa 1280×720 (`FitViewport`) | Layout previsível em qualquer janela; prepara Android | Barras pretas em proporções diferentes |
| D11 | Turno disparado por tecla (não por tempo) | Preserva o jogo por turnos do console | Inimigos só andam quando o jogador age |
| D12 | Interpolação só visual (`Interpolador`) | Movimento suave sem mudar a regra de células | — |
| D13 | Ranking do desktop em `~/.missao-marte/ranking-local.txt` | Não suja o repositório; plataforma decide o caminho | Arquivo diferente do console |
| D14 | Carregamento síncrono (`finishLoading`) | ~17 arquivos pequenos | Sem tela de loading |

## 6. Como rodar

```
gradlew.bat desktop:run        (Windows)
./gradlew desktop:run          (Linux/macOS)
gradlew.bat test               (core, console e jogo)
```

## 7. Limitações conhecidas
- Inimigos não animam entre células (só a nave).
- Sem música de fundo; só efeitos (tecla M silencia).
- Telas não têm teste automatizado; validadas jogando.
