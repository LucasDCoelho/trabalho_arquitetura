package missaomarte.servidor.aplicacao;

/** Resultado de registrar uma partida: criada agora ou devolvida por repetição da mesma chave de idempotência. */
public record PartidaRegistro(ResumoPartida partida, boolean criada) {
}
