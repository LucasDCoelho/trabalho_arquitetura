# Stack Tecnológica

Atualizado em 2026-11-04 (implementação da Sprint 1).

- Java 17 (`options.release = 17`), roda com JDK 17–24
- Gradle 8.14.3 via wrapper; multi-módulo: `core` (java-library), `console` (application)
- JUnit 5.11.4 (BOM)
- Sem dependências de runtime externas
- Persistência local: `ranking-local.txt` (`piloto|pontos|DIF|passageiros|dd/MM/yyyy HH:mm|segundos`)

Próximas: libGDX (Sprint 2), Spring Boot + JPA/H2 (Sprint 3), Android (Sprint 4).
Versões legadas em `src/` compilam com `javac` manual (Java 14+).
