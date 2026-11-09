package missaomarte.servidor.api;

import missaomarte.servidor.aplicacao.NaoAutenticadoException;
import missaomarte.servidor.aplicacao.UsuarioAutenticado;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public class UsuarioAutenticadoResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parametro) {
        return UsuarioAutenticado.class.equals(parametro.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parametro, ModelAndViewContainer container,
                                  NativeWebRequest requisicao, WebDataBinderFactory fabrica) {
        Object usuario = requisicao.getAttribute(InterceptadorAutenticacao.ATRIBUTO_USUARIO,
                RequestAttributes.SCOPE_REQUEST);
        if (usuario == null) {
            throw new NaoAutenticadoException();
        }
        return usuario;
    }
}
