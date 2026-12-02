package missaomarte.servidor;

import java.net.URI;
import java.util.Optional;

/**
 * Converte a URL de banco no formato de provedores de nuvem (Render, Heroku, Railway:
 * {@code postgres://usuario:senha@host:porta/banco}) para JDBC, que é o que o driver aceita.
 *
 * <p>Usuário e senha da URL são descartados de propósito: eles chegam por
 * {@code DATABASE_USERNAME}/{@code DATABASE_PASSWORD}, como no docker-compose. URL que já é JDBC
 * (ou vazia) não é tocada.
 */
final class UrlBancoDados {

    private UrlBancoDados() {
    }

    static Optional<String> paraJdbc(String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        String limpa = url.trim();
        if (!limpa.startsWith("postgres://") && !limpa.startsWith("postgresql://")) {
            return Optional.empty();
        }
        URI uri = URI.create(limpa);
        if (uri.getHost() == null || uri.getPath() == null || uri.getPath().length() <= 1) {
            throw new IllegalArgumentException("DATABASE_URL sem host ou sem nome do banco");
        }
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() != -1) {
            jdbc.append(':').append(uri.getPort());
        }
        jdbc.append(uri.getRawPath());
        if (uri.getRawQuery() != null) {
            jdbc.append('?').append(uri.getRawQuery());
        }
        return Optional.of(jdbc.toString());
    }
}
