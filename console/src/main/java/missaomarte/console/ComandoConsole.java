package missaomarte.console;

import java.util.Optional;
import missaomarte.dominio.partida.Comando;

/** Mapa de teclas do console para comandos do domínio. */
final class ComandoConsole {
    private ComandoConsole() {
    }

    static Optional<Comando> traduzir(char tecla) {
        return Optional.ofNullable(switch (Character.toLowerCase(tecla)) {
            case 'w' -> Comando.CIMA;
            case 's' -> Comando.BAIXO;
            case 'a' -> Comando.ESQUERDA;
            case 'd' -> Comando.DIREITA;
            case 'c' -> Comando.EMBARCAR;
            case 'q' -> Comando.ABORTAR;
            default -> null;
        });
    }
}
