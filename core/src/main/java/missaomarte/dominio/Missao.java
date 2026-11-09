package missaomarte.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Agregado com o estado do mapa: nave, passageiros restantes, asteroides e inimigos.
 * Não conhece pontuação nem fim de jogo — isso é responsabilidade da {@code Partida}.
 */
public class Missao {
    public static final Posicao PLATAFORMA = Posicao.ORIGEM;

    private final Limites limites;
    private final Nave nave;
    private final List<Passageiro> passageiros = new ArrayList<>();
    private final List<Asteroide> asteroides = new ArrayList<>();
    private final List<Inimigo> inimigos = new ArrayList<>();

    public Missao(Limites limites, Nave nave) {
        this.limites = limites;
        this.nave = nave;
    }

    public void adicionarPassageiro(Passageiro p) {
        passageiros.add(p);
    }

    public void adicionarAsteroide(Asteroide a) {
        asteroides.add(a);
    }

    public void adicionarInimigo(Inimigo i) {
        inimigos.add(i);
    }

    public Optional<Passageiro> passageiroNaPosicaoDaNave() {
        return passageiros.stream().filter(p -> p.estaEm(nave.getPosicao())).findFirst();
    }

    /** Embarca o passageiro sob a nave, se houver espaço. */
    public boolean embarcar(Passageiro passageiro) {
        if (!passageiros.contains(passageiro) || !nave.embarcar(passageiro)) {
            return false;
        }
        passageiros.remove(passageiro);
        return true;
    }

    public void moverInimigos(MovimentoInimigo movimento) {
        for (Inimigo inimigo : inimigos) {
            int[] passo = movimento.proximoPasso(inimigo, nave.getPosicao());
            inimigo.tentarMover(passo[0], passo[1], limites);
        }
    }

    public boolean naveColidiu() {
        Posicao p = nave.getPosicao();
        return asteroides.stream().anyMatch(a -> a.estaEm(p))
                || inimigos.stream().anyMatch(i -> i.estaEm(p));
    }

    public boolean todosResgatados() {
        return passageiros.isEmpty();
    }

    public boolean naveNaPlataforma() {
        return nave.estaEm(PLATAFORMA);
    }

    public boolean ocupada(Posicao p) {
        return nave.estaEm(p)
                || passageiros.stream().anyMatch(e -> e.estaEm(p))
                || asteroides.stream().anyMatch(e -> e.estaEm(p))
                || inimigos.stream().anyMatch(e -> e.estaEm(p));
    }

    public Limites getLimites() {
        return limites;
    }

    public Nave getNave() {
        return nave;
    }

    public List<Passageiro> getPassageiros() {
        return Collections.unmodifiableList(passageiros);
    }

    public List<Asteroide> getAsteroides() {
        return Collections.unmodifiableList(asteroides);
    }

    public List<Inimigo> getInimigos() {
        return Collections.unmodifiableList(inimigos);
    }
}
