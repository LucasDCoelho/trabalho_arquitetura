package missaomarte.jogo.rede;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;

/**
 * Implementação HTTP de {@link ClienteApi}. Usa {@link HttpURLConnection} (existe também no Android)
 * e o JSON do libGDX, que não depende de {@code Gdx.*} nem de OpenGL. Não registra nada em log.
 */
public final class ClienteHttp implements ClienteApi {
    static final int TEMPO_CONEXAO_MS = 3_000;
    static final int TEMPO_LEITURA_MS = 5_000;
    private static final int TAMANHO_MAX_RESPOSTA = 1024 * 1024;
    private static final int LIMITE_MIN = 1;
    private static final int LIMITE_MAX = 100;
    private static final String CODIGO_NAO_AUTENTICADO = "NAO_AUTENTICADO";

    static {
        // Sem isto, o HttpURLConnection do JDK reenvia sozinho um POST quando a conexão fecha sem resposta,
        // o que duplica partida ou dá "nome em uso" falso no cadastro. A propriedade é lida uma única vez,
        // quando a classe interna do JDK carrega, e vale para a JVM inteira.
        // No Android ela não tem efeito (outra implementação de HTTP); lá quem protege o envio da partida
        // é o cabeçalho Idempotency-Key (ver registrarPartida).
        System.setProperty("sun.net.http.retryPost", "false");
    }

    private final String urlBase;

    public ClienteHttp(String urlBase) {
        this.urlBase = urlBase;
    }

    @Override
    public Sessao cadastrar(String nome, String senha) {
        return lerSessao(pedir("POST", "/api/v1/auth/cadastro", null, credenciais(nome, senha)));
    }

    @Override
    public Sessao entrar(String nome, String senha) {
        return lerSessao(pedir("POST", "/api/v1/auth/login", null, credenciais(nome, senha)));
    }

    @Override
    public void sair(String token) {
        pedir("POST", "/api/v1/auth/logout", token, "");
    }

    @Override
    public void registrarPartida(String token, ResumoPartida resumo) {
        if (resumo.estado() == EstadoPartida.EM_ANDAMENTO) {
            throw new ApiException(ApiException.Tipo.RECUSADO, "Partida em andamento não pode ser enviada.");
        }
        // Uma chave por envio: se o transporte reenviar o POST sozinho (o HTTP do Android faz isso),
        // a cópia leva a mesma chave e o servidor devolve a partida já gravada em vez de duplicar.
        String chave = UUID.randomUUID().toString();
        objetoJson(pedir("POST", "/api/v1/partidas", token, novaPartida(resumo), chave));
    }

    @Override
    public List<EntradaRankingGlobal> ranking(int limite) {
        return lerItens(pedir("GET", "/api/v1/ranking?limite=" + ajustarLimite(limite), null, null),
                ClienteHttp::lerEntradaRanking);
    }

    @Override
    public List<PartidaHistorico> minhasPartidas(String token, int limite) {
        return lerItens(pedir("GET", "/api/v1/partidas/minhas?limite=" + ajustarLimite(limite), token, null),
                ClienteHttp::lerPartida);
    }

    private static int ajustarLimite(int limite) {
        return Math.max(LIMITE_MIN, Math.min(LIMITE_MAX, limite));
    }

    // ---------- transporte ----------

    /** Faz o pedido e devolve o corpo de uma resposta 2xx; qualquer outra coisa vira {@link ApiException}. */
    private String pedir(String metodo, String caminho, String token, String corpo) {
        return pedir(metodo, caminho, token, corpo, null);
    }

    private String pedir(String metodo, String caminho, String token, String corpo, String chaveIdempotencia) {
        int status;
        String resposta;
        HttpURLConnection conexao = null;
        try {
            conexao = (HttpURLConnection) URI.create(urlBase + caminho).toURL().openConnection();
            conexao.setConnectTimeout(TEMPO_CONEXAO_MS);
            conexao.setReadTimeout(TEMPO_LEITURA_MS);
            conexao.setUseCaches(false);
            // Um redirecionamento poderia levar o token para outro endereço.
            conexao.setInstanceFollowRedirects(false);
            conexao.setRequestMethod(metodo);
            conexao.setRequestProperty("Accept", "application/json, application/problem+json");
            if (token != null) {
                conexao.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (chaveIdempotencia != null) {
                conexao.setRequestProperty("Idempotency-Key", chaveIdempotencia);
            }
            if (corpo != null) {
                // Sem modo de streaming: com ele, um 401 vira HttpRetryException e o corpo do erro se perde.
                conexao.setDoOutput(true);
                conexao.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream saida = conexao.getOutputStream()) {
                    saida.write(corpo.getBytes(StandardCharsets.UTF_8));
                }
            }
            status = conexao.getResponseCode();
            resposta = lerTudo(sucesso(status) ? conexao.getInputStream() : conexao.getErrorStream());
        } catch (IOException | RuntimeException e) {
            // RuntimeException cobre URL inválida ou de outro protocolo: para o jogador, é servidor inacessível.
            throw ApiException.indisponivel(e);
        } finally {
            if (conexao != null) {
                conexao.disconnect();
            }
        }
        if (sucesso(status)) {
            return resposta;
        }
        throw erroDaResposta(status, resposta);
    }

    private static boolean sucesso(int status) {
        return status >= 200 && status < 300;
    }

