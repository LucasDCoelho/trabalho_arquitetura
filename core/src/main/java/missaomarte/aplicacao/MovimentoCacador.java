package missaomarte.aplicacao;

import java.util.Objects;
import java.util.Random;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.MovimentoInimigo;
import missaomarte.dominio.Posicao;

/**
 * Inimigo caçador: quando a nave está a até {@code raioDeteccao} células (distância de Manhattan),
 * dá UM passo ortogonal na direção dela, pelo eixo de maior distância (empate: sorteia o eixo).
 * Fora do raio anda ao acaso, exatamente como o {@link MovimentoAleatorio}.
 */
public class MovimentoCacador implements MovimentoInimigo {
    private final Random random;
    private final int raioDeteccao;
    private final MovimentoAleatorio aleatorio;

    public MovimentoCacador(Random random, int raioDeteccao) {
        if (raioDeteccao < 0) {
            throw new IllegalArgumentException("O raio de detecção não pode ser negativo");
        }
        this.random = Objects.requireNonNull(random);
        this.raioDeteccao = raioDeteccao;
        this.aleatorio = new MovimentoAleatorio(random);
    }

    @Override
    public int[] proximoPasso(Inimigo inimigo, Posicao nave) {
        Posicao atual = inimigo.getPosicao();
        int dx = nave.x() - atual.x();
        int dy = nave.y() - atual.y();
        int distancia = Math.abs(dx) + Math.abs(dy);
        if (distancia > raioDeteccao) {
            return aleatorio.proximoPasso(inimigo, nave);
        }
        if (distancia == 0) {
            return new int[] { 0, 0 };
        }
        boolean andaEmX = Math.abs(dx) > Math.abs(dy)
                || (Math.abs(dx) == Math.abs(dy) && random.nextBoolean());
        return andaEmX
                ? new int[] { Integer.signum(dx), 0 }
                : new int[] { 0, Integer.signum(dy) };
    }

    public int getRaioDeteccao() {
        return raioDeteccao;
    }
}
