package missaomarte.jogo.recursos;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CapsuleShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import missaomarte.dominio.Limites;
import missaomarte.dominio.TipoPassageiro;

/**
 * Modelos low-poly da partida 3D, montados com primitivas em código (sem arquivo de modelo para carregar).
 * Uma célula do mapa mede 1 unidade; o bico da nave aponta para -Z ("cima" no mapa).
 *
 * <p>Ciclo de vida: criado pela {@code TelaPartida3D} e liberado no {@code dispose} dela. Cada {@link Model}
 * guarda malhas na GPU, por isso todos passam pela lista {@link #todos}.
 */
public final class Modelos3D implements Disposable {
    private static final long ATRIBUTOS = Usage.Position | Usage.Normal;
    private static final Color AMARELO = new Color(1f, 0.82f, 0.25f, 1f);

    private final ModelBuilder construtor = new ModelBuilder();
    private final List<Model> todos = new ArrayList<>();

    public final Model nave;
    public final Model inimigo;
    public final Model cacador;
    public final Model asteroide;
    public final Model rocha;
    public final Model plataforma;
    public final Model solo;
    public final Model grade;
    public final Model borda;
    private final Map<TipoPassageiro, Model> passageiros = new EnumMap<>(TipoPassageiro.class);

    public Modelos3D(Limites limites) {
        nave = guardar(criarNave());
        inimigo = guardar(criarInimigo(new Color(0.9f, 0.18f, 0.2f, 1f), new Color(0.25f, 0.05f, 0.08f, 1f)));
        cacador = guardar(criarInimigo(new Color(0.72f, 0.2f, 0.95f, 1f), new Color(0.35f, 0.02f, 0.45f, 1f)));
        asteroide = guardar(construtor.createSphere(0.7f, 0.62f, 0.7f, 7, 5, fosco(new Color(0.42f, 0.38f, 0.36f, 1f)), ATRIBUTOS));
        rocha = guardar(construtor.createSphere(0.5f, 0.3f, 0.5f, 6, 4, fosco(new Color(0.33f, 0.15f, 0.1f, 1f)), ATRIBUTOS));
        plataforma = guardar(criarPlataforma());
        passageiros.put(TipoPassageiro.PROFESSOR, guardar(criarPassageiro(new Color(0.25f, 0.45f, 0.95f, 1f))));
        passageiros.put(TipoPassageiro.ENGENHEIRO, guardar(criarPassageiro(new Color(1f, 0.55f, 0.1f, 1f))));
        passageiros.put(TipoPassageiro.ASTRONAUTA, guardar(criarPassageiro(new Color(0.92f, 0.94f, 0.98f, 1f))));
        solo = guardar(criarSolo(limites));
        grade = guardar(criarGrade(limites));
        borda = guardar(criarBorda(limites));
    }

    public Model passageiro(TipoPassageiro tipo) {
        return passageiros.get(tipo);
    }

    private Model guardar(Model modelo) {
        todos.add(modelo);
        return modelo;
    }

    private static Material fosco(Color cor) {
        return new Material(ColorAttribute.createDiffuse(cor));
    }

    private static Material brilhante(Color cor) {
        return new Material(ColorAttribute.createDiffuse(cor), ColorAttribute.createSpecular(0.6f, 0.6f, 0.6f, 1f));
    }

    /** Material que brilha sozinho (motor, olhos, letreiro): a luz da cena não o escurece. */
    private static Material luminoso(Color cor) {
        return new Material(ColorAttribute.createDiffuse(cor), ColorAttribute.createEmissive(cor));
    }

    private static Material translucido(Color cor, float opacidade) {
        return new Material(ColorAttribute.createDiffuse(cor), ColorAttribute.createEmissive(cor.r * 0.6f, cor.g * 0.6f, cor.b * 0.6f, 1f),
                new BlendingAttribute(true, opacidade));
    }

    /** Cria um nó posicionado e devolve o construtor da malha dele. */
    private MeshPartBuilder parte(String id, Material material, float x, float y, float z) {
        Node no = construtor.node();
        no.id = id;
        no.translation.set(x, y, z);
        return construtor.part(id, GL20.GL_TRIANGLES, ATRIBUTOS, material);
    }

    /** Igual a {@link #parte}, girando o nó em torno de X (cones e cilindros nascem em pé, no eixo Y). */
    private MeshPartBuilder parteDeitada(String id, Material material, float x, float y, float z, float grausEmX) {
        Node no = construtor.node();
        no.id = id;
        no.translation.set(x, y, z);
        no.rotation.set(Vector3.X, grausEmX);
        return construtor.part(id, GL20.GL_TRIANGLES, ATRIBUTOS, material);
    }

    private Model criarNave() {
        Color casco = new Color(0.9f, 0.92f, 0.96f, 1f);
        Color asa = new Color(0.85f, 0.15f, 0.18f, 1f);
        construtor.begin();
        ConeShapeBuilder.build(parteDeitada("bico", brilhante(casco), 0, 0, -0.32f, -90f), 0.34f, 0.5f, 0.34f, 14);
        CylinderShapeBuilder.build(parteDeitada("casco", brilhante(casco), 0, 0, 0.1f, -90f), 0.34f, 0.42f, 0.34f, 14);
        BoxShapeBuilder.build(parte("asas", brilhante(asa), 0, -0.03f, 0.16f), 0.95f, 0.05f, 0.3f);
        BoxShapeBuilder.build(parte("leme", brilhante(asa), 0, 0.16f, 0.24f), 0.05f, 0.26f, 0.22f);
        SphereShapeBuilder.build(parte("cabine", brilhante(new Color(0.3f, 0.75f, 1f, 1f)), 0, 0.13f, -0.08f), 0.2f, 0.16f, 0.26f, 10, 8);
        CylinderShapeBuilder.build(parteDeitada("motor", luminoso(new Color(1f, 0.6f, 0.15f, 1f)), 0, 0, 0.34f, -90f), 0.22f, 0.06f, 0.22f, 10);
        return construtor.end();
    }

