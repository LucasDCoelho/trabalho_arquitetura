package missaomarte.aplicacao;

import missaomarte.dominio.Passageiro;
import missaomarte.dominio.Posicao;

/**
 * Decide qual passageiro criar na i-ésima vaga (padrão Factory Method).
 * Ponto de extensão: novos tipos entram por uma nova fábrica, sem mexer no gerador (OCP).
 */
@FunctionalInterface
public interface FabricaPassageiros {
    Passageiro criar(int indice, Posicao posicao);
}
