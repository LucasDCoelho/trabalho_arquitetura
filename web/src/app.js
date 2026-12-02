// Liga tudo: menu, entrada do jogador, motor, cena, som e API. Textos externos entram sempre por textContent.
import { DIFICULDADES, Partida, RAIO_MAXIMO, RAIO_PADRAO, VIDAS_INICIAIS, raioMinimo } from './motor.js';
import { Api, criarUuid, validarCredenciais } from './api.js';
import { RankingLocal } from './ranking-local.js';
import { Som } from './som.js';
import { Cena } from './cena.js';

const $ = (id) => document.getElementById(id);
const api = new Api();
const som = new Som();
const menosMovimento = matchMedia('(prefers-reduced-motion: reduce)').matches;
const movel = matchMedia('(pointer: coarse)').matches;

let armazem;
try {
  armazem = window.localStorage;
} catch {
  armazem = { getItem: () => null, setItem: () => {} }; // navegação que bloqueia armazenamento
}
const rankingLocal = new RankingLocal(armazem);

let cena;
try {
  cena = new Cena($('cena'), { movel, menosMovimento });
} catch (erro) {
  console.error(erro);
  $('carregando').textContent = 'Este navegador não conseguiu abrir o 3D (WebGL 2). Tente outro navegador ou atualize este.';
  throw erro;
}

let partida = null;
let chaveEnvio = null;
let esperaResultado = 0;
let seqEnvio = 0;

function mostrarTela(nome) {
  document.body.dataset.tela = nome;
}

// ---------- Menu ----------
const dificuldadeEscolhida = () => DIFICULDADES[document.querySelector('input[name=dificuldade]:checked').value];

for (const d of Object.values(DIFICULDADES)) {
  const rotulo = document.createElement('label');
  const radio = Object.assign(document.createElement('input'), { type: 'radio', name: 'dificuldade', value: d.id, checked: d.id === 'MEDIO' });
  const texto = document.createElement('span');
  texto.textContent = d.nome;
  rotulo.append(radio, texto);
  $('dificuldades').append(rotulo);
  $('filtro-dificuldade').append(new Option(d.nome, d.id));
}

function atualizarMenu() {
  const d = dificuldadeEscolhida();
  const raio = $('raio');
  raio.min = raioMinimo(d);
  if (Number(raio.value) < Number(raio.min)) raio.value = raio.min;
  const lado = 2 * Number(raio.value) + 1;
  $('raio-texto').textContent = `${lado} × ${lado}`;
  $('detalhe-dificuldade').textContent =
    `${d.passageiros} passageiros, ${d.inimigos} inimigos${d.cacam ? ' que perseguem a nave' : ''}, ${d.pontuacaoInicial} pontos.`;
}
$('raio').max = RAIO_MAXIMO;
$('raio').value = RAIO_PADRAO;
$('raio').addEventListener('input', atualizarMenu);
$('dificuldades').addEventListener('change', atualizarMenu);
$('piloto').addEventListener('input', (e) => {
  const limpo = e.target.value.replace(/[^\p{L}\p{N} .-]/gu, '').replace(/^ +/, '');
  if (limpo !== e.target.value) e.target.value = limpo;
});

function atualizarConta() {
  const { conectado, usuario } = api;
  $('campo-piloto').hidden = conectado;
  $('conectado').hidden = !conectado;
  $('conectado').textContent = conectado ? `Piloto: ${usuario.nome}` : '';
  $('abrir-conta').textContent = conectado ? 'Sair da conta' : 'Entrar ou criar conta';
}

function irParaMenu() {
  seqEnvio++;
  clearTimeout(esperaResultado);
  partida = null;
  cena.mostrarMenu();
  atualizarConta();
  mostrarTela('menu');
}

$('formulario').addEventListener('submit', (e) => {
  e.preventDefault();
  som.destravar();
  decolar();
});

