package missaomarte.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Random;
import missaomarte.aplicacao.GeradorMissao;
import missaomarte.aplicacao.MovimentoPorDificuldade;
import missaomarte.infra.RankingArquivo;
import missaomarte.jogo.DependenciasJogo;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.rede.ClienteHttp;
import missaomarte.jogo.rede.ConfigServidor;

/** Módulo de plataforma desktop: só configura a janela e escolhe as implementações. */
public final class DesktopLauncher {
    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        Random random = new Random();
        Path arquivoRanking = Path.of(System.getProperty("user.home"), ".missao-marte", "ranking-local.txt");
        DependenciasJogo dependencias = new DependenciasJogo(
                new GeradorMissao(random),
                new MovimentoPorDificuldade(random),
                Clock.systemDefaultZone(),
                () -> new RankingArquivo(arquivoRanking),
                new ClienteHttp(ConfigServidor.resolver(
                        System.getProperty("missaomarte.servidor"), System.getenv("MISSAO_MARTE_SERVIDOR"))),
                false);

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Missão Marte Unifor");
        config.setWindowedMode(1280, 720);
        config.useVsync(true);
        config.setForegroundFPS(60);
        config.setWindowIcon("imagens/nave.png");

        new Lwjgl3Application(new MissaoMarteGame(dependencias), config);
    }
}
