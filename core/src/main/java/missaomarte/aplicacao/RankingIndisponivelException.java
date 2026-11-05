package missaomarte.aplicacao;

public class RankingIndisponivelException extends RuntimeException {
    public RankingIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
