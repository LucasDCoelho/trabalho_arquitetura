package missaomarte.servidor.api;

import missaomarte.servidor.aplicacao.ServicoAutenticacao;
import missaomarte.servidor.aplicacao.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AutenticacaoController {

    private final ServicoAutenticacao servico;

    public AutenticacaoController(ServicoAutenticacao servico) {
        this.servico = servico;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public SessaoResposta cadastrar(@RequestBody CredenciaisRequisicao corpo) {
        return SessaoResposta.de(servico.cadastrar(corpo.nome(), corpo.senha()));
    }

    @PostMapping("/login")
    public SessaoResposta entrar(@RequestBody CredenciaisRequisicao corpo) {
        return SessaoResposta.de(servico.entrar(corpo.nome(), corpo.senha()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sair(UsuarioAutenticado autenticado) {
        servico.encerrar(autenticado);
    }
}
