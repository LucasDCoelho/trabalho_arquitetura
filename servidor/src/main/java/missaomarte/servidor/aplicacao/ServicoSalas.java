package missaomarte.servidor.aplicacao;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import missaomarte.servidor.persistencia.Dificuldade;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Salas do multiplayer (docs/api/multijogador.md), só em memória. Não conhece as regras do jogo: põe os comandos em
 * ordem e os devolve a todos. Um único lock garante a mesma ordem para todos os jogadores da sala.
 */
@Service
public class ServicoSalas {

    static final int MAX_JOGADORES = 4;
    static final int MAX_SALAS = 200;
    static final int MAX_COMANDOS = 4000;
    static final Duration TOLERANCIA_QUEDA = Duration.ofSeconds(30);

    private static final String ABORTAR = "ABORTAR";
    private static final Set<String> COMANDOS =
            Set.of("CIMA", "BAIXO", "ESQUERDA", "DIREITA", "EMBARCAR", ABORTAR);
    private static final Pattern NOME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} .-]{0,15}");
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ"; // sem I e O, que se confundem

    public record ComandoDado(int jogador, String comando) {
    }

    public record Participante(int id, String nome) {
    }

    private record PartidaSala(int semente, List<Participante> participantes, List<ComandoDado> comandos) {
        boolean participa(int id) {
            return participantes.stream().anyMatch(p -> p.id() == id);
        }
    }

    private static final class Jogador {
        final int id;
        final String nome;
        final String chave;
        final Sala sala;
        CanalJogador canal; // nulo enquanto está caído
        Instant caiuEm;

        Jogador(int id, String nome, String chave, Sala sala, CanalJogador canal) {
            this.id = id;
            this.nome = nome;
            this.chave = chave;
            this.sala = sala;
            this.canal = canal;
        }
    }

    private static final class Sala {
        final String codigo;
        final Dificuldade dificuldade;
        final int raio;
        final List<Jogador> jogadores = new ArrayList<>(); // o primeiro é o anfitrião
        int proximoId = 1;
        PartidaSala partida;

        Sala(String codigo, Dificuldade dificuldade, int raio) {
            this.codigo = codigo;
            this.dificuldade = dificuldade;
            this.raio = raio;
        }
    }

    private final Clock relogio;
    private final SecureRandom sorteio = new SecureRandom();
    private final Map<String, Sala> salas = new HashMap<>();
    private final Map<CanalJogador, Jogador> porCanal = new IdentityHashMap<>();

    public ServicoSalas(Clock relogio) {
        this.relogio = relogio;
    }

    public synchronized void criar(CanalJogador canal, String nome, String dificuldade, int raio) {
        exigirForaDeSala(canal);
        String limpo = validarNome(nome);
        Dificuldade escolhida = validarDificuldade(dificuldade);
        if (raio < 1 || raio > 8) {
            throw invalido("Tamanho de mapa inválido.");
        }
        if (salas.size() >= MAX_SALAS) {
            throw new SalaException("SERVIDOR_CHEIO", "Há salas demais abertas. Tente de novo em instantes.");
        }
        Sala sala = new Sala(novoCodigo(), escolhida, raio);
        salas.put(sala.codigo, sala);
        adicionar(sala, limpo, canal);
    }

    public synchronized void entrar(CanalJogador canal, String codigo, String nome) {
        exigirForaDeSala(canal);
        String limpo = validarNome(nome);
        Sala sala = buscar(codigo);
        if (sala.jogadores.size() >= MAX_JOGADORES) {
            throw new SalaException("SALA_CHEIA", "Esta sala já tem " + MAX_JOGADORES + " pilotos.");
        }
        adicionar(sala, limpo, canal);
    }

    public synchronized void voltar(CanalJogador canal, String codigo, String chave) {
        exigirForaDeSala(canal);
        Jogador jogador = buscar(codigo).jogadores.stream()
                .filter(j -> j.chave.equals(chave)).findFirst()
                .orElseThrow(() -> new SalaException("SALA_NAO_ENCONTRADA", "Seu lugar na sala já foi liberado."));
        if (jogador.canal != null) { // o servidor ainda não notou a queda da conexão antiga
            porCanal.remove(jogador.canal);
            jogador.canal.fechar();
        }
        jogador.canal = canal;
        jogador.caiuEm = null;
        porCanal.put(canal, jogador);
        enviarEntrou(jogador);
        anunciarSala(jogador.sala);
        PartidaSala partida = jogador.sala.partida;
        if (partida != null && partida.participa(jogador.id)) {
            canal.enviar(inicio(jogador.sala));
        }
    }

    public synchronized void iniciar(CanalJogador canal) {
        Sala sala = jogadorDe(canal).sala;
        if (sala.jogadores.get(0).canal != canal) {
            throw new SalaException("NAO_PERMITIDO", "Só o anfitrião inicia a partida.");
        }
        if (sala.jogadores.stream().filter(j -> j.canal != null).count() < 2) {
            throw new SalaException("NAO_PERMITIDO", "São necessários pelo menos 2 pilotos conectados.");
        }
        // Quem está caído perde o lugar: a partida nova começa só com quem está presente.
        if (sala.jogadores.removeIf(j -> j.canal == null)) {
            anunciarSala(sala);
        }
        sala.partida = new PartidaSala(sorteio.nextInt(),
                sala.jogadores.stream().map(j -> new Participante(j.id, j.nome)).toList(), new ArrayList<>());
        paraTodos(sala, inicio(sala));
    }

    public synchronized void comando(CanalJogador canal, String comando) {
        Jogador jogador = jogadorDe(canal);
        PartidaSala partida = jogador.sala.partida;
        if (comando == null || !COMANDOS.contains(comando)) {
            throw invalido("Comando inválido.");
        }
        if (partida == null || !partida.participa(jogador.id)) {
            throw new SalaException("NAO_PERMITIDO", "Você não está nesta partida.");
        }
        if (partida.comandos.size() >= MAX_COMANDOS) {
            throw new SalaException("NAO_PERMITIDO", "A partida atingiu o limite de comandos.");
        }
        registrar(jogador.sala, jogador.id, comando);
    }

    public synchronized void sair(CanalJogador canal) {
        Jogador jogador = porCanal.get(canal);
        if (jogador != null) {
            remover(jogador);
        }
    }

    /** A conexão caiu: guarda o lugar por {@link #TOLERANCIA_QUEDA}. */
    public synchronized void desconectou(CanalJogador canal) {
        Jogador jogador = porCanal.remove(canal);
        if (jogador != null) {
            jogador.canal = null;
            jogador.caiuEm = relogio.instant();
            anunciarSala(jogador.sala);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public synchronized void liberarLugaresVencidos() {
        Instant limite = relogio.instant().minus(TOLERANCIA_QUEDA);
        salas.values().stream().flatMap(s -> s.jogadores.stream())
                .filter(j -> j.caiuEm != null && !j.caiuEm.isAfter(limite)).toList()
                .forEach(this::remover);
    }

    private void adicionar(Sala sala, String nome, CanalJogador canal) {
        byte[] bytes = new byte[18];
        sorteio.nextBytes(bytes);
        String chave = Base64.getUrlEncoder().encodeToString(bytes);
        Jogador jogador = new Jogador(sala.proximoId++, nome, chave, sala, canal);
        sala.jogadores.add(jogador);
        porCanal.put(canal, jogador);
        enviarEntrou(jogador);
        anunciarSala(sala);
    }

    private void remover(Jogador jogador) {
        Sala sala = jogador.sala;
        sala.jogadores.remove(jogador);
        if (jogador.canal != null) {
            porCanal.remove(jogador.canal);
        }
        if (sala.jogadores.isEmpty()) {
            salas.remove(sala.codigo);
            return;
        }
        if (sala.partida != null && sala.partida.participa(jogador.id)) {
            registrar(sala, jogador.id, ABORTAR);
        }
        anunciarSala(sala);
    }

    private void registrar(Sala sala, int jogador, String comando) {
        sala.partida.comandos.add(new ComandoDado(jogador, comando));
        paraTodos(sala, Map.of("tipo", "COMANDO", "jogador", jogador, "comando", comando));
    }

    private static void enviarEntrou(Jogador j) {
        j.canal.enviar(Map.of("tipo", "ENTROU", "sala", j.sala.codigo, "voce", j.id, "chave", j.chave));
    }

    private static void anunciarSala(Sala sala) {
        paraTodos(sala, Map.of("tipo", "SALA", "anfitriao", sala.jogadores.get(0).id,
                "dificuldade", sala.dificuldade.name(), "raio", sala.raio,
                "jogadores", sala.jogadores.stream()
                        .map(j -> Map.of("id", j.id, "nome", j.nome, "conectado", j.canal != null)).toList()));
    }

    private static Map<String, ?> inicio(Sala sala) {
        return Map.of("tipo", "INICIO", "semente", sala.partida.semente, "dificuldade", sala.dificuldade.name(),
                "raio", sala.raio, "jogadores", sala.partida.participantes,
                "comandos", List.copyOf(sala.partida.comandos));
    }

    private static void paraTodos(Sala sala, Map<String, ?> mensagem) {
        for (Jogador j : sala.jogadores) {
            if (j.canal != null) {
                j.canal.enviar(mensagem);
            }
        }
    }

    private void exigirForaDeSala(CanalJogador canal) {
        if (porCanal.containsKey(canal)) {
            throw new SalaException("NAO_PERMITIDO", "Você já está em uma sala.");
        }
    }

    private Jogador jogadorDe(CanalJogador canal) {
        Jogador jogador = porCanal.get(canal);
        if (jogador == null) {
            throw new SalaException("NAO_PERMITIDO", "Entre em uma sala primeiro.");
        }
        return jogador;
    }

    private Sala buscar(String codigo) {
        Sala sala = codigo == null ? null : salas.get(codigo.strip().toUpperCase(Locale.ROOT));
        if (sala == null) {
            throw new SalaException("SALA_NAO_ENCONTRADA", "Sala não encontrada. Confira o código.");
        }
        return sala;
    }

    private String novoCodigo() {
        String codigo;
        do {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                b.append(LETRAS.charAt(sorteio.nextInt(LETRAS.length())));
            }
            codigo = b.toString();
        } while (salas.containsKey(codigo));
        return codigo;
    }

    private static String validarNome(String nome) {
        String limpo = nome == null ? "" : nome.strip();
        if (!NOME.matcher(limpo).matches()) {
            throw invalido("O nome precisa de 1 a 16 caracteres e deve começar com letra ou número.");
        }
        return limpo;
    }

    private static Dificuldade validarDificuldade(String valor) {
        try {
            return Dificuldade.valueOf(valor == null ? "" : valor);
        } catch (IllegalArgumentException ex) {
            throw invalido("Dificuldade inválida.");
        }
    }

    private static SalaException invalido(String mensagem) {
        return new SalaException("DADOS_INVALIDOS", mensagem);
    }
}
