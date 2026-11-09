package missaomarte.servidor.api;

import jakarta.validation.Valid;
import missaomarte.servidor.aplicacao.ServicoPartida;
import missaomarte.servidor.aplicacao.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/partidas")
public class PartidaController {

    private final ServicoPartida servico;

    public PartidaController(ServicoPartida servico) {
        this.servico = servico;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartidaResposta registrar(UsuarioAutenticado autor, @Valid @RequestBody NovaPartidaRequisicao corpo) {
        return PartidaResposta.de(servico.registrar(autor, corpo.paraDados()));
    }

    @GetMapping("/minhas")
    public ListaResposta<PartidaResposta> minhas(UsuarioAutenticado autor,
                                                 @RequestParam(defaultValue = "10") int limite) {
        return new ListaResposta<>(servico.historico(autor, limite).stream().map(PartidaResposta::de).toList());
    }
}
