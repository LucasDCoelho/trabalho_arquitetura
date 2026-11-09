package missaomarte.servidor.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import missaomarte.servidor.aplicacao.ServicoAutenticacao;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Exige token Bearer válido; falhas viram NaoAutenticadoException e passam pelo TratadorDeErros. */
@Component
public class InterceptadorAutenticacao implements HandlerInterceptor {

    static final String ATRIBUTO_USUARIO = "missaomarte.usuarioAutenticado";

    private final ServicoAutenticacao servico;

    public InterceptadorAutenticacao(ServicoAutenticacao servico) {
        this.servico = servico;
    }

    @Override
    public boolean preHandle(HttpServletRequest requisicao, HttpServletResponse resposta, Object handler) {
        var usuario = servico.autenticar(requisicao.getHeader(HttpHeaders.AUTHORIZATION));
        requisicao.setAttribute(ATRIBUTO_USUARIO, usuario);
        return true;
    }
}
