package missaomarte.jogo.rede;

/** Falha da API. A mensagem pode ser mostrada ao jogador; nunca contém senha, token ou detalhe técnico. */
public class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public enum Tipo {
        /** Sem conexão, tempo esgotado, erro 5xx ou resposta que não segue o contrato. */
        INDISPONIVEL,
        /** Token ausente, inválido, expirado ou revogado. */
        NAO_AUTENTICADO,
        /** O servidor entendeu o pedido e o recusou (credenciais, nome em uso, dados inválidos). */
        RECUSADO
    }

    public static final String MENSAGEM_INDISPONIVEL = "Servidor indisponível. Tente novamente mais tarde.";

    private final Tipo tipo;

    public ApiException(Tipo tipo, String mensagem) {
        this(tipo, mensagem, null);
    }

    public ApiException(Tipo tipo, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.tipo = tipo;
    }

    public static ApiException indisponivel(Throwable causa) {
        return new ApiException(Tipo.INDISPONIVEL, MENSAGEM_INDISPONIVEL, causa);
    }

    public Tipo getTipo() {
        return tipo;
    }
}
