package missaomarte.servidor.api;

import java.io.IOException;
import java.util.Map;
import missaomarte.servidor.aplicacao.CanalJogador;
import missaomarte.servidor.aplicacao.SalaException;
import missaomarte.servidor.aplicacao.ServicoSalas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.NativeWebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Traduz as mensagens do WebSocket (docs/api/multijogador.md) para o {@link ServicoSalas}. */
@Component
public class MultijogadorHandler extends TextWebSocketHandler {

    private static final int MAX_BYTES = 1024;
    private static final int MAX_MENSAGENS_POR_SEGUNDO = 30;
    private static final long OCIOSO_MS = 90_000;
    private static final String CANAL = "canal";
    private static final Logger LOG = LoggerFactory.getLogger(MultijogadorHandler.class);

    private final ServicoSalas salas;
    private final JsonMapper json;

    public MultijogadorHandler(ServicoSalas salas, JsonMapper json) {
        this.salas = salas;
        this.json = json;
    }

    private final class Canal implements CanalJogador {
        private final WebSocketSession sessao;
        private long janela;
        private int mensagens;

        Canal(WebSocketSession sessao) {
            this.sessao = sessao;
        }

        @Override
        public void enviar(Map<String, ?> mensagem) {
            try {
                sessao.sendMessage(new TextMessage(json.writeValueAsString(mensagem)));
            } catch (IOException | RuntimeException ex) {
                LOG.debug("Mensagem não entregue; a conexão está caindo", ex);
            }
        }

        @Override
        public void fechar() {
            fecharCom(CloseStatus.NORMAL);
        }

        void fecharCom(CloseStatus motivo) {
            try {
                sessao.close(motivo);
            } catch (IOException | RuntimeException ex) {
                LOG.debug("Conexão já estava fechada", ex);
            }
        }

        boolean excedeuLimite() {
            long segundo = System.nanoTime() / 1_000_000_000L;
            if (segundo != janela) {
                janela = segundo;
                mensagens = 0;
            }
            return ++mensagens > MAX_MENSAGENS_POR_SEGUNDO;
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession sessao) {
        sessao.setTextMessageSizeLimit(MAX_BYTES);
        if (sessao instanceof NativeWebSocketSession nativa) {
            var tomcat = nativa.getNativeSession(jakarta.websocket.Session.class);
            if (tomcat != null) {
                tomcat.setMaxIdleTimeout(OCIOSO_MS);
            }
        }
        sessao.getAttributes().put(CANAL,
                new Canal(new ConcurrentWebSocketSessionDecorator(sessao, 5_000, 512 * 1024)));
    }

    @Override
    protected void handleTextMessage(WebSocketSession sessao, TextMessage mensagem) {
        Canal canal = canalDe(sessao);
        if (canal.excedeuLimite()) {
            canal.fecharCom(CloseStatus.POLICY_VIOLATION);
            return;
        }
        try {
            atender(canal, json.readTree(mensagem.getPayload()));
        } catch (SalaException ex) {
            erro(canal, ex.getCodigo(), ex.getMessage());
        } catch (JacksonException ex) {
            erro(canal, "DADOS_INVALIDOS", "Mensagem malformada.");
        }
    }

    private void atender(Canal canal, JsonNode m) {
        String tipo = texto(m, "tipo");
        switch (tipo == null ? "" : tipo) {
            case "CRIAR" -> {
                JsonNode raio = m.path("raio");
                salas.criar(canal, texto(m, "nome"), texto(m, "dificuldade"), raio.isInt() ? raio.intValue() : 0);
            }
            case "ENTRAR" -> salas.entrar(canal, texto(m, "sala"), texto(m, "nome"));
            case "VOLTAR" -> salas.voltar(canal, texto(m, "sala"), texto(m, "chave"));
            case "INICIAR" -> salas.iniciar(canal);
            case "COMANDO" -> salas.comando(canal, texto(m, "comando"));
            case "SAIR" -> salas.sair(canal);
            case "PING" -> { }
            default -> throw new SalaException("DADOS_INVALIDOS", "Tipo de mensagem desconhecido.");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession sessao, CloseStatus motivo) {
        salas.desconectou(canalDe(sessao));
    }

    private static void erro(Canal canal, String codigo, String mensagem) {
        canal.enviar(Map.of("tipo", "ERRO", "codigo", codigo, "mensagem", mensagem));
    }

    private static Canal canalDe(WebSocketSession sessao) {
        return (Canal) sessao.getAttributes().get(CANAL);
    }

    private static String texto(JsonNode m, String campo) {
        JsonNode valor = m.path(campo);
        return valor.isString() ? valor.stringValue() : null;
    }
}
