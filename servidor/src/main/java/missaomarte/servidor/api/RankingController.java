package missaomarte.servidor.api;

import java.util.List;
import java.util.stream.IntStream;
import missaomarte.servidor.aplicacao.ResumoPartida;
import missaomarte.servidor.aplicacao.ServicoPartida;
import missaomarte.servidor.persistencia.Dificuldade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ranking")
public class RankingController {

    private final ServicoPartida servico;

    public RankingController(ServicoPartida servico) {
        this.servico = servico;
    }

    @GetMapping
    public ListaResposta<EntradaRankingResposta> ranking(@RequestParam(defaultValue = "10") int limite,
                                                         @RequestParam(required = false) Dificuldade dificuldade) {
        List<ResumoPartida> partidas = servico.ranking(dificuldade, limite);
        return new ListaResposta<>(IntStream.range(0, partidas.size())
                .mapToObj(i -> EntradaRankingResposta.de(i + 1, partidas.get(i))).toList());
    }
}