    private static String lerTudo(InputStream fluxo) throws IOException {
        if (fluxo == null) {
            return "";
        }
        try (InputStream entrada = fluxo) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] bloco = new byte[4096];
            int lidos;
            while ((lidos = entrada.read(bloco)) != -1) {
                bytes.write(bloco, 0, lidos);
                if (bytes.size() > TAMANHO_MAX_RESPOSTA) {
                    throw new IOException("Resposta grande demais");
                }
            }
            // Não usar bytes.toString(Charset) (Java 10): no Android só existe a partir da API 33.
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static ApiException erroDaResposta(int status, String corpo) {
        if (status < 400 || status >= 500) {
            return ApiException.indisponivel(null);
        }
        JsonValue problema;
        try {
            problema = objetoJson(corpo);
        } catch (ApiException e) {
            return e;
        }
        String mensagem = mensagemDoProblema(problema);
        if (CODIGO_NAO_AUTENTICADO.equals(problema.getString("codigo", null))) {
            return new ApiException(ApiException.Tipo.NAO_AUTENTICADO,
                    mensagem != null ? mensagem : "Sessão expirada. Entre novamente.");
        }
        return new ApiException(ApiException.Tipo.RECUSADO,
                mensagem != null ? mensagem : "O servidor recusou a operação.");
    }

    /** A primeira mensagem de {@code erros} é a mais específica; senão, {@code detail}. */
    private static String mensagemDoProblema(JsonValue problema) {
        JsonValue erros = problema.get("erros");
        if (erros != null && erros.isArray() && erros.child != null && erros.child.isObject()) {
            String mensagem = erros.child.getString("mensagem", null);
            if (mensagem != null && !mensagem.isBlank()) {
                return mensagem;
            }
        }
        String detalhe = problema.getString("detail", null);
        return detalhe == null || detalhe.isBlank() ? null : detalhe;
    }

    // ---------- JSON de envio ----------

    private static String credenciais(String nome, String senha) {
        return json(w -> {
            w.set("nome", nome);
            w.set("senha", senha);
        });
    }

    private static String novaPartida(ResumoPartida r) {
        return json(w -> {
            w.set("dificuldade", r.dificuldade().name());
            w.set("estado", r.estado().name());
            w.set("pontuacao", r.pontuacao());
            w.set("movimentos", r.movimentos());
            w.set("passageirosResgatados", r.passageirosResgatados());
            w.set("tempoSegundos", r.tempoSegundos());
        });
    }

    private interface CamposJson {
        void escrever(JsonWriter escritor) throws IOException;
    }

    private static String json(CamposJson campos) {
        StringWriter texto = new StringWriter();
        try (JsonWriter escritor = new JsonWriter(texto)) {
            escritor.setOutputType(JsonWriter.OutputType.json);
            escritor.object();
            campos.escrever(escritor);
            escritor.pop();
        } catch (IOException e) {
            throw ApiException.indisponivel(e);
        }
        return texto.toString();
    }

    // ---------- JSON de resposta ----------

    /** O leitor do libGDX é tolerante; só um objeto serve como resposta do contrato. */
    private static JsonValue objetoJson(String corpo) {
        JsonValue raiz;
        try {
            raiz = new JsonReader().parse(corpo);
        } catch (RuntimeException e) {
            throw ApiException.indisponivel(e);
        }
        if (raiz == null || !raiz.isObject()) {
            throw ApiException.indisponivel(null);
        }
        return raiz;
    }

    private static Sessao lerSessao(String corpo) {
        JsonValue raiz = objetoJson(corpo);
        try {
            JsonValue usuario = raiz.get("usuario");
            return new Sessao(textoObrigatorio(raiz, "token"), data(raiz, "expiraEm"),
                    usuario.getLong("id"), textoObrigatorio(usuario, "nome"));
        } catch (RuntimeException e) {
            throw ApiException.indisponivel(e);
        }
    }

    private static <T> List<T> lerItens(String corpo, Function<JsonValue, T> leitor) {
        JsonValue itens = objetoJson(corpo).get("itens");
        if (itens == null || !itens.isArray()) {
            throw ApiException.indisponivel(null);
        }
        try {
            List<T> lista = new ArrayList<>();
            for (JsonValue item = itens.child; item != null; item = item.next) {
                lista.add(leitor.apply(item));
            }
            return List.copyOf(lista);
        } catch (RuntimeException e) {
            throw ApiException.indisponivel(e);
        }
    }

    private static EntradaRankingGlobal lerEntradaRanking(JsonValue v) {
        return new EntradaRankingGlobal(v.getInt("posicao"), textoObrigatorio(v, "piloto"), v.getInt("pontuacao"),
                Dificuldade.valueOf(v.getString("dificuldade")), v.getInt("passageirosResgatados"),
                v.getLong("tempoSegundos"), data(v, "registradaEm"));
    }

    private static PartidaHistorico lerPartida(JsonValue v) {
        return new PartidaHistorico(v.getLong("id"), textoObrigatorio(v, "piloto"),
                Dificuldade.valueOf(v.getString("dificuldade")), EstadoPartida.valueOf(v.getString("estado")),
                v.getInt("pontuacao"), v.getInt("movimentos"), v.getInt("passageirosResgatados"),
                v.getLong("tempoSegundos"), data(v, "registradaEm"));
    }

    private static String textoObrigatorio(JsonValue v, String campo) {
        String texto = v.getString(campo);
        if (texto == null || texto.isEmpty()) {
            throw new IllegalArgumentException("Campo obrigatório vazio: " + campo);
        }
        return texto;
    }

    /** {@code date-time} do contrato admite tanto {@code Z} quanto deslocamento ({@code -03:00}). */
    private static Instant data(JsonValue v, String campo) {
        return OffsetDateTime.parse(v.getString(campo)).toInstant();
    }
}
