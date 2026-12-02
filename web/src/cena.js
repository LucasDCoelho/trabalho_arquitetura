// Cena three.js: desenha o estado da Partida e anima a diferença entre turnos. Não decide regra nenhuma.
import * as THREE from 'three';
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js';
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js';
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js';
import { OutputPass } from 'three/addons/postprocessing/OutputPass.js';
import { CORES, CORES_RIVAIS, criarAsteroide, criarEtiqueta, criarInimigo, criarNave, criarPassageiro, criarPlataforma } from './modelos.js';
import { DIRECAO_SOL, Faiscas, criarCeu, criarGrade, criarLua, criarPoeira, criarTerreno } from './ambiente.js';
import { RAIO_DETECCAO } from './motor.js';

const ALTURA_NAVE = 0.62;
const NEBLINA = 0x5c2c1c;
const RUMO_MENU = Math.atan2(-DIRECAO_SOL.x, -DIRECAO_SOL.z) + 0.18 - Math.PI / 2 - 0.55; // de lado, com o nariz virado para a câmera
const RUMOS = { CIMA: 0, BAIXO: Math.PI, ESQUERDA: Math.PI / 2, DIREITA: -Math.PI / 2 };
// Naves na mesma célula ficam lado a lado em vez de sobrepostas.
const VAGAS_RIVAIS = [[-0.3, 0.14], [0.3, 0.14], [0, 0.4]];
const mundo = (e, y = 0) => new THREE.Vector3(e.x, y, -e.y);
const amortecer = THREE.MathUtils.damp;

function descartar(objeto) {
  objeto.traverse((o) => {
    o.geometry?.dispose();
    for (const m of [o.material].flat()) {
      m?.bumpMap?.dispose();
      m?.map?.dispose();
      m?.dispose?.();
    }
    if (o.isInstancedMesh) o.dispose();
  });
}

export class Cena {
  constructor(tela, { movel = false, menosMovimento = false } = {}) {
    this.movel = movel;
    this.menosMovimento = menosMovimento;
    this.renderer = new THREE.WebGLRenderer({ canvas: tela, powerPreference: 'high-performance' });
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping;
    this.renderer.toneMappingExposure = 1.0;
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFShadowMap;
    this.resolucao = Math.min(window.devicePixelRatio || 1, movel ? 1.5 : 2);

    this.cena = new THREE.Scene();
    this.cena.fog = new THREE.FogExp2(NEBLINA, 0.0105);
    this.camera = new THREE.PerspectiveCamera(48, 1, 0.1, 900);
    this.alvo = new THREE.Vector3();
    this.olhar = new THREE.Vector3();
    this.camera.position.set(3, 1.3, 4.5);

    this.ceu = criarCeu();
    this.cena.add(this.ceu, criarLua());

    const pmrem = new THREE.PMREMGenerator(this.renderer);
    const soCeu = new THREE.Scene();
    soCeu.add(criarCeu());
    this.cena.environment = pmrem.fromScene(soCeu, 0.02, 1, 900).texture;
    this.cena.environmentIntensity = 0.75;
    pmrem.dispose();

    this.cena.add(new THREE.HemisphereLight(0xd9c2c8, 0x7a3a22, 0.7));
    this.sol = new THREE.DirectionalLight(0xdcecff, 2.7);
    this.sol.castShadow = true;
    this.sol.shadow.mapSize.setScalar(movel ? 1024 : 2048);
    this.sol.shadow.bias = -0.0006;
    this.sol.shadow.normalBias = 0.03;
    const contraluz = new THREE.DirectionalLight(0xffa36b, 1.1);
    contraluz.position.set(6, 7, 9);
    this.cena.add(this.sol, this.sol.target, contraluz);

    this.poeira = criarPoeira(movel ? 260 : 600);
    this.faiscas = new Faiscas();
    this.cena.add(this.poeira, this.faiscas.objeto);

    this.nave = criarNave();
    this.cena.add(this.nave);

    const alvoHdr = new THREE.WebGLRenderTarget(1, 1, { type: THREE.HalfFloatType, samples: movel ? 2 : 4 });
    this.composer = new EffectComposer(this.renderer, alvoHdr);
    this.composer.addPass(new RenderPass(this.cena, this.camera));
    this.bloom = new UnrealBloomPass(new THREE.Vector2(1, 1), 0.32, 0.5, 1.0);
    this.composer.addPass(this.bloom);
    this.composer.addPass(new OutputPass());

    this.vistas = new Map();
    this.rivais = new Map();
    this.saindo = [];
    this.partida = null;
    this.modo = 'menu';
    this.panoramica = false;
    this.tremor = 0;
    this.piscar = 0;
    this.rumo = 0;
    this.velNave = new THREE.Vector3();
    this.tempo = 0;
    this.lentos = 0;
    this.quadros = 0;
    this.somaDt = 0;

    this.montarTabuleiro(5);
    this.ajustarTamanho();
    window.addEventListener('resize', () => this.ajustarTamanho());
    this.ultimo = performance.now();
    this.renderer.setAnimationLoop((agora) => this.quadro(agora));
  }

