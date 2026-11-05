package missaomarte.dominio;

/** Obstáculo móvel. Se move a cada turno, sem sair dos limites do mapa. */
public class Inimigo extends EntidadeMapa {
    public Inimigo(Posicao posicao) {
        super(posicao);
    }

    /** @return true se moveu; false se o destino estava fora do mapa. */
    public boolean tentarMover(int dx, int dy, Limites limites) {
        Posicao destino = getPosicao().deslocar(dx, dy);
        if (!limites.contem(destino)) {
            return false;
        }
        moverPara(destino);
        return true;
    }
}
