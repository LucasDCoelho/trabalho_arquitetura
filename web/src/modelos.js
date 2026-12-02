// Modelos 3D feitos em código (sem arquivos externos). Cada função devolve um Group pronto para a cena.
import * as THREE from 'three';

export const CORES = {
  PROFESSOR: 0x86d0ff,
  ENGENHEIRO: 0xffc94d,
  inimigo: 0xff2f62,
  asteroide: 0xff8a3c,
  plataforma: 0xbfe6ff,
};

const padrao = (cor, rugosidade = 0.6, metal = 0.1) =>
  new THREE.MeshStandardMaterial({ color: cor, roughness: rugosidade, metalness: metal });

const brilho = (cor, intensidade) =>
  new THREE.MeshStandardMaterial({ color: 0x000000, emissive: cor, emissiveIntensity: intensidade });

const luzAditiva = (cor, opacidade) => new THREE.MeshBasicMaterial({
  color: cor, transparent: true, opacity: opacidade, blending: THREE.AdditiveBlending, depthWrite: false, side: THREE.DoubleSide,
});

function malha(geometria, material, x = 0, y = 0, z = 0) {
  const m = new THREE.Mesh(geometria, material);
  m.position.set(x, y, z);
  m.castShadow = true;
  m.receiveShadow = true;
  return m;
}

const perfil = (pontos, lados) =>
  new THREE.LatheGeometry(pontos.map(([r, y]) => new THREE.Vector2(r, y)), lados);

export const CORES_RIVAIS = [0x5fe0a0, 0xc58bff, 0xffb3ea];

/** Nome sobre a nave dos outros pilotos. */
export function criarEtiqueta(texto, cor) {
  const tela = document.createElement('canvas');
  tela.width = 512;
  tela.height = 96;
  const ctx = tela.getContext('2d');
  ctx.font = '600 60px "Saira Condensed", "Arial Narrow", sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.lineWidth = 10;
  ctx.strokeStyle = 'rgba(29,15,14,.85)';
  ctx.strokeText(texto, 256, 48, 500);
  ctx.fillStyle = `#${cor.toString(16).padStart(6, '0')}`;
  ctx.fillText(texto, 256, 48, 500);
  const mapa = new THREE.CanvasTexture(tela);
  mapa.colorSpace = THREE.SRGBColorSpace;
  const etiqueta = new THREE.Sprite(new THREE.SpriteMaterial({ map: mapa, transparent: true, depthWrite: false, fog: false }));
  etiqueta.scale.set(1.7, 0.32, 1);
  return etiqueta;
}

export function criarNave(cor = 0xe2581f) {
  const grupo = new THREE.Group();
  const corpo = new THREE.Group();
  grupo.add(corpo);

  const branco = padrao(0xf2ece2, 0.35, 0.25);
  const grafite = padrao(0x2c2a2e, 0.5, 0.6);
  const laranja = padrao(cor, 0.45, 0.2);

  // Fuselagem deitada, nariz para -Z.
  const fuselagem = malha(perfil([[0.02, -0.5], [0.15, -0.46], [0.21, -0.2], [0.2, 0.12], [0.13, 0.38], [0.04, 0.52], [0, 0.54]], 28), branco);
  fuselagem.rotation.x = -Math.PI / 2;
  corpo.add(fuselagem);

  const faixa = malha(new THREE.CylinderGeometry(0.214, 0.214, 0.07, 28, 1, true), laranja, 0, 0, 0.14);
  faixa.rotation.x = Math.PI / 2;
  corpo.add(faixa);

  const vidro = malha(new THREE.SphereGeometry(0.13, 24, 16), new THREE.MeshPhysicalMaterial({
    color: 0x15324a, roughness: 0.05, metalness: 0.2, clearcoat: 1, envMapIntensity: 2,
  }), 0, 0.1, -0.16);
  vidro.scale.set(0.85, 0.75, 1.5);
  corpo.add(vidro);

  for (const lado of [-1, 1]) {
    const forma = new THREE.Shape([
      new THREE.Vector2(0, -0.16), new THREE.Vector2(0.36, 0.14), new THREE.Vector2(0.36, 0.3), new THREE.Vector2(0, 0.26),
    ]);
    const asa = malha(new THREE.ExtrudeGeometry(forma, { depth: 0.035, bevelEnabled: true, bevelSize: 0.012, bevelThickness: 0.012, bevelSegments: 2 }), branco);
    asa.rotation.x = Math.PI / 2;
    asa.scale.x = lado;
    asa.position.set(lado * 0.14, 0, 0.06);
    asa.material = branco.clone();
    asa.material.side = THREE.DoubleSide;
    corpo.add(asa);

    const motor = malha(new THREE.CylinderGeometry(0.065, 0.085, 0.34, 18), grafite, lado * 0.4, 0.0, 0.26);
    motor.rotation.x = Math.PI / 2;
    corpo.add(motor);
    const luz = malha(new THREE.SphereGeometry(0.022, 10, 8), brilho(lado < 0 ? 0xff3344 : 0x44ff99, 4), lado * 0.5, 0.02, 0.16);
    luz.castShadow = false;
    corpo.add(luz);
  }

  const leme = malha(new THREE.BoxGeometry(0.03, 0.22, 0.2), laranja, 0, 0.24, 0.36);
  leme.rotation.x = -0.35;
  corpo.add(leme);

  const chamas = [];
  for (const x of [-0.4, 0, 0.4]) {
    const raio = x === 0 ? 0.1 : 0.06;
    const chama = new THREE.Mesh(new THREE.ConeGeometry(raio, 0.5, 18, 1, true), luzAditiva(0x6fc4ff, 0.5));
    chama.rotation.x = Math.PI / 2;
    chama.position.set(x, 0, x === 0 ? 0.74 : 0.66);
    corpo.add(chama);
    chamas.push(chama);
  }
  const luzMotor = new THREE.PointLight(0x8fd4ff, 1.2, 4, 2);
  luzMotor.position.set(0, -0.05, 0.7);
  corpo.add(luzMotor);

  grupo.userData = { corpo, chamas, luzMotor };
  return grupo;
}

