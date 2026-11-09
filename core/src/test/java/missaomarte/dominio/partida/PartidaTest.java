package missaomarte.dominio.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import missaomarte.dominio.Asteroide;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Engenheiro;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.MovimentoInimigo;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.Professor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Regras de turno testadas sem console, sem janela e sem aleatoriedade. */
class PartidaTest {
    private static final MovimentoInimigo PARADO = (inimigo, nave) -> new int[] { 0, 0 };

    private RelogioManual relogio;
    private Missao missao;

    @BeforeEach
    void preparar() {
        relogio = new RelogioManual();
        missao = new Missao(Limites.centrado(3), new Nave("A-1", Posicao.ORIGEM, 2));
    }

    private Partida partida(Dificuldade dificuldade) {
        return new Partida("Ana", dificuldade, missao, PARADO, relogio);
    }

    @Test
    void pontuacaoInicialVemDaDificuldade() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        assertEquals(30, partida(Dificuldade.FACIL).getPontuacao());
        assertEquals(20, partida(Dificuldade.MEDIO).getPontuacao());
        assertEquals(15, partida(Dificuldade.DIFICIL).getPontuacao());
    }

    @Test
    void moverCustaUmPontoMesmoBloqueadoNaBorda() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.MEDIO);

        ResultadoTurno r1 = partida.executar(Comando.DIREITA);
        assertTrue(r1.teve(Evento.NAVE_MOVEU));
        assertEquals(19, partida.getPontuacao());

        partida.executar(Comando.DIREITA);
        partida.executar(Comando.DIREITA);
        ResultadoTurno bloqueado = partida.executar(Comando.DIREITA);
        assertTrue(bloqueado.teve(Evento.NAVE_BLOQUEADA_NA_BORDA));
        assertEquals(new Posicao(3, 0), missao.getNave().getPosicao());
        assertEquals(16, partida.getPontuacao());
        assertEquals(4, partida.getMovimentos());
    }

    @Test
    void embarcarSomaPontosDoTipoENaoCustaMovimento() {
        Passageiro eng = new Engenheiro("Eng. Rosa", Posicao.ORIGEM);
        missao.adicionarPassageiro(eng);
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.MEDIO);

        ResultadoTurno r = partida.executar(Comando.EMBARCAR);

        assertTrue(r.teve(Evento.PASSAGEIRO_EMBARCOU));
        assertSame(eng, r.passageiroEmbarcado().orElseThrow());
        assertEquals(40, partida.getPontuacao());
        assertEquals(0, partida.getMovimentos());
    }

    @Test
    void embarcarSemPassageiroAvisa() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.MEDIO);

        ResultadoTurno r = partida.executar(Comando.EMBARCAR);

        assertTrue(r.teve(Evento.NENHUM_PASSAGEIRO_AQUI));
        assertEquals(20, partida.getPontuacao());
    }

    @Test
    void naveCheiaNaoEmbarca() {
        missao = new Missao(Limites.centrado(3), new Nave("A-1", Posicao.ORIGEM, 1));
        missao.adicionarPassageiro(new Professor("P1", Posicao.ORIGEM));
        missao.adicionarPassageiro(new Professor("P2", Posicao.ORIGEM));
        Partida partida = partida(Dificuldade.MEDIO);

        partida.executar(Comando.EMBARCAR);
        ResultadoTurno r = partida.executar(Comando.EMBARCAR);

        assertTrue(r.teve(Evento.NAVE_CHEIA));
        assertEquals(1, missao.getPassageiros().size());
    }

    @Test
    void colisaoTiraVidaETresColisoesDestroemANave() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        missao.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        Partida partida = partida(Dificuldade.FACIL);

        ResultadoTurno primeira = partida.executar(Comando.CIMA);
        assertTrue(primeira.teve(Evento.COLISAO));
        assertEquals(2, missao.getNave().getVidas());

        partida.executar(Comando.EMBARCAR); // parado em cima do asteroide: colide de novo
        ResultadoTurno ultima = partida.executar(Comando.EMBARCAR);

        assertTrue(ultima.teve(Evento.NAVE_DESTRUIDA));
        assertEquals(EstadoPartida.DERROTA_NAVE_DESTRUIDA, partida.getEstado());
    }

    @Test
    void inimigoQueChegaNaNaveConta() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        missao.adicionarInimigo(new Inimigo(new Posicao(1, 0)));
        Partida partida = new Partida("Ana", Dificuldade.MEDIO, missao, (i, nave) -> new int[] { -1, 0 }, relogio);

        ResultadoTurno r = partida.executar(Comando.EMBARCAR);

        assertTrue(r.teve(Evento.COLISAO));
    }

    @Test
    void pontuacaoZeradaEncerraPartida() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.DIFICIL);

        ResultadoTurno r = null;
        for (int i = 0; i < 15; i++) {
            r = partida.executar(i % 2 == 0 ? Comando.CIMA : Comando.BAIXO);
        }

        assertTrue(r.teve(Evento.SEM_COMBUSTIVEL));
        assertEquals(EstadoPartida.DERROTA_SEM_COMBUSTIVEL, partida.getEstado());
    }

    @Test
    void destruicaoTemPrioridadeSobreFaltaDeCombustivel() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        missao.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        missao.getNave().perderVida();
        missao.getNave().perderVida();
        Partida partida = partida(Dificuldade.DIFICIL);
        for (int i = 0; i < 7; i++) {
            partida.executar(Comando.ESQUERDA);
            partida.executar(Comando.DIREITA);
        }
        assertEquals(1, partida.getPontuacao());

        ResultadoTurno r = partida.executar(Comando.CIMA);

        assertTrue(r.teve(Evento.NAVE_DESTRUIDA));
        assertFalse(r.teve(Evento.SEM_COMBUSTIVEL));
        assertEquals(EstadoPartida.DERROTA_NAVE_DESTRUIDA, partida.getEstado());
    }

    @Test
    void vitoriaSoNaPlataforma() {
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(1, 0)));
        Partida partida = partida(Dificuldade.MEDIO);

        partida.executar(Comando.DIREITA);
        ResultadoTurno resgate = partida.executar(Comando.EMBARCAR);
        assertTrue(resgate.teve(Evento.TODOS_RESGATADOS_RETORNE));
        assertEquals(EstadoPartida.EM_ANDAMENTO, partida.getEstado());

        relogio.avancar(Duration.ofSeconds(42));
        ResultadoTurno volta = partida.executar(Comando.ESQUERDA);

        assertTrue(volta.teve(Evento.MISSAO_CUMPRIDA));
        assertEquals(EstadoPartida.VITORIA, partida.getEstado());
        ResumoPartida resumo = partida.resumo();
        assertEquals(20 - 1 + 15 - 1, resumo.pontuacao());
        assertEquals(2, resumo.movimentos());
        assertEquals(1, resumo.passageirosResgatados());
        assertEquals(42, resumo.tempoSegundos());
    }

    @Test
    void abortarEncerraSemMoverInimigos() { // alteração intencional A03
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Inimigo inimigo = new Inimigo(new Posicao(1, 0));
        missao.adicionarInimigo(inimigo);
        Partida partida = new Partida("Ana", Dificuldade.MEDIO, missao, (i, nave) -> new int[] { -1, 0 }, relogio);

        ResultadoTurno r = partida.executar(Comando.ABORTAR);

        assertTrue(r.teve(Evento.MISSAO_ABORTADA));
        assertEquals(EstadoPartida.ABORTADA, partida.getEstado());
        assertEquals(new Posicao(1, 0), inimigo.getPosicao());
        assertEquals(3, missao.getNave().getVidas());
    }

    @Test
    void naoAceitaComandoDepoisDoFim() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.MEDIO);
        partida.executar(Comando.ABORTAR);

        assertThrows(IllegalStateException.class, () -> partida.executar(Comando.CIMA));
    }

    @Test
    void tempoParaDeContarNoFim() {
        missao.adicionarPassageiro(new Professor("P", new Posicao(3, 3)));
        Partida partida = partida(Dificuldade.MEDIO);
        relogio.avancar(Duration.ofSeconds(10));
        partida.executar(Comando.ABORTAR);
        relogio.avancar(Duration.ofSeconds(100));

        assertEquals(10, partida.tempoDecorridoSegundos());
    }

    /** Relógio controlado pelo teste. */
    static final class RelogioManual extends Clock {
        private Instant agora = Instant.parse("2026-11-04T12:00:00Z");

        void avancar(Duration d) {
            agora = agora.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }
}
