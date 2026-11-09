package missaomarte.jogo.rede;

import java.time.Instant;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;

/** Uma partida do histórico do usuário autenticado. */
public record PartidaHistorico(
        long id,
        String piloto,
        Dificuldade dificuldade,
        EstadoPartida estado,
        int pontuacao,
        int movimentos,
        int passageirosResgatados,
        long tempoSegundos,
        Instant registradaEm) {
}
