# Modo Órbita 3D — nova visão da partida (25/11)

## Enquadramento
- **Problema real:** a partida em grade 2D vista de cima parece parada; falta impacto visual para a apresentação.
- **Urgência × impacto:** não urgente (a Sprint 4 fecha em 29/11), impacto alto na demonstração. Fazer entre 25 e 28/11.
- **Solução mínima eficaz:** nova tela `TelaPartida3D` (libGDX g3d, sem dependência nova) sobre o mesmo motor `Partida`. O modo 2D continua igual e é o padrão.
- **Trade-offs aceitos:** a jogabilidade segue por turnos (o 3D só deixa o deslocamento suave); os modelos são primitivas low-poly geradas em código (sem arquivo de modelo); o modo em tempo real fica adiado.

## Requisitos

| ID | Requisito | Prioridade |
|----|-----------|------------|
| M01 | O menu escolhe a visão (2D clássica / 3D órbita) por teclado (`TAB`) e por toque; o padrão é 2D | Must |
| M02 | `TelaPartida3D` usa a mesma `SessaoPartida`: mesmas regras, sons, mensagens, ranking local/global e tela de resultado | Must |
| M03 | Cena 3D: solo de Marte em grade, borda do mapa, plataforma L, passageiros por tipo, asteroides, inimigos (caçadores com cor própria) e a nave | Must |
| M04 | A câmera segue a nave por trás (perseguição) e alterna para uma visão panorâmica do mapa inteiro (`V` / botão de toque) | Must |
| M05 | Nave, inimigos e asteroides deslizam entre células; a nave inclina na direção do movimento; na colisão a câmera treme e a nave pisca | Should |
| M06 | HUD sobreposto (piloto, pontos, vidas, a bordo, mensagens) e minimapa 2D | Must |
| M07 | Controles de toque iguais aos da partida 2D, mais o botão de câmera, sem sobreposição | Must |
| M08 | Todo `Model`/`ModelBatch` criado pela tela é liberado no `dispose` | Must |
| M09 | Cálculos (posição da câmera, conversão mapa→mundo, inclinação, tremor) em classes sem OpenGL, com testes | Must |
| M10 | Roda no desktop e no Android (GLES 2) | Must |

## Fora do escopo
Modelo em tempo real, física, arquivos `.g3db`/glTF, sombras, efeitos de pós-processamento.

## Critérios de aceite
- [x] `gradlew test` verde (testes antigos inalterados, exceto os de layout/menu que ganham a nova ação)
- [~] `desktop:run`: dá para vencer e perder uma partida no modo 3D; o resultado entra no ranking local
- [x] Modo 2D continua idêntico
- [x] APK no Pixel 9: partida 3D jogável só com toque

> 25/11: a derrota (abortar) foi verificada até a tela de resultado; a vitória completa no 3D ainda não foi jogada até o fim (usa o mesmo caminho da `SessaoPartida`). Detalhes em `docs/modo-3d.md`.
