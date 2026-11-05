package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import missaomarte.dominio.Engenheiro;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.Evento;
import missaomarte.dominio.partida.ResultadoTurno;
import org.junit.jupiter.api.Test;

class TradutorEventosTest {
    private final ResultadoTurno embarque = new ResultadoTurno(List.of(Evento.PASSAGEIRO_EMBARCOU),
            new Engenheiro("Eng. Rosa", Posicao.ORIGEM), EstadoPartida.EM_ANDAMENTO);

    @Test
    void mensagemDeEmbarqueMostraNomeEPontos() {
        assertEquals("Eng. Rosa embarcou! +20 pontos",
                TradutorEventos.mensagem(Evento.PASSAGEIRO_EMBARCOU, embarque, 3).orElseThrow());
    }

    @Test
    void colisaoMostraVidasRestantes() {
        assertEquals("Colisão! Vidas restantes: 2",
                TradutorEventos.mensagem(Evento.COLISAO, embarque, 2).orElseThrow());
    }

    @Test
    void movimentoNormalNaoPoluiAsMensagens() {
        assertTrue(TradutorEventos.mensagem(Evento.NAVE_MOVEU, embarque, 3).isEmpty());
    }

    @Test
    void sonsPorEvento() {
        assertEquals(SomJogo.PASSO, TradutorEventos.som(Evento.NAVE_MOVEU).orElseThrow());
        assertEquals(SomJogo.EMBARQUE, TradutorEventos.som(Evento.PASSAGEIRO_EMBARCOU).orElseThrow());
        assertEquals(SomJogo.COLISAO, TradutorEventos.som(Evento.COLISAO).orElseThrow());
        assertEquals(SomJogo.VITORIA, TradutorEventos.som(Evento.MISSAO_CUMPRIDA).orElseThrow());
        assertEquals(SomJogo.DERROTA, TradutorEventos.som(Evento.NAVE_DESTRUIDA).orElseThrow());
        assertEquals(SomJogo.DERROTA, TradutorEventos.som(Evento.SEM_COMBUSTIVEL).orElseThrow());
    }

    @Test
    void todoEventoTemTratamentoSemExcecao() {
        for (Evento e : Evento.values()) {
            TradutorEventos.som(e);
            if (e != Evento.PASSAGEIRO_EMBARCOU) {
                TradutorEventos.mensagem(e, embarque, 1);
            }
        }
    }
}
