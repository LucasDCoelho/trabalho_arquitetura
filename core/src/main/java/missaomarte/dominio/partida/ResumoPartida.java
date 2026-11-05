package missaomarte.dominio.partida;

import missaomarte.dominio.Dificuldade;

/** Dados finais de uma partida, usados para estatísticas e ranking. */
public record ResumoPartida(
        String piloto,
        Dificuldade dificuldade,
        EstadoPartida estado,
        int pontuacao,
        int movimentos,
        int passageirosResgatados,
        long tempoSegundos) {
}
