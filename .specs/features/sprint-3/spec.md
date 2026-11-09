# Sprint 3 — Servidor + ranking global (16/11–22/11)

## Enquadramento
- **Problema real:** o ranking só existe em cada máquina; falta identidade de jogador e competição global, sem que o jogo passe a depender de rede.
- **Urgência × impacto:** não urgente pelo calendário (sprint começa 16/11), impacto alto (15 pts de servidor + parte de evolução funcional e arquitetura). Fazer agora.
- **Solução mínima eficaz:** módulo `servidor` independente + cliente HTTP assíncrono no `jogo`; contrato em `docs/api/openapi.yaml`.
- **Trade-offs aceitos:** pontuação é declarada pelo cliente (servidor valida faixas, não reexecuta a partida); sessão do cliente só em memória; sem fila offline.

## Requisitos

| ID | Requisito | Prioridade |
|----|-----------|------------|
| R01 | Módulo `servidor` Spring Boot + JPA/H2 sem dependência de `core`, `jogo` ou libGDX | Must |
| R02 | Contrato OpenAPI versionado; servidor e cliente o seguem | Must |
| R03 | Cadastro e login devolvem token; nome único ignorando maiúsculas/minúsculas | Must |
| R04 | Senha só em hash BCrypt; token opaco guardado só como SHA-256; validade configurável (padrão 7 dias); logout revoga | Must |
| R05 | Registrar partida exige token; autoria vem do token | Must |
| R06 | Histórico do usuário autenticado | Must |
| R07 | Ranking global público só com vitórias, filtro por dificuldade e ordem definida | Must |
| R08 | Erros padronizados `application/problem+json` com `codigo`; sem stack trace; nenhuma entidade JPA na API | Must |
| R09 | Cliente HTTP compatível com Android (`HttpURLConnection`, sem `java.net.http`) e sem biblioteca nova | Must |
| R10 | Toda chamada de rede fora da thread de render; callback volta à thread de render | Must |
| R11 | Modo convidado: jogar e ranking local funcionam sem conta e com servidor desligado | Must |
| R12 | Com login: partida encerrada é enviada automaticamente; a tela de resultado mostra o andamento | Must |
| R13 | Tela de conta: entrar, cadastrar, sair; Ranking com abas Local, Global e Minhas partidas | Must |
| R14 | URL do servidor configurável; nenhum segredo no repositório | Must |
| R15 | Lógica nova do cliente em classes sem OpenGL, com testes | Must |

## Fora do escopo
Android (Sprint 4), deploy/banco de produção/HTTPS (Sprint 4), fila offline, lembrar login entre execuções, limitação de tentativas de login, validação antifraude da pontuação.

## Critérios de aceite
- [ ] `gradlew.bat test` verde em todos os módulos
- [ ] `gradlew.bat servidor:bootRun` sobe e atende o fluxo cadastro → partida → ranking → histórico → logout
- [ ] `gradlew.bat desktop:run` com servidor desligado permite jogar como convidado sem travar
- [ ] `servidor` não referencia `missaomarte.dominio`, `missaomarte.aplicacao`, `missaomarte.jogo` nem `com.badlogic`
- [ ] `jogo/src/main` não usa `java.net.http`; rede só via executor em segundo plano
- [ ] `docs/sprint-3-servidor.md` explica arquitetura, execução, configuração e decisões
