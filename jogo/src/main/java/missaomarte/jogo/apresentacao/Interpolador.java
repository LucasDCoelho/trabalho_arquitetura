package missaomarte.jogo.apresentacao;

/**
 * Posição visual que desliza até a posição lógica. O domínio anda em células inteiras;
 * a tela mostra o caminho entre elas. Puro cálculo, sem dependência gráfica.
 */
public final class Interpolador {
    private final float duracao;
    private float origemX;
    private float origemY;
    private float alvoX;
    private float alvoY;
    private float tempo;

    public Interpolador(float duracaoSegundos, float x, float y) {
        this.duracao = duracaoSegundos;
        teleportar(x, y);
    }

    public void teleportar(float x, float y) {
        origemX = alvoX = x;
        origemY = alvoY = y;
        tempo = duracao;
    }

    public void irPara(float x, float y) {
        if (x == alvoX && y == alvoY) {
            return;
        }
        origemX = getX();
        origemY = getY();
        alvoX = x;
        alvoY = y;
        tempo = 0;
    }

    public void atualizar(float delta) {
        tempo = Math.min(duracao, tempo + delta);
    }

    private float progresso() {
        if (duracao <= 0) {
            return 1f;
        }
        float t = tempo / duracao;
        return t * (2 - t); // desacelera ao chegar (ease-out)
    }

    public float getX() {
        return origemX + (alvoX - origemX) * progresso();
    }

    public float getY() {
        return origemY + (alvoY - origemY) * progresso();
    }

    public boolean emMovimento() {
        return tempo < duracao;
    }
}
