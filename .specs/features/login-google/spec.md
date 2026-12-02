# Login com Google (web) — 02/12

## Enquadramento
- **Problema real:** criar conta com senha só para entrar no ranking afasta o jogador; a conta Google resolve em um toque.
- **Urgência × impacto:** pedido do operador na véspera da entrega (03/12); impacto médio, por isso só a web muda.
- **Solução mínima eficaz:** botão oficial (Google Identity Services) na página e um endpoint que troca o ID token pela
  mesma sessão (token opaco) que a API já usa. Partidas, ranking e logout não mudam.
- **Trade-offs aceitos:** primeira dependência externa da página (carregada só ao abrir a conta); APK e desktop seguem com
  nome e senha, e não abrem conta criada pelo Google; conta de senha e conta Google não se juntam.

## Decisões do operador
- Só na web agora. Nome e senha continuam funcionando, com o Google em destaque.

## Requisitos
| ID | Requisito |
|----|-----------|
| G01 | `POST /api/v1/auth/google` valida assinatura, emissor, público (`aud` = Client ID), validade e `sub`; token inválido → 401 |
| G02 | A conta é achada pelo `sub`; e-mail e nome real do Google não são gravados nem exibidos |
| G03 | Primeiro acesso sem `nome` → 409 `NOME_NECESSARIO`; a página pede o nome de piloto e reenvia a mesma credencial |
| G04 | O nome segue as mesmas regras e a mesma unicidade do cadastro por senha |
| G05 | Conta Google não tem senha: login por senha nela é sempre 401 |
| G06 | Sem `GOOGLE_CLIENT_ID`, o botão não aparece, o endpoint responde 503 e o login por senha segue normal |
| G07 | Falha ao buscar as chaves do Google → 503, não 401 nem 500 |
| G08 | Token da sessão continua só em memória (W06); textos e erros entram como texto |

## Critérios de aceite
- [x] `gradlew :servidor:test` e `node --test` verdes
- [x] Página sem Client ID: conta por senha funciona e o botão não aparece
- [x] Página com Client ID: botão oficial carrega
- [ ] Login real com uma conta Google (depende do Client ID do operador)
