package missaomarte.servidor.aplicacao;

public class NaoAutenticadoException extends RuntimeException {

    public NaoAutenticadoException() {
        super("Token ausente, inválido ou expirado.");
    }
}
