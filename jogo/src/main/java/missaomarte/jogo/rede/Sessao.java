package missaomarte.jogo.rede;

import java.time.Instant;

/** Sessão aberta no servidor. O nome é o oficial, devolvido pelo servidor. */
public record Sessao(String token, Instant expiraEm, long idUsuario, String nome) {
    /** Não expõe o token: evita que ele vá parar em log por descuido. */
    @Override
    public String toString() {
        return "Sessao[nome=" + nome + ", expiraEm=" + expiraEm + "]";
    }
}
