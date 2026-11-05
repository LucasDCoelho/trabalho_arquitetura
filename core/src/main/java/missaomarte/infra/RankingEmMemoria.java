package missaomarte.infra;

import java.util.ArrayList;
import java.util.List;
import missaomarte.aplicacao.RankingRepository;
import missaomarte.aplicacao.RegistroRanking;

/** Implementação volátil, usada em testes e como fallback. */
public class RankingEmMemoria implements RankingRepository {
    private final List<RegistroRanking> registros = new ArrayList<>();

    @Override
    public synchronized void salvar(RegistroRanking registro) {
        registros.add(registro);
    }

    @Override
    public synchronized List<RegistroRanking> listar() {
        return List.copyOf(registros);
    }

    @Override
    public synchronized void limpar() {
        registros.clear();
    }
}
