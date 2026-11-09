package missaomarte.servidor.api;

import jakarta.validation.Valid;
import missaomarte.servidor.aplicacao.ServicoPartida;
import missaomarte.servidor.aplicacao.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/partidas")
public class PartidaController {

    private final ServicoPartida servico;

    public PartidaController(ServicoPartida servico) {
        this.servico = servico;
    }

    /** 201 na primeira vez; 200 com a partida original quando a mesma Idempotency-Key é repetida. */
    @PostMapping
    public ResponseEntity<PartidaResposta> registrar(
            UsuarioAutenticado autor,
            @RequestHeader(name = ServicoPartida.CABECALHO_IDEMPOTENCIA, required = false) String chave,
            @Valid @RequestBody NovaPartidaRequisicao corpo) {
        var registro = servico.registrar(autor, corpo.paraDados(), chave);
        return ResponseEntity.status(registro.criada() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(PartidaResposta.de(registro.partida()));
    }

    @GetMapping("/minhas")
    public ListaResposta<PartidaResposta> minhas(UsuarioAutenticado autor,
                                                 @RequestParam(defaultValue = "10") int limite) {
        return new ListaResposta<>(servico.historico(autor, limite).stream().map(PartidaResposta::de).toList());
    }
}
