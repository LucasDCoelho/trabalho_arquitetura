package missaomarte.aplicacao;

import java.util.Random;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.MovimentoInimigo;
import missaomarte.dominio.Posicao;

/** Comportamento original dos inimigos: passo aleatório de -1 a 1 em cada eixo (ignora a nave). */
public class MovimentoAleatorio implements MovimentoInimigo {
    private final Random random;

    public MovimentoAleatorio(Random random) {
        this.random = random;
    }

    @Override
    public int[] proximoPasso(Inimigo inimigo, Posicao nave) {
        return new int[] { random.nextInt(3) - 1, random.nextInt(3) - 1 };
    }
}
