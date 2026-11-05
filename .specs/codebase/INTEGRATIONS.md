# Integrações

## Hoje
- Nenhuma integração externa. Única I/O: console (`Scanner`/`System.out`) e arquivo de ranking local.
- Falha de leitura do ranking → lista vazia silenciosa. Falha de escrita → RuntimeException (derruba o jogo).

## Futuras (enunciado)
- Cliente libGDX → API REST Spring Boot (cadastro, login com token, registrar partida, histórico, ranking global).
- Chamadas HTTP fora da thread de render; servidor offline → modo convidado + ranking local.
- Endereço do servidor configurável (sem segredos no app).
