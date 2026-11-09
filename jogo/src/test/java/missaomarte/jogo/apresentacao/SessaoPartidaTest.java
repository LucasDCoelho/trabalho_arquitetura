package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RankingRepository;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.dominio.Asteroide;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.Professor;
import missaomarte.dominio.partida.Comando;
import missaomarte.dominio.partida.Partida;
import missaomarte.infra.RankingEmMemoria;
import org.junit.jupiter.api.Test;

/** O presenter da tela de partida, testado sem janela nem OpenGL. */
class SessaoPartidaTest {
    private final Clock relogio = Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC);
    private final RankingEmMemoria repo = new RankingEmMemoria();

    private SessaoPartida sessao(Missao missao, RankingRepository repositorio) {
        Partida partida = new Partida("Ana", Dificuldade.MEDIO, missao, (i, nave) -> new int[] { 0, 0 }, relogio);
        return new SessaoPartida(partida, new ServicoRanking(repositorio, relogio));
    }

    private Missao missaoComUmProfessorEm(int x, int y) {
        Missao m = new Missao(Limites.centrado(3), new Nave("A-1", Posicao.ORIGEM, 5));
        m.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(x, y)));
        return m;
    }

    @Test
    void movimentoTocaPasso() {
        SessaoPartida s = sessao(missaoComUmProfessorEm(3, 3), repo);
        assertEquals(List.of(SomJogo.PASSO), s.processar(Comando.CIMA));
    }

    @Test
    void vitoriaTocaSomRegistraNoRankingEEncerra() {
        SessaoPartida s = sessao(missaoComUmProfessorEm(1, 0), repo);

        s.processar(Comando.DIREITA);
        assertEquals(List.of(SomJogo.EMBARQUE), s.processar(Comando.EMBARCAR));
        List<SomJogo> sons = s.processar(Comando.ESQUERDA);

        assertTrue(sons.contains(SomJogo.VITORIA));
        assertTrue(s.encerrada());
        assertTrue(s.salvaNoRanking());
        assertEquals(1, repo.listar().size());
        assertEquals("Missão cumprida!", s.getMensagens().get(0));
    }

    @Test
    void colisaoMarcaFlagParaATelaPiscar() {
        Missao m = missaoComUmProfessorEm(3, 3);
        m.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        SessaoPartida s = sessao(m, repo);

        s.processar(Comando.CIMA);
        assertTrue(s.colidiuNoUltimoTurno());
        s.processar(Comando.BAIXO);
        assertFalse(s.colidiuNoUltimoTurno());
    }

    @Test
    void guardaNoMaximoQuatroMensagensMaisRecentePrimeiro() {
        SessaoPartida s = sessao(missaoComUmProfessorEm(3, 3), repo);
        for (int i = 0; i < 6; i++) {
            s.processar(Comando.EMBARCAR); // "Nenhum passageiro nesta posição."
        }
        assertEquals(SessaoPartida.MAX_MENSAGENS, s.getMensagens().size());
    }

    @Test
    void comandoAposOFimEhIgnorado() {
        SessaoPartida s = sessao(missaoComUmProfessorEm(3, 3), repo);
        s.processar(Comando.ABORTAR);
        assertTrue(s.processar(Comando.CIMA).isEmpty());
    }

    @Test
    void falhaNoRankingNaoDerrubaAPartida() {
        RankingRepository quebrado = new RankingRepository() {
            @Override
            public void salvar(RegistroRanking r) {
                throw new RankingIndisponivelException("disco cheio", null);
            }

            @Override
            public List<RegistroRanking> listar() {
                return List.of();
            }

            @Override
            public void limpar() {
            }
        };
        SessaoPartida s = sessao(missaoComUmProfessorEm(1, 0), quebrado);
        s.processar(Comando.DIREITA);
        s.processar(Comando.EMBARCAR);
        s.processar(Comando.ESQUERDA);

        assertTrue(s.encerrada());
        assertFalse(s.salvaNoRanking());
        assertTrue(s.getMensagens().get(0).startsWith("Aviso"));
    }
}
