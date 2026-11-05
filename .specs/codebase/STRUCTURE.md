# Estrutura

> Baseline ANTES da Sprint 1. Estrutura nova: `docs/sprint-1-arquitetura.md` §3.

```
trabalho_arquitetura/
├── src/missao/                 # versão ORIGINAL (console) — preservar intacta (histórico)
│   └── Main.java               # 21 KB, tudo misturado: menu, loop, regras, ranking
├── src/solidexercicio10/       # refatoração SOLID (console) — base da migração
│   ├── Main.java               # monta RankingService + JogoService, abre Scanner
│   ├── model/                  # EntidadeMapa, Posicionavel, Movel, Nave, Missao,
│   │                           # Passageiro(abstr.) → Professor/Engenheiro/Astronauta,
│   │                           # Asteroide, Inimigo, Dificuldade
│   ├── presentation/MapaRenderer.java   # desenha o grid no console
│   ├── repository/             # RankingRepository (interface), RankingService (arquivo), RankingEntry
│   └── service/JogoService.java        # ⚠️ 13 KB: menu + loop + regras + I/O + geração de mapa
├── out/                        # .class compilados (ignorado no git)
├── docs/                       # Javadoc gerado de `missao`
├── README.md · REVISAO-SOLID.md · TUTORIAL-MISSAO-MARTE.md · RELATORIO.pdf
├── model_uml.jpeg · package.jpeg
└── .claude/skills/cerebro-kernel/
```

Branches: `main` (original), `solid-exercicio10` (refatoração, no remoto), `migracao-jogo` (atual, local, sem commits próprios).