    private Model criarInimigo(Color corpo, Color anel) {
        construtor.begin();
        SphereShapeBuilder.build(parte("corpo", brilhante(corpo), 0, 0, 0), 0.55f, 0.5f, 0.55f, 12, 9);
        CylinderShapeBuilder.build(parte("anel", fosco(anel), 0, -0.02f, 0), 0.95f, 0.07f, 0.95f, 16);
        SphereShapeBuilder.build(parte("olho-e", luminoso(AMARELO), -0.11f, 0.08f, 0.22f), 0.1f, 0.1f, 0.1f, 6, 5);
        SphereShapeBuilder.build(parte("olho-d", luminoso(AMARELO), 0.11f, 0.08f, 0.22f), 0.1f, 0.1f, 0.1f, 6, 5);
        return construtor.end();
    }

    /** Disco amarelo com um "L" luminoso em cima, legível pela câmera que olha para -Z. */
    private Model criarPlataforma() {
        construtor.begin();
        CylinderShapeBuilder.build(parte("base", brilhante(AMARELO), 0, 0.04f, 0), 0.92f, 0.08f, 0.92f, 24);
        CylinderShapeBuilder.build(parte("centro", fosco(new Color(0.12f, 0.1f, 0.16f, 1f)), 0, 0.06f, 0), 0.7f, 0.08f, 0.7f, 24);
        BoxShapeBuilder.build(parte("l-haste", luminoso(AMARELO), -0.08f, 0.105f, -0.02f), 0.08f, 0.02f, 0.38f);
        BoxShapeBuilder.build(parte("l-pe", luminoso(AMARELO), 0.03f, 0.105f, 0.13f), 0.3f, 0.02f, 0.08f);
        return construtor.end();
    }

    /** Boneco (cápsula + cabeça) e um feixe de luz translúcido que marca o resgate de longe. */
    private Model criarPassageiro(Color roupa) {
        construtor.begin();
        CapsuleShapeBuilder.build(parte("corpo", brilhante(roupa), 0, 0.3f, 0), 0.13f, 0.5f, 10);
        SphereShapeBuilder.build(parte("cabeca", brilhante(new Color(0.96f, 0.8f, 0.65f, 1f)), 0, 0.66f, 0), 0.2f, 0.2f, 0.2f, 10, 8);
        CylinderShapeBuilder.build(parte("feixe", translucido(roupa, 0.16f), 0, 1.2f, 0), 0.42f, 2.4f, 0.42f, 12);
        return construtor.end();
    }

    /** Terreno de Marte: um chão escuro que vai além do mapa e a área jogável, mais clara, por cima. */
    private Model criarSolo(Limites limites) {
        float cx = (limites.minX() + limites.maxX()) / 2f;
        float cz = -(limites.minY() + limites.maxY()) / 2f;
        construtor.begin();
        BoxShapeBuilder.build(parte("fora", fosco(new Color(0.3f, 0.11f, 0.07f, 1f)), cx, -0.15f, cz),
                limites.largura() + 40f, 0.2f, limites.altura() + 40f);
        BoxShapeBuilder.build(parte("mapa", fosco(new Color(0.62f, 0.27f, 0.15f, 1f)), cx, -0.04f, cz),
                limites.largura(), 0.06f, limites.altura());
        return construtor.end();
    }

    /** Linhas entre as células, logo acima do chão. Sem normais: a cor não depende da luz. */
    private Model criarGrade(Limites limites) {
        float x0 = limites.minX() - 0.5f;
        float x1 = limites.maxX() + 0.5f;
        float z0 = -(limites.minY() - 0.5f);
        float z1 = -(limites.maxY() + 0.5f);
        float y = 0.002f;
        construtor.begin();
        MeshPartBuilder linhas = construtor.part("grade", GL20.GL_LINES, Usage.Position,
                new Material(ColorAttribute.createDiffuse(new Color(0.85f, 0.45f, 0.28f, 1f))));
        for (int i = 1; i < limites.largura(); i++) {
            linhas.line(x0 + i, y, z0, x0 + i, y, z1);
        }
        for (int j = 1; j < limites.altura(); j++) {
            linhas.line(x0, y, z0 - j, x1, y, z0 - j);
        }
        return construtor.end();
    }

    /** Campo de força translúcido no contorno do mapa: a nave não passa dele. */
    private Model criarBorda(Limites limites) {
        float x0 = limites.minX() - 0.5f;
        float x1 = limites.maxX() + 0.5f;
        float z0 = -(limites.minY() - 0.5f);
        float z1 = -(limites.maxY() + 0.5f);
        float largura = x1 - x0;
        float fundo = z0 - z1;
        float altura = 0.35f;
        float espessura = 0.06f;
        Material campo = translucido(AMARELO, 0.45f);
        construtor.begin();
        BoxShapeBuilder.build(parte("perto", campo, (x0 + x1) / 2, altura / 2, z0), largura, altura, espessura);
        BoxShapeBuilder.build(parte("longe", campo, (x0 + x1) / 2, altura / 2, z1), largura, altura, espessura);
        BoxShapeBuilder.build(parte("esquerda", campo, x0, altura / 2, (z0 + z1) / 2), espessura, altura, fundo);
        BoxShapeBuilder.build(parte("direita", campo, x1, altura / 2, (z0 + z1) / 2), espessura, altura, fundo);
        return construtor.end();
    }

    @Override
    public void dispose() {
        todos.forEach(Model::dispose);
        todos.clear();
    }
}