// ---------- Partida ----------
function decolar() {
  seqEnvio++;
  clearTimeout(esperaResultado);
  const piloto = api.usuario?.nome ?? ($('piloto').value.trim() || 'Piloto Anônimo');
  partida = new Partida({ piloto, dificuldade: dificuldadeEscolhida(), raio: Number($('raio').value) });
  chaveEnvio = criarUuid();
  som.avisou = false;
  cena.iniciar(partida);
  mostrarTela('partida');
  document.activeElement?.blur();
  atualizarHud();
  avisar('Resgate os passageiros e volte à plataforma L.');
}

function textoEvento(evento, resultado) {
  switch (evento) {
    case 'PASSAGEIRO_EMBARCOU': return [`${resultado.embarcado.nome} embarcou! +${resultado.embarcado.pontos} pontos`, 'boa'];
    case 'NENHUM_PASSAGEIRO_AQUI': return ['Nenhum passageiro nesta posição.'];
    case 'NAVE_CHEIA': return ['Nave cheia!'];
    case 'NAVE_BLOQUEADA_NA_BORDA': return ['Limite do mapa.'];
    case 'COLISAO': return [`Colisão! Vidas restantes: ${partida.missao.nave.vidas}`, 'ruim'];
    case 'TODOS_RESGATADOS_RETORNE': return ['Todos a bordo! Volte à plataforma L.', 'boa'];
    default: return null;
  }
}

let mensagemAte = 0;
function avisar(texto, tom = '') {
  const m = $('mensagem');
  m.textContent = texto;
  m.className = `mensagem ${tom}`;
  clearTimeout(mensagemAte);
  mensagemAte = setTimeout(() => { m.textContent = ''; }, 4000);
}

function executar(comando) {
  if (!partida || partida.encerrada) return;
  const resultado = partida.executar(comando);
  cena.aplicarTurno(comando, resultado);
  for (const evento of resultado.eventos) som.tocar(evento);
  const textos = resultado.eventos.map((e) => textoEvento(e, resultado)).filter(Boolean);
  if (textos.length) {
    // Colisão é a notícia mais urgente do turno; senão, vale a última.
    const [texto, tom] = textos.find(([, t]) => t === 'ruim') ?? textos.at(-1);
    avisar(texto, tom);
  }
  if (resultado.eventos.some((e) => e === 'COLISAO' || e === 'NAVE_DESTRUIDA')) {
    $('clarao').classList.remove('ativo');
    void $('clarao').offsetWidth; // reinicia a animação
    $('clarao').classList.add('ativo');
    navigator.vibrate?.(120);
  }
  atualizarHud();
  if (partida.encerrada) {
    if (partida.estado === 'VITORIA') avisar('Missão cumprida! Decolando.', 'boa');
    encerrar();
  }
}

const ICONE_VIDA = 'M10 1l4 8 5 7-5-1-2 5h-4l-2-5-5 1 5-7z';
function atualizarHud() {
  const { missao, pontuacao } = partida;
  $('pontos').textContent = Math.max(0, pontuacao);
  const caixa = $('pontos').parentElement;
  caixa.classList.toggle('critico', pontuacao <= 5);
  caixa.classList.toggle('baixo', pontuacao > 5 && pontuacao <= 10);
  $('vidas').replaceChildren(...Array.from({ length: VIDAS_INICIAIS }, (_, i) => {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('viewBox', '0 0 20 22');
    svg.setAttribute('aria-hidden', 'true');
    if (i >= missao.nave.vidas) svg.setAttribute('class', 'perdida');
    const forma = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    forma.setAttribute('d', ICONE_VIDA);
    svg.append(forma);
    return svg;
  }));
  $('vidas').append(` ${missao.nave.vidas} ${missao.nave.vidas === 1 ? 'vida' : 'vidas'}`);
  $('bordo').textContent = `${missao.nave.aBordo.length} de ${missao.nave.capacidade} a bordo`;
  $('embarcar').classList.toggle('pronto', partida.passageiroSobANave() !== null);
  desenharMinimapa();
}

