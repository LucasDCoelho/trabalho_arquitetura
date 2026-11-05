package missaomarte.dominio.partida;

import java.util.Optional;
import missaomarte.dominio.Direcao;

/** Ações que o jogador pode tomar em um turno, independentes de teclado, toque ou console. */
public enum Comando {
    CIMA(Direcao.CIMA),
    BAIXO(Direcao.BAIXO),
    ESQUERDA(Direcao.ESQUERDA),
    DIREITA(Direcao.DIREITA),
    EMBARCAR(null),
    ABORTAR(null);

    private final Direcao direcao;

    Comando(Direcao direcao) {
        this.direcao = direcao;
    }

    public Optional<Direcao> direcao() {
        return Optional.ofNullable(direcao);
    }
}
