# ROADMAP

| Sprint | Período | Entrega | Status |
|--------|---------|---------|--------|
| 1 — Arquitetura + Gradle | 03/11–08/11 | Console via Gradle, motor de partida extraído, JUnit 5 verde, doc de arquitetura antes/depois, GitHub Project montado | ✅ Código no remoto; falta Project + tag |
| 2 — libGDX desktop | 09/11–15/11 | Jogo gráfico jogável, HUD, assets/áudio com dispose correto, domínio testável sem OpenGL | 🟡 Código pronto; validar no Windows |
| 3 — Servidor + ranking | 16/11–22/11 | Spring Boot + JPA/H2, cadastro/login/token, partidas, ranking global, cliente async, modo convidado | 🟡 Adiantada: 211 testes + E2E real verdes; falta roteiro gráfico e commit |
| 4 — Android + melhoria | 23/11–29/11 | Módulo android, toque, URL configurável, melhoria própria testada, server pronto p/ deploy, APK debug | ⏳ |
| 5 — Estabilização | 30/11–03/12 | Freeze, README/tutorial, relatório 2–4 pág, retrospectiva, Kanban fechado, apresentação | ⏳ |

## Caminho crítico
Motor de partida puro (Sprint 1) → tudo depende dele: console, libGDX, Android, melhoria e testes.
