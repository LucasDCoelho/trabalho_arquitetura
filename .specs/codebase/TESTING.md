# Testes

- [x] Unitários — 38 no `core` (domínio, motor, gerador, ranking, arquivo)
- [x] Adaptador — 6 no `console` (partidas roteirizadas com entrada simulada)
- [ ] E2E

Comando: `gradlew test` (Windows: `gradlew.bat test`).

Determinismo: `new Random(seed)`, `MovimentoInimigo` fixo (`i -> new int[]{0,0}`), `Clock.fixed` / `RelogioManual` (em `PartidaTest`), `CriadorMissao` com missão montada à mão.

Sem cobertura direta: `MapaConsole` (só via teste de console), `MovimentoAleatorio` (trivial).
