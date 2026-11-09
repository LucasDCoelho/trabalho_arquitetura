package missaomarte.servidor.aplicacao;

import java.time.Instant;

public record SessaoAberta(String token, Instant expiraEm, Long usuarioId, String nome) {
}
