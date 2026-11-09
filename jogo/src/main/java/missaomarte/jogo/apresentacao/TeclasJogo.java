package missaomarte.jogo.apresentacao;

import com.badlogic.gdx.Input.Keys;
import java.util.Optional;
import missaomarte.dominio.partida.Comando;

/**
 * Teclado → comando do domínio. Só usa as constantes de {@link Keys}; não precisa de janela.
 * O botão voltar do Android ({@code BACK}) vale como ESC.
 */
public final class TeclasJogo {
    private TeclasJogo() {
    }

    public static Optional<Comando> comandoPara(int tecla) {
        return Optional.ofNullable(switch (tecla) {
            case Keys.W, Keys.UP -> Comando.CIMA;
            case Keys.S, Keys.DOWN -> Comando.BAIXO;
            case Keys.A, Keys.LEFT -> Comando.ESQUERDA;
            case Keys.D, Keys.RIGHT -> Comando.DIREITA;
            case Keys.C, Keys.SPACE -> Comando.EMBARCAR;
            case Keys.ESCAPE, Keys.BACK, Keys.Q -> Comando.ABORTAR;
            default -> null;
        });
    }
}
