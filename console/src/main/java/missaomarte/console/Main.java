package missaomarte.console;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Random;
import missaomarte.aplicacao.GeradorMissao;
import missaomarte.aplicacao.MovimentoAleatorio;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.infra.RankingArquivo;

/** Composição (composition root): o único lugar que escolhe as implementações concretas. */
public final class Main {
    private static final Path ARQUIVO_RANKING = Path.of("ranking-local.txt");

    private Main() {
    }

    public static void main(String[] args) {
        Random random = new Random();
        Clock relogio = Clock.systemDefaultZone();

        JogoConsole jogo = new JogoConsole(
                new BufferedReader(new InputStreamReader(System.in, Charset.defaultCharset())),
                System.out,
                new GeradorMissao(random),
                new MovimentoAleatorio(random),
                new ServicoRanking(new RankingArquivo(ARQUIVO_RANKING), relogio),
                relogio);
        jogo.executar();
    }
}
