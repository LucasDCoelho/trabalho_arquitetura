package missaomarte.servidor.aplicacao;

public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("Nome ou senha incorretos.");
    }

    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}
