package missaomarte.aplicacao;

import java.util.Random;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.MovimentoInimigo;

/** Comportamento original dos inimigos: passo aleatório de -1 a 1 em cada eixo. */
public class MovimentoAleatorio implements MovimentoInimigo {
    private final Random random;

    public MovimentoAleatorio(Random random) {
        this.random = random;
    }

    @Override
    public int[] proximoPasso(Inimigo inimigo) {
        return new int[] { random.nextInt(3) - 1, random.nextInt(3) - 1 };
    }
}
