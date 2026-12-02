package missaomarte.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** Conexões reais contra o Tomcat: cobre o upgrade, o JSON e os limites por conexão. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:websocket;DB_CLOSE_DELAY=-1;MODE=PostgreSQL")
class MultijogadorWebSocketTest {

    @Value("${local.server.port}")
    private int porta;

    private static final class Cliente extends TextWebSocketHandler implements AutoCloseable {
        final BlockingQueue<String> recebidas = new LinkedBlockingQueue<>();
        final BlockingQueue<CloseStatus> fechamento = new LinkedBlockingQueue<>();
        WebSocketSession sessao;

        @Override
        protected void handleTextMessage(WebSocketSession s, TextMessage m) {
            recebidas.add(m.getPayload());
        }

        @Override
        public void afterConnectionClosed(WebSocketSession s, CloseStatus motivo) {
            fechamento.add(motivo);
        }

        void enviar(String json) throws Exception {
            sessao.sendMessage(new TextMessage(json));
        }

        String esperar(String tipo) throws Exception {
            for (String m; (m = recebidas.poll(5, TimeUnit.SECONDS)) != null; ) {
                if (tipo.equals(JsonPath.read(m, "$.tipo"))) {
                    return m;
                }
            }
            throw new AssertionError("Não chegou " + tipo);
        }

        @Override
        public void close() throws Exception {
            sessao.close();
        }
    }

    private Cliente conectar() throws Exception {
        Cliente c = new Cliente();
        WebSocketHttpHeaders cabecalhos = new WebSocketHttpHeaders();
        cabecalhos.setOrigin("https://exemplo.onrender.com"); // como chega atrás do proxy TLS
        c.sessao = new StandardWebSocketClient()
                .execute(c, cabecalhos, URI.create("ws://localhost:" + porta + "/api/v1/multijogador"))
                .get(5, TimeUnit.SECONDS);
        return c;
    }

    @Test
    void doisClientesEntramIniciamETrocamComandos() throws Exception {
        try (Cliente ana = conectar(); Cliente bia = conectar()) {
            ana.enviar("{\"tipo\":\"CRIAR\",\"nome\":\"Ana\",\"dificuldade\":\"FACIL\",\"raio\":4}");
            String sala = JsonPath.read(ana.esperar("ENTROU"), "$.sala");
            bia.enviar("{\"tipo\":\"ENTRAR\",\"nome\":\"Érica\",\"sala\":\"" + sala + "\"}");
            String nome = JsonPath.read(bia.esperar("SALA"), "$.jogadores[1].nome");
            assertEquals("Érica", nome);
            ana.enviar("{\"tipo\":\"INICIAR\"}");
            assertEquals(ana.esperar("INICIO"), bia.esperar("INICIO"));
            bia.enviar("{\"tipo\":\"COMANDO\",\"comando\":\"CIMA\"}");
            int jogador = JsonPath.read(ana.esperar("COMANDO"), "$.jogador");
            assertEquals(2, jogador);
            bia.close();
            boolean conectado = JsonPath.read(ana.esperar("SALA"), "$.jogadores[1].conectado");
            assertEquals(false, conectado);
        }
    }

    @Test
    void mensagemRuimRecebeErroESegueConectado() throws Exception {
        try (Cliente c = conectar()) {
            for (String ruim : new String[] {"{quebrado", "[]", "null", "{\"tipo\":1}", "{\"tipo\":\"CRIAR\",\"raio\":\"5\"}"}) {
                c.enviar(ruim);
                String codigo = JsonPath.read(c.esperar("ERRO"), "$.codigo");
                assertEquals("DADOS_INVALIDOS", codigo, ruim);
            }
            assertTrue(c.sessao.isOpen());
        }
    }

    @Test
    void excessoDeMensagensFechaAConexao() throws Exception {
        try (Cliente c = conectar()) {
            try {
                for (int i = 0; i < 100; i++) {
                    c.enviar("{\"tipo\":\"PING\"}");
                }
            } catch (Exception fechouNoMeio) {
                // esperado: o servidor fecha antes do fim
            }
            CloseStatus motivo = c.fechamento.poll(5, TimeUnit.SECONDS);
            assertEquals(CloseStatus.POLICY_VIOLATION.getCode(), motivo == null ? -1 : motivo.getCode());
        }
    }
}
