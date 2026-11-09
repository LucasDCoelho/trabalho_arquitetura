# Tasks — Sprint 3

## Status geral
[ ] Em planejamento | [x] Em execução | [ ] Concluído

Escopo: **Grande** (dois componentes independentes ligados por contrato). Sem Maestri → equipe via `Agent`.

## Onda 1 (paralela — sem arquivos em comum)

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T01 Servidor | `servidor/**` | sonnet | `gradlew :servidor:test -q` | ✅ 43 testes |
| T02 Cliente assíncrono e telas | `jogo/**`, `desktop/**` | principal | `gradlew :jogo:test :desktop:classes -q` | ✅ |

## Onda 2

| Tarefa | Onde | Modelo | Gate | Status |
|--------|------|--------|------|--------|
| T03 QA da onda 1 | leitura | principal | só reporta | ✅ Q1–Q8 |
| T04 Correções + E2E real + docs + STATE | orquestrador/devs | — | `gradlew test -q` e fluxo contra `bootRun` | 🟡 falta roteiro gráfico (operador) |

## Findings de QA
| # | Sev. | Finding | Decisão |
|---|------|---------|---------|
| Q1 | Média | `HttpURLConnection` reenvia POST sozinho se a conexão fecha sem resposta (`ClienteHttp.java`): reproduzido 2 POSTs para 1 chamada; partida duplicada no ranking, ou 409 falso no cadastro | Corrigir: `sun.net.http.retryPost=false` em `ClienteHttp` + teste que conta POSTs. No Android a propriedade não vale: reavaliar na Sprint 4 |
| Q2 | Média | ESC durante login em andamento (`TelaConta`, `ServicoOnline`): login termina durante partida de convidado; a tela mostra um piloto e o resultado vai para outra conta | Corrigir: ESC com `ocupado` cancela o login e revoga o token que chegar |
| Q3 | Média | Senha só de espaços: cadastro aceita (201) e login recusa (400), conta fica inacessível (`ServicoAutenticacao`) | Corrigir: cadastro rejeita senha em branco, no servidor e no `EstadoConta` |
| Q4 | Média | Servidor aceita `"dificuldade":0`, `"estado":0` (grava VITORIA) e `"pontuacao":"10"`, fora do contrato (`NovaPartidaRequisicao`, `application.properties`); teste diz cobrir tipos errados e não cobre | Corrigir + testes |
| Q5 | Baixa | 16 caracteres suplementares estouram a coluna e viram 409 `NOME_EM_USO`; `catch` trata toda `DataIntegrityViolationException` como nome repetido (`Usuario.java`, `ServicoAutenticacao`) | Corrigir: 400 para esse caso; `catch` só para a constraint de nome |
| Q6 | Baixa | `GET /error` responde JSON sem `codigo` e `status:999`; `GET /api/v1/ranking/%ZZ` responde HTML do Tomcat | `/error` corrigir; URL malformada barrada no Tomcat: aceitar e registrar |
| Q7 | Baixa | Filtro por dificuldade existe na API e não no jogo; aba Global mistura dificuldades | Adiar: requisito é da API; ideia registrada no STATE |
| Q8 | Baixa | Envio único, `R` fora da aba Local, caractere do `S` e `postRunnable` sem teste automatizado | Aceitar: exercidos por roteiro gráfico da T04 exceto `R` fora da aba Local |
