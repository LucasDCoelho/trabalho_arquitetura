# Missão Marte Unifor

**Disciplina:** Projeto Arquitetura de Sistemas — Projeto Integrador
**Repositório:** https://github.com/LucasDCoelho/trabalho_arquitetura

Evolução incremental do jogo Missão Marte Unifor: de aplicação Java de console para jogo gráfico multiplataforma (libGDX desktop + Android), versão web em three.js com multiplayer e servidor de ranking (Spring Boot).

## Jogar agora

| Navegador | Android (APK) |
|---|---|
| <img src="docs/qrcode-web.png" width="160" alt="QR code da versão web"> | <img src="docs/qrcode-apk.png" width="160" alt="QR code do APK"> |
| https://missao-marte-servidor-rtfm.onrender.com | [missao-marte.apk](https://github.com/LucasDCoelho/trabalho_arquitetura/releases/latest/download/missao-marte.apk) |

O servidor gratuito do Render dorme após 15 minutos sem uso: a primeira visita pode levar cerca de 1 minuto.

## Documentos da entrega

- [Relatório técnico (PDF)](RELATORIO-TECNICO.pdf) · [versão Markdown](RELATORIO-TECNICO.md): arquitetura, padrões, testes, dificuldades e participação.
- [Arquitetura da Sprint 1](docs/sprint-1-arquitetura.md) · [libGDX](docs/sprint-2-libgdx.md) · [Servidor](docs/sprint-3-servidor.md) · [Modo 3D](docs/modo-3d.md) · [Deploy no Render](docs/deploy-render.md)
- API: [`docs/api/openapi.yaml`](docs/api/openapi.yaml) · [multiplayer](docs/api/multijogador.md) · [roteiro de demonstração](docs/api/missao-marte.http)

## Integrantes

| Nome | Matrícula | GitHub | Papel |
|---|---|---|---|
| Lucas Coelho | 2510461 | LucasDCoelho | Desenvolvimento |
| João Pedro Carvalho | 2510547 | carvalho-jp | Product Owner |

## Andamento

| Sprint | Período | Entrega | Status |
|---|---|---|---|
| 1 — Arquitetura + Gradle | 03/11–08/11 | Console via Gradle, motor de partida isolado, testes JUnit 5 | ✅ |
| 2 — libGDX desktop | 09/11–15/11 | Jogo gráfico com presenters testáveis | ✅ |
| 3 — Servidor + ranking global | 16/11–22/11 | Spring Boot + API REST, contas e ranking | ✅ |
| 4 — Android + melhoria | 23/11–29/11 | APK com toque, dificuldade INSANO, modo 3D, deploy no Render | ✅ |
| 5 — Estabilização | 30/11–03/12 | Versão web, multiplayer, login com Google, relatório e apresentação | ✅ |