function desenharMinimapa() {
  const tela = $('minimapa');
  const ctx = tela.getContext('2d');
  const { missao } = partida;
  const n = 2 * missao.raio + 1;
  const margem = 14;
  const c = (tela.width - 2 * margem) / n;
  const px = (e) => [margem + (e.x + missao.raio + 0.5) * c, margem + (missao.raio - e.y + 0.5) * c];
  ctx.clearRect(0, 0, tela.width, tela.height);
  ctx.strokeStyle = 'rgba(251,238,224,.14)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  for (let i = 0; i <= n; i++) {
    const p = margem + i * c;
    ctx.moveTo(p, margem); ctx.lineTo(p, tela.height - margem);
    ctx.moveTo(margem, p); ctx.lineTo(tela.width - margem, p);
  }
  ctx.stroke();
  const ponto = (e, cor, raio) => {
    ctx.fillStyle = cor;
    ctx.beginPath();
    ctx.arc(...px(e), raio, 0, Math.PI * 2);
    ctx.fill();
  };
  const r = c * 0.36;
  ctx.strokeStyle = '#bfe6ff';
  ctx.lineWidth = 3;
  const [ox, oy] = px({ x: 0, y: 0 });
  ctx.strokeRect(ox - r, oy - r, 2 * r, 2 * r);
  missao.passageiros.forEach((p) => ponto(p, p.tipo === 'PROFESSOR' ? '#86d0ff' : '#ffc94d', r));
  missao.asteroides.forEach((a) => ponto(a, '#ff8a3c', r * 0.85));
  missao.inimigos.forEach((i) => ponto(i, '#ff2f62', r));
  const [x, y] = px(missao.nave);
  ctx.fillStyle = '#fff';
  ctx.beginPath();
  ctx.moveTo(x, y - r * 1.2); ctx.lineTo(x + r, y + r); ctx.lineTo(x - r, y + r);
  ctx.fill();
}

// ---------- Resultado ----------
const TITULOS = {
  VITORIA: ['Missão cumprida', 'A equipe inteira está a caminho de casa.'],
  DERROTA_NAVE_DESTRUIDA: ['Nave destruída', 'As três vidas acabaram. Passe longe das células laranja e vermelhas.'],
  DERROTA_SEM_COMBUSTIVEL: ['Sem combustível', 'Cada movimento gasta 1 ponto. Busque primeiro quem está mais perto.'],
  ABORTADA: ['Missão abortada', 'Você encerrou a partida antes do resgate.'],
};

function encerrar() {
  const resumo = partida.resumo();
  const salvoAqui = rankingLocal.registrar(partida.piloto, resumo);
  const esperas = { VITORIA: 3000, DERROTA_NAVE_DESTRUIDA: 1700, DERROTA_SEM_COMBUSTIVEL: 1700, ABORTADA: 0 };
  esperaResultado = setTimeout(() => mostrarResultado(resumo, salvoAqui), esperas[resumo.estado]);
}

function mostrarResultado(resumo, salvoAqui) {
  const [titulo, texto] = TITULOS[resumo.estado];
  $('resultado-titulo').textContent = titulo;
  $('resultado-texto').textContent = texto;
  const dados = [
    ['Pontos', Math.max(0, resumo.pontuacao)],
    ['Resgatados', `${resumo.passageirosResgatados} de ${partida.dificuldade.passageiros}`],
    ['Movimentos', resumo.movimentos],
    ['Tempo', formatarTempo(resumo.tempoSegundos)],
  ];
  $('resultado-dados').replaceChildren(...dados.map(([rotulo, valor]) => {
    const bloco = document.createElement('div');
    const dt = document.createElement('dt');
    const dd = document.createElement('dd');
    dt.textContent = rotulo;
    dd.textContent = valor;
    bloco.append(dt, dd);
    return bloco;
  }));
  $('reenviar').hidden = true;
  mostrarTela('resultado');
  $('resultado-titulo').focus({ preventScroll: true });
  if (api.conectado) {
    enviar(resumo);
  } else {
    $('envio').textContent = salvoAqui
      ? 'Vitória salva no ranking deste aparelho. Entre numa conta para aparecer no global.'
      : '';
  }
}