  ajustarTamanho() {
    const l = window.innerWidth, a = window.innerHeight;
    this.renderer.setPixelRatio(this.resolucao);
    this.renderer.setSize(l, a, false);
    this.composer.setPixelRatio(this.resolucao);
    this.composer.setSize(l, a);
    this.camera.aspect = l / a;
    this.camera.fov = l < a ? 60 : 48;
    this.camera.updateProjectionMatrix();
    const escala = (a * this.resolucao) / 900;
    this.poeira.material.uniforms.escala.value = escala;
    this.faiscas.objeto.material.uniforms.escala.value = escala;
  }

  montarTabuleiro(raio) {
    if (this.raio === raio) return;
    for (const o of [this.terreno, this.grade, this.plataforma]) {
      if (o) {
        this.cena.remove(o);
        descartar(o);
      }
    }
    this.raio = raio;
    this.terreno = criarTerreno(raio, this.movel ? 150 : 220);
    this.grade = criarGrade(raio);
    this.plataforma = criarPlataforma();
    this.cena.add(this.terreno, this.grade, this.plataforma);
    const c = this.sol.shadow.camera;
    c.left = c.bottom = -(raio + 4);
    c.right = c.top = raio + 4;
    c.near = 1;
    c.far = 90;
    c.updateProjectionMatrix();
    this.sol.position.copy(DIRECAO_SOL).multiplyScalar(40);
    this.sol.position.y = 17; // um pouco mais alto que o disco: sombras longas, mas legíveis
  }

  limparEntidades() {
    for (const v of [...this.vistas.values(), ...this.rivais.values(), ...this.saindo.map((s) => s.objeto)]) {
      this.cena.remove(v);
      descartar(v);
    }
    this.vistas.clear();
    this.rivais.clear();
    this.saindo = [];
  }

  mostrarMenu() {
    this.modo = 'menu';
    this.partida = null;
    this.limparEntidades();
    this.nave.visible = true;
    this.nave.rotation.set(0, RUMO_MENU, 0);
    this.nave.position.set(0, ALTURA_NAVE, 0);
    this.rumo = RUMO_MENU;
  }

  iniciar(partida) {
    this.limparEntidades();
    this.montarTabuleiro(partida.missao.raio);
    this.partida = partida;
    this.modo = 'partida';
    this.panoramica = false;
    this.rumo = 0;
    this.piscar = this.tremor = 0;
    this.nave.visible = true;
    this.nave.rotation.set(0, 0, 0);
    this.nave.position.copy(mundo(partida.missao.nave, ALTURA_NAVE));
    const { passageiros, asteroides, inimigos } = partida.missao;
    passageiros.forEach((p) => this.adicionar(p, criarPassageiro(p.tipo), 'passageiro'));
    asteroides.forEach((a, i) => this.adicionar(a, criarAsteroide(i * 3.3 + a.x), 'asteroide'));
    inimigos.forEach((i) => this.adicionar(i, criarInimigo(), 'inimigo'));
    partida.naves?.filter((n) => n !== partida.minha).forEach((n, i) => this.adicionarRival(n, i));
  }

