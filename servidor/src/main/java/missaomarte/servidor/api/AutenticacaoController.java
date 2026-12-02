package missaomarte.servidor.api;

import java.util.Map;
import missaomarte.servidor.aplicacao.ServicoAutenticacao;
import missaomarte.servidor.aplicacao.UsuarioAutenticado;
import missaomarte.servidor.aplicacao.VerificadorGoogle;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AutenticacaoController {

    private final ServicoAutenticacao servico;

    private final VerificadorGoogle google;

    public AutenticacaoController(ServicoAutenticacao servico, VerificadorGoogle google) {
        this.servico = servico;
        this.google = google;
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

    @GetMapping("/google")
    public Map<String, String> configuracaoGoogle() {
        return Map.of("clientId", google.clientId());
    }

    /** A verificação fica fora da transação: buscar as chaves do Google não segura conexão do banco. */
    @PostMapping("/google")
    public SessaoResposta entrarComGoogle(@RequestBody CredencialGoogleRequisicao corpo) {
        return SessaoResposta.de(servico.entrarComGoogle(google.verificar(corpo.credencial()), corpo.nome()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sair(UsuarioAutenticado autenticado) {
        servico.encerrar(autenticado);
    }
}
