package missaomarte.jogo.apresentacao;

import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.jogo.rede.ApiException;
import missaomarte.jogo.rede.ServicoOnline;

/** Situação do envio da partida ao servidor, com a mensagem que a tela de resultado mostra. */
public class EstadoEnvioPartida implements ServicoOnline.Callback<ServicoOnline.ResultadoEnvio> {

    public enum Situacao { ENVIANDO, ENVIADA, FALHOU, CONVIDADO }

    private final boolean vitoria;
    private Situacao situacao = Situacao.ENVIANDO;
    private String mensagem = "Enviando partida ao servidor...";

    public EstadoEnvioPartida(EstadoPartida estadoFinal) {
        this.vitoria = estadoFinal == EstadoPartida.VITORIA;
    }

    @Override
    public void sucesso(ServicoOnline.ResultadoEnvio resultado) {
        if (resultado == ServicoOnline.ResultadoEnvio.ENVIADA) {
            situacao = Situacao.ENVIADA;
            mensagem = vitoria ? "Partida enviada ao ranking online." : "Partida registrada no seu histórico online.";
        } else {
            situacao = Situacao.CONVIDADO;
            mensagem = "Modo convidado: partida não enviada ao servidor.";
        }
    }

    @Override
    public void falha(ApiException erro) {
        situacao = Situacao.FALHOU;
        mensagem = erro.getTipo() == ApiException.Tipo.NAO_AUTENTICADO
                ? "Partida não enviada: sessão expirada. Entre novamente."
                : "Partida não enviada: " + TextoTela.mensagem(erro.getMessage());
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public String getMensagem() {
        return mensagem;
    }
}
