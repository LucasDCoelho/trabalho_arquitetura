package missaomarte.jogo.apresentacao;

import java.util.Optional;
import missaomarte.dominio.Direcao;
import missaomarte.dominio.partida.Comando;
import missaomarte.jogo.apresentacao.ControlesToque.Retangulo;

/**
 * Joystick virtual para o polegar. Puro cálculo, sem OpenGL: a tela repassa os toques (já em coordenadas do
 * mundo 1280x720), chama {@link #atualizar} a cada quadro e desenha a base e o pino.
 *
 * <p>O jogo é por turnos, então o joystick vira uma das quatro direções (o eixo dominante, fora da zona morta)
 * e repete o passo enquanto o dedo fica apontando: o primeiro passo sai na hora, o segundo depois de
 * {@link #ESPERA_REPETICAO} e os seguintes a cada {@link #INTERVALO_REPETICAO}. Trocar de direção anda na hora.
 *
 * <p>Se o passo não tirou a nave do lugar (borda do mapa), a tela chama {@link #travar}: a repetição para até
 * o dedo mudar de direção ou soltar. Assim segurar contra a parede não gasta um ponto por repetição; um passo
 * isolado contra a borda continua custando o ponto, como a tecla.
 *
 * <p>Multitoque: o joystick fica preso ao dedo que o tocou; os outros dedos continuam livres para os botões.
 */
public final class JoystickDirecional {
    static final float ZONA_MORTA = 0.35f;
    /** O toque é aceito um pouco além da base, para o polegar não errar a borda. */
    static final float FOLGA_CAPTURA = 1.25f;
    static final float ESPERA_REPETICAO = 0.32f;
    static final float INTERVALO_REPETICAO = 0.19f;
    private static final int SEM_DEDO = -1;

    private final float centroX;
    private final float centroY;
    private final float raio;
    private int dedo = SEM_DEDO;
    private float pinoX;
    private float pinoY;
    private Direcao direcao;
    private boolean passoPendente;
    private boolean travado;
    private float ateRepetir;

    public JoystickDirecional(float centroX, float centroY, float raio) {
        if (raio <= 0) {
            throw new IllegalArgumentException("O raio precisa ser positivo.");
        }
        this.centroX = centroX;
        this.centroY = centroY;
        this.raio = raio;
    }

    /** Comando de movimento equivalente à direção (o mesmo que a tecla gera). */
    public static Comando comandoDe(Direcao direcao) {
        for (Comando c : Comando.values()) {
            if (c.direcao().filter(direcao::equals).isPresent()) {
                return c;
            }
        }
        throw new IllegalArgumentException("Sem comando para " + direcao);
    }

    /** @return true se o toque pegou o joystick (aí a tela não procura botão nesse ponto) */
    public boolean tocar(int ponteiro, float x, float y) {
        if (dedo != SEM_DEDO || !alcanca(x, y)) {
            return false;
        }
        dedo = ponteiro;
        mover(x, y);
        return true;
    }

    public boolean arrastar(int ponteiro, float x, float y) {
        if (ponteiro != dedo) {
            return false;
        }
        mover(x, y);
        return true;
    }

    public boolean soltar(int ponteiro) {
        if (ponteiro != dedo) {
            return false;
        }
        dedo = SEM_DEDO;
        pinoX = 0;
        pinoY = 0;
        direcao = null;
        passoPendente = false;
        travado = false;
        return true;
    }

    /** Para de repetir a direção atual (o passo bateu na borda); destrava ao mudar de direção ou soltar. */
    public void travar() {
        travado = direcao != null;
    }

    /** @return a direção do passo a dar neste quadro, se houver */
    public Optional<Direcao> atualizar(float delta) {
        if (direcao == null || travado) {
            return Optional.empty();
        }
        if (passoPendente) {
            passoPendente = false;
            ateRepetir = ESPERA_REPETICAO;
            return Optional.of(direcao);
        }
        ateRepetir -= delta;
        if (ateRepetir <= 0) {
            ateRepetir += INTERVALO_REPETICAO;
            return Optional.of(direcao);
        }
        return Optional.empty();
    }

    private void mover(float x, float y) {
        float dx = x - centroX;
        float dy = y - centroY;
        float distancia = (float) Math.sqrt(dx * dx + dy * dy);
        float escala = distancia > raio ? raio / distancia : 1f;
        pinoX = dx * escala;
        pinoY = dy * escala;
        Direcao nova = quantizar(dx, dy, distancia);
        if (nova != direcao) {
            direcao = nova;
            passoPendente = nova != null;
            travado = false;
        }
    }

    private Direcao quantizar(float dx, float dy, float distancia) {
        if (distancia < raio * ZONA_MORTA) {
            return null;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx > 0 ? Direcao.DIREITA : Direcao.ESQUERDA;
        }
        return dy > 0 ? Direcao.CIMA : Direcao.BAIXO;
    }

    private boolean alcanca(float x, float y) {
        float dx = x - centroX;
        float dy = y - centroY;
        float alcance = raio * FOLGA_CAPTURA;
        return dx * dx + dy * dy <= alcance * alcance;
    }

    /** Quadrado que contém a área de captura; usado para checar que nada no layout fica embaixo dela. */
    public Retangulo areaDeCaptura() {
        float alcance = raio * FOLGA_CAPTURA;
        return new Retangulo(centroX - alcance, centroY - alcance, 2 * alcance, 2 * alcance);
    }

    public boolean emUso() {
        return dedo != SEM_DEDO;
    }

    public float getCentroX() {
        return centroX;
    }

    public float getCentroY() {
        return centroY;
    }

    public float getRaio() {
        return raio;
    }

    /** Posição do pino em relação ao centro, limitada ao raio da base. */
    public float getPinoX() {
        return pinoX;
    }

    public float getPinoY() {
        return pinoY;
    }

    /** Direção apontada agora (para destacar a seta); vazia na zona morta ou sem dedo. */
    public Optional<Direcao> getDirecao() {
        return Optional.ofNullable(direcao);
    }
}
