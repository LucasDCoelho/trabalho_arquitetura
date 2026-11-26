package missaomarte.jogo.apresentacao;

import missaomarte.dominio.Direcao;

/**
 * Para onde o bico da nave 3D aponta e quanto ela inclina na curva. Puro cálculo, sem OpenGL.
 *
 * <p>O rumo é o ângulo, em graus, da rotação em torno do eixo vertical (Y do mundo): 0 aponta para "cima" no
 * mapa, 90 para a esquerda, -90 para a direita e 180 para baixo. Ele gira pelo caminho mais curto; enquanto
 * gira, a nave inclina para o lado da curva, como um avião.
 */
public final class AtitudeNave {
    static final float VELOCIDADE_GIRO = 540f;
    static final float INCLINACAO_MAXIMA = 35f;

    private float rumo;
    private float rumoAlvo;

    public void apontarPara(Direcao direcao) {
        rumoAlvo = rumoDe(direcao.dx(), direcao.dy());
    }

    public void atualizar(float delta) {
        float falta = diferenca(rumoAlvo, rumo);
        float passo = VELOCIDADE_GIRO * delta;
        rumo = Math.abs(falta) <= passo ? rumoAlvo : normalizar(rumo + Math.signum(falta) * passo);
    }

    public float getRumo() {
        return rumo;
    }

    /** Positivo inclina para a esquerda (giro anti-horário), negativo para a direita; zero quando parado. */
    public float getInclinacao() {
        float falta = diferenca(rumoAlvo, rumo);
        return Math.max(-INCLINACAO_MAXIMA, Math.min(INCLINACAO_MAXIMA, falta * 0.4f));
    }

    /** Ângulo em torno de Y que leva o bico (que nasce apontando para -Z) até a direção (dx, dy) do mapa. */
    static float rumoDe(int dx, int dy) {
        return normalizar((float) Math.toDegrees(Math.atan2(-dx, dy)));
    }

    /** Menor ângulo de {@code de} até {@code para}, em (-180, 180]. */
    static float diferenca(float para, float de) {
        return normalizar(para - de);
    }

    static float normalizar(float graus) {
        float g = graus % 360f;
        if (g <= -180f) {
            g += 360f;
        } else if (g > 180f) {
            g -= 360f;
        }
        return g;
    }
}