async function enviar(resumo) {
  const minha = ++seqEnvio;
  const chave = chaveEnvio;
  $('reenviar').hidden = true;
  $('envio').textContent = 'Enviando a partida…';
  let texto;
  let podeRepetir = false;
  try {
    await api.enviarPartida(resumo, chave);
    texto = resumo.estado === 'VITORIA' ? 'Vitória enviada ao ranking global.' : 'Partida salva no seu histórico.';
  } catch (erro) {
    texto = `A partida não foi enviada. ${erro.message}`;
    podeRepetir = api.conectado;
  }
  if (minha !== seqEnvio) return; // o jogador já saiu desta tela
  $('envio').textContent = texto;
  $('reenviar').hidden = !podeRepetir;
  $('reenviar').onclick = () => enviar(resumo);
}

const formatarTempo = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;

$('jogar-de-novo').addEventListener('click', decolar);
$('voltar-menu').addEventListener('click', irParaMenu);

// ---------- Ranking ----------
let origem = 'global';
let seqRanking = 0;

async function carregarRanking() {
  const minha = ++seqRanking;
  const filtro = $('filtro-dificuldade').value || null;
  const lista = $('ranking-lista');
  const aviso = $('ranking-aviso');
  lista.replaceChildren();
  aviso.textContent = origem === 'global' ? 'Carregando…' : '';
  let itens;
  try {
    itens = origem === 'global' ? await api.ranking(filtro) : rankingLocal.top(filtro);
  } catch (erro) {
    if (minha === seqRanking) aviso.textContent = erro.message;
    return;
  }
  if (minha !== seqRanking) return;
  aviso.textContent = itens.length ? '' : 'Nenhuma vitória por aqui ainda. A primeira pode ser a sua.';
  lista.replaceChildren(...itens.map((item, i) => {
    const li = document.createElement('li');
    const partes = [
      ['lugar', i + 1],
      ['nome', item.piloto],
      ['extra', `${DIFICULDADES[item.dificuldade]?.nome ?? item.dificuldade}, ${formatarTempo(item.tempoSegundos)}`],
      ['total', item.pontuacao],
    ];
    li.append(...partes.map(([classe, valor]) => {
      const s = document.createElement('span');
      s.className = classe;
      s.textContent = valor;
      return s;
    }));
    return li;
  }));
}

function abrirRanking() {
  $('dialogo-ranking').showModal();
  carregarRanking();
}
$('abrir-ranking').addEventListener('click', abrirRanking);
$('ver-ranking').addEventListener('click', abrirRanking);
$('filtro-dificuldade').addEventListener('change', carregarRanking);
for (const aba of document.querySelectorAll('[data-origem]')) {
  aba.addEventListener('click', () => {
    origem = aba.dataset.origem;
    document.querySelectorAll('[data-origem]').forEach((a) => a.setAttribute('aria-pressed', String(a === aba)));
    carregarRanking();
  });
}

// ---------- Conta ----------
$('abrir-conta').addEventListener('click', async () => {
  if (!api.conectado) {
    $('conta-erro').textContent = '';
    $('dialogo-conta').showModal();
    return;
  }
  $('abrir-conta').disabled = true;
  await api.sair().catch(() => {}); // a sessão local é esquecida mesmo sem resposta
  $('abrir-conta').disabled = false;
  atualizarConta();
});

$('form-conta').addEventListener('submit', async (e) => {
  e.preventDefault();
  const cadastro = e.submitter?.value === 'cadastrar';
  const nome = $('conta-nome').value;
  const senha = $('conta-senha').value;
  const erro = validarCredenciais(nome, senha, cadastro);
  $('conta-erro').textContent = erro ?? '';
  if (erro) return;
  const botoes = e.target.querySelectorAll('button[type=submit]');
  botoes.forEach((b) => { b.disabled = true; });
  try {
    await (cadastro ? api.cadastrar(nome, senha) : api.entrar(nome, senha));
    $('dialogo-conta').close();
    atualizarConta();
  } catch (falha) {
    $('conta-erro').textContent = falha.message;
  } finally {
    $('conta-senha').value = '';
    botoes.forEach((b) => { b.disabled = false; });
  }
});
document.querySelector('[data-fechar]').addEventListener('click', () => $('dialogo-conta').close());
$('abrir-ajuda').addEventListener('click', () => $('dialogo-ajuda').showModal());

