package missaomarte.jogo;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.jogo.apresentacao.EstadoMenu;
import missaomarte.jogo.recursos.Recursos;
import missaomarte.jogo.rede.ServicoOnline;
import missaomarte.jogo.telas.TelaMenu;

/**
 * Ponto de entrada do libGDX, comum a todas as plataformas.
 *
 * <p>Ciclo de vida: {@code create()} uma vez quando o contexto OpenGL existe → {@code resize()} →
 * {@code render()} a cada quadro (o {@link Game} repassa para a tela ativa) → {@code pause()/resume()}
 * quando a janela/app perde ou ganha foco → {@code dispose()} ao fechar.
 *
 * <p>Objetos com memória nativa/GPU ({@link SpriteBatch}, {@link ShapeRenderer}, {@link Recursos})
 * são criados aqui uma única vez e liberados em {@link #dispose()}.
 */
public class MissaoMarteGame extends Game {
    public static final float LARGURA_MUNDO = 1280f;
    public static final float ALTURA_MUNDO = 720f;

    private final DependenciasJogo dependencias;
    private SpriteBatch batch;
    private ShapeRenderer formas;
    private Recursos recursos;
    private ServicoRanking ranking;
    private ExecutorService executorOnline;
    private ServicoOnline online;
    private final EstadoMenu estadoMenu = new EstadoMenu();

    public MissaoMarteGame(DependenciasJogo dependencias) {
        this.dependencias = dependencias;
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        formas = new ShapeRenderer();
        recursos = new Recursos();
        recursos.carregar();
        ranking = new ServicoRanking(dependencias.ranking().get(), dependencias.relogio());
        // Thread daemon: uma requisição pendente nunca segura o fechamento do jogo.
        executorOnline = Executors.newSingleThreadExecutor(tarefa -> {
            Thread thread = new Thread(tarefa, "missao-marte-online");
            thread.setDaemon(true);
            return thread;
        });
        online = new ServicoOnline(dependencias.clienteApi(), executorOnline, r -> Gdx.app.postRunnable(r));
        setScreen(new TelaMenu(this));
    }

    /** Troca a tela ativa e descarta a anterior (o {@link Game} só chama hide, não dispose). */
    public void trocarTela(Screen nova) {
        Screen anterior = getScreen();
        setScreen(nova);
        if (anterior != null) {
            anterior.dispose();
        }
    }

    @Override
    public void dispose() {
        executorOnline.shutdownNow();
        Screen atual = getScreen();
        if (atual != null) {
            atual.hide();
            atual.dispose();
        }
        batch.dispose();
        formas.dispose();
        recursos.dispose();
    }

    public SpriteBatch getBatch() {
        return batch;
    }

    public ShapeRenderer getFormas() {
        return formas;
    }

    public Recursos getRecursos() {
        return recursos;
    }

    public ServicoRanking getRanking() {
        return ranking;
    }

    public ServicoOnline getOnline() {
        return online;
    }

    /** Mantido entre telas para lembrar nome, dificuldade e tamanho escolhidos. */
    public EstadoMenu getEstadoMenu() {
        return estadoMenu;
    }

    public DependenciasJogo getDependencias() {
        return dependencias;
    }
}
