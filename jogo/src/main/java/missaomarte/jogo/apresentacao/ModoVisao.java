package missaomarte.jogo.apresentacao;

/**
 * Como a partida é mostrada. As regras são as mesmas nas duas visões: só a tela muda.
 * O modo 2D é o padrão e continua idêntico ao das sprints anteriores.
 */
public enum ModoVisao {
    CLASSICA_2D("2D clássica"),
    ORBITA_3D("3D órbita");

    private final String nome;

    ModoVisao(String nome) {
        this.nome = nome;
    }

    public String nome() {
        return nome;
    }

    public ModoVisao proxima() {
        ModoVisao[] todos = values();
        return todos[(ordinal() + 1) % todos.length];
    }
}
