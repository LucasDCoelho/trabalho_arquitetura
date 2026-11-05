package missaomarte.aplicacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import missaomarte.dominio.Asteroide;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Posicao;

/**
 * Monta uma missão nova: nave na plataforma e as demais entidades em células livres e distintas.
 * O {@link Random} é injetado para que os testes sejam reproduzíveis.
 */
public class GeradorMissao implements CriadorMissao {
    private final Random random;
    private final FabricaPassageiros fabricaPassageiros;

    public GeradorMissao(Random random, FabricaPassageiros fabricaPassageiros) {
        this.random = random;
        this.fabricaPassageiros = fabricaPassageiros;
    }

    public GeradorMissao(Random random) {
        this(random, new FabricaPassageirosPadrao());
    }

    /** Menor raio de mapa que comporta todas as entidades da dificuldade. */
    public static int raioMinimo(Dificuldade dificuldade) {
        int raio = 1;
        while (Limites.centrado(raio).totalCelulas() - 1 < dificuldade.totalEntidades()) {
            raio++;
        }
        return raio;
    }

    @Override
    public Missao gerar(Dificuldade dificuldade, Limites limites) {
        int celulasLivres = limites.totalCelulas() - 1; // a plataforma começa ocupada pela nave
        if (celulasLivres < dificuldade.totalEntidades()) {
            throw new IllegalArgumentException(String.format(
                    "Mapa pequeno demais para a dificuldade %s: precisa de %d células livres, há %d",
                    dificuldade, dificuldade.totalEntidades(), celulasLivres));
        }

        Nave nave = new Nave("A-1", Missao.PLATAFORMA, dificuldade.passageiros());
        Missao missao = new Missao(limites, nave);
        List<Posicao> livres = celulasLivres(missao, limites);

        for (int i = 0; i < dificuldade.passageiros(); i++) {
            missao.adicionarPassageiro(fabricaPassageiros.criar(i, sortear(livres)));
        }
        for (int i = 0; i < dificuldade.asteroides(); i++) {
            missao.adicionarAsteroide(new Asteroide(sortear(livres)));
        }
        for (int i = 0; i < dificuldade.inimigos(); i++) {
            missao.adicionarInimigo(new Inimigo(sortear(livres)));
        }
        return missao;
    }

    private List<Posicao> celulasLivres(Missao missao, Limites limites) {
        List<Posicao> livres = new ArrayList<>();
        for (int x = limites.minX(); x <= limites.maxX(); x++) {
            for (int y = limites.minY(); y <= limites.maxY(); y++) {
                Posicao p = new Posicao(x, y);
                if (!missao.ocupada(p)) {
                    livres.add(p);
                }
            }
        }
        return livres;
    }

    /** Sorteia e remove: garante posições distintas sem o laço de tentativas da versão antiga. */
    private Posicao sortear(List<Posicao> livres) {
        return livres.remove(random.nextInt(livres.size()));
    }
}
