# Multiplayer — contrato do WebSocket

`GET /api/v1/multijogador` (upgrade para WebSocket, `wss` em produção). Mensagens de texto em JSON com o campo `tipo`.
Sem autenticação: o nome é declarado pelo jogador e nada é gravado. O servidor não conhece as regras: ordena os comandos e
os devolve a todos, inclusive a quem enviou. O estado é calculado em cada cliente (`web/src/motor-multi.js`).

## Cliente → servidor
| Mensagem | Efeito |
|---|---|
| `{tipo:"CRIAR", nome, dificuldade, raio}` | Cria a sala. `nome` 1–16 (letras, dígitos, espaço, ponto, hífen); `dificuldade` do contrato REST; `raio` 1–8 |
| `{tipo:"ENTRAR", sala, nome}` | Entra pelo código (4 letras, maiúsculas ou minúsculas) |
| `{tipo:"VOLTAR", sala, chave}` | Retoma o lugar após queda (até 30 s) |
| `{tipo:"INICIAR"}` | Só o anfitrião, com 2+ conectados. Também serve para jogar de novo |
| `{tipo:"COMANDO", comando}` | `CIMA`, `BAIXO`, `ESQUERDA`, `DIREITA`, `EMBARCAR`, `ABORTAR` |
| `{tipo:"SAIR"}` | Deixa a sala |
| `{tipo:"PING"}` | Mantém a conexão; sem resposta (90 s de silêncio derrubam) |

## Servidor → cliente
| Mensagem | Quando |
|---|---|
| `{tipo:"ENTROU", sala, voce, chave}` | Resposta a `CRIAR`, `ENTRAR` e `VOLTAR`. `chave` é secreta de cada jogador |
| `{tipo:"SALA", anfitriao, dificuldade, raio, jogadores:[{id,nome,conectado}]}` | A cada mudança na sala |
| `{tipo:"INICIO", semente, dificuldade, raio, jogadores:[{id,nome}], comandos:[{jogador,comando}]}` | Começo da partida; em `VOLTAR`, com os comandos já dados |
| `{tipo:"COMANDO", jogador, comando}` | Um comando, na ordem oficial. Quem sai ou não volta gera `ABORTAR` |
| `{tipo:"ERRO", codigo, mensagem}` | `DADOS_INVALIDOS`, `SALA_NAO_ENCONTRADA`, `SALA_CHEIA`, `SERVIDOR_CHEIO`, `NAO_PERMITIDO` |

`semente` é um inteiro de 32 bits com sinal. Excesso de mensagens (30/s) fecha a conexão com o código 1008.
