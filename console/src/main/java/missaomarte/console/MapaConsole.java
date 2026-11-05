package missaomarte.console;

import java.io.PrintStream;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.partida.Partida;

/** Desenha o mapa em texto. Só lê o estado do domínio; nunca o altera. */
class MapaConsole {
    static final String LEGENDA =
            "Legenda: @=Nave, L=Plataforma, P=Professor, E=Engenheiro, T=Astronauta, #=Asteroide, X=Inimigo, .=Vazio";

    private final PrintStream out;

    MapaConsole(PrintStream out) {
        this.out = out;
    }

    void desenhar(Partida partida) {
        Missao missao = partida.getMissao();
        Limites l = missao.getLimites();

        out.println();
        out.printf("Mapa da Missão | Pontos: %d | Piloto: %s%n", partida.getPontuacao(), partida.getPiloto());
        out.print("    ");
        for (int x = l.minX(); x <= l.maxX(); x++) {
            out.printf(" %2d", x);
        }
        out.println();
        out.print("    ");
        for (int x = l.minX(); x <= l.maxX(); x++) {
            out.print(" __");
        }
        out.println();

        for (int y = l.maxY(); y >= l.minY(); y--) {
            out.printf("%3d|", y);
            for (int x = l.minX(); x <= l.maxX(); x++) {
                out.printf(" %2c", simbolo(missao, new Posicao(x, y)));
            }
            out.println();
        }
        out.println(LEGENDA);
        out.println("Comandos: w/s/a/d (mover), c (embarcar), q (sair)");
    }

    static char simbolo(Missao missao, Posicao p) {
        if (missao.getNave().estaEm(p)) {
            return '@';
        }
        if (p.equals(Missao.PLATAFORMA)) {
            return 'L';
        }
        for (Passageiro passageiro : missao.getPassageiros()) {
            if (passageiro.estaEm(p)) {
                return switch (passageiro.getTipo()) {
                    case PROFESSOR -> 'P';
                    case ENGENHEIRO -> 'E';
                    case ASTRONAUTA -> 'T';
                };
            }
        }
        if (missao.getAsteroides().stream().anyMatch(a -> a.estaEm(p))) {
            return '#';
        }
        if (missao.getInimigos().stream().anyMatch(i -> i.estaEm(p))) {
            return 'X';
        }
        return '.';
    }
}
