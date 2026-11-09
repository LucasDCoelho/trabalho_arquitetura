package missaomarte.aplicacao;

import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.MovimentoInimigo;

/** Decide qual estratégia de movimento dos inimigos vale para cada dificuldade. */
@FunctionalInterface
public interface EscolhaMovimento {
    MovimentoInimigo para(Dificuldade dificuldade);
}
