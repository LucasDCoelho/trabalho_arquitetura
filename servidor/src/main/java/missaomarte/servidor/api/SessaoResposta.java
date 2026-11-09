package missaomarte.servidor.api;

import java.time.Instant;
import missaomarte.servidor.aplicacao.SessaoAberta;

public record SessaoResposta(String token, String tipo, Instant expiraEm, UsuarioResposta usuario) {

    static SessaoResposta de(SessaoAberta s) {
        return new SessaoResposta(s.token(), "Bearer", s.expiraEm(), new UsuarioResposta(s.usuarioId(), s.nome()));
    }
}
