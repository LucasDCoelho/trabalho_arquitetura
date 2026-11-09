package missaomarte.console;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import missaomarte.aplicacao.CriadorMissao;
import missaomarte.aplicacao.EscolhaMovimento;
import missaomarte.aplicacao.GeradorMissao;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.partida.Comando;
import missaomarte.dominio.partida.Evento;
import missaomarte.dominio.partida.Partida;
import missaomarte.dominio.partida.ResultadoTurno;
import missaomarte.dominio.partida.ResumoPartida;

/**
 * Adaptador de console: traduz texto em {@link Comando} e {@link Evento} em mensagens.
 * Não contém regra de jogo — toda decisão vem de {@link Partida}.
 */
public class JogoConsole {
    static final int TAMANHO_PADRAO = 5;
    static final String PILOTO_PADRAO = "Piloto Anônimo";
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final BufferedReader in;
    private final PrintStream out;
    private final CriadorMissao gerador;
    private final EscolhaMovimento movimentos;
    private final ServicoRanking ranking;
    private final Clock relogio;
    private final MapaConsole mapa;

    public JogoConsole(BufferedReader in, PrintStream out, CriadorMissao gerador,
                       EscolhaMovimento movimentos, ServicoRanking ranking, Clock relogio) {
        this.in = in;
        this.out = out;
        this.gerador = gerador;
        this.movimentos = movimentos;
        this.ranking = ranking;
        this.relogio = relogio;
        this.mapa = new MapaConsole(out);
    }

    public void executar() {
        out.println("================================================================");
        out.println("             MISSÃO MARTE UNIFOR - VERSÃO GRADLE                 ");
        out.println("================================================================");
        out.println("  Pilote sua nave, salve os passageiros e desvie dos perigos!   ");
        out.println("================================================================");

        while (true) {
            exibirMenu();
            Optional<String> opcao = lerLinha("Escolha uma opção: ");
            if (opcao.isEmpty()) {
                return; // fim da entrada (Ctrl+D / Ctrl+Z): sai sem exceção
            }
            switch (opcao.get().trim().isEmpty() ? "1" : opcao.get().trim()) {
                case "1" -> jogarPartida();
                case "2" -> exibirRanking();
                case "3" -> resetarRanking();
                case "4" -> {
                    out.println("\nObrigado por jogar a Missão Marte Unifor!");
                    return;
                }
                default -> out.println("Opção inválida. Tente novamente.");
            }
        }
    }

    private void exibirMenu() {
        out.println("\n--- MENU PRINCIPAL ---");
        out.println("1. Iniciar Nova Missão");
        out.println("2. Visualizar Ranking Top 5");
        out.println("3. Resetar Ranking");
        out.println("4. Sair");
        out.println("----------------------");
    }

    private void jogarPartida() {
        String piloto = lerLinha("\nDigite o nome do piloto: ").map(String::trim).orElse("");
        if (piloto.isEmpty()) {
            piloto = PILOTO_PADRAO;
        }
        Dificuldade dificuldade = Dificuldade.deTexto(
                lerLinha("Escolha a Dificuldade (facil/medio/dificil/insano): ").orElse("medio"));
        int raio = lerRaio(dificuldade);

        out.println("\nIniciando missão na dificuldade " + dificuldade + "...");
        lerLinha("Pressione Enter para decolar!");

        Missao missao = gerador.gerar(dificuldade, Limites.centrado(raio));
        Partida partida = new Partida(piloto, dificuldade, missao,
                movimentos.para(dificuldade), relogio);

        while (!partida.getEstado().encerrada()) {
            mapa.desenhar(partida);
            exibirStatus(partida);
            Optional<String> linha = lerLinha("Comando (w/s/a/d/c/q): ");
            if (linha.isEmpty()) {
                partida.executar(Comando.ABORTAR);
                out.println("Missão abortada pelo piloto.");
                return;
            }
            String entrada = linha.get().trim().toLowerCase();
            if (entrada.isEmpty()) {
                continue;
            }
            Optional<Comando> comando = ComandoConsole.traduzir(entrada.charAt(0));
            if (comando.isEmpty()) {
                out.println("Comando inválido.");
                continue;
            }
            ResultadoTurno resultado = partida.executar(comando.get());
            narrar(resultado, partida);
        }
    }

    private int lerRaio(Dificuldade dificuldade) {
        int raio;
        String texto = lerLinha("Tamanho do mapa (ex: 5): ").map(String::trim).orElse("");
        if (texto.isEmpty()) {
            raio = TAMANHO_PADRAO;
        } else {
            try {
                raio = Integer.parseInt(texto);
                if (raio <= 0) {
                    raio = TAMANHO_PADRAO;
                }
            } catch (NumberFormatException e) {
                out.println("Entrada inválida, usando tamanho padrão (" + TAMANHO_PADRAO + ").");
                raio = TAMANHO_PADRAO;
            }
        }
        int minimo = GeradorMissao.raioMinimo(dificuldade);
        if (raio < minimo) {
            out.printf("Mapa pequeno demais para a dificuldade %s, usando o tamanho mínimo (%d).%n",
                    dificuldade, minimo);
            raio = minimo;
        }
        return raio;
    }

