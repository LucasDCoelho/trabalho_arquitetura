# Sprint 3 — Servidor e ranking global

## Módulos

```text
desktop ──> jogo ──> core        servidor (Spring Boot + JPA/H2)
             │                       ▲
             └── HTTP/JSON ──────────┘
                 contrato: docs/api/openapi.yaml
```

O `servidor` não depende de `core`, `jogo` nem libGDX, e o cliente não importa nada do servidor. O único acoplamento entre eles é o contrato em [`docs/api/openapi.yaml`](api/openapi.yaml).

| Camada do servidor | Pacote | Responsabilidade |
|--------------------|--------|------------------|
| API | `missaomarte.servidor.api` | Controllers, DTOs, autenticação web e erros `application/problem+json` |
| Aplicação | `missaomarte.servidor.aplicacao` | Regras de cadastro, sessão, partidas e ranking |
| Persistência | `missaomarte.servidor.persistencia` | Entidades JPA e repositórios (nunca saem pela API) |

## Como executar

Suba o servidor na porta 8080. O banco H2 fica em `servidor/data/`, fora do Git:

```bash
./gradlew servidor:bootRun
```

Em outro terminal, abra o jogo:

```bash
./gradlew desktop:run
```

No Windows, use `gradlew.bat`. O jogo também funciona com o servidor desligado.

| Configuração | Onde | Padrão |
|--------------|------|--------|
| Endereço do servidor no cliente | variável `MISSAO_MARTE_SERVIDOR` ou propriedade `-Dmissaomarte.servidor` | `http://localhost:8080` |
| Porta do servidor | variável `PORT` | `8080` |
| Validade do token | `missaomarte.token.validade` | `P7D` |

## Como jogar online

| Tela | Teclas |
|------|--------|
| Menu | `F2` conta · `F1` ranking |
| Conta | `F3` entrar/cadastrar · `TAB` troca de campo · `ENTER` envia · `S` sai da conta (quando conectado) · `ESC` volta |
| Ranking | `TAB` alterna Local, Global e Minhas · `R` apaga só o ranking local |

Sem login, o jogo fica em modo convidado: as vitórias entram só no ranking local. Com login, toda partida encerrada vai para o histórico e as vitórias entram também no ranking global.

## Como a rede não trava o jogo

`ClienteApi` é síncrona e só é chamada por `ServicoOnline`, que recebe dois executores:

1. O executor de fundo, uma thread daemon, faz a chamada HTTP.
2. O executor principal, `Gdx.app.postRunnable`, entrega o resultado à thread de render.

Os testes injetam executores manuais, então provam essa ordem sem janela nem OpenGL. O cliente usa `HttpURLConnection` e o JSON do libGDX porque `java.net.http` não existe no Android (Sprint 4).

## Decisões

| Decisão | Motivo | Custo aceito |
|---------|--------|--------------|
| Token opaco aleatório, guardado como SHA-256 | Revogável no logout e sem segredo de assinatura para gerenciar | Uma consulta ao banco por requisição autenticada |
| BCrypt só com `spring-security-crypto`, autenticação por interceptor | Cobre o requisito sem configurar toda a cadeia do Spring Security | Sem recursos prontos como limitação de tentativas |
| Login com Google na web: ID token validado com `spring-security-oauth2-jose`, trocado pelo mesmo token opaco (02/12) | Assinatura RS256 e chaves do Google não são coisa para escrever à mão; partidas, ranking e logout não mudam | Uma dependência a mais; a página fala com o Google ao abrir a conta |
| Pontuação declarada pelo cliente, validada só por faixas | O motor roda no cliente; revalidar exigiria reexecutar a partida no servidor | Um cliente adulterado pode enviar pontuação falsa |
| Sessão do cliente só em memória | Evita guardar token em disco | Login a cada execução do jogo |
| Sem fila offline | Mantém a sprint no escopo; a vitória continua salva localmente | Partida enviada com o servidor fora do ar não chega ao ranking global |
| `ddl-auto=update` com H2 em arquivo | Suficiente para desenvolvimento | Antes do deploy, rever banco e migração (Sprint 4) |

## Testes

```bash
./gradlew test
```

Os testes do servidor usam H2 em memória. O teste ponta a ponta do cliente contra o servidor real só roda com o servidor no ar e a variável definida:

```bash
MISSAO_MARTE_E2E_URL=http://localhost:8080 ./gradlew :jogo:test --tests '*E2ETest'
```

### Roteiro manual

Cobre o que só dá para ver com a janela aberta.

1. **Convidado sem servidor:** com o servidor desligado, rode `./gradlew desktop:run`, jogue uma partida até a vitória e confira que o jogo não trava e que a vitória aparece na aba Local do ranking (`F1`). A aba Global mostra "Servidor indisponível" sem travar.
2. **Login e envio automático:** suba o servidor com `./gradlew servidor:bootRun`. No jogo, abra a conta (`F2`), cadastre-se (`F3` para trocar o modo), jogue uma partida e confira na tela de resultado que o envio aparece como concluído (uma única vez).
3. **Abas:** no ranking, use `TAB` para alternar entre Local, Global e Minhas; a partida do passo 2 aparece em Minhas e, se for vitória, em Global.
4. **Sair:** na conta, `S` desconecta. A próxima partida volta a ser de convidado.
