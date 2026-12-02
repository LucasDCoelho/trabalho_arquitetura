# Missão Marte Unifor

**Disciplina:** Projeto Arquitetura de Sistemas — Projeto Integrador
**Repositório:** https://github.com/LucasDCoelho/trabalho_arquitetura

Evolução incremental do jogo Missão Marte Unifor: de aplicação Java de console para jogo gráfico multiplataforma (libGDX desktop + Android) com servidor de ranking (Spring Boot).

## Integrantes

| Nome | Matrícula | GitHub | Papel |
|---|---|---|---|
| Lucas Coelho | 2510461 | LucasDCoelho | Desenvolvimento |
| João Pedro Carvalho | 2510547 | carvalho-jp | Product Owner |

## Andamento

| Sprint | Período | Entrega | Status |
|---|---|---|---|
| 1 — Arquitetura + Gradle | 03/11–08/11 | Console via Gradle, motor de partida isolado, testes JUnit 5 | ✅ |
| 2 — libGDX desktop | 09/11–15/11 | Jogo gráfico | 🟡 |
| 3 — Servidor + ranking global | 16/11–22/11 | Spring Boot + API REST | ⏳ |
| 4 — Android + melhoria | 23/11–29/11 | APK + mecânica nova | ⏳ |
| 5 — Estabilização | 30/11–03/12 | Apresentação e relatório | ⏳ |

Cada sprint concluída recebe uma tag Git (`sprint-1`, `sprint-2`…).

## Requisitos

- **JDK 17 ou mais novo** (inclusive JDK 25). O wrapper usa Gradle 9.1, primeira versão que roda no Java 25. Confira com `java -version`.
- Não precisa instalar Gradle: use o wrapper (`gradlew` / `gradlew.bat`). A primeira execução baixa o Gradle e as dependências.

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
O ranking do jogo gráfico fica em `~/.missao-marte/ranking-local.txt`.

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

## Estrutura

```text
.
├── core/       # regras do jogo (domínio, aplicação, persistência local) — sem console, sem libGDX
├── console/    # versão em texto: lê teclado, imprime mapa e mensagens
├── web/        # versão para navegador (three.js), entregue pelo servidor como arquivo estático
├── jogo/       # cliente libGDX compartilhado: telas, recursos, presenters (reusado pelo Android)
├── desktop/    # launcher LWJGL3 (janela)
├── assets/     # imagens, sons e fontes (autorais; ver assets/CREDITOS.md)
├── ferramentas/# gerar_assets.py
├── docs/       # sprint-1-arquitetura.md, sprint-2-libgdx.md + Javadoc antigo
├── .specs/     # planejamento técnico (roadmap, estado, specs das sprints)
└── src/        # versões anteriores, preservadas para comparação
    ├── missao/            # original
    └── solidexercicio10/  # refatoração SOLID (exercício 10)
```

Arquitetura: [`docs/sprint-1-arquitetura.md`](docs/sprint-1-arquitetura.md) · libGDX e ciclo de vida: [`docs/sprint-2-libgdx.md`](docs/sprint-2-libgdx.md).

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
