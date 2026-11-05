package missaomarte.dominio;

import java.text.Normalizer;

/** Parâmetros de cada nível. Antes ficavam espalhados em ifs dentro do JogoService. */
public enum Dificuldade {
    FACIL(4, 2, 2, 30),
    MEDIO(5, 2, 2, 20),
    DIFICIL(6, 3, 3, 15);

    private final int passageiros;
    private final int asteroides;
    private final int inimigos;
    private final int pontuacaoInicial;

    Dificuldade(int passageiros, int asteroides, int inimigos, int pontuacaoInicial) {
        this.passageiros = passageiros;
        this.asteroides = asteroides;
        this.inimigos = inimigos;
        this.pontuacaoInicial = pontuacaoInicial;
    }

    public int passageiros() {
        return passageiros;
    }

    public int asteroides() {
        return asteroides;
    }

    public int inimigos() {
        return inimigos;
    }

    public int pontuacaoInicial() {
        return pontuacaoInicial;
    }

    public int totalEntidades() {
        return passageiros + asteroides + inimigos;
    }

    /** Converte texto livre; qualquer valor desconhecido vira MÉDIO (comportamento original). */
    public static Dificuldade deTexto(String valor) {
        if (valor == null) {
            return MEDIO;
        }
        String normalizado = Normalizer.normalize(valor.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return switch (normalizado) {
            case "facil" -> FACIL;
            case "dificil" -> DIFICIL;
            default -> MEDIO;
        };
    }
}
