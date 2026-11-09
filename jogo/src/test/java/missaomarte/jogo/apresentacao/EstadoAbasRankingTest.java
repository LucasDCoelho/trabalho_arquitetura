package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.jogo.apresentacao.EstadoAbasRanking.Aba;
import missaomarte.jogo.apresentacao.EstadoAbasRanking.Situacao;
import missaomarte.jogo.rede.ApiException;
import missaomarte.jogo.rede.EntradaRankingGlobal;
import missaomarte.jogo.rede.PartidaHistorico;
import org.junit.jupiter.api.Test;

class EstadoAbasRankingTest {
    private static final Instant QUANDO = Instant.parse("2026-11-04T12:30:00Z");

    private final EstadoAbasRanking abas = new EstadoAbasRanking(ZoneId.of("America/Fortaleza"));

    private static EntradaRankingGlobal entrada(String piloto) {
        return new EntradaRankingGlobal(1, piloto, 90, Dificuldade.MEDIO, 4, 61, QUANDO);
    }

    private static PartidaHistorico partida(EstadoPartida estado) {
        return new PartidaHistorico(1, "Ana", Dificuldade.FACIL, estado, -3, 12, 1, 30, QUANDO);
    }

    private void irPara(Aba alvo) {
        while (abas.getAba() != alvo) {
            abas.proximaAba();
        }
    }

    @Test
    void comecaNaLocalECicla() {
        assertEquals(Aba.LOCAL, abas.getAba());
        assertEquals(Aba.GLOBAL, abas.proximaAba());
        assertEquals(Aba.MINHAS, abas.proximaAba());
        assertEquals(Aba.LOCAL, abas.proximaAba());
    }

    @Test
    void resetSoNaLocal() {
        assertTrue(abas.permiteReset());
        abas.proximaAba();
        assertFalse(abas.permiteReset());
        abas.proximaAba();
        assertFalse(abas.permiteReset());
        abas.proximaAba();
        assertTrue(abas.permiteReset());
    }

    @Test
    void carregandoDepoisLista() {
        irPara(Aba.GLOBAL);
        int pedido = abas.iniciarCarregamento();
        assertEquals(Situacao.CARREGANDO, abas.getSituacao());
        assertEquals("Carregando...", abas.getMensagem());

        abas.receberGlobal(pedido, List.of(entrada("Conceição")));

        assertEquals(Situacao.LISTA, abas.getSituacao());
        assertEquals("", abas.getMensagem());
        assertEquals(List.of("1. Conceição  ·  90 pts  ·  Médio  ·  4 pass.  ·  61s  ·  04/11/2026 09:30"), abas.getLinhas());
    }

    @Test
    void historicoMostraResultadoEDataLocal() {
        irPara(Aba.MINHAS);
        int pedido = abas.iniciarCarregamento();

        abas.receberMinhas(pedido, List.of(partida(EstadoPartida.DERROTA_NAVE_DESTRUIDA)));

        assertEquals(List.of("04/11/2026 09:30  ·  Nave destruída  ·  -3 pts  ·  Fácil  ·  1 pass.  ·  12 mov.  ·  30s"),
                abas.getLinhas());
    }

    @Test
    void listaVaziaTemMensagem() {
        irPara(Aba.GLOBAL);
        abas.receberGlobal(abas.iniciarCarregamento(), List.of());
        assertEquals(Situacao.LISTA, abas.getSituacao());
        assertFalse(abas.getMensagem().isEmpty());
    }

    @Test
    void erroMostraMensagem() {
        irPara(Aba.GLOBAL);
        abas.receberErro(abas.iniciarCarregamento(), ApiException.indisponivel(null));
        assertEquals(Situacao.ERRO, abas.getSituacao());
        assertEquals(ApiException.MENSAGEM_INDISPONIVEL, abas.getMensagem());
    }

    @Test
    void minhasSemLoginPedeLogin() {
        irPara(Aba.MINHAS);
        abas.pedirLogin();
        assertEquals(Situacao.LOGIN_NECESSARIO, abas.getSituacao());
        assertTrue(abas.getMensagem().contains("conta"));
    }

    @Test
    void sessaoExpiradaPedeLogin() {
        irPara(Aba.MINHAS);
        abas.receberErro(abas.iniciarCarregamento(), new ApiException(ApiException.Tipo.NAO_AUTENTICADO, "x"));
        assertEquals(Situacao.LOGIN_NECESSARIO, abas.getSituacao());
        assertTrue(abas.getMensagem().contains("expirada"));
    }

