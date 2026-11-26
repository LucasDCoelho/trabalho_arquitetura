package missaomarte.jogo.telas;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.Objects;
import java.util.Optional;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Direcao;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.ControlesToque;
import missaomarte.jogo.apresentacao.ControlesToque.Retangulo;
import missaomarte.jogo.apresentacao.JoystickDirecional;
import missaomarte.jogo.apresentacao.TextoTela;
import missaomarte.jogo.recursos.Recursos;

/**
 * Base das telas: câmera + viewport de tamanho fixo (1280x720, com barras se a janela tiver
 * outra proporção), registro do InputProcessor em show/hide e utilitários de texto.
 *
 * <p>Toque: só com {@code controlesNaTela} os botões são desenhados e respondem; no desktop um clique
 * do mouse continua não fazendo nada. O voltar do Android chega como tecla {@code BACK} e cada tela o
 * trata como ESC.
 */
abstract class TelaBase extends ScreenAdapter {
    protected static final Color AMARELO = new Color(1f, 0.82f, 0.25f, 1f);
    protected static final Color CINZA = new Color(0.7f, 0.72f, 0.8f, 1f);
    protected static final Color VERDE = new Color(0.4f, 0.95f, 0.5f, 1f);
    protected static final Color VERMELHO = new Color(1f, 0.35f, 0.35f, 1f);
    private static final float MARGEM_TEXTO = 60f;
    private static final Color FUNDO_BOTAO = new Color(0.06f, 0.05f, 0.14f, 0.55f);
    private static final Color FUNDO_CAMPO = new Color(0.06f, 0.05f, 0.14f, 0.25f);
    private static final Color FUNDO_BOTAO_ATIVO = new Color(0.5f, 0.36f, 0.05f, 0.8f);
    private static final Color BORDA_BOTAO = new Color(1f, 0.82f, 0.25f, 0.55f);
    private static final Color SETA_APAGADA = new Color(1f, 1f, 1f, 0.35f);
    private static final Color PINO = new Color(0.85f, 0.87f, 0.95f, 0.55f);
    private static final Color PINO_ATIVO = new Color(1f, 0.82f, 0.25f, 0.85f);
    private static final float BORDA = 3f;
    private static final float RAIO_CANTO = 14f;

    protected final MissaoMarteGame jogo;
    protected final SpriteBatch batch;
    protected final ShapeRenderer formas;
    protected final Recursos recursos;
    protected final OrthographicCamera camera = new OrthographicCamera();
    protected final Viewport viewport = new FitViewport(MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO, camera);
    protected final boolean controlesNaTela;
    private final GlyphLayout medida = new GlyphLayout();
    private final Vector2 toque = new Vector2();

