# Modo Órbita 3D

Nova visão da partida, escolhida no menu. As regras são as mesmas da visão 2D: as duas telas usam o mesmo motor `Partida` e a mesma `SessaoPartida`, com os mesmos sons, mensagens, ranking local e global e tela de resultado. Só muda a apresentação, o que mostra na prática a separação entre domínio e telas feita na Sprint 1.

## Como jogar

| Onde | Escolher a visão | Câmera | Jogar |
|------|------------------|--------|-------|
| Desktop | `TAB` no menu (linha "Visão") | `V` alterna entre perseguição e panorâmica | WASD/setas, `C` embarca, `M` som, `ESC` aborta |
| Android | botões `<` `>` da linha "Visão" | botão **CÂMERA** | joystick (polegar esquerdo), EMBARCAR (polegar direito), SOM e SAIR |

O padrão continua sendo a visão 2D clássica.

## O que aparece

- Solo de Marte com grade, campo de força na borda e pedras decorativas fora do mapa (sorteadas com semente fixa).
- Plataforma com um "L" luminoso, passageiros com a cor do tipo e um feixe de luz que marca o resgate, asteroides girando e inimigos flutuando. Os caçadores do INSANO aparecem em roxo.
- A nave flutua, gira o bico para a direção do movimento e inclina na curva. Ao bater, pisca e a câmera treme; ao vencer, decola.
- HUD no canto superior esquerdo, as duas últimas mensagens no topo e um minimapa no canto superior direito.

## Controles de toque (Android)

O D-pad de quatro botões foi trocado por um **joystick virtual** (`JoystickDirecional`), no padrão dos jogos de celular:

- O joystick fica no polegar esquerdo. Ele vira a direção do eixo dominante, com zona morta no centro. Segurar repete o passo: o primeiro sai na hora, o segundo depois de 0,32 s e os seguintes a cada 0,19 s.
- Se o passo bate na borda, a repetição para até o dedo mudar de direção ou soltar. Pela regra do jogo, cada movimento bloqueado custa 1 ponto, então segurar contra a parede esvaziaria a pontuação. Um passo isolado contra a borda continua custando o ponto, como a tecla.
- O joystick fica preso ao dedo que o tocou (multitoque), então dá para andar e apertar EMBARCAR ao mesmo tempo.
- Os botões ficaram translúcidos, com contorno dourado: os quadrados viram círculos e os demais têm cantos arredondados. EMBARCAR é o maior. SOM e SAIR são pequenos e ficam longe dos polegares. O estilo vale para todas as telas.

Lib: o libGDX tem o `Touchpad` do scene2d, mas ele só desenha e arrasta, e exige Stage, Skin e texturas. A direção e a repetição teriam que ser escritas de qualquer jeito. Por isso o joystick é uma classe própria sem OpenGL, testada em `JoystickDirecionalTest`, e não entrou dependência nova.

## Arquitetura

| Classe | Módulo / pacote | OpenGL? | Papel |
|--------|-----------------|---------|-------|
| `ModoVisao` | `jogo` / `apresentacao` | não | 2D ou 3D, guardado no `EstadoMenu` |
| `CameraOrbita` | `jogo` / `apresentacao` | não | converte mapa→mundo (x, altura, -y) e calcula olho/alvo nos dois modos, com transição suave |
| `AtitudeNave` | `jogo` / `apresentacao` | não | rumo pelo menor ângulo e inclinação na curva |
| `Tremor` | `jogo` / `apresentacao` | não | tremor determinístico da câmera na colisão |
| `JoystickDirecional` | `jogo` / `apresentacao` | não | joystick virtual: captura por dedo, direção, repetição e trava na borda |
| `LayoutsToque.partida`/`partida3d` | `jogo` / `apresentacao` | não | posição do joystick e dos botões em cada visão |
| `Modelos3D` | `jogo` / `recursos` | sim | modelos low-poly montados com `ModelBuilder` (sem arquivo de modelo) |
| `TelaPartida3D` | `jogo` / `telas` | sim | desenha céu, cena 3D, HUD e minimapa; traduz teclas e toques em `Comando` |

Nenhuma classe do `core` mudou, e não entrou dependência nova: o 3D (`com.badlogic.gdx.graphics.g3d`) já faz parte do `gdx`.

### Quadro

1. Céu estrelado com o `SpriteBatch` (a mesma textura do 2D).
2. `glClear(GL_DEPTH_BUFFER_BIT)`: a cena 3D desenha por cima do céu.
3. `ModelBatch` com um `Environment` (luz ambiente mais duas luzes direcionais). Os translúcidos (feixes e borda) são ordenados pelo próprio `ModelBatch`.
4. HUD, minimapa e botões com o `SpriteBatch`/`ShapeRenderer` na câmera 2D de 1280x720.

### Recursos

`TelaPartida3D` cria o próprio `ModelBatch` e os `Modelos3D` e libera os dois no `dispose()`. `MissaoMarteGame.trocarTela` chama esse `dispose()` ao sair da partida. As texturas, fontes e sons continuam sendo do `Recursos` compartilhado.

## Testes

`CameraOrbitaTest`, `AtitudeNaveTest`, `TremorTest`, `ModoVisaoTest` e `JoystickDirecionalTest`, mais os ajustes em `LayoutsToqueTest` (joystick e botões dentro da tela, sem sobreposição, fora do mapa 2D, com EMBARCAR como maior botão) e em `EstadoMenuTest` (a visão começa em 2D e alterna). Total do `jogo`: 183 testes, com 2 E2E pulados que dependem do servidor.

Verificação manual em 25/11/2026:
- Desktop: no 3D, movimento, embarque (+20 pontos), troca de câmera, abortar e tela de resultado funcionaram.
- Android (emulador Pixel 9): menu → 3D → partida só com toque. Joystick segurado (vários passos seguidos, seta acesa), EMBARCAR e CÂMERA funcionaram.

## Limitações

- A jogabilidade continua por turnos; o modo em tempo real ficou para o futuro.
- No Android, na câmera panorâmica, o joystick e o EMBARCAR ficam sobre os cantos de baixo do mapa (são translúcidos). A câmera de perseguição, que é a padrão, não tem esse problema.
- O minimapa não mostra a borda bloqueada nem o histórico do caminho.
