package missaomarte.jogo.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ClienteHttpTest {
    private static final String SESSAO = """
            {"token":"tok-123","tipo":"Bearer","expiraEm":"2026-11-11T10:00:00Z",
             "usuario":{"id":7,"nome":"João Ação"}}""";
    private static final String PROBLEMA = "application/problem+json";

    private HttpServer servidor;
    private ClienteHttp cliente;

    private volatile String metodoRecebido;
    private volatile String caminhoRecebido;
    private volatile String autorizacaoRecebida;
    private volatile String tipoRecebido;
    private volatile String corpoRecebido;
    private volatile String chaveRecebida;

    private volatile int statusResposta = 200;
    private volatile String tipoResposta = "application/json";
    private volatile String corpoResposta = "{}";
    private volatile String desafioAutenticacao;

    @BeforeEach
    void subirServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", this::responder);
        servidor.start();
        cliente = new ClienteHttp("http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    @AfterEach
    void derrubarServidor() {
        servidor.stop(0);
    }

    private void responder(HttpExchange troca) throws IOException {
        metodoRecebido = troca.getRequestMethod();
        caminhoRecebido = troca.getRequestURI().toString();
        autorizacaoRecebida = troca.getRequestHeaders().getFirst("Authorization");
        tipoRecebido = troca.getRequestHeaders().getFirst("Content-Type");
        chaveRecebida = troca.getRequestHeaders().getFirst("Idempotency-Key");
        corpoRecebido = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (desafioAutenticacao != null) {
            troca.getResponseHeaders().add("WWW-Authenticate", desafioAutenticacao);
        }
        troca.getResponseHeaders().add("Content-Type", tipoResposta);
        byte[] bytes = corpoResposta.getBytes(StandardCharsets.UTF_8);
        troca.sendResponseHeaders(statusResposta, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            troca.getResponseBody().write(bytes);
        }
        troca.close();
    }

    private void responderCom(int status, String tipo, String corpo) {
        statusResposta = status;
        tipoResposta = tipo;
        corpoResposta = corpo;
    }

    private static String problema(int status, String codigo, String detalhe) {
        return "{\"title\":\"t\",\"status\":" + status + ",\"codigo\":\"" + codigo + "\",\"detail\":\"" + detalhe + "\"}";
    }

    private static ResumoPartida resumo(EstadoPartida estado) {
        return new ResumoPartida("Piloto Falso", Dificuldade.DIFICIL, estado, -12, 34, 5, 678L);
    }

    private ApiException falhaAoEntrar() {
        return assertThrows(ApiException.class, () -> cliente.entrar("Ana", "segredo123"));
    }

    // ---------- envio e leitura ----------

    @Test
    void entrarEnviaCredenciaisEmUtf8ELeSessaoComAcentos() {
        responderCom(200, "application/json", SESSAO);

        Sessao sessao = cliente.entrar("João Ação", "s\"e\\nh@ çã");

        assertEquals("POST", metodoRecebido);
        assertEquals("/api/v1/auth/login", caminhoRecebido);
        assertNull(autorizacaoRecebida);
        assertTrue(tipoRecebido.startsWith("application/json"));
        JsonValue corpo = new JsonReader().parse(corpoRecebido);
        assertEquals("João Ação", corpo.getString("nome"));
        assertEquals("s\"e\\nh@ çã", corpo.getString("senha"));

        assertEquals("tok-123", sessao.token());
        assertEquals("João Ação", sessao.nome());
        assertEquals(7L, sessao.idUsuario());
        assertEquals(Instant.parse("2026-11-11T10:00:00Z"), sessao.expiraEm());
    }

    @Test
    void cadastrarUsaARotaDeCadastroEAceita201() {
        responderCom(201, "application/json", SESSAO);

        assertEquals("tok-123", cliente.cadastrar("Ana", "segredo123").token());

        assertEquals("/api/v1/auth/cadastro", caminhoRecebido);
    }

    @Test
    void sessaoNaoExpoeTokenNoToString() {
        responderCom(200, "application/json", SESSAO);
        assertFalse(cliente.entrar("Ana", "segredo123").toString().contains("tok-123"));
    }

    @Test
    void sairEnviaBearerEAceita204SemCorpo() {
        responderCom(204, "application/json", "");

        cliente.sair("tok-123");

        assertEquals("POST", metodoRecebido);
        assertEquals("/api/v1/auth/logout", caminhoRecebido);
        assertEquals("Bearer tok-123", autorizacaoRecebida);
    }

    @Test
    void registrarPartidaEnviaCamposDoContratoSemPiloto() {
        responderCom(201, "application/json", "{\"id\":1}");

        cliente.registrarPartida("tok-123", resumo(EstadoPartida.ABORTADA));

        assertEquals("POST", metodoRecebido);
        assertEquals("/api/v1/partidas", caminhoRecebido);
        assertEquals("Bearer tok-123", autorizacaoRecebida);
        assertFalse(corpoRecebido.contains("piloto"));
        assertFalse(corpoRecebido.contains("Piloto Falso"));
        JsonValue corpo = new JsonReader().parse(corpoRecebido);
        assertEquals("DIFICIL", corpo.getString("dificuldade"));
        assertEquals("ABORTADA", corpo.getString("estado"));
        assertEquals(-12, corpo.getInt("pontuacao"));
        assertEquals(34, corpo.getInt("movimentos"));
        assertEquals(5, corpo.getInt("passageirosResgatados"));
        assertEquals(678L, corpo.getLong("tempoSegundos"));
    }

    @Test
    void cadaEnvioDePartidaLevaUmaChaveDeIdempotenciaNova() {
        responderCom(201, "application/json", "{\"id\":1}");

        cliente.registrarPartida("tok-123", resumo(EstadoPartida.VITORIA));
        String primeira = chaveRecebida;
        cliente.registrarPartida("tok-123", resumo(EstadoPartida.VITORIA));

        assertEquals(primeira, java.util.UUID.fromString(primeira).toString(), "UUID canônico");
        assertNotEquals(primeira, chaveRecebida, "envios distintos não podem colidir");
    }

    @Test
    void outrasRotasNaoMandamChaveDeIdempotencia() {
        responderCom(200, "application/json", SESSAO);
        cliente.entrar("Ana", "segredo123");
        assertNull(chaveRecebida);

        responderCom(200, "application/json", "{\"itens\":[]}");
        cliente.ranking(10);
        assertNull(chaveRecebida);
    }

    @Test
    void partidaEmAndamentoNaoVaiAoServidor() {
        ApiException erro = assertThrows(ApiException.class,
                () -> cliente.registrarPartida("t", resumo(EstadoPartida.EM_ANDAMENTO)));

        assertEquals(ApiException.Tipo.RECUSADO, erro.getTipo());
        assertNull(metodoRecebido);
    }

    @Test
    void rankingLeEntradasComAcentosEDatasComDeslocamento() {
        responderCom(200, "application/json", """
                {"itens":[
                  {"posicao":1,"piloto":"Conceição","pontuacao":90,"dificuldade":"MEDIO",
                   "passageirosResgatados":4,"tempoSegundos":61,"registradaEm":"2026-11-04T12:30:15.5Z"},
                  {"posicao":2,"piloto":"Ana","pontuacao":80,"dificuldade":"FACIL",
                   "passageirosResgatados":3,"tempoSegundos":70,"registradaEm":"2026-11-04T09:30:00-03:00"}
                ]}""");

        List<EntradaRankingGlobal> itens = cliente.ranking(5);

        assertEquals("GET", metodoRecebido);
        assertEquals("/api/v1/ranking?limite=5", caminhoRecebido);
        assertNull(autorizacaoRecebida);
        assertEquals(new EntradaRankingGlobal(1, "Conceição", 90, Dificuldade.MEDIO, 4, 61L,
                Instant.parse("2026-11-04T12:30:15.5Z")), itens.get(0));
        assertEquals(Instant.parse("2026-11-04T12:30:00Z"), itens.get(1).registradaEm());
    }

    @Test
    void limiteFicaDentroDaFaixaDoContrato() {
        responderCom(200, "application/json", "{\"itens\":[]}");

        assertTrue(cliente.ranking(500).isEmpty());
        assertEquals("/api/v1/ranking?limite=100", caminhoRecebido);
        cliente.ranking(0);
        assertEquals("/api/v1/ranking?limite=1", caminhoRecebido);
    }

    @Test
    void minhasPartidasEnviaTokenELeHistorico() {
        responderCom(200, "application/json", """
                {"itens":[{"id":9007199254740993,"piloto":"Ana","dificuldade":"DIFICIL",
                  "estado":"DERROTA_SEM_COMBUSTIVEL","pontuacao":-3,"movimentos":12,"passageirosResgatados":1,
                  "tempoSegundos":86400,"registradaEm":"2026-01-02T03:04:05Z"}]}""");

        List<PartidaHistorico> itens = cliente.minhasPartidas("tok-123", 10);

        assertEquals("/api/v1/partidas/minhas?limite=10", caminhoRecebido);
        assertEquals("Bearer tok-123", autorizacaoRecebida);
        assertEquals(new PartidaHistorico(9007199254740993L, "Ana", Dificuldade.DIFICIL,
                EstadoPartida.DERROTA_SEM_COMBUSTIVEL, -3, 12, 1, 86400L,
                Instant.parse("2026-01-02T03:04:05Z")), itens.get(0));
    }

    // ---------- mapeamento de erros ----------

    @Test
    void credenciaisInvalidas401VemComoRecusado() {
        desafioAutenticacao = "Bearer";
        responderCom(401, PROBLEMA, problema(401, "CREDENCIAIS_INVALIDAS", "Nome ou senha incorretos."));

        ApiException erro = falhaAoEntrar();

        assertEquals(ApiException.Tipo.RECUSADO, erro.getTipo());
        assertEquals("Nome ou senha incorretos.", erro.getMessage());
    }

    @Test
    void naoAutenticado401VemComoNaoAutenticado() {
        desafioAutenticacao = "Bearer";
        responderCom(401, PROBLEMA, problema(401, "NAO_AUTENTICADO", "Sessão expirada."));

        ApiException erro = assertThrows(ApiException.class,
                () -> cliente.registrarPartida("t", resumo(EstadoPartida.VITORIA)));

        assertEquals(ApiException.Tipo.NAO_AUTENTICADO, erro.getTipo());
        assertEquals("Sessão expirada.", erro.getMessage());
    }

    @Test
    void conflito409VemComoRecusadoComDetail() {
        responderCom(409, PROBLEMA, problema(409, "NOME_EM_USO", "Este nome já está em uso."));

        ApiException erro = assertThrows(ApiException.class, () -> cliente.cadastrar("Ana", "segredo123"));

        assertEquals(ApiException.Tipo.RECUSADO, erro.getTipo());
        assertEquals("Este nome já está em uso.", erro.getMessage());
    }

    @Test
    void dadosInvalidos400PreferemAPrimeiraMensagemDeErros() {
        responderCom(400, PROBLEMA, """
                {"title":"t","status":400,"codigo":"DADOS_INVALIDOS","detail":"Dados inválidos.",
                 "erros":[{"campo":"senha","mensagem":"Senha curta demais."},{"campo":"nome","mensagem":"Outra."}]}""");

        ApiException erro = falhaAoEntrar();

        assertEquals(ApiException.Tipo.RECUSADO, erro.getTipo());
        assertEquals("Senha curta demais.", erro.getMessage());
    }

    @Test
    void dadosInvalidos400SemErrosUsaDetail() {
        responderCom(400, PROBLEMA, problema(400, "DADOS_INVALIDOS", "JSON malformado."));
        assertEquals("JSON malformado.", falhaAoEntrar().getMessage());
    }

    @Test
    void problemaSemDetailTemMensagemPadrao() {
        responderCom(400, PROBLEMA, "{\"title\":\"Bad Request\",\"status\":400,\"codigo\":\"DADOS_INVALIDOS\"}");

        ApiException erro = falhaAoEntrar();

        assertEquals(ApiException.Tipo.RECUSADO, erro.getTipo());
        assertFalse(erro.getMessage().isBlank());
    }

    @Test
    void erro401SemCodigoNaoEhNaoAutenticado() {
        responderCom(401, PROBLEMA, "{\"title\":\"t\",\"status\":401,\"detail\":\"Negado.\"}");
        assertEquals(ApiException.Tipo.RECUSADO, falhaAoEntrar().getTipo());
    }

    @Test
    void erro500EhIndisponivelSemVazarDetail() {
        responderCom(500, PROBLEMA, problema(500, "ERRO_INTERNO", "NullPointerException na linha 3"));

        ApiException erro = falhaAoEntrar();

        assertEquals(ApiException.Tipo.INDISPONIVEL, erro.getTipo());
        assertEquals(ApiException.MENSAGEM_INDISPONIVEL, erro.getMessage());
    }

    private void assertIndisponivel(int status, String corpo) {
        responderCom(status, "text/html", corpo);
        ApiException erro = falhaAoEntrar();
        assertEquals(ApiException.Tipo.INDISPONIVEL, erro.getTipo(), "status " + status + ": " + corpo);
        assertEquals(ApiException.MENSAGEM_INDISPONIVEL, erro.getMessage());
    }

    @Test
    void respostaNaoJsonEhIndisponivelMesmoComStatusDeSucessoOu4xx() {
        for (String corpo : new String[] { "<html><body>Bad Gateway</body></html>", "Internal Server Error", "ok", "" }) {
            assertIndisponivel(200, corpo);
            assertIndisponivel(404, corpo);
        }
    }

    @Test
    void jsonForaDoContratoEhIndisponivel() {
        assertIndisponivel(200, "[1,2]");
        assertIndisponivel(200, "{\"token\":\"t\"}");
        assertIndisponivel(200, "{\"token\":\"t\",\"expiraEm\":\"ontem\",\"usuario\":{\"id\":1,\"nome\":\"A\"}}");
        assertIndisponivel(200, "{\"token\":\"t\"");

        responderCom(200, "application/json", "{\"itens\":[{\"posicao\":1}]}");
        assertEquals(ApiException.Tipo.INDISPONIVEL,
                assertThrows(ApiException.class, () -> cliente.ranking(1)).getTipo());
        responderCom(200, "application/json", "{}");
        assertEquals(ApiException.Tipo.INDISPONIVEL,
                assertThrows(ApiException.class, () -> cliente.ranking(1)).getTipo());
    }

    @Test
    void registrarComRespostaNaoJsonEhIndisponivel() {
        responderCom(200, "text/html", "<html>portal</html>");
        assertEquals(ApiException.Tipo.INDISPONIVEL, assertThrows(ApiException.class,
                () -> cliente.registrarPartida("t", resumo(EstadoPartida.VITORIA))).getTipo());
    }

    @Test
    void redirecionamentoEhIndisponivelENaoEhSeguido() {
        assertIndisponivel(302, "");
    }

    @Test
    void servidorFechadoEhIndisponivel() {
        servidor.stop(0);

        ApiException erro = falhaAoEntrar();

        assertEquals(ApiException.Tipo.INDISPONIVEL, erro.getTipo());
        assertEquals(ApiException.MENSAGEM_INDISPONIVEL, erro.getMessage());
    }

    @Test
    void urlInvalidaEhIndisponivel() {
        for (String url : new String[] { "nao e url", "file:///tmp" }) {
            ApiException erro = assertThrows(ApiException.class, () -> new ClienteHttp(url).ranking(1));
            assertEquals(ApiException.Tipo.INDISPONIVEL, erro.getTipo());
        }
    }

    @Test
    void mensagemDeFalhaNuncaContemSenhaOuToken() {
        servidor.stop(0);
        ApiException erro = assertThrows(ApiException.class, () -> cliente.minhasPartidas("tok-secreto", 1));
        assertFalse(erro.getMessage().contains("tok-secreto"));
    }
}
