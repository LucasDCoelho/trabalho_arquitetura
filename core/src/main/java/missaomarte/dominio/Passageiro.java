package missaomarte.dominio;

/** Pessoa a ser resgatada. Cada tipo define quantos pontos vale (polimorfismo, sem if por tipo). */
public abstract class Passageiro extends EntidadeMapa {
    private final String nome;

    protected Passageiro(String nome, Posicao posicao) {
        super(posicao);
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    public abstract TipoPassageiro getTipo();

    public abstract int getPontuacao();
}
