package missaomarte.aplicacao;

import java.util.Objects;
import java.util.Random;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.MovimentoInimigo;

/**
 * Escolha padrão: dificuldades em que os inimigos caçam usam {@link MovimentoCacador};
 * as demais mantêm o {@link MovimentoAleatorio} original. Decide pelo atributo da
 * dificuldade, sem switch sobre o enum.
 */
public class MovimentoPorDificuldade implements EscolhaMovimento {
    public static final int RAIO_DETECCAO = 4;

    private final Random random;

    public MovimentoPorDificuldade(Random random) {
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public MovimentoInimigo para(Dificuldade dificuldade) {
        if (dificuldade.inimigosCacam()) {
            return new MovimentoCacador(random, RAIO_DETECCAO);
        }
        return new MovimentoAleatorio(random);
    }
}
