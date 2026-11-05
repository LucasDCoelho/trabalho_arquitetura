# Arquitetura (solidexercicio10)

## Camadas
- **model** — entidades com posição (x,y). `Missao` agrega nave, passageiros, asteroides, inimigos; faz embarque, colisão, movimento de inimigos.
- **service** — `JogoService`: orquestrador E dono de regras (pontuação, vitória/derrota, geração do mapa) E I/O de console.
- **presentation** — `MapaRenderer`: desenha o mapa no `System.out`.
- **repository** — `RankingRepository` (abstração, DIP ok) + `RankingService` (arquivo texto).

## Fluxo de uma partida
1. Menu (1 jogar · 2 ranking top 5 · 3 resetar ranking · 4 sair)
2. Lê piloto, dificuldade (facil/medio/dificil), tamanho do mapa (raio, padrão 5 → grid -5..5)
3. `criarNovaMissao`: nave em (0,0), capacidade = qtd passageiros; FÁCIL 4p/2a/2i, MÉDIO 5p/2a/2i, DIFÍCIL 6p/3a/3i
4. Score inicial: FÁCIL 30, MÉDIO 20, DIFÍCIL 15
5. Loop por comando: w/s/a/d move (-1 ponto, respeita limites) · c embarca (+pontos do tipo) · q aborta
6. Após cada comando: inimigos andam aleatoriamente (-1..1); colisão → -1 vida (3 vidas)
7. Derrota: vidas = 0 ou score ≤ 0. Vitória: todos embarcados + nave em (0,0) → salva ranking

## Regras que vivem no lugar errado (alvo da Sprint 1)
Score inicial, custo de movimento, condições de vitória/derrota e tratamento de colisão estão em `JogoService.jogarPartida`, misturados com `System.out`/`Scanner`. A versão libGDX **não consegue reutilizar** isso sem extrair um motor de partida puro.
