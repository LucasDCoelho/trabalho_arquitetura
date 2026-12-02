package missaomarte.servidor.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@EnableScheduling
public class ConfiguracaoWebSocket implements WebSocketConfigurer {

    private final MultijogadorHandler handler;

    public ConfiguracaoWebSocket(MultijogadorHandler handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registro) {
        // Qualquer origem: não há cookie nem sessão a proteger, e atrás do proxy TLS do Render a checagem de mesma
        // origem compararia https (navegador) com http (contêiner) e recusaria a própria página.
        registro.addHandler(handler, "/api/v1/multijogador").setAllowedOriginPatterns("*");
    }
}
