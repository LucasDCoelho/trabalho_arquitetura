package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.jogo.apresentacao.EstadoEnvioPartida.Situacao;
import missaomarte.jogo.rede.ApiException;
import missaomarte.jogo.rede.ServicoOnline.ResultadoEnvio;
import org.junit.jupiter.api.Test;

class EstadoEnvioPartidaTest {

    @Test
    void comecaEnviando() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.VITORIA);
        assertEquals(Situacao.ENVIANDO, e.getSituacao());
        assertTrue(e.getMensagem().contains("Enviando"));
    }

    @Test
    void vitoriaEnviadaFalaDoRanking() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.VITORIA);
        e.sucesso(ResultadoEnvio.ENVIADA);
        assertEquals(Situacao.ENVIADA, e.getSituacao());
        assertTrue(e.getMensagem().contains("ranking"));
    }

    @Test
    void derrotaEnviadaFalaDoHistorico() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.ABORTADA);
        e.sucesso(ResultadoEnvio.ENVIADA);
        assertEquals(Situacao.ENVIADA, e.getSituacao());
        assertTrue(e.getMensagem().contains("histórico"));
    }

    @Test
    void naoEnviadaEhConvidado() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.VITORIA);
        e.sucesso(ResultadoEnvio.NAO_ENVIADA);
        assertEquals(Situacao.CONVIDADO, e.getSituacao());
        assertTrue(e.getMensagem().contains("convidado"));
    }

    @Test
    void falhaMostraOMotivo() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.VITORIA);
        e.falha(ApiException.indisponivel(null));
        assertEquals(Situacao.FALHOU, e.getSituacao());
        assertTrue(e.getMensagem().contains(ApiException.MENSAGEM_INDISPONIVEL));
    }

    @Test
    void sessaoExpiradaPedeNovoLogin() {
        EstadoEnvioPartida e = new EstadoEnvioPartida(EstadoPartida.VITORIA);
        e.falha(new ApiException(ApiException.Tipo.NAO_AUTENTICADO, "x"));
        assertEquals(Situacao.FALHOU, e.getSituacao());
        assertTrue(e.getMensagem().contains("expirada"));
    }
}
