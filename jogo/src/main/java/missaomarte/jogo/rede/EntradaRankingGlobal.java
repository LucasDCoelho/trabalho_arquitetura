package missaomarte.jogo.rede;

import java.time.Instant;
import missaomarte.dominio.Dificuldade;

/** Uma linha do ranking global. */
public record EntradaRankingGlobal(
        int posicao,
        String piloto,
        int pontuacao,
        Dificuldade dificuldade,
        int passageirosResgatados,
        long tempoSegundos,
        Instant registradaEm) {
}
