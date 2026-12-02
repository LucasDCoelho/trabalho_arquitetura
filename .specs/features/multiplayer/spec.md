# Multiplayer na versão web — 02/12

## Enquadramento
- **Problema real:** a versão web só tem ranking; duas pessoas não jogam juntas.
- **Solução mínima eficaz:** corrida de 2 a 4 naves no mesmo mapa. O servidor só ordena e retransmite comandos (WebSocket);
  cada navegador roda o mesmo motor determinístico a partir da mesma semente.
- **Trade-offs aceitos:** cliente adulterado pode enganar a si mesmo (estado local), por isso nada disso vai para o ranking;
  sala só em memória (deploy ou reinício derruba as salas; exige instância única); o comando só vale quando volta do servidor
  (uma ida e volta de rede por passo).

| Tarefa | Urgente? | Impacto alto? | Ação |
|---|---|---|---|
| Multiplayer web | S (entrega 03/12) | S | Fazer agora |
| Cliente Java/Android no multiplayer | N | S | Agendar |
| Ranking multiplayer, bate-papo, salas públicas | N | N | Descartar |

## Regras
| ID | Requisito |
|----|-----------|
| M01 | 2 a 4 naves saem juntas de L; passageiros são de quem embarcar primeiro (ordem do servidor) |
| M02 | Cada nave tem seus pontos e vidas, com os custos do jogo solo; naves não colidem entre si |
| M03 | Inimigos dão um passo a cada N comandos válidos (N = naves ativas): o ritmo por jogador é o do solo. Caçador persegue a nave ativa mais próxima |
| M04 | Sem passageiros no mapa: nave com alguém a bordo precisa voltar a L; nave vazia sai da corrida (`SEM_RESGATE`) |
| M05 | Passageiros de nave destruída, sem combustível ou que saiu são perdidos |
| M06 | Vence, entre as que voltaram, a de mais pontos; empate: mais resgatados, depois quem chegou antes |
| M07 | Mesma semente + mesmos comandos = mesmo estado em todos os navegadores |

## Sala e conexão
| ID | Requisito |
|----|-----------|
| M08 | Criar sala (dificuldade e mapa do menu), entrar por código de 4 letras ou link `?sala=`; sem conta obrigatória |
| M09 | Só o anfitrião inicia, com 2+ conectados; se ele sair, o próximo assume. Quem chega no meio joga a próxima |
| M10 | Queda: 30 s para voltar com a chave da sessão, recebendo todos os comandos; depois a nave aborta |
| M11 | Limites: 4 por sala, 200 salas, 1 KB por mensagem, 30 mensagens/s por conexão, 4000 comandos por partida |
| M12 | Nomes entram como texto na página; código e chave gerados com `SecureRandom` |
| M13 | Placar durante a partida, nome sobre as outras naves, classificação no fim; partida não vai para ranking |
| M14 | Modo solo inalterado; `servidor` segue sem conhecer as regras do jogo |

Contrato: `docs/api/multijogador.md`.

## Critérios de aceite
- [x] `npm test` em `web/` e `gradlew :servidor:test` verdes
- [x] Dois navegadores jogam até a classificação, com o mesmo estado nos dois
- [x] Queda e volta no meio da partida; saída do anfitrião
- [x] Sem erros no console, desktop e celular; solo continua funcionando
