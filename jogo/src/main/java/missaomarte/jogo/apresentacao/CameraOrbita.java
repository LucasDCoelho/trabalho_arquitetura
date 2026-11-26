package missaomarte.jogo.apresentacao;

import missaomarte.dominio.Limites;

/**
 * Onde fica a câmera da partida 3D. Puro cálculo, sem OpenGL: a tela só copia {@link #olho} e {@link #alvo}
 * para a {@code PerspectiveCamera}.
 *
 * <p>Convenção do mundo 3D: uma célula = 1 unidade; o X do mapa é o X do mundo, a altura é o Y do mundo e o
 * Y do mapa vira -Z (assim "cima" no mapa é "para frente", longe da câmera). A câmera nunca gira em torno da
 * nave: "cima" continua sendo a tecla W/seta para cima em qualquer modo.
 */
public final class CameraOrbita {
    /** Perseguição: atrás e acima da nave. Panorâmica: o mapa inteiro de uma vez. */
    public enum Modo {
        PERSEGUICAO, PANORAMICA;

        public Modo proximo() {
            return this == PERSEGUICAO ? PANORAMICA : PERSEGUICAO;
        }
    }

    public record Ponto(float x, float y, float z) {
        Ponto misturar(Ponto outro, float t) {
            return new Ponto(x + (outro.x - x) * t, y + (outro.y - y) * t, z + (outro.z - z) * t);
        }
    }

    static final float ALTURA_PERSEGUICAO = 4.2f;
    static final float RECUO_PERSEGUICAO = 5.0f;
    static final float FRENTE_PERSEGUICAO = 2.0f;
    /** Tempo da transição animada entre os dois modos. */
    static final float DURACAO_TRANSICAO = 0.6f;

    private final Limites limites;
    private Modo modo = Modo.PERSEGUICAO;
    /** 0 = perseguição, 1 = panorâmica; anda até o modo atual em {@link #DURACAO_TRANSICAO}. */
    private float mistura;

    public CameraOrbita(Limites limites) {
        this.limites = limites;
    }

    /** Converte uma posição do mapa (pode ser fracionária, durante a animação) para o mundo 3D. */
    public static Ponto paraMundo(float mapaX, float mapaY, float altura) {
        return new Ponto(mapaX, altura, -mapaY);
    }

    public void alternar() {
        modo = modo.proximo();
    }

    public void atualizar(float delta) {
        float destino = modo == Modo.PANORAMICA ? 1f : 0f;
        float passo = delta / DURACAO_TRANSICAO;
        mistura = destino > mistura ? Math.min(destino, mistura + passo) : Math.max(destino, mistura - passo);
    }

    public Modo getModo() {
        return modo;
    }

    public Ponto olho(float naveX, float naveY) {
        return olhoPerseguicao(naveX, naveY).misturar(olhoPanoramico(), suave(mistura));
    }

    public Ponto alvo(float naveX, float naveY) {
        return alvoPerseguicao(naveX, naveY).misturar(alvoPanoramico(), suave(mistura));
    }

    private Ponto olhoPerseguicao(float naveX, float naveY) {
        Ponto nave = paraMundo(naveX, naveY, 0);
        return new Ponto(nave.x(), ALTURA_PERSEGUICAO, nave.z() + RECUO_PERSEGUICAO);
    }

    private Ponto alvoPerseguicao(float naveX, float naveY) {
        Ponto nave = paraMundo(naveX, naveY, 0);
        return new Ponto(nave.x(), 0, nave.z() - FRENTE_PERSEGUICAO);
    }

    /** Recua e sobe na proporção do maior lado do mapa, para caber inteiro na tela. */
    private Ponto olhoPanoramico() {
        Ponto centro = centroDoMapa();
        float lado = Math.max(limites.largura(), limites.altura());
        return new Ponto(centro.x(), lado * 0.8f + 1.5f, centro.z() + lado * 0.6f + 1f);
    }

    private Ponto alvoPanoramico() {
        Ponto centro = centroDoMapa();
        return new Ponto(centro.x(), 0, centro.z() - 0.5f);
    }

    private Ponto centroDoMapa() {
        return paraMundo((limites.minX() + limites.maxX()) / 2f, (limites.minY() + limites.maxY()) / 2f, 0);
    }

    /** Começa e termina devagar (smoothstep). */
    private static float suave(float t) {
        return t * t * (3 - 2 * t);
    }
}
