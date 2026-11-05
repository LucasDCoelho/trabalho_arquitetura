package missaomarte.jogo.recursos;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;
import java.util.Map;
import missaomarte.dominio.TipoPassageiro;
import missaomarte.jogo.apresentacao.SomJogo;

/**
 * Dono único de texturas, sons e fontes. Tudo passa pelo {@link AssetManager}, que guarda
 * referência de cada arquivo carregado; {@link #dispose()} libera todos de uma vez.
 * As telas só pedem emprestado — nunca chamam dispose em um recurso.
 */
public class Recursos implements Disposable {
    public static final String FUNDO = "imagens/fundo.png";
    public static final String NAVE = "imagens/nave.png";
    public static final String ASTEROIDE = "imagens/asteroide.png";
    public static final String INIMIGO = "imagens/inimigo.png";
    public static final String PLATAFORMA = "imagens/plataforma.png";
    public static final String VIDA = "imagens/vida.png";
    public static final String FONTE_TEXTO = "fontes/fonte-texto.fnt";
    public static final String FONTE_TITULO = "fontes/fonte-titulo.fnt";

    private static final Map<TipoPassageiro, String> PASSAGEIROS = new EnumMap<>(Map.of(
            TipoPassageiro.PROFESSOR, "imagens/professor.png",
            TipoPassageiro.ENGENHEIRO, "imagens/engenheiro.png",
            TipoPassageiro.ASTRONAUTA, "imagens/astronauta.png"));

    private static final Map<SomJogo, String> SONS = new EnumMap<>(Map.of(
            SomJogo.PASSO, "sons/passo.wav",
            SomJogo.BLOQUEIO, "sons/bloqueio.wav",
            SomJogo.EMBARQUE, "sons/embarque.wav",
            SomJogo.COLISAO, "sons/colisao.wav",
            SomJogo.VITORIA, "sons/vitoria.wav",
            SomJogo.DERROTA, "sons/derrota.wav"));

    private final AssetManager manager = new AssetManager();
    private boolean mudo;

    /** Carrega tudo de forma síncrona: são poucos arquivos pequenos. */
    public void carregar() {
        TextureParameter pixelArt = new TextureParameter();
        pixelArt.minFilter = TextureFilter.Nearest;
        pixelArt.magFilter = TextureFilter.Nearest;

        for (String sprite : new String[] { NAVE, ASTEROIDE, INIMIGO, PLATAFORMA, VIDA }) {
            manager.load(sprite, Texture.class, pixelArt);
        }
        for (String passageiro : PASSAGEIROS.values()) {
            manager.load(passageiro, Texture.class, pixelArt);
        }
        manager.load(FUNDO, Texture.class);
        for (String som : SONS.values()) {
            manager.load(som, Sound.class);
        }
        manager.load(FONTE_TEXTO, BitmapFont.class);
        manager.load(FONTE_TITULO, BitmapFont.class);
        manager.finishLoading();

        textura(FUNDO).setWrap(TextureWrap.Repeat, TextureWrap.Repeat);
    }

    public Texture textura(String caminho) {
        return manager.get(caminho, Texture.class);
    }

    public Texture passageiro(TipoPassageiro tipo) {
        return textura(PASSAGEIROS.get(tipo));
    }

    public BitmapFont fonteTexto() {
        return manager.get(FONTE_TEXTO, BitmapFont.class);
    }

    public BitmapFont fonteTitulo() {
        return manager.get(FONTE_TITULO, BitmapFont.class);
    }

    public void tocar(SomJogo som) {
        if (!mudo) {
            manager.get(SONS.get(som), Sound.class).play(0.6f);
        }
    }

    public boolean alternarMudo() {
        mudo = !mudo;
        return mudo;
    }

    public boolean isMudo() {
        return mudo;
    }

    @Override
    public void dispose() {
        manager.dispose();
    }
}
