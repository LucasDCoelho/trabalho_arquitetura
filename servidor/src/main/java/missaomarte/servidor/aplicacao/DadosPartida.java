package missaomarte.servidor.aplicacao;

import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.EstadoFinal;

public record DadosPartida(Dificuldade dificuldade, EstadoFinal estado, int pontuacao, int movimentos,
                           int passageirosResgatados, long tempoSegundos) {
}
