package missaomarte.servidor.aplicacao;

public class LoginGoogleIndisponivelException extends RuntimeException {

    public LoginGoogleIndisponivelException(Throwable causa) {
        super("O login com Google está indisponível. Use nome e senha.", causa);
    }
}
