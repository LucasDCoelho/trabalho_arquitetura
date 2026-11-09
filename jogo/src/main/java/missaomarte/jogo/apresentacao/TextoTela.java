package missaomarte.jogo.apresentacao;

import missaomarte.dominio.Dificuldade;

/**
 * Textos de tela: prepara texto vindo de fora (servidor) para a fonte do jogo, que só tem Latin-1,
 * e guarda os nomes de exibição usados por mais de uma tela.
 */
public final class TextoTela {
    private static final String RETICENCIAS = "...";
    private static final int TAMANHO_MAX_MENSAGEM = 160;

    private TextoTela() {
    }

    /** Nome da dificuldade como aparece para o jogador (único lugar com essa tradução). */
    public static String nome(Dificuldade dificuldade) {
        return switch (dificuldade) {
            case FACIL -> "Fácil";
            case MEDIO -> "Médio";
            case DIFICIL -> "Difícil";
            case INSANO -> "Insano";
        };
    }

    static String paraFonte(String texto, int tamanhoMaximo) {
        StringBuilder limpo = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (Character.isISOControl(c)) {
                limpo.append(' ');
            } else {
                limpo.append(c > 0xFF ? '?' : c);
            }
        }
        if (limpo.length() > tamanhoMaximo) {
            limpo.setLength(tamanhoMaximo - RETICENCIAS.length());
            limpo.append(RETICENCIAS);
        }
        return limpo.toString();
    }

    /** Mensagem de erro: cabe em até duas linhas da tela. */
    static String mensagem(String texto) {
        return paraFonte(texto == null ? "" : texto, TAMANHO_MAX_MENSAGEM);
    }
}
