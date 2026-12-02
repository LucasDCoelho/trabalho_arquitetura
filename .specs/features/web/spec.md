# Versão web (three.js) — 02/12

## Enquadramento
- **Problema real:** quem não tem Android (iPhone, PC sem instalar nada) não consegue jogar; o navegador resolve.
- **Urgência × impacto:** pedido do operador na véspera da entrega (03/12); impacto visual alto na apresentação.
- **Solução mínima eficaz:** página estática em `web/` (three.js, sem etapa de build), servida pelo próprio servidor Spring.
  Mesma origem da API, então não precisa de CORS nem de outro serviço no Render.
- **Trade-offs aceitos:** o motor em JavaScript duplica as regras do `core` (o espelho é garantido por testes com as
  mesmas regras, não por código compartilhado); three.js entra no repositório (sem CDN, funciona em rede fechada).

## Requisitos
| ID | Requisito |
|----|-----------|
| W01 | `web/src/motor.js` segue as regras do `core` (turno, custo, colisão, combustível, vitória, caçadores) e não conhece three.js nem DOM |
| W02 | Cena 3D com céu, terreno, sombras, bloom, partículas; nave, passageiros por tipo, asteroides, inimigos e caçadores distinguíveis |
| W03 | Teclado (WASD/setas, Espaço/C, V, M, Esc) e toque (direcional, embarcar) |
| W04 | Menu: nome, 4 dificuldades, tamanho do mapa; HUD com pontos, vidas, passageiros e minimapa; tela de resultado |
| W05 | Conta (cadastro, login, sair), envio da partida com `Idempotency-Key` e ranking global; sem conta joga como convidado com ranking local |
| W06 | Token só em memória, como no cliente Java; textos vindos da API entram como texto, nunca como HTML |
| W07 | Celular e desktop; respeita `prefers-reduced-motion`; reduz a resolução sozinha quando o aparelho não acompanha |
| W08 | `servidor` continua sem depender de `core`/`jogo`: só entrega os arquivos de `web/` |

## Critérios de aceite
- [x] `node --test` verde em `web/`
- [x] `gradlew :servidor:test` verde e `GET /` entrega a página
- [x] Partida completa no navegador, com vitória registrada no ranking global (banco local)
- [x] Sem erros no console, em tela de desktop e de celular
- [x] `docker build` verde com a página dentro da imagem