A release [`v0.4.0`](https://github.com/LucasDCoelho/trabalho_arquitetura/releases/tag/v0.4.0) traz o APK que o QR code baixa.

## Requisitos

- **JDK 17 ou mais novo** (inclusive JDK 25). O wrapper usa Gradle 9.1, primeira versão que roda no Java 25. Confira com `java -version`.
- Não precisa instalar Gradle: use o wrapper (`gradlew` / `gradlew.bat`). A primeira execução baixa o Gradle e as dependências.
- Android: Android SDK com `sdk.dir` em `local.properties` ou `ANDROID_HOME`. Sem o SDK, rode as tarefas dos outros módulos pelo nome (`:core:test`, `:desktop:run`…).
- Web: Node 20+ só para os testes de `web/`; o jogo em si não precisa de build.

## Como executar

### Jogo gráfico (desktop)

```bash
gradlew.bat desktop:run          # Windows
./gradlew desktop:run            # Linux / macOS
```

| Tecla | Ação |
|---|---|
| WASD ou setas | mover |
| C ou Espaço | embarcar |
| M | liga/desliga som |
| ESC ou Q | abortar |

No menu: digite o nome, setas esquerda/direita mudam a dificuldade, cima/baixo o tamanho do mapa, ENTER joga, F1 abre o ranking.
O ranking do jogo gráfico fica em `~/.missao-marte/ranking-local.txt`. Com o servidor no ar (padrão `http://localhost:8080`), dá para entrar numa conta e enviar as partidas ao ranking global; sem ele, o jogo segue como convidado.

### Android

```bash
gradlew.bat android:assembleDebug                      # APK apontando para 10.0.2.2:8080 (emulador)
gradlew.bat android:assembleDebug -Pmissaomarte.servidor=https://missao-marte-servidor-rtfm.onrender.com
```

O APK sai em `android/build/outputs/apk/debug/android-debug.apk`. No celular, os controles são um joystick e botões na tela.

### Servidor (API + ranking)

```bash
gradlew.bat :servidor:bootRun    # H2 em ./data, porta 8080
docker compose up -d --build     # servidor + PostgreSQL; copie .env.exemplo para .env antes
```

Saúde: `GET /actuator/health`. Contrato em `docs/api/openapi.yaml`. Login com Google na web é opcional: defina `GOOGLE_CLIENT_ID` (passo a passo em `docs/deploy-render.md`).

### Jogo no navegador (three.js)

A pasta `web/` é servida pelo próprio servidor, na mesma origem da API:

```bash
gradlew.bat :servidor:bootRun    # depois abra http://localhost:8080
cd web && npm test               # testes do motor e do cliente (Node 20+, sem dependências)
```

O botão **Multiplayer** abre uma sala para 2 a 4 pilotos no mesmo mapa (código de 4 letras ou link de convite). Contrato em `docs/api/multijogador.md`.

As regras ficam em `web/src/motor.js`, espelho do `core`; as da corrida, em `web/src/motor-multi.js`. O three.js (MIT) e a fonte Saira Condensed (OFL) estão em `web/vendor/`.

### Console e testes

```bash
# Windows
gradlew.bat test                 # roda os testes
gradlew.bat :console:installDist # gera o executável
console\build\install\console\bin\console.bat

# Linux / macOS
./gradlew test
./gradlew :console:installDist
console/build/install/console/bin/console
```

Também funciona `gradlew :console:run --console=plain`, mas o executável acima mostra o terminal sem a barra de progresso do Gradle.

> Acentos aparecendo como `?` no Windows: rode `chcp 65001` antes do jogo.

O ranking local é salvo em `ranking-local.txt` na pasta de onde o jogo foi iniciado (fora do git).

### Testes

| Suíte | Comando | Testes |
|---|---|---|
| core, console, jogo, servidor (JUnit 5) | `gradlew.bat :core:test :console:test :jogo:test :servidor:test` | 316 (+2 ignorados) |
| web (`node:test`) | `cd web && npm test` | 35 |

Resultado em 02/12/2026: 351 aprovados, nenhuma falha. Os 2 ignorados são o teste ponta a ponta contra um servidor real, que só roda com `MISSAO_MARTE_E2E_URL` definida.

## Estrutura

```text
.
├── core/       # regras do jogo (domínio, aplicação, persistência local) — sem console, sem libGDX
├── console/    # versão em texto: lê teclado, imprime mapa e mensagens
├── web/        # versão para navegador (three.js), entregue pelo servidor como arquivo estático
├── jogo/       # cliente libGDX compartilhado: telas 2D e 3D, presenters, cliente HTTP (reusado pelo Android)
├── desktop/    # launcher LWJGL3 (janela)
├── android/    # launcher Android
├── servidor/   # API REST Spring Boot (contas, partidas, ranking, salas multiplayer); não depende do cliente
├── assets/     # imagens, sons e fontes (autorais; ver assets/CREDITOS.md)
├── ferramentas/# gerar_assets.py
├── docs/       # arquitetura por sprint, deploy, contrato da API, QR codes + Javadoc antigo
├── .specs/     # planejamento técnico (roadmap, estado, specs das sprints)
└── src/        # versões anteriores, preservadas para comparação
    ├── missao/            # original
    └── solidexercicio10/  # refatoração SOLID (exercício 10)
```

Todos os módulos dependem do `core` (regras em Java puro); o `servidor` fica separado e conversa com os clientes só pela API. Detalhes e padrões aplicados no [relatório técnico](RELATORIO-TECNICO.md).

## Regras do jogo

| Comando | Ação |
|---|---|
| `w` `s` `a` `d` | Mover para cima / baixo / esquerda / direita (custa 1 ponto) |
| `c` | Embarcar o passageiro da posição atual |
| `q` | Abortar missão |

- Professor vale 15 pontos, Engenheiro 20, Astronauta 10.
- Colidir com asteroide (`#`) ou inimigo (`X`) tira uma vida; são 3 vidas.
- Pontuação chegando a 0 encerra a partida.
- Depois de resgatar todos, volte à plataforma `L` em (0,0) para vencer e entrar no ranking.

| Dificuldade | Passageiros | Asteroides | Inimigos | Pontos iniciais |
|---|---|---|---|---|
| Fácil | 4 | 2 | 2 | 30 |
| Médio | 5 | 2 | 2 | 20 |
| Difícil | 6 | 3 | 3 | 15 |
| Insano | 6 | 3 | 3 | 15, e os inimigos perseguem a nave |

## Versões anteriores (sem Gradle)

```bash
# original
javac -d out src/missao/*.java
java -cp out missao.Main
```

```powershell
# refatoração SOLID
$files = Get-ChildItem -Recurse -Filter *.java -Path src/solidexercicio10 | ForEach-Object { $_.FullName }
javac -d out $files
java -cp out solidexercicio10.Main
```

A análise SOLID do exercício 10 está em `REVISAO-SOLID.md`.
