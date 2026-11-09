package missaomarte.servidor.api;

/** Corpo de cadastro/login; a validação de regras fica no serviço para devolver erros no formato único. */
public record CredenciaisRequisicao(String nome, String senha) {
}