  adicionarRival(nave, i) {
    const vista = criarNave(CORES_RIVAIS[i]);
    vista.scale.setScalar(0.82);
    vista.userData.corpo.remove(vista.userData.luzMotor); // uma luz por nave pesaria no celular
    const etiqueta = criarEtiqueta(nave.nome, CORES_RIVAIS[i]);
    etiqueta.position.y = 0.72;
    vista.add(etiqueta);
    const [dx, dz] = VAGAS_RIVAIS[i];
    Object.assign(vista.userData, { vaga: new THREE.Vector3(dx, ALTURA_NAVE, dz), rumo: 0, subida: 0, cor: CORES_RIVAIS[i] });
    vista.position.copy(mundo(nave)).add(vista.userData.vaga);
    vista.visible = nave.estado === 'EM_ANDAMENTO';
    this.rivais.set(nave, vista);
    this.cena.add(vista);
  }

  embarcar(passageiro, alvo, faiscas) {
    const vista = this.vistas.get(passageiro);
    this.vistas.delete(passageiro);
    this.saindo.push({ objeto: vista, t: 0, alvo });
    this.faiscas.estourar(faiscas, CORES[passageiro.tipo], 46, { forca: 1.8, subida: 2 });
  }

  /** Turno de outro piloto, já aplicado no motor. */
  aplicarTurnoRival(comando, { nave, eventos, embarcado }) {
    const vista = this.rivais.get(nave);
    if (comando in RUMOS) vista.userData.rumo = RUMOS[comando];
    const aqui = mundo(nave).add(vista.userData.vaga);
    if (embarcado) this.embarcar(embarcado, vista.position, aqui);
    if (eventos.includes('COLISAO')) this.faiscas.estourar(aqui, CORES.inimigo, 60, { forca: 3 });
    if (eventos.includes('NAVE_DESTRUIDA')) {
      this.faiscas.estourar(aqui, 0xffa042, 140, { forca: 4, subida: 2, duracao: 1.6 });
    }
    if (nave.estado === 'VITORIA') vista.userData.subida = 0.01;
    else if (nave.estado !== 'EM_ANDAMENTO') vista.visible = false;
  }

  animarRivais(dt) {
    for (const [nave, vista] of this.rivais) {
      if (!vista.visible) continue;
      const d = vista.userData;
      const destino = mundo(nave).add(d.vaga);
      vista.position.x = amortecer(vista.position.x, destino.x, 11, dt);
      vista.position.z = amortecer(vista.position.z, destino.z, 11, dt);
      if (d.subida > 0) {
        d.subida += dt * 3.2;
        vista.position.y += d.subida * dt;
        if (vista.position.y > 20) vista.visible = false;
      } else if (!this.menosMovimento) {
        vista.position.y = ALTURA_NAVE + Math.sin(this.tempo * 1.9 + d.vaga.x * 9) * 0.035;
      }
      const dif = Math.atan2(Math.sin(d.rumo - vista.rotation.y), Math.cos(d.rumo - vista.rotation.y));
      vista.rotation.y += dif * (1 - Math.exp(-10 * dt));
    }
  }

  adicionar(entidade, vista, tipo) {
    vista.position.copy(mundo(entidade));
    vista.userData.tipo = tipo;
    vista.userData.fase = Math.random() * 6;
    this.vistas.set(entidade, vista);
    this.cena.add(vista);
  }