    @Test
    void respostaDeAbaAnteriorEhIgnorada() {
        irPara(Aba.GLOBAL);
        int pedidoGlobal = abas.iniciarCarregamento();
        abas.proximaAba();
        abas.pedirLogin();

        abas.receberGlobal(pedidoGlobal, List.of(entrada("Velha")));

        assertEquals(Aba.MINHAS, abas.getAba());
        assertEquals(Situacao.LOGIN_NECESSARIO, abas.getSituacao());
        assertTrue(abas.getLinhas().isEmpty());
    }

    @Test
    void erroDeAbaAnteriorEhIgnorado() {
        irPara(Aba.GLOBAL);
        int pedido = abas.iniciarCarregamento();
        abas.proximaAba();
        abas.proximaAba();

        abas.receberErro(pedido, ApiException.indisponivel(null));

        assertEquals(Aba.LOCAL, abas.getAba());
        assertEquals(Situacao.OCIOSA, abas.getSituacao());
        assertEquals("", abas.getMensagem());
    }

    @Test
    void respostaDeVoltaDeAbaSoValeParaOPedidoMaisRecente() {
        irPara(Aba.GLOBAL);
        int antigo = abas.iniciarCarregamento();
        abas.proximaAba();
        abas.proximaAba();
        abas.proximaAba(); // de volta à Global
        int novo = abas.iniciarCarregamento();

        abas.receberGlobal(antigo, List.of(entrada("Velha")));
        assertEquals(Situacao.CARREGANDO, abas.getSituacao());

        abas.receberGlobal(novo, List.of(entrada("Nova")));
        assertTrue(abas.getLinhas().get(0).contains("Nova"));

        abas.receberGlobal(antigo, List.of(entrada("Velha")));
        assertTrue(abas.getLinhas().get(0).contains("Nova"));
    }

    @Test
    void pilotoForaDaFonteELongoNaoQuebraALinha() {
        irPara(Aba.GLOBAL);
        abas.receberGlobal(abas.iniciarCarregamento(), List.of(entrada("Иван\n" + "x".repeat(40))));
        String linha = abas.getLinhas().get(0);
        assertTrue(linha.startsWith("1. ???? xxxxxxxx...  ·"), linha);
    }

    // ---------- as linhas cabem no mundo de 1280, medidas com a fonte real ----------

    private static final float LARGURA_MUNDO = 1280f;

    private static Map<Character, Integer> larguras() throws IOException {
        Path fnt = Path.of("..", "assets", "fontes", "fonte-texto.fnt");
        Pattern padrao = Pattern.compile("^char id=(\\d+).*xadvance=(-?\\d+)");
        Map<Character, Integer> mapa = new HashMap<>();
        for (String linha : Files.readAllLines(fnt, StandardCharsets.ISO_8859_1)) {
            Matcher m = padrao.matcher(linha);
            if (m.find()) {
                mapa.put((char) Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
            }
        }
        return mapa;
    }

    private static void assertCabe(String linha) throws IOException {
        Map<Character, Integer> mapa = larguras();
        int largura = 0;
        for (char c : linha.toCharArray()) {
            assertTrue(mapa.containsKey(c), "Fora da fonte: " + c);
            largura += mapa.get(c);
        }
        assertTrue(largura <= LARGURA_MUNDO, largura + "px: " + linha);
    }

    @Test
    void piorLinhaDoRankingGlobalCabe() throws IOException {
        irPara(Aba.GLOBAL);
        String piloto = "W".repeat(16);
        abas.receberGlobal(abas.iniciarCarregamento(), List.of(new EntradaRankingGlobal(
                100, piloto, -1_000_000, Dificuldade.DIFICIL, 1000, 86_400, QUANDO)));
        assertCabe(abas.getLinhas().get(0));
    }

    @Test
    void piorLinhaDoHistoricoCabe() throws IOException {
        irPara(Aba.MINHAS);
        for (EstadoPartida estado : EstadoPartida.values()) {
            abas.receberMinhas(abas.iniciarCarregamento(), List.of(new PartidaHistorico(
                    1, "Ana", Dificuldade.DIFICIL, estado, -1_000_000, 1_000_000, 1000, 86_400, QUANDO)));
            assertCabe(abas.getLinhas().get(0));
        }
    }

    @Test
    void senhaMascaradaMaximaCabe() throws IOException {
        EstadoConta c = new EstadoConta();
        c.alternarCampo();
        for (int i = 0; i < 72; i++) {
            c.digitar('x');
        }
        assertCabe("Senha:  " + c.getSenhaMascarada() + "_");
    }
}