    protected TelaBase(MissaoMarteGame jogo) {
        this.jogo = jogo;
        this.batch = jogo.getBatch();
        this.formas = jogo.getFormas();
        this.recursos = jogo.getRecursos();
        this.controlesNaTela = jogo.getDependencias().controlesNaTela();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(criarEntrada());
        // Todas as telas tratam ESC; o voltar do Android passa a chegar como tecla em vez de fechar o app.
        Gdx.input.setCatchKey(Keys.BACK, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        if (controlesNaTela) {
            Gdx.input.setOnscreenKeyboardVisible(false);
        }
    }

    @Override
    public void resize(int largura, int altura) {
        viewport.update(largura, altura, true);
    }

    @Override
    public final void render(float delta) {
        ScreenUtils.clear(0.03f, 0.02f, 0.07f, 1f);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        formas.setProjectionMatrix(camera.combined);
        desenhar(delta);
    }

    protected abstract InputProcessor criarEntrada();

    /** Atualiza animações e desenha o quadro. Nunca altera o estado do jogo. */
    protected abstract void desenhar(float delta);

    protected void desenharFundo(float x, float y, float largura, float altura) {
        Texture fundo = recursos.textura(Recursos.FUNDO);
        batch.draw(fundo, x, y, 0, 0, (int) largura, (int) altura);
    }

    protected void ativarTransparencia() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    protected void texto(BitmapFont fonte, String texto, float x, float y, Color cor) {
        fonte.setColor(cor);
        fonte.draw(batch, texto, x, y);
        fonte.setColor(Color.WHITE);
    }

    protected void textoCentralizado(BitmapFont fonte, String texto, float y, Color cor) {
        medida.setText(fonte, texto);
        texto(fonte, texto, (MissaoMarteGame.LARGURA_MUNDO - medida.width) / 2f, y, cor);
    }

    /** Para texto de tamanho imprevisível (mensagens do servidor): quebra a linha em vez de sair da tela. */
    protected void textoCentralizadoQuebrado(BitmapFont fonte, String texto, float y, Color cor) {
        fonte.setColor(cor);
        fonte.draw(batch, texto, MARGEM_TEXTO, y, MissaoMarteGame.LARGURA_MUNDO - 2 * MARGEM_TEXTO, Align.center, true);
        fonte.setColor(Color.WHITE);
    }

    /** Converte o toque (pixels da janela) para o mundo e procura o botão; vazio sem controles na tela. */
    protected <A> Optional<A> acaoNoToque(ControlesToque<A> controles, int telaX, int telaY) {
        if (!controlesNaTela) {
            return Optional.empty();
        }
        viewport.unproject(toque.set(telaX, telaY));
        return controles.acaoEm(toque.x, toque.y);
    }

    /** Abre o teclado da tela; o texto continua chegando pelo {@code keyTyped}. */
    protected void abrirTecladoNaTela() {
        if (controlesNaTela) {
            Gdx.input.setOnscreenKeyboardVisible(true);
        }
    }

    /**
     * Desenha os botões (fora de batch/formas abertos), no estilo dos jogos de celular: translúcidos, com borda
     * dourada; quadrados viram círculos e os demais têm cantos arredondados. Rótulo de um caractere usa a
     * fonte grande; rótulo vazio é só a moldura (campo de texto).
     *
     * @param destacada ação cujo botão aparece em destaque (aba atual, por exemplo); pode ser null
     */
    protected <A> void desenharBotoes(ControlesToque<A> controles, A destacada) {
        if (!controlesNaTela) {
            return;
        }
        ativarTransparencia();
        formas.begin(ShapeType.Filled);
        for (ControlesToque.Botao<A> b : controles.getBotoes()) {
            Retangulo a = b.area();
            formas.setColor(Objects.equals(b.acao(), destacada) ? FUNDO_BOTAO_ATIVO : b.rotulo().isEmpty() ? FUNDO_CAMPO : FUNDO_BOTAO);
            formaDoBotao(a.x(), a.y(), a.largura(), a.altura());
            formas.setColor(BORDA_BOTAO);
            contornoDoBotao(a.x(), a.y(), a.largura(), a.altura());
        }
        formas.end();
        batch.begin();
        for (ControlesToque.Botao<A> b : controles.getBotoes()) {
            if (b.rotulo().isEmpty()) {
                continue;
            }
            BitmapFont fonte = b.rotulo().length() == 1 ? recursos.fonteTitulo() : recursos.fonteTexto();
            medida.setText(fonte, b.rotulo());
            texto(fonte, b.rotulo(), b.area().x() + (b.area().largura() - medida.width) / 2f,
                    b.area().y() + (b.area().altura() + medida.height) / 2f, Color.WHITE);
        }
        batch.end();
    }

    /** Círculo se o botão é quadrado; senão retângulo de cantos arredondados (com {@code formas} já aberto). */
    private void formaDoBotao(float x, float y, float largura, float altura) {
        if (largura == altura) {
            formas.circle(x + largura / 2, y + altura / 2, largura / 2, 40);
            return;
        }
        float r = Math.min(RAIO_CANTO, Math.min(largura, altura) / 2);
        formas.rect(x + r, y, largura - 2 * r, altura);
        formas.rect(x, y + r, r, altura - 2 * r);
        formas.rect(x + largura - r, y + r, r, altura - 2 * r);
        formas.circle(x + r, y + r, r, 12);
        formas.circle(x + largura - r, y + r, r, 12);
        formas.circle(x + r, y + altura - r, r, 12);
        formas.circle(x + largura - r, y + altura - r, r, 12);
    }

    /** Contorno grosso (rectLine, no modo Filled) da mesma forma de {@link #formaDoBotao}. */
    private void contornoDoBotao(float x, float y, float largura, float altura) {
        if (largura == altura) {
            contornoCircular(x + largura / 2, y + altura / 2, largura / 2 - BORDA / 2);
            return;
        }
        float m = BORDA / 2;
        float r = Math.min(RAIO_CANTO, Math.min(largura, altura) / 2) - m;
        float x0 = x + m;
        float y0 = y + m;
        float x1 = x + largura - m;
        float y1 = y + altura - m;
        formas.rectLine(x0 + r, y0, x1 - r, y0, BORDA);
        formas.rectLine(x0 + r, y1, x1 - r, y1, BORDA);
        formas.rectLine(x0, y0 + r, x0, y1 - r, BORDA);
        formas.rectLine(x1, y0 + r, x1, y1 - r, BORDA);
        arco(x1 - r, y1 - r, r, 0);
        arco(x0 + r, y1 - r, r, 90);
        arco(x0 + r, y0 + r, r, 180);
        arco(x1 - r, y0 + r, r, 270);
    }

    private void contornoCircular(float cx, float cy, float raio) {
        for (int q = 0; q < 4; q++) {
            arco(cx, cy, raio, q * 90);
        }
    }

    /** Quarto de círculo a partir de {@code inicio} graus, em segmentos grossos. */
    private void arco(float cx, float cy, float raio, float inicio) {
        int segmentos = 8;
        float anterior = (float) Math.toRadians(inicio);
        for (int i = 1; i <= segmentos; i++) {
            float atual = (float) Math.toRadians(inicio + 90f * i / segmentos);
            formas.rectLine(cx + raio * (float) Math.cos(anterior), cy + raio * (float) Math.sin(anterior),
                    cx + raio * (float) Math.cos(atual), cy + raio * (float) Math.sin(atual), BORDA);
            anterior = atual;
        }
    }

    /** Base translúcida com quatro setas e o pino que segue o polegar; a seta da direção atual acende. */
    protected void desenharJoystick(JoystickDirecional joystick) {
        if (!controlesNaTela) {
            return;
        }
        float cx = joystick.getCentroX();
        float cy = joystick.getCentroY();
        float r = joystick.getRaio();
        Direcao ativa = joystick.getDirecao().orElse(null);
        ativarTransparencia();
        formas.begin(ShapeType.Filled);
        formas.setColor(FUNDO_BOTAO);
        formas.circle(cx, cy, r, 48);
        formas.setColor(BORDA_BOTAO);
        contornoCircular(cx, cy, r - BORDA / 2);
        for (Direcao d : Direcao.values()) {
            formas.setColor(d == ativa ? AMARELO : SETA_APAGADA);
            float px = cx + d.dx() * r * 0.72f;
            float py = cy + d.dy() * r * 0.72f;
            float t = r * 0.13f;
            // ponta para fora; a base é perpendicular à direção
            formas.triangle(px + d.dx() * t, py + d.dy() * t,
                    px - d.dx() * t * 0.6f - d.dy() * t, py - d.dy() * t * 0.6f + d.dx() * t,
                    px - d.dx() * t * 0.6f + d.dy() * t, py - d.dy() * t * 0.6f - d.dx() * t);
        }
        float pino = r * 0.42f;
        formas.setColor(joystick.emUso() ? PINO_ATIVO : PINO);
        formas.circle(cx + joystick.getPinoX(), cy + joystick.getPinoY(), pino, 32);
        formas.setColor(1f, 1f, 1f, joystick.emUso() ? 0.5f : 0.25f);
        formas.circle(cx + joystick.getPinoX() - pino * 0.25f, cy + joystick.getPinoY() + pino * 0.25f, pino * 0.45f, 20);
        formas.end();
    }

    /** Converte um toque (pixels da janela) para o mundo 1280x720. O vetor devolvido é reaproveitado. */
    protected Vector2 paraMundo(int telaX, int telaY) {
        return viewport.unproject(toque.set(telaX, telaY));
    }

    protected static String nome(Dificuldade d) {
        return TextoTela.nome(d);
    }
}
