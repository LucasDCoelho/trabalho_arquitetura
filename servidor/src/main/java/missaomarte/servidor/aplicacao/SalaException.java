package missaomarte.servidor.aplicacao;

/** Pedido recusado na sala; a mensagem é segura para mostrar ao jogador. */
public class SalaException extends RuntimeException {

    private final String codigo;

    public SalaException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