  /** Reage ao turno já aplicado no motor; as posições novas são alcançadas na animação. */
  aplicarTurno(comando, { eventos, embarcado }) {
    if (comando in RUMOS) this.rumo = RUMOS[comando];
    const aqui = mundo(this.partida.missao.nave, ALTURA_NAVE);
    if (embarcado) this.embarcar(embarcado, this.nave.position, aqui);
    if (eventos.includes('NAVE_BLOQUEADA_NA_BORDA')) this.tremor = 0.12;
    if (eventos.includes('COLISAO')) {
      this.tremor = 0.5;
      this.piscar = 1.1;
      this.faiscas.estourar(aqui, CORES.inimigo, 80, { forca: 3.4 });
    }
    if (eventos.includes('NAVE_DESTRUIDA')) {
      this.tremor = 0.9;
      this.piscar = 0;
      this.nave.visible = false;
      this.faiscas.estourar(aqui, 0xffa042, 200, { forca: 5, subida: 2.5, duracao: 1.8 });
      this.faiscas.estourar(aqui, 0x9bdcff, 80, { forca: 3, duracao: 1.4 });
      this.modo = 'fim';
    }
    if (eventos.includes('SEM_COMBUSTIVEL')) this.modo = 'queda';
    if (eventos.includes('MISSAO_CUMPRIDA')) {
      this.modo = 'decolagem';
      this.inicioDecolagem = this.tempo;
      this.faiscas.estourar(mundo({ x: 0, y: 0 }, 0.1), 0xffd9b0, 140, { forca: 3, subida: 0.8, duracao: 1.6 });
    }
  }

  alternarCamera() {
    this.panoramica = !this.panoramica;
    return this.panoramica;
  }

  quadro(agora) {
    const dtReal = Math.min((agora - this.ultimo) / 1000, 1);
    this.ultimo = agora;
    const dt = Math.min(dtReal, 0.05);
    this.tempo += dt;
    this.animarNave(dt);
    this.animarEntidades(dt);
    this.animarRivais(dt);
    this.animarCamera(dt);
    this.faiscas.atualizar(dt);
    this.poeira.material.uniforms.tempo.value = this.menosMovimento ? 0 : this.tempo;
    this.grade.material.uniforms.tempo.value = this.menosMovimento ? 0 : this.tempo;
    this.grade.material.uniforms.nave.value.set(this.nave.position.x, this.nave.position.z);
    this.grade.visible = this.modo !== 'menu';
    this.plataforma.userData.luzes.forEach((l, i) => {
      l.material.emissiveIntensity = this.menosMovimento ? 2.5 : 1 + 3 * Math.max(0, Math.sin(this.tempo * 3 - i * 0.8));
    });
    this.ceu.position.copy(this.camera.position);
    this.composer.render(dt);
    this.adaptarResolucao(dtReal);
  }

