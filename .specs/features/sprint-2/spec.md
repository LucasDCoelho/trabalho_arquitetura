# Sprint 2 — libGDX e interface gráfica (09/11–15/11)

## Contexto
Sprint 1 deixou as regras no `core` (motor `Partida`). Agora: versão gráfica desktop reaproveitando o `core` sem mover regra para tela.

## Problema real
Dar uma interface gráfica jogável sem duplicar regra e mantendo testes sem OpenGL.

## Requisitos

| ID | Requisito | Prioridade |
|----|-----------|------------|
| R01 | Módulo `jogo` (libGDX compartilhado: telas, recursos) dependendo de `core` + `gdx`; será reusado pelo Android | Must |
| R02 | Módulo `desktop` (LWJGL3) só com o launcher | Must |
| R03 | Telas: Menu (nome, dificuldade, tamanho), Partida, Resultado, Ranking | Must |
| R04 | Entrada: WASD/setas movem, C/Espaço embarca, Esc/Q aborta | Must |
| R05 | HUD: piloto, pontos, vidas, a bordo/capacidade, restantes, dificuldade, mensagens recentes | Must |
| R06 | Sprites e sons próprios; carregados por `AssetManager`, liberados em `dispose()` | Must |
| R07 | Lógica de apresentação (sessão, menu, teclas, mensagens, sons por evento, animação) em classes sem OpenGL, com testes | Must |
| R08 | Ranking local reaproveitado (`ServicoRanking` + `RankingArquivo`) | Must |
| R09 | Nenhuma regra de jogo nas telas: telas só traduzem input → `Comando` e desenham estado | Must |
| R10 | Console da Sprint 1 continua funcionando e testes continuam verdes | Must |
| R11 | Movimento suave (interpolação) e feedback de colisão | Should |
| R12 | Mudo (tecla M) | Should |

## Fora do escopo
Servidor/login (Sprint 3), Android/toque (Sprint 4), música de fundo.

## Critérios de aceite
- [ ] `gradlew.bat desktop:run` abre a janela e permite vencer/perder uma partida
- [ ] `gradlew.bat test` verde em `core`, `console`, `jogo`
- [ ] `grep` em `jogo/src/main` não encontra cálculo de pontuação, colisão ou vitória
- [ ] Todo `Texture`/`Sound`/`BitmapFont`/`SpriteBatch` criado tem `dispose` correspondente
- [ ] `docs/sprint-2-libgdx.md` explica ciclo de vida, telas e módulos de plataforma

## Riscos
- Maven Central bloqueado no ambiente do Claude → módulos libGDX não compilam lá; compilação real só no PC do operador.
- Fonte padrão do libGDX sem acentos → gerar BitmapFont própria (DejaVu Sans) com Latin-1.
