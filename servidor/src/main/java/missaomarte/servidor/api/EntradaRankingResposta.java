package missaomarte.servidor.api;

import java.time.Instant;
import missaomarte.servidor.aplicacao.ResumoPartida;
import missaomarte.servidor.persistencia.Dificuldade;

public record EntradaRankingResposta(int posicao, String piloto, int pontuacao, Dificuldade dificuldade,
                                     int passageirosResgatados, long tempoSegundos, Instant registradaEm) {

    static EntradaRankingResposta de(int posicao, ResumoPartida p) {
        return new EntradaRankingResposta(posicao, p.piloto(), p.pontuacao(), p.dificuldade(),
                p.passageirosResgatados(), p.tempoSegundos(), p.registradaEm());
    }
}
