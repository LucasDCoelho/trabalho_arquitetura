package missaomarte.dominio;

/**
 * Estratégia (padrão Strategy) que decide o próximo passo de um inimigo.
 * Ponto de extensão: novos tipos de inimigo podem perseguir a nave, patrulhar etc.
 * Recebe a posição atual da nave para que estratégias de perseguição conheçam o alvo;
 * estratégias que não dependem da nave simplesmente ignoram esse parâmetro.
 */
@FunctionalInterface
public interface MovimentoInimigo {
    /**
     * @param inimigo inimigo que vai se mover
     * @param nave    posição atual da nave (alvo de quem persegue)
     * @return {dx, dy}, cada um entre -1 e 1.
     */
    int[] proximoPasso(Inimigo inimigo, Posicao nave);
}
