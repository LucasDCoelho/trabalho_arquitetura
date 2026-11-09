package missaomarte.servidor.aplicacao;

/** Identidade resolvida a partir do token; hashToken permite revogar a sessão atual. */
public record UsuarioAutenticado(Long id, String nome, String hashToken) {
}
