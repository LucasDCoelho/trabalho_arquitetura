package missaomarte.dominio;

/**
 * Estratégia (padrão Strategy) que decide o próximo passo de um inimigo.
 * Ponto de extensão: novos tipos de inimigo podem perseguir a nave, patrulhar etc.
 */
@FunctionalInterface
public interface MovimentoInimigo {
    /** @return {dx, dy}, cada um entre -1 e 1. */
    int[] proximoPasso(Inimigo inimigo);
}
