package missaomarte.servidor.aplicacao;

public class NomeNecessarioException extends RuntimeException {

    public NomeNecessarioException() {
        super("Escolha um nome de piloto para concluir.");
    }
}
