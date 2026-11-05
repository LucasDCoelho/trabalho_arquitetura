package missaomarte.aplicacao;

import java.time.LocalDateTime;
import missaomarte.dominio.Dificuldade;

public record RegistroRanking(
        String piloto,
        int pontuacao,
        Dificuldade dificuldade,
        int passageirosResgatados,
        LocalDateTime dataHora,
        long tempoSegundos) {
}