export function criarPassageiro(tipo) {
  const cor = CORES[tipo];
  const grupo = new THREE.Group();
  const traje = padrao(0xf5f1ea, 0.7);
  const corTraje = padrao(cor, 0.5);

  const pessoa = new THREE.Group();
  pessoa.add(malha(new THREE.CapsuleGeometry(0.1, 0.16, 6, 16), traje, 0, 0.26, 0));
  pessoa.add(malha(new THREE.SphereGeometry(0.115, 20, 16), traje, 0, 0.5, 0));
  const visor = malha(new THREE.SphereGeometry(0.09, 20, 14), new THREE.MeshPhysicalMaterial({
    color: 0x2a1a08, roughness: 0.08, metalness: 0.9, clearcoat: 1, envMapIntensity: 1.6,
  }), 0, 0.505, 0.045);
  pessoa.add(visor);
  pessoa.add(malha(new THREE.BoxGeometry(0.16, 0.2, 0.09), corTraje, 0, 0.3, -0.12));
  for (const lado of [-1, 1]) {
    const braco = malha(new THREE.CapsuleGeometry(0.036, 0.14, 4, 10), corTraje, lado * 0.14, 0.3, 0.02);
    braco.rotation.z = lado * 0.5;
    pessoa.add(braco);
    pessoa.add(malha(new THREE.CapsuleGeometry(0.042, 0.1, 4, 10), traje, lado * 0.055, 0.09, 0));
  }
  if (tipo === 'ENGENHEIRO') {
    const capacete = malha(new THREE.SphereGeometry(0.125, 20, 10, 0, Math.PI * 2, 0, Math.PI / 2.3), corTraje, 0, 0.51, 0);
    pessoa.add(capacete);
  }
  grupo.add(pessoa);

  const alturaFeixe = 2.6;
  const feixe = new THREE.Mesh(new THREE.CylinderGeometry(0.2, 0.3, alturaFeixe, 28, 1, true), new THREE.ShaderMaterial({
    uniforms: { cor: { value: new THREE.Color(cor) }, forca: { value: 0.5 } },
    vertexShader: 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }',
    fragmentShader: 'uniform vec3 cor; uniform float forca; varying vec2 vUv; void main(){ float a = pow(clamp(1.0 - vUv.y, 0.0, 1.0), 2.2) * forca; gl_FragColor = vec4(cor, a); }',
    transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending,
  }));
  feixe.position.y = alturaFeixe / 2;
  grupo.add(feixe);

  const aro = new THREE.Mesh(new THREE.RingGeometry(0.33, 0.38, 40), luzAditiva(cor, 0.9));
  aro.rotation.x = -Math.PI / 2;
  aro.position.y = 0.035;
  grupo.add(aro);

  grupo.userData = { pessoa, feixe, aro };
  return grupo;
}

/** Rocha deformada de forma determinística pela semente (mesma posição de vértice, mesmo deslocamento). */
export function geometriaRocha(raio, detalhe, semente, amplitude = 0.35) {
  const g = new THREE.IcosahedronGeometry(raio, detalhe);
  const p = g.attributes.position;
  const v = new THREE.Vector3();
  for (let i = 0; i < p.count; i++) {
    v.fromBufferAttribute(p, i).normalize();
    const n = Math.sin(v.x * 4.1 + semente) * Math.cos(v.y * 3.7 - semente * 1.7) + Math.sin(v.z * 5.3 + semente * 2.3) * 0.6
      + Math.sin((v.x + v.y - v.z) * 9 + semente) * 0.25;
    v.multiplyScalar(raio * (1 + n * amplitude * 0.5));
    p.setXYZ(i, v.x, v.y, v.z);
  }
  g.computeVertexNormals();
  return g;
}

