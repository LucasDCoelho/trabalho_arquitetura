package missaomarte.servidor.aplicacao;

public class NomeEmUsoException extends RuntimeException {

    public NomeEmUsoException() {
        super("Este nome de piloto já está em uso.");
    }
}
