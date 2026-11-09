package missaomarte.servidor.api;

import java.time.Instant;
import missaomarte.servidor.aplicacao.ResumoPartida;
import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.EstadoFinal;

public record PartidaResposta(Long id, String piloto, Dificuldade dificuldade, EstadoFinal estado, int pontuacao,
                              int movimentos, int passageirosResgatados, long tempoSegundos, Instant registradaEm) {

    static PartidaResposta de(ResumoPartida p) {
        return new PartidaResposta(p.id(), p.piloto(), p.dificuldade(), p.estado(), p.pontuacao(), p.movimentos(),
                p.passageirosResgatados(), p.tempoSegundos(), p.registradaEm());
    }
}
