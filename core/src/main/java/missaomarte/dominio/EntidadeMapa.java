package missaomarte.dominio;

import java.util.Objects;

/** Qualquer coisa que ocupa uma célula do mapa. */
public abstract class EntidadeMapa {
    private Posicao posicao;

    protected EntidadeMapa(Posicao posicao) {
        this.posicao = Objects.requireNonNull(posicao);
    }

    public Posicao getPosicao() {
        return posicao;
    }

    public boolean estaEm(Posicao outra) {
        return posicao.equals(outra);
    }

    protected void moverPara(Posicao nova) {
        this.posicao = Objects.requireNonNull(nova);
    }
}