export function criarAsteroide(semente) {
  const grupo = new THREE.Group();
  const rocha = malha(geometriaRocha(0.36, 4, semente), padrao(0x4a3a35, 0.95), 0, 0.46, 0);
  rocha.material.flatShading = true;
  grupo.add(rocha);
  const nucleo = malha(geometriaRocha(0.3, 2, semente + 4, 0.6), brilho(CORES.asteroide, 1.6), 0, 0.46, 0);
  nucleo.castShadow = false;
  grupo.add(nucleo);
  const aro = new THREE.Mesh(new THREE.RingGeometry(0.4, 0.45, 6), luzAditiva(CORES.asteroide, 0.75));
  aro.rotation.x = -Math.PI / 2;
  aro.position.y = 0.035;
  grupo.add(aro);
  grupo.userData = { rocha, nucleo };
  return grupo;
}

export function criarInimigo() {
  const grupo = new THREE.Group();
  const corpo = new THREE.Group();
  corpo.position.y = 0.55;
  const casco = padrao(0x77707f, 0.35, 0.7);
  casco.emissive.set(0x4a0f20);
  corpo.add(malha(new THREE.OctahedronGeometry(0.2, 1), casco));
  const olho = malha(new THREE.SphereGeometry(0.1, 20, 14), brilho(CORES.inimigo, 3.2), 0, 0, 0.14);
  olho.castShadow = false;
  corpo.add(olho);
  const aneis = [];
  for (let i = 0; i < 2; i++) {
    const anel = malha(new THREE.TorusGeometry(0.31 + i * 0.06, 0.018, 8, 48), i ? casco : brilho(CORES.inimigo, 2));
    anel.rotation.set(Math.PI / 2 + i * 0.5, i, 0);
    corpo.add(anel);
    aneis.push(anel);
  }
  for (let i = 0; i < 3; i++) {
    const a = (i / 3) * Math.PI * 2;
    const garra = malha(new THREE.ConeGeometry(0.035, 0.26, 8), casco, Math.cos(a) * 0.18, -0.2, Math.sin(a) * 0.18);
    garra.rotation.set(Math.sin(a) * 0.5 + Math.PI, 0, Math.cos(a) * 0.5);
    corpo.add(garra);
  }
  grupo.add(corpo);
  const mancha = new THREE.Mesh(new THREE.CircleGeometry(0.4, 32), luzAditiva(CORES.inimigo, 0.28));
  mancha.rotation.x = -Math.PI / 2;
  mancha.position.y = 0.03;
  grupo.add(mancha);
  grupo.userData = { corpo, olho, aneis, mancha };
  return grupo;
}

export function criarPlataforma() {
  const grupo = new THREE.Group();
  grupo.add(malha(new THREE.CylinderGeometry(0.47, 0.52, 0.07, 8), padrao(0x4b4a50, 0.6, 0.5), 0, 0.0, 0));
  grupo.add(malha(new THREE.CylinderGeometry(0.4, 0.4, 0.02, 40), padrao(0x2b2a30, 0.8, 0.3), 0, 0.04, 0));
  const aro = new THREE.Mesh(new THREE.RingGeometry(0.31, 0.36, 48), brilho(CORES.plataforma, 0.9));
  aro.rotation.x = -Math.PI / 2;
  aro.position.y = 0.055;
  grupo.add(aro);
  // Letra L no piso, como no mapa do console.
  const tinta = brilho(CORES.plataforma, 1.1);
  const haste = new THREE.Mesh(new THREE.PlaneGeometry(0.06, 0.28), tinta);
  haste.rotation.x = -Math.PI / 2;
  haste.position.set(-0.07, 0.056, 0);
  const pe = new THREE.Mesh(new THREE.PlaneGeometry(0.2, 0.06), tinta);
  pe.rotation.x = -Math.PI / 2;
  pe.position.set(0, 0.056, 0.11);
  grupo.add(haste, pe);
  const luzes = [];
  for (let i = 0; i < 8; i++) {
    const a = ((i + 0.5) / 8) * Math.PI * 2;
    const luz = new THREE.Mesh(new THREE.SphereGeometry(0.025, 8, 6), brilho(CORES.plataforma, 3));
    luz.position.set(Math.cos(a) * 0.45, 0.06, Math.sin(a) * 0.45);
    grupo.add(luz);
    luzes.push(luz);
  }
  grupo.userData = { aro, luzes };
  return grupo;
}
