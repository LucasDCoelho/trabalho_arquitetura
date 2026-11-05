package missaomarte.aplicacao;

import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;

/** Porta para criação de missões: aleatória no jogo, fixa nos testes, carregada de arquivo numa campanha. */
@FunctionalInterface
public interface CriadorMissao {
    Missao gerar(Dificuldade dificuldade, Limites limites);
}
