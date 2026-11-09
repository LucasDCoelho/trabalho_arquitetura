package missaomarte.servidor.aplicacao;

import java.util.List;

public class DadosInvalidosException extends RuntimeException {

    private final List<ErroCampo> erros;

    public DadosInvalidosException(List<ErroCampo> erros) {
        super("Dados inválidos");
        this.erros = List.copyOf(erros);
    }

    public DadosInvalidosException(String campo, String mensagem) {
        this(List.of(new ErroCampo(campo, mensagem)));
    }

    public List<ErroCampo> getErros() {
        return erros;
    }
}
