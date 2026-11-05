package missaomarte.aplicacao;

import java.util.List;

/**
 * Porta de persistência do ranking (DIP). O core define o contrato; arquivo, memória,
 * Preferences do libGDX ou a API REST são implementações trocáveis.
 */
public interface RankingRepository {
    void salvar(RegistroRanking registro);

    /** Todos os registros, na ordem em que foram salvos. */
    List<RegistroRanking> listar();

    void limpar();
}
