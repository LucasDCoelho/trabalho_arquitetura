package missaomarte.jogo.telas;

import com.badlogic.gdx.Gdx;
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
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import missaomarte.dominio.Dificuldade;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.recursos.Recursos;

/**
 * Base das telas: câmera + viewport de tamanho fixo (1280x720, com barras se a janela tiver
 * outra proporção), registro do InputProcessor em show/hide e utilitários de texto.
 */
abstract class TelaBase extends ScreenAdapter {
    protected static final Color AMARELO = new Color(1f, 0.82f, 0.25f, 1f);
    protected static final Color CINZA = new Color(0.7f, 0.72f, 0.8f, 1f);
    protected static final Color VERDE = new Color(0.4f, 0.95f, 0.5f, 1f);
    protected static final Color VERMELHO = new Color(1f, 0.35f, 0.35f, 1f);
    private static final float MARGEM_TEXTO = 60f;

    protected final MissaoMarteGame jogo;
    protected final SpriteBatch batch;
    protected final ShapeRenderer formas;
    protected final Recursos recursos;
    protected final OrthographicCamera camera = new OrthographicCamera();
    protected final Viewport viewport = new FitViewport(MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO, camera);
    private final GlyphLayout medida = new GlyphLayout();

    protected TelaBase(MissaoMarteGame jogo) {
        this.jogo = jogo;
        this.batch = jogo.getBatch();
        this.formas = jogo.getFormas();
        this.recursos = jogo.getRecursos();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(criarEntrada());
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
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

    protected static String nome(Dificuldade d) {
        return switch (d) {
            case FACIL -> "Fácil";
            case MEDIO -> "Médio";
            case DIFICIL -> "Difícil";
        };
    }
}
