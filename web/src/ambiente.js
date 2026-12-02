// Marte ao redor do tabuleiro: céu com o pôr do sol azul, terreno, pedras e poeira.
import * as THREE from 'three';
import { geometriaRocha } from './modelos.js';

export const DIRECAO_SOL = new THREE.Vector3(-0.5, 0.17, -0.85).normalize();

function sorteioComSemente(semente) {
  let s = semente >>> 0;
  return () => {
    s = (s + 0x6d2b79f5) >>> 0;
    let t = Math.imul(s ^ (s >>> 15), 1 | s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const hash = (x, y) => {
  const s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453;
  return s - Math.floor(s);
};

function ruido(x, y) {
  const ix = Math.floor(x), iy = Math.floor(y);
  const fx = x - ix, fy = y - iy;
  const u = fx * fx * (3 - 2 * fx), v = fy * fy * (3 - 2 * fy);
  return THREE.MathUtils.lerp(
    THREE.MathUtils.lerp(hash(ix, iy), hash(ix + 1, iy), u),
    THREE.MathUtils.lerp(hash(ix, iy + 1), hash(ix + 1, iy + 1), u), v);
}

function fbm(x, y, oitavas = 5) {
  let soma = 0, amplitude = 0.5;
  for (let i = 0; i < oitavas; i++) {
    soma += ruido(x, y) * amplitude;
    x = x * 2.03 + 17; y = y * 2.03 + 9;
    amplitude *= 0.5;
  }
  return soma;
}

export function criarCeu() {
  return new THREE.Mesh(new THREE.SphereGeometry(400, 48, 32), new THREE.ShaderMaterial({
    uniforms: { sol: { value: DIRECAO_SOL } },
    side: THREE.BackSide,
    depthWrite: false,
    fog: false,
    vertexShader: `
      varying vec3 vDir;
      void main() { vDir = normalize(position); gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }`,
    fragmentShader: `
      varying vec3 vDir;
      uniform vec3 sol;
      float h(vec3 p) { return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453); }
      void main() {
        vec3 d = normalize(vDir);
        float alt = clamp(d.y, -0.1, 1.0);
        vec3 horizonte = vec3(0.36, 0.155, 0.08);
        vec3 meio = vec3(0.12, 0.047, 0.04);
        vec3 zenite = vec3(0.022, 0.014, 0.03);
        vec3 cor = mix(horizonte, meio, smoothstep(0.0, 0.28, alt));
        cor = mix(cor, zenite, smoothstep(0.18, 0.8, alt));
        float c = max(dot(d, sol), 0.0);
        // A poeira fina de Marte espalha a luz azul para a frente: o halo do sol é azul.
        cor = mix(cor, vec3(0.13, 0.27, 0.46), pow(c, 14.0) * 0.85);
        cor += vec3(0.16, 0.36, 0.62) * pow(c, 90.0) * 0.7;
        cor += vec3(0.95, 0.98, 1.0) * smoothstep(0.9991, 0.9995, c) * 3.5;
        vec3 celula = floor(d * 170.0);
        float ponto = smoothstep(0.42, 0.05, length(fract(d * 170.0) - 0.5));
        float estrela = ponto * step(0.9972, h(celula)) * smoothstep(0.25, 0.7, alt);
        cor += estrela * (0.25 + 0.6 * h(celula + 3.0)) * (1.0 - pow(c, 3.0));
        gl_FragColor = vec4(cor, 1.0);
      }`,
  }));
}

export function criarLua() {
  const lua = new THREE.Mesh(geometriaRocha(7, 4, 2.4, 0.22),
    new THREE.MeshStandardMaterial({ color: 0xa58a7a, roughness: 1, fog: false }));
  lua.position.set(120, 150, -250);
  return lua;
}

function alturaTerreno(x, z, raio) {
  const borda = Math.max(Math.abs(x), Math.abs(z)) - (raio + 0.5);
  const longe = THREE.MathUtils.smoothstep(borda, 0.4, 9);
  const distancia = Math.hypot(x, z);
  const dunas = (fbm(x * 0.12 + 40, z * 0.12 + 12) - 0.45) * 2.6;
  const serra = Math.pow(fbm(x * 0.022 + 5, z * 0.022 + 60), 2) * 46 * THREE.MathUtils.smoothstep(distancia, 34, 95);
  // Vale aberto na direção do sol, para ele aparecer sobre o horizonte.
  const rumo = distancia > 0 ? (x * DIRECAO_SOL.x + z * DIRECAO_SOL.z) / distancia / Math.hypot(DIRECAO_SOL.x, DIRECAO_SOL.z) : 0;
  const vale = 1 - 0.85 * THREE.MathUtils.smoothstep(rumo, 0.75, 0.98);
  let cratera = 0;
  for (const [cx, cz, r] of [[17, -13, 5], [-19, 9, 6.5], [13, 20, 4.5], [-9, -24, 5.5], [28, 5, 7]]) {
    const d = Math.hypot(x - cx, z - cz) / r;
    if (d < 1.6) cratera += d < 1 ? (d * d - 1) * r * 0.22 + 0.5 : 0.5 * (1 - (d - 1) / 0.6);
  }
  return (dunas + serra * vale + cratera) * longe - 0.02;
}

function texturaSolo() {
  const n = 256;
  const tela = document.createElement('canvas');
  tela.width = tela.height = n;
  const ctx = tela.getContext('2d');
  const img = ctx.createImageData(n, n);
  const sorteio = sorteioComSemente(7);
  for (let i = 0; i < n * n; i++) {
    const g = 118 + sorteio() * 60 + (sorteio() > 0.985 ? -70 : 0);
    img.data.set([g, g, g, 255], i * 4);
  }
  ctx.putImageData(img, 0, 0);
  const t = new THREE.CanvasTexture(tela);
  t.wrapS = t.wrapT = THREE.RepeatWrapping;
  t.repeat.set(70, 70);
  t.anisotropy = 4;
  return t;
}

export function criarTerreno(raio, segmentos) {
  const tamanho = 300;
  const g = new THREE.PlaneGeometry(tamanho, tamanho, segmentos, segmentos);
  g.rotateX(-Math.PI / 2);
  const p = g.attributes.position;
  const cores = new Float32Array(p.count * 3);
  const claro = new THREE.Color(0xc6764a), escuro = new THREE.Color(0x7d4029), areia = new THREE.Color(0xdda06c);
  const cor = new THREE.Color();
  const meio = tamanho / 2;
  for (let i = 0; i < p.count; i++) {
    // Concentra os vértices no centro, onde a câmera está.
    const x = Math.sign(p.getX(i)) * Math.pow(Math.abs(p.getX(i)) / meio, 1.7) * meio;
    const z = Math.sign(p.getZ(i)) * Math.pow(Math.abs(p.getZ(i)) / meio, 1.7) * meio;
    const y = alturaTerreno(x, z, raio);
    p.setXYZ(i, x, y, z);
    cor.copy(escuro).lerp(claro, THREE.MathUtils.smoothstep(fbm(x * 0.25, z * 0.25), 0.25, 0.65));
    cor.lerp(areia, THREE.MathUtils.smoothstep(fbm(x * 0.07 + 90, z * 0.07), 0.45, 0.75) * 0.6);
    cor.toArray(cores, i * 3);
  }
  g.setAttribute('color', new THREE.BufferAttribute(cores, 3));
  g.computeVertexNormals();
  const textura = texturaSolo();
  const terreno = new THREE.Mesh(g, new THREE.MeshStandardMaterial({
    vertexColors: true, roughness: 1, bumpMap: textura, bumpScale: 1.2,
  }));
  terreno.receiveShadow = true;

  const sorteio = sorteioComSemente(42);
  const total = 420;
  const pedras = new THREE.InstancedMesh(geometriaRocha(0.5, 1, 1.3, 0.5),
    new THREE.MeshStandardMaterial({ color: 0x7a4029, roughness: 1, flatShading: true }), total);
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), pos = new THREE.Vector3(), esc = new THREE.Vector3();
  for (let i = 0; i < total; i++) {
    let x, z;
    do {
      const a = sorteio() * Math.PI * 2, d = raio + 1 + Math.pow(sorteio(), 1.6) * 55;
      x = Math.cos(a) * d; z = Math.sin(a) * d;
    } while (Math.max(Math.abs(x), Math.abs(z)) < raio + 1.1);
    const s = 0.12 + Math.pow(sorteio(), 4) * Math.min(1.9, 0.5 + (Math.hypot(x, z) - raio) * 0.09);
    q.setFromEuler(new THREE.Euler(sorteio() * 6, sorteio() * 6, sorteio() * 6));
    m.compose(pos.set(x, alturaTerreno(x, z, raio) + s * 0.1, z), q, esc.set(s, s * (0.6 + sorteio() * 0.5), s));
    pedras.setMatrixAt(i, m);
  }
  pedras.castShadow = pedras.receiveShadow = true;
  const grupo = new THREE.Group();
  grupo.add(terreno, pedras);
  return grupo;
}

/** Grade das células: linhas finas, borda acesa e a célula da nave destacada. */
export function criarGrade(raio) {
  const lado = 2 * raio + 1;
  const malha = new THREE.Mesh(new THREE.PlaneGeometry(lado + 1, lado + 1), new THREE.ShaderMaterial({
    uniforms: { meio: { value: lado / 2 }, nave: { value: new THREE.Vector2() }, tempo: { value: 0 } },
    transparent: true,
    depthWrite: false,
    polygonOffset: true,
    polygonOffsetFactor: -2,
    vertexShader: `
      varying vec2 vP;
      void main() { vP = vec2(position.x, -position.y); gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }`,
    fragmentShader: `
      varying vec2 vP;
      uniform float meio; uniform vec2 nave; uniform float tempo;
      void main() {
        vec2 q = vP + meio;
        vec2 d = abs(fract(q - 0.5) - 0.5);
        vec2 w = fwidth(q);
        vec2 l = 1.0 - smoothstep(w * 0.6, w * 1.6, d);
        float linha = max(l.x, l.y) * 0.15;
        float fora = max(abs(vP.x), abs(vP.y)) - meio;
        float dentro = step(fora, 0.0);
        float borda = exp(-abs(fora) * 34.0) + exp(-abs(fora) * 7.0) * 0.25;
        vec2 c = abs(vP - nave);
        float quadro = max(c.x, c.y);
        float alvo = (1.0 - smoothstep(0.43, 0.46, quadro)) * 0.13
                   + smoothstep(0.40, 0.43, quadro) * (1.0 - smoothstep(0.46, 0.485, quadro)) * 0.55;
        vec3 azul = vec3(0.62, 0.85, 1.0);
        float a = linha * dentro + borda * (0.75 + 0.15 * sin(tempo * 1.6)) + alvo;
        gl_FragColor = vec4(mix(vec3(1.0, 0.86, 0.72), azul, clamp(borda + alvo * 3.0, 0.0, 1.0)), clamp(a, 0.0, 1.0));
      }`,
  }));
  malha.rotation.x = -Math.PI / 2;
  malha.position.y = 0.012;
  return malha;
}

export function criarPoeira(total) {
  const sorteio = sorteioComSemente(99);
  const pos = new Float32Array(total * 3), fase = new Float32Array(total);
  for (let i = 0; i < total; i++) {
    pos.set([(sorteio() - 0.5) * 44, sorteio() * 9, (sorteio() - 0.5) * 44], i * 3);
    fase[i] = sorteio();
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.BufferAttribute(pos, 3));
  g.setAttribute('fase', new THREE.BufferAttribute(fase, 1));
  const pontos = new THREE.Points(g, new THREE.ShaderMaterial({
    uniforms: { tempo: { value: 0 }, escala: { value: 1 } },
    transparent: true, depthWrite: false, blending: THREE.AdditiveBlending,
    vertexShader: `
      attribute float fase; uniform float tempo, escala; varying float vA;
      void main() {
        vec3 p = position;
        p.x = mod(p.x + tempo * (0.5 + fase) + 22.0, 44.0) - 22.0;
        p.y += sin(tempo * 0.4 + fase * 40.0) * 0.4;
        p.z += sin(tempo * 0.23 + fase * 17.0) * 0.8;
        vec4 mv = modelViewMatrix * vec4(p, 1.0);
        vA = (0.10 + 0.25 * fase) * smoothstep(1.0, 4.0, -mv.z) * smoothstep(30.0, 14.0, -mv.z);
        gl_PointSize = (9.0 + fase * 22.0) * escala / -mv.z;
        gl_Position = projectionMatrix * mv;
      }`,
    fragmentShader: `
      varying float vA;
      void main() { float d = length(gl_PointCoord - 0.5); gl_FragColor = vec4(1.0, 0.72, 0.48, smoothstep(0.5, 0.0, d) * vA); }`,
  }));
  pontos.frustumCulled = false;
  return pontos;
}

/** Faíscas reaproveitáveis: embarque, colisão, explosão. */
export class Faiscas {
  constructor(total = 360) {
    this.total = total;
    this.proxima = 0;
    this.vel = new Float32Array(total * 3);
    this.vida = new Float32Array(total);
    this.duracao = new Float32Array(total).fill(1);
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(total * 3), 3));
    g.setAttribute('color', new THREE.BufferAttribute(new Float32Array(total * 3), 3));
    g.setAttribute('intensidade', new THREE.BufferAttribute(new Float32Array(total), 1));
    this.objeto = new THREE.Points(g, new THREE.ShaderMaterial({
      uniforms: { escala: { value: 1 } },
      transparent: true, depthWrite: false, blending: THREE.AdditiveBlending,
      vertexShader: `
        attribute vec3 color; attribute float intensidade; uniform float escala; varying vec3 vC; varying float vI;
        void main() { vC = color; vI = intensidade; vec4 mv = modelViewMatrix * vec4(position, 1.0);
          gl_PointSize = 70.0 * intensidade * escala / -mv.z; gl_Position = projectionMatrix * mv; }`,
      fragmentShader: `
        varying vec3 vC; varying float vI;
        void main() { float d = length(gl_PointCoord - 0.5); gl_FragColor = vec4(vC * 1.8, smoothstep(0.5, 0.0, d) * vI); }`,
    }));
    this.objeto.frustumCulled = false;
  }

  estourar(origem, cor, quantidade, { forca = 2.5, subida = 1.5, duracao = 0.9 } = {}) {
    const g = this.objeto.geometry;
    const c = new THREE.Color(cor);
    for (let n = 0; n < quantidade; n++) {
      const i = this.proxima;
      this.proxima = (i + 1) % this.total;
      const a = Math.random() * Math.PI * 2, e = Math.random() * 2 - 1, r = Math.sqrt(1 - e * e);
      const f = forca * (0.3 + Math.random() * 0.7);
      this.vel.set([Math.cos(a) * r * f, e * f + subida, Math.sin(a) * r * f], i * 3);
      this.vida[i] = this.duracao[i] = duracao * (0.5 + Math.random() * 0.5);
      g.attributes.position.setXYZ(i, origem.x, origem.y, origem.z);
      g.attributes.color.setXYZ(i, c.r, c.g, c.b);
    }
    g.attributes.color.needsUpdate = true;
  }

  atualizar(dt) {
    const { position, intensidade } = this.objeto.geometry.attributes;
    for (let i = 0; i < this.total; i++) {
      if (this.vida[i] <= 0) {
        intensidade.setX(i, 0);
        continue;
      }
      this.vida[i] -= dt;
      this.vel[i * 3 + 1] -= 3.7 * dt; // gravidade de Marte
      position.setXYZ(i,
        position.getX(i) + this.vel[i * 3] * dt,
        Math.max(0.02, position.getY(i) + this.vel[i * 3 + 1] * dt),
        position.getZ(i) + this.vel[i * 3 + 2] * dt);
      intensidade.setX(i, Math.max(0, this.vida[i] / this.duracao[i]));
    }
    position.needsUpdate = intensidade.needsUpdate = true;
  }
}
