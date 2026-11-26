package missaomarte.jogo.apresentacao;

/**
 * Tremor da câmera quando a nave bate. Determinístico (senoides com amplitude que decai), para poder testar
 * sem sorteio e sem OpenGL.
 */
public final class Tremor {
    static final float DURACAO = 0.45f;
    static final float AMPLITUDE = 0.35f;

    private float restante;
    private float tempo;

    public void disparar() {
        restante = DURACAO;
    }

    public void atualizar(float delta) {
        restante = Math.max(0, restante - delta);
        tempo += delta;
    }

    public boolean ativo() {
        return restante > 0;
    }

    public float deslocamentoX() {
        if (!ativo()) {
            return 0f;
        }
        return amplitude() * (float) Math.sin(tempo * 61f);
    }

    public float deslocamentoY() {
        if (!ativo()) {
            return 0f;
        }
        return amplitude() * 0.6f * (float) Math.cos(tempo * 47f);
    }

    private float amplitude() {
        return AMPLITUDE * (restante / DURACAO);
    }
}
