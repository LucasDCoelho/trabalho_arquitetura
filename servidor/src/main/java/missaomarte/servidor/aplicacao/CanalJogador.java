package missaomarte.servidor.aplicacao;

import java.util.Map;

/** Por onde a sala fala com um jogador. Não lança exceção se a conexão já caiu. */
public interface CanalJogador {

    void enviar(Map<String, ?> mensagem);

    void fechar();
}