    private void exibirStatus(Partida partida) {
        Nave nave = partida.getMissao().getNave();
        int aBordo = nave.getPassageirosABordo().size();
        int restantes = partida.getMissao().getPassageiros().size();
        out.printf("Nave em (%d,%d) | Pontos: %d | Vidas: %d | A bordo: %d/%d | Restantes no mapa: %d | Total: %d%n",
                nave.getPosicao().x(), nave.getPosicao().y(), partida.getPontuacao(), nave.getVidas(),
                aBordo, nave.getCapacidade(), restantes, aBordo + restantes);
    }

    private void narrar(ResultadoTurno resultado, Partida partida) {
        for (Evento evento : resultado.eventos()) {
            switch (evento) {
                case MISSAO_ABORTADA -> out.println("Missão abortada pelo piloto.");
                case NENHUM_PASSAGEIRO_AQUI -> out.println("Nenhum passageiro nesta posição.");
                case NAVE_CHEIA -> out.println("Nave cheia! Não há espaço para mais passageiros.");
                case PASSAGEIRO_EMBARCOU -> {
                    Passageiro p = resultado.passageiroEmbarcado().orElseThrow();
                    out.printf("Passageiro %s embarcado com sucesso! +%d pontos!%n", p.getNome(), p.getPontuacao());
                }
                case COLISAO -> out.printf("Alerta! Colisão detectada! Vidas restantes: %d%n",
                        partida.getMissao().getNave().getVidas());
                case NAVE_DESTRUIDA -> out.println("GAME OVER! A nave foi destruída.");
                case SEM_COMBUSTIVEL -> out.println("Combustível/Pontuação zerada! Missão perdida.");
                case TODOS_RESGATADOS_RETORNE -> out.println(
                        "✨ ALERTA: Todos os passageiros resgatados! Retorne para a Plataforma de Pouso 'L' em (0,0) para completar a missão.");
                case MISSAO_CUMPRIDA -> concluirMissao(partida.resumo());
                case NAVE_MOVEU, NAVE_BLOQUEADA_NA_BORDA -> { /* silencioso, como na versão original */ }
            }
        }
    }

    private void concluirMissao(ResumoPartida resumo) {
        out.println("\n================================================================");
        out.println("🚀 DECOLAGEM AUTORIZADA! Nave acoplada à plataforma em (0,0).");
        out.println("Retornando à órbita marciana com todos os passageiros. Missão cumprida!");
        out.println("================================================================\n");
        out.println("\n=== ESTATÍSTICAS DA MISSÃO ===");
        out.printf("Pontuação final: %d%n", resumo.pontuacao());
        out.printf("Movimentos realizados: %d%n", resumo.movimentos());
        out.printf("Tempo de missão: %d segundos%n", resumo.tempoSegundos());
        out.printf("Passageiros resgatados: %d%n", resumo.passageirosResgatados());
        try {
            ranking.registrar(resumo);
        } catch (RankingIndisponivelException e) {
            out.println("Aviso: a pontuação não pôde ser salva no ranking (" + e.getMessage() + ").");
        }
    }

    private void exibirRanking() {
        List<RegistroRanking> top;
        try {
            top = ranking.top();
        } catch (RankingIndisponivelException e) {
            out.println("Aviso: ranking indisponível (" + e.getMessage() + ").");
            return;
        }
        if (top.isEmpty()) {
            out.println("Nenhum registro de ranking ainda.");
            return;
        }
        out.println("\n=== TOP 5 DO RANKING ===");
        for (int i = 0; i < top.size(); i++) {
            RegistroRanking r = top.get(i);
            out.printf("%d. %s | Pontos: %d | Dif.: %s | Passageiros: %d | %s | Tempo: %ds%n",
                    i + 1, r.piloto(), r.pontuacao(), r.dificuldade(), r.passageirosResgatados(),
                    r.dataHora().format(FORMATO_DATA),
                    r.tempoSegundos());
        }
    }

    private void resetarRanking() {
        try {
            ranking.limpar();
            out.println("Histórico de ranking removido.");
        } catch (RankingIndisponivelException e) {
            out.println("Aviso: não foi possível limpar o ranking (" + e.getMessage() + ").");
        }
    }

    /** @return vazio quando a entrada acabou. */
    private Optional<String> lerLinha(String mensagem) {
        out.print(mensagem);
        out.flush();
        try {
            return Optional.ofNullable(in.readLine());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
