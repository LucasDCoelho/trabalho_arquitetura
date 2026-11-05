# Convenções

- Código e identificadores em português (`embarcarPassageiroNaPosicao`, `moverInimigos`).
- Pacotes por camada: `model`, `service`, `presentation`, `repository`.
- Interfaces de capacidade: `Posicionavel`, `Movel`. Herança: `EntidadeMapa` → entidades.
- `RankingService` implementa `RankingRepository` (nome "Service" para repositório — inconsistente).
- Commits observados: `feat(add): ...` (conventional commits informal).
- Branches: por exercício/etapa (`solid-exercicio10`, `migracao-jogo`).

## A definir na Sprint 1
- Convenção de branch por issue (ex.: `feat/<n>-slug`) e PR obrigatório com revisão do colega (exigência do enunciado).
