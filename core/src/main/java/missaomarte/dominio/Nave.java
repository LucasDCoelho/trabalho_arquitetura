package missaomarte.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Nave do jogador: posição, vidas e passageiros a bordo. */
public class Nave extends EntidadeMapa {
    public static final int VIDAS_INICIAIS = 3;

    private final String nome;
    private final int capacidade;
    private final List<Passageiro> aBordo = new ArrayList<>();
    private int vidas = VIDAS_INICIAIS;

    public Nave(String nome, Posicao posicao, int capacidade) {
        super(posicao);
        if (capacidade <= 0) {
            throw new IllegalArgumentException("Capacidade deve ser positiva");
        }
        this.nome = nome;
        this.capacidade = capacidade;
    }

    /** Move uma célula; se o destino estiver fora do mapa, a nave fica onde está. */
    public boolean mover(Direcao direcao, Limites limites) {
        Posicao destino = getPosicao().deslocar(direcao.dx(), direcao.dy());
        if (!limites.contem(destino)) {
            return false;
        }
        moverPara(destino);
        return true;
    }

    public boolean temEspaco() {
        return aBordo.size() < capacidade;
    }

    public boolean embarcar(Passageiro passageiro) {
        if (!temEspaco()) {
            return false;
        }
        aBordo.add(passageiro);
        return true;
    }

    public void perderVida() {
        vidas = Math.max(0, vidas - 1);
    }

    public boolean destruida() {
        return vidas == 0;
    }

    public String getNome() {
        return nome;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public int getVidas() {
        return vidas;
    }

    public List<Passageiro> getPassageirosABordo() {
        return Collections.unmodifiableList(aBordo);
    }
}
