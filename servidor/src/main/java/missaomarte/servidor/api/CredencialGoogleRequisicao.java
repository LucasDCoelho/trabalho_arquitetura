package missaomarte.servidor.api;

/** {@code nome} só vale no primeiro acesso, quando a conta Google ainda não tem piloto. */
public record CredencialGoogleRequisicao(String credencial, String nome) {
}
