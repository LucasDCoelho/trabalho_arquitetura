package missaomarte.aplicacao;

import missaomarte.dominio.Engenheiro;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.Professor;

/** Sequência da versão original: Professor, Engenheiro, Professor, e repete. */
public class FabricaPassageirosPadrao implements FabricaPassageiros {

    @Override
    public Passageiro criar(int indice, Posicao posicao) {
        return switch (indice % 3) {
            case 0 -> new Professor("Dr. Silva", posicao);
            case 1 -> new Engenheiro("Eng. Rosa", posicao);
            default -> new Professor("Dr. Lima", posicao);
        };
    }
}
