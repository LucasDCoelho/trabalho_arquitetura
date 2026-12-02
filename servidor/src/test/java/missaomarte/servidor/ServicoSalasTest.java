package missaomarte.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import missaomarte.servidor.aplicacao.CanalJogador;
import missaomarte.servidor.aplicacao.SalaException;
import missaomarte.servidor.aplicacao.ServicoSalas;
import missaomarte.servidor.aplicacao.ServicoSalas.ComandoDado;
import org.junit.jupiter.api.Test;

class ServicoSalasTest {

    private static final class CanalFalso implements CanalJogador {
        final List<Map<String, ?>> recebidas = new ArrayList<>();
        boolean fechado;

        @Override
        public void enviar(Map<String, ?> mensagem) {
            recebidas.add(mensagem);
        }

        @Override
        public void fechar() {
            fechado = true;
        }

        List<Map<String, ?>> doTipo(String tipo) {
            return recebidas.stream().<Map<String, ?>>map(m -> m).filter(m -> tipo.equals(m.get("tipo"))).toList();
        }

        Map<String, ?> ultima(String tipo) {
            var todas = doTipo(tipo);
            return todas.get(todas.size() - 1);
        }

        String texto(String tipo, String campo) {
            return (String) ultima(tipo).get(campo);
        }
    }

    private final RelogioMutavel relogio = new RelogioMutavel();
    private final ServicoSalas salas = new ServicoSalas(relogio);
    private final CanalFalso ana = new CanalFalso();
    private final CanalFalso bia = new CanalFalso();

    private String salaComDois() {
        salas.criar(ana, "Ana", "MEDIO", 5);
        String codigo = ana.texto("ENTROU", "sala");
        salas.entrar(bia, " " + codigo.toLowerCase() + " ", "Bia");
        return codigo;
    }

    private static void recusa(String codigo, Runnable acao) {
        assertEquals(codigo, assertThrows(SalaException.class, acao::run).getCodigo());
    }

    @Test
    void todosRecebemAMesmaSementeEOsComandosNaMesmaOrdem() {
        salaComDois();
        salas.iniciar(ana);
        assertEquals(ana.ultima("INICIO"), bia.ultima("INICIO"));
        salas.comando(bia, "CIMA");
        salas.comando(ana, "EMBARCAR");
        assertEquals(ana.doTipo("COMANDO"), bia.doTipo("COMANDO"));
        assertEquals("CIMA", ana.doTipo("COMANDO").get(0).get("comando"));
        assertEquals(2, ana.doTipo("COMANDO").get(0).get("jogador"));
    }

    @Test
    void soOAnfitriaoIniciaComDoisConectados() {
        salas.criar(ana, "Ana", "MEDIO", 5);
        recusa("NAO_PERMITIDO", () -> salas.iniciar(ana));
        salas.entrar(bia, ana.texto("ENTROU", "sala"), "Bia");
        recusa("NAO_PERMITIDO", () -> salas.iniciar(bia));
        salas.desconectou(bia);
        recusa("NAO_PERMITIDO", () -> salas.iniciar(ana));
    }

    @Test
    void entradasInvalidasSaoRecusadas() {
        recusa("DADOS_INVALIDOS", () -> salas.criar(ana, "<b>", "MEDIO", 5));
        recusa("DADOS_INVALIDOS", () -> salas.criar(ana, null, "MEDIO", 5));
        recusa("DADOS_INVALIDOS", () -> salas.criar(ana, "Ana", "0", 5));
        recusa("DADOS_INVALIDOS", () -> salas.criar(ana, "Ana", "MEDIO", 9));
        recusa("SALA_NAO_ENCONTRADA", () -> salas.entrar(ana, "ZZZZ", "Ana"));
        recusa("NAO_PERMITIDO", () -> salas.iniciar(ana));
        String codigo = salaComDois();
        recusa("NAO_PERMITIDO", () -> salas.entrar(ana, codigo, "Ana"));
        recusa("NAO_PERMITIDO", () -> salas.comando(ana, "CIMA"));
        salas.iniciar(ana);
        recusa("DADOS_INVALIDOS", () -> salas.comando(ana, "VOAR"));
    }

    @Test
    void salaTemNoMaximoQuatro() {
        String codigo = salaComDois();
        salas.entrar(new CanalFalso(), codigo, "Caio");
        salas.entrar(new CanalFalso(), codigo, "Duda");
        recusa("SALA_CHEIA", () -> salas.entrar(new CanalFalso(), codigo, "Eva"));
    }

    @Test
    void quemCaiVoltaComOsComandosJaDados() {
        String codigo = salaComDois();
        salas.iniciar(ana);
        salas.comando(bia, "CIMA");
        String chave = bia.texto("ENTROU", "chave");
        assertNotEquals(chave, ana.texto("ENTROU", "chave"));
        salas.desconectou(bia);
        salas.comando(ana, "BAIXO");
        CanalFalso volta = new CanalFalso();
        salas.voltar(volta, codigo, chave);
        assertEquals(2, volta.ultima("ENTROU").get("voce"));
        assertEquals(List.of(new ComandoDado(2, "CIMA"), new ComandoDado(1, "BAIXO")),
                volta.ultima("INICIO").get("comandos"));
        relogio.avancar(Duration.ofMinutes(2));
        salas.liberarLugaresVencidos();
        salas.comando(volta, "CIMA");
        recusa("SALA_NAO_ENCONTRADA", () -> salas.voltar(new CanalFalso(), codigo, "errada"));
    }

    @Test
    void voltarAntesDeOServidorNotarAQuedaTrocaAConexao() {
        String codigo = salaComDois();
        salas.iniciar(ana);
        CanalFalso volta = new CanalFalso();
        salas.voltar(volta, codigo, bia.texto("ENTROU", "chave"));
        assertTrue(bia.fechado);
        salas.desconectou(bia); // o fechamento atrasado da conexão antiga não derruba a nova
        salas.comando(volta, "CIMA");
        assertEquals(1, ana.doTipo("COMANDO").size());
    }

    @Test
    void quemNaoVoltaAbortaEOProximoViraAnfitriao() {
        salaComDois();
        salas.iniciar(ana);
        salas.desconectou(ana);
        relogio.avancar(Duration.ofSeconds(29));
        salas.liberarLugaresVencidos();
        assertEquals(0, bia.doTipo("COMANDO").size());
        relogio.avancar(Duration.ofSeconds(1));
        salas.liberarLugaresVencidos();
        assertEquals("ABORTAR", bia.texto("COMANDO", "comando"));
        assertEquals(1, bia.ultima("COMANDO").get("jogador"));
        assertEquals(2, bia.ultima("SALA").get("anfitriao"));
    }

    @Test
    void salaVaziaDeixaDeExistir() {
        String codigo = salaComDois();
        salas.sair(ana);
        salas.sair(bia);
        recusa("SALA_NAO_ENCONTRADA", () -> salas.entrar(ana, codigo, "Ana"));
    }

    @Test
    void quemChegaNoMeioEsperaAProximaPartida() {
        String codigo = salaComDois();
        salas.iniciar(ana);
        CanalFalso caio = new CanalFalso();
        salas.entrar(caio, codigo, "Caio");
        assertEquals(0, caio.doTipo("INICIO").size());
        recusa("NAO_PERMITIDO", () -> salas.comando(caio, "CIMA"));
        salas.iniciar(ana);
        assertEquals(1, caio.doTipo("INICIO").size());
    }
}
