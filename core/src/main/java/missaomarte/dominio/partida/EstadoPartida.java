package missaomarte.dominio.partida;

public enum EstadoPartida {
    EM_ANDAMENTO,
    VITORIA,
    DERROTA_NAVE_DESTRUIDA,
    DERROTA_SEM_COMBUSTIVEL,
    ABORTADA;

    public boolean encerrada() {
        return this != EM_ANDAMENTO;
    }
}
