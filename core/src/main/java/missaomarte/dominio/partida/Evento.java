package missaomarte.dominio.partida;

/** O que aconteceu em um turno. A apresentação decide como mostrar (texto, som, animação). */
public enum Evento {
    NAVE_MOVEU,
    NAVE_BLOQUEADA_NA_BORDA,
    PASSAGEIRO_EMBARCOU,
    NENHUM_PASSAGEIRO_AQUI,
    NAVE_CHEIA,
    COLISAO,
    NAVE_DESTRUIDA,
    SEM_COMBUSTIVEL,
    TODOS_RESGATADOS_RETORNE,
    MISSAO_CUMPRIDA,
    MISSAO_ABORTADA
}