  animarNave(dt) {
    const { corpo, chamas, luzMotor } = this.nave.userData;
    const balanco = this.menosMovimento ? 0 : Math.sin(this.tempo * 1.9) * 0.035;
    let potencia = 0.45;
    if (this.partida && this.modo === 'partida') {
      const destino = mundo(this.partida.missao.nave, ALTURA_NAVE);
      const antes = this.nave.position.clone();
      this.nave.position.x = amortecer(this.nave.position.x, destino.x, 11, dt);
      this.nave.position.z = amortecer(this.nave.position.z, destino.z, 11, dt);
      this.nave.position.y = amortecer(this.nave.position.y, ALTURA_NAVE + balanco, 8, dt);
      this.velNave.copy(this.nave.position).sub(antes).divideScalar(Math.max(dt, 0.001));
      potencia += Math.min(this.velNave.length() * 0.22, 1.2);
      corpo.rotation.x = amortecer(corpo.rotation.x, -Math.min(this.velNave.length() * 0.06, 0.35), 8, dt);
    } else if (this.modo === 'menu') {
      this.nave.position.y = ALTURA_NAVE + 0.1 + balanco * 1.4;
    } else if (this.modo === 'queda') {
      this.nave.position.y = amortecer(this.nave.position.y, 0.2, 1.6, dt);
      corpo.rotation.z = amortecer(corpo.rotation.z, 0.4, 1.5, dt);
      potencia = Math.random() < 0.2 ? 0.3 : 0;
    } else if (this.modo === 'decolagem') {
      const t = this.tempo - this.inicioDecolagem;
      this.nave.position.x = amortecer(this.nave.position.x, 0, 6, dt);
      this.nave.position.z = amortecer(this.nave.position.z, 0, 6, dt);
      if (t > 0.5) {
        this.nave.position.y += dt * (0.4 + (t - 0.5) * 3.2);
        corpo.rotation.x = amortecer(corpo.rotation.x, 1.35, 2.2, dt);
      }
      potencia = 2.4;
      if (t < 2 && Math.random() < 0.5) {
        this.faiscas.estourar(this.nave.position.clone().setY(this.nave.position.y - 0.4), 0x9bdcff, 4, { forca: 1, subida: -2, duracao: 0.7 });
      }
    }
    if (this.modo === 'partida' || this.modo === 'menu') corpo.rotation.z = amortecer(corpo.rotation.z, 0, 6, dt);
    // Gira sempre pelo caminho mais curto.
    const dif = Math.atan2(Math.sin(this.rumo - this.nave.rotation.y), Math.cos(this.rumo - this.nave.rotation.y));
    this.nave.rotation.y += dif * (1 - Math.exp(-10 * dt));
    if (this.modo === 'partida') corpo.rotation.z = amortecer(corpo.rotation.z, THREE.MathUtils.clamp(dif * 0.5, -0.5, 0.5), 10, dt);
    for (const c of chamas) {
      c.scale.set(1, (0.6 + potencia) * (this.menosMovimento ? 1 : 0.85 + Math.random() * 0.3), 1);
      c.visible = potencia > 0.05;
    }
    luzMotor.intensity = 0.4 + potencia * 1.6;
    if (this.piscar > 0) {
      this.piscar -= dt;
      this.nave.visible = this.piscar <= 0 || this.menosMovimento || Math.floor(this.piscar * 14) % 2 === 0;
    }
  }

  animarEntidades(dt) {
    const t = this.menosMovimento ? 0 : this.tempo;
    const naveCelula = this.partida?.missao.nave;
    for (const [e, v] of this.vistas) {
      const d = v.userData;
      const destino = mundo(e);
      v.position.x = amortecer(v.position.x, destino.x, 8, dt);
      v.position.z = amortecer(v.position.z, destino.z, 8, dt);
      if (d.tipo === 'passageiro') {
        d.pessoa.position.y = Math.abs(Math.sin(t * 2.2 + d.fase)) * 0.05;
        d.pessoa.rotation.y = Math.atan2(this.camera.position.x - v.position.x, this.camera.position.z - v.position.z);
        d.feixe.material.uniforms.forca.value = 0.36 + 0.1 * Math.sin(t * 2 + d.fase);
        d.aro.scale.setScalar(1 + 0.06 * Math.sin(t * 2 + d.fase));
      } else if (d.tipo === 'asteroide') {
        d.rocha.rotation.y = d.nucleo.rotation.y = t * 0.3 + d.fase;
      } else {
        const cacando = this.partida.dificuldade.cacam
          && Math.abs(e.x - naveCelula.x) + Math.abs(e.y - naveCelula.y) <= RAIO_DETECCAO;
        d.corpo.position.y = 0.55 + Math.sin(t * 2.6 + d.fase) * 0.05;
        d.corpo.rotation.y = Math.atan2(this.nave.position.x - v.position.x, this.nave.position.z - v.position.z);
        d.aneis[0].rotation.z = t * (cacando ? 6 : 1.4);
        d.aneis[1].rotation.x = t * (cacando ? 4 : 0.9);
        d.olho.material.emissiveIntensity = amortecer(d.olho.material.emissiveIntensity, cacando ? 6 : 2.4, 5, dt);
        d.mancha.material.opacity = amortecer(d.mancha.material.opacity, cacando ? 0.6 : 0.25, 5, dt);
      }
    }
    this.saindo = this.saindo.filter((s) => {
      s.t += dt * 1.8;
      s.objeto.position.x = amortecer(s.objeto.position.x, s.alvo.x, 6, dt);
      s.objeto.position.z = amortecer(s.objeto.position.z, s.alvo.z, 6, dt);
      s.objeto.position.y = s.t * 0.6;
      s.objeto.scale.setScalar(Math.max(0.001, 1 - s.t));
      if (s.t < 1) return true;
      this.cena.remove(s.objeto);
      descartar(s.objeto);
      return false;
    });
  }

