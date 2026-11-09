package missaomarte.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import missaomarte.aplicacao.CriadorMissao;
import missaomarte.aplicacao.EscolhaMovimento;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.Professor;
import missaomarte.infra.RankingEmMemoria;
import org.junit.jupiter.api.Test;

/** Joga partidas inteiras pelo console com entrada roteirizada. */
class JogoConsoleTest {
    private final Clock relogio = Clock.fixed(Instant.parse("2026-11-04T12:00:00Z"), ZoneOffset.UTC);
    private final RankingEmMemoria repo = new RankingEmMemoria();

    /** Missão fixa: um professor em (1,0), sem obstáculos. */
    private final CriadorMissao missaoFixa = (dificuldade, limites) -> {
        Missao m = new Missao(limites, new Nave("A-1", Missao.PLATAFORMA, dificuldade.passageiros()));
        m.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(1, 0)));
        return m;
    };

    /** Inimigos parados; registra para qual dificuldade o movimento foi pedido. */
    private final List<Dificuldade> movimentosPedidos = new ArrayList<>();
    private final EscolhaMovimento escolha = dificuldade -> {
        movimentosPedidos.add(dificuldade);
        return (inimigo, nave) -> new int[] { 0, 0 };
    };

    private String jogar(String entrada) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        new JogoConsole(
                new BufferedReader(new StringReader(entrada)),
                new PrintStream(saida, true, StandardCharsets.UTF_8),
                missaoFixa,
                escolha,
                new ServicoRanking(repo, relogio),
                relogio).executar();
        return saida.toString(StandardCharsets.UTF_8);
    }

    @Test
    void partidaCompletaGravaNoRanking() {
        String saida = jogar("1\nAna\nfacil\n5\n\nd\nc\na\n2\n4\n");

        assertTrue(saida.contains("Passageiro Dr. Silva embarcado com sucesso! +15 pontos!"));
        assertTrue(saida.contains("Retorne para a Plataforma de Pouso 'L' em (0,0)"));
        assertTrue(saida.contains("DECOLAGEM AUTORIZADA"));
        assertTrue(saida.contains("Pontuação final: 43"));
        assertTrue(saida.contains("1. Ana | Pontos: 43 | Dif.: FACIL | Passageiros: 1"));

        RegistroRanking r = repo.listar().get(0);
        assertEquals("Ana", r.piloto());
        assertEquals(43, r.pontuacao());
    }

    @Test
    void comandoInvalidoNaoConsomeTurno() { // alteração intencional A02
        String saida = jogar("1\nAna\nmedio\n5\n\nz\nq\n4\n");
        assertTrue(saida.contains("Comando inválido."));
        assertTrue(saida.contains("Missão abortada pelo piloto."));
        assertTrue(saida.contains("Pontos: 20 | Vidas: 3"));
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void nomeVazioViraPilotoAnonimo() {
        String saida = jogar("1\n\nmedio\n5\n\nq\n4\n");
        assertTrue(saida.contains("Piloto: Piloto Anônimo"));
    }

    @Test
    void rankingVazioEReset() {
        String saida = jogar("2\n3\n4\n");
        assertTrue(saida.contains("Nenhum registro de ranking ainda."));
        assertTrue(saida.contains("Histórico de ranking removido."));
        assertTrue(saida.contains("Obrigado por jogar"));
    }

    @Test
    void fimDaEntradaEncerraSemErro() {
        String saida = jogar("1\nAna\nmedio\n5\n\nd\n");
        assertTrue(saida.contains("Missão abortada pelo piloto."));
    }

    @Test
    void tamanhoInvalidoUsaPadraoEMapaPequenoUsaMinimo() {
        String invalido = jogar("1\nAna\nmedio\nabc\n\nq\n4\n");
        assertTrue(invalido.contains("Entrada inválida, usando tamanho padrão (5)."));

        String pequeno = jogar("1\nAna\ndificil\n1\n\nq\n4\n");
        assertTrue(pequeno.contains("usando o tamanho mínimo (2)"));
    }

    @Test
    void insanoPedeOMovimentoDaDificuldadeEscolhida() {
        String saida = jogar("1\nAna\nInsano\n5\n\nq\n4\n");

        assertTrue(saida.contains("(facil/medio/dificil/insano)"));
        assertTrue(saida.contains("Iniciando missão na dificuldade INSANO..."));
        assertEquals(List.of(Dificuldade.INSANO), movimentosPedidos);
    }
}