// ---------- Entrada ----------
const TECLAS = {
  KeyW: 'CIMA', ArrowUp: 'CIMA', KeyS: 'BAIXO', ArrowDown: 'BAIXO',
  KeyA: 'ESQUERDA', ArrowLeft: 'ESQUERDA', KeyD: 'DIREITA', ArrowRight: 'DIREITA',
  Space: 'EMBARCAR', KeyC: 'EMBARCAR',
};
const REPETICAO_MS = 170;
let ultimoComando = 0;

/** Segurar a tecla repete o passo, mas nunca gasta ponto empurrando a borda nem repete o embarque. */
function repetir(comando) {
  if (comando === 'EMBARCAR' || !partida || partida.encerrada || !partida.podeMover(comando)) return;
  if (performance.now() - ultimoComando < REPETICAO_MS) return;
  comandar(comando);
}

function comandar(comando) {
  ultimoComando = performance.now();
  executar(comando);
}

function alternarCamera() {
  if (partida && !partida.encerrada) cena.alternarCamera();
}

function alternarSom() {
  som.destravar();
  $('botao-som').setAttribute('aria-pressed', String(som.alternar()));
}

function pedirParaAbortar() {
  if (partida && !partida.encerrada) $('dialogo-abortar').showModal();
}

$('dialogo-abortar').addEventListener('close', (e) => {
  if (e.target.returnValue === 'sim') executar('ABORTAR');
  e.target.returnValue = '';
});
$('botao-camera').addEventListener('click', alternarCamera);
$('botao-som').addEventListener('click', alternarSom);
$('botao-abortar').addEventListener('click', pedirParaAbortar);

document.addEventListener('keydown', (e) => {
  if (document.body.dataset.tela !== 'partida' || document.querySelector('dialog[open]')) return;
  if (e.ctrlKey || e.metaKey || e.altKey) return;
  const comando = TECLAS[e.code];
  if (comando) {
    e.preventDefault(); // espaço e setas não acionam o botão focado nem rolam a página
    if (e.repeat) repetir(comando);
    else comandar(comando);
  } else if (!e.repeat) {
    if (e.code === 'KeyV') alternarCamera();
    if (e.code === 'KeyM') alternarSom();
    if (e.code === 'Escape' || e.code === 'KeyQ') {
      e.preventDefault();
      pedirParaAbortar();
    }
  }
});

for (const botao of document.querySelectorAll('[data-comando]')) {
  const { comando } = botao.dataset;
  let timer = 0;
  const soltar = () => clearInterval(timer);
  botao.addEventListener('pointerdown', (e) => {
    e.preventDefault();
    som.destravar();
    comandar(comando);
    clearInterval(timer);
    timer = setInterval(() => repetir(comando), REPETICAO_MS + 60);
  });
  for (const fim of ['pointerup', 'pointercancel', 'pointerleave']) botao.addEventListener(fim, soltar);
  botao.addEventListener('contextmenu', (e) => e.preventDefault());
  // Teclado e leitor de tela geram click sem ponteiro (detail 0).
  botao.addEventListener('click', (e) => { if (e.detail === 0) comandar(comando); });
}

// Deslizar o dedo na cena também move.
let toqueInicial = null;
$('cena').addEventListener('pointerdown', (e) => { toqueInicial = { x: e.clientX, y: e.clientY }; });
$('cena').addEventListener('pointerup', (e) => {
  if (!toqueInicial || document.body.dataset.tela !== 'partida') return;
  const dx = e.clientX - toqueInicial.x;
  const dy = e.clientY - toqueInicial.y;
  toqueInicial = null;
  if (Math.max(Math.abs(dx), Math.abs(dy)) < 30) return;
  if (Math.abs(dx) > Math.abs(dy)) comandar(dx > 0 ? 'DIREITA' : 'ESQUERDA');
  else comandar(dy > 0 ? 'BAIXO' : 'CIMA');
});

atualizarMenu();
irParaMenu();