  animarCamera(dt) {
    const n = this.nave.position;
    const retrato = this.camera.aspect < 1;
    const destino = this.alvo;
    const mira = new THREE.Vector3();
    let suavidade = 3.2;
    if (this.modo === 'menu') {
      // Contra o sol: a nave fica em silhueta sobre o halo azul.
      const giro = this.menosMovimento ? 0 : Math.sin(this.tempo * 0.12) * 0.16;
      const a = Math.atan2(-DIRECAO_SOL.x, -DIRECAO_SOL.z) + 0.18 + giro;
      const d = retrato ? 6.2 : 3.5;
      destino.set(Math.sin(a) * d, retrato ? 1.0 : 0.78, Math.cos(a) * d);
      // Desloca a mira para a nave ficar à direita do texto (ou acima dele, no celular).
      mira.set(retrato ? 0 : -Math.cos(a) * 0.95, retrato ? -1.35 : 0.95, retrato ? 0 : Math.sin(a) * 0.95);
      suavidade = 2;
    } else if (this.modo === 'decolagem') {
      const t = this.tempo - this.inicioDecolagem;
      destino.set(4.2, 1.1 + Math.min(t * 0.2, 1), 5.2);
      // Acompanha a subida e depois volta ao pôr do sol, atrás do resultado.
      mira.set(0, t < 2.6 ? Math.min(n.y, 6) : 1.6, 0);
      suavidade = 1.8;
    } else if (this.panoramica) {
      const h = (this.raio * 2 + 3) * (retrato ? 1.5 / Math.max(this.camera.aspect, 0.45) * 0.62 : 1.06);
      destino.set(0, h, h * 0.42);
      mira.set(0, 0, 0.4);
    } else {
      destino.set(n.x * 0.85, retrato ? 5.8 : 3.7, n.z + (retrato ? 6.6 : 6.2));
      mira.set(n.x * 0.95, retrato ? 0.2 : 0.55, n.z - (retrato ? 2.2 : 3.2));
    }
    if (this.menosMovimento && this.modo === 'menu') suavidade = 1000;
    for (const eixo of ['x', 'y', 'z']) {
      this.camera.position[eixo] = amortecer(this.camera.position[eixo], destino[eixo], suavidade, dt);
      this.olhar[eixo] = amortecer(this.olhar[eixo], mira[eixo], suavidade * 1.4, dt);
    }
    this.camera.lookAt(this.olhar);
    if (this.tremor > 0.005) {
      this.tremor *= Math.exp(-4.5 * dt);
      if (!this.menosMovimento) {
        this.camera.position.x += (Math.random() - 0.5) * this.tremor * 0.5;
        this.camera.position.y += (Math.random() - 0.5) * this.tremor * 0.5;
      }
    }
  }

  /** Se o aparelho não acompanha, baixa a resolução aos poucos (nunca abaixo de 0,75). */
  adaptarResolucao(dt) {
    if (document.hidden || dt > 0.5) return;
    this.somaDt += dt;
    this.quadros++;
    if (this.somaDt < 1.5) return;
    const fps = this.quadros / this.somaDt;
    this.somaDt = this.quadros = 0;
    this.lentos = fps < 38 ? this.lentos + 1 : 0;
    if (this.lentos >= 2 && this.resolucao > 0.75) {
      this.lentos = 0;
      this.resolucao = Math.max(0.75, this.resolucao - 0.25);
      this.ajustarTamanho();
    }
  }
}
