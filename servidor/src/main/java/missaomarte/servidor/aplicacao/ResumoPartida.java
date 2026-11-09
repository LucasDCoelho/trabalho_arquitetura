package missaomarte.servidor.aplicacao;

import java.time.Instant;
import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.EstadoFinal;
import missaomarte.servidor.persistencia.PartidaRegistrada;

public record ResumoPartida(Long id, String piloto, Dificuldade dificuldade, EstadoFinal estado, int pontuacao,
                            int movimentos, int passageirosResgatados, long tempoSegundos, Instant registradaEm) {

    static ResumoPartida de(PartidaRegistrada p) {
        return new ResumoPartida(p.getId(), p.getUsuario().getNome(), p.getDificuldade(), p.getEstado(),
                p.getPontuacao(), p.getMovimentos(), p.getPassageirosResgatados(), p.getTempoSegundos(),
                p.getRegistradaEm());
    }
}
