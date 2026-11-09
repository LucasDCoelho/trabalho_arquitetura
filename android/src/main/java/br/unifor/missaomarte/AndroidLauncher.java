package br.unifor.missaomarte;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import java.io.File;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Random;
import missaomarte.aplicacao.GeradorMissao;
import missaomarte.aplicacao.MovimentoPorDificuldade;
import missaomarte.infra.RankingArquivo;
import missaomarte.jogo.DependenciasJogo;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.rede.ClienteHttp;

/** Módulo de plataforma Android: só configura a Activity e escolhe as implementações. */
public class AndroidLauncher extends AndroidApplication {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Random random = new Random();
        // Pasta privada do app: não precisa de permissão de armazenamento.
        Path arquivoRanking = new File(getFilesDir(), "ranking-local.txt").toPath();
        DependenciasJogo dependencias = new DependenciasJogo(
                new GeradorMissao(random),
                new MovimentoPorDificuldade(random),
                Clock.systemDefaultZone(),
                () -> new RankingArquivo(arquivoRanking),
                new ClienteHttp(BuildConfig.SERVIDOR_URL),
                true);

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        config.useAccelerometer = false;
        config.useCompass = false;

        initialize(new MissaoMarteGame(dependencias), config);
    }
}
