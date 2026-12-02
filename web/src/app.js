// Liga tudo: menu, entrada do jogador, motor, cena, som e API. Textos externos entram sempre por textContent.
import { DIFICULDADES, Partida, RAIO_MAXIMO, RAIO_PADRAO, VIDAS_INICIAIS, raioMinimo } from './motor.js';
import { PartidaMulti } from './motor-multi.js';
import { Sala } from './sala.js';
import { CORES_RIVAIS } from './modelos.js';
import { Api, criarUuid, validarCredenciais, validarNome } from './api.js';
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
  if (sala.dentro) sala.sair();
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
const nomeDoPiloto = (campo) => api.usuario?.nome ?? (campo.value.trim() || 'Piloto Anônimo');

function decolar() {
  seqEnvio++;
  clearTimeout(esperaResultado);
  partida = new Partida({ piloto: nomeDoPiloto($('piloto')), dificuldade: dificuldadeEscolhida(), raio: Number($('raio').value) });
  chaveEnvio = criarUuid();
  entrarEmCena();
  avisar('Resgate os passageiros e volte à plataforma L.');
}

function entrarEmCena() {
  som.avisou = false;
  cena.iniciar(partida);
  document.body.dataset.modo = partida.naves ? 'multi' : 'solo';
  mostrarTela('partida');
  document.activeElement?.blur();
  atualizarHud();
}

function textoEvento(evento, resultado) {
  switch (evento) {
    case 'PASSAGEIRO_EMBARCOU': return [`${resultado.embarcado.nome} embarcou! +${resultado.embarcado.pontos} pontos`, 'boa'];
    case 'NENHUM_PASSAGEIRO_AQUI': return ['Nenhum passageiro nesta posição.'];
    case 'NAVE_CHEIA': return ['Nave cheia!'];
    case 'NAVE_BLOQUEADA_NA_BORDA': return ['Limite do mapa.'];
    case 'COLISAO': return [`Colisão! Vidas restantes: ${partida.missao.nave.vidas}`, 'ruim'];
    case 'SEM_RESGATE': return ['Não sobrou ninguém para resgatar.', 'ruim'];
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
  if (partida.naves) {
    // Um comando por vez: só vale quando volta do servidor, e segurar a tecla não acumula passos.
    if (!pendente) pendente = sala.comandar(comando);
    return;
  }
  reagir(comando, partida.executar(comando));
  atualizarHud();
  if (partida.encerrada) {
    if (partida.estado === 'VITORIA') avisar('Missão cumprida! Decolando.', 'boa');
    encerrar();
  }
}

function reagir(comando, resultado) {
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
  atualizarPlacar();
  desenharMinimapa();
}

const corRival = (nave) => {
  const cor = CORES_RIVAIS[partida.naves.filter((n) => n !== partida.minha).indexOf(nave)];
  return `#${cor.toString(16).padStart(6, '0')}`;
};

function linha(partes) {
  const li = document.createElement('li');
  li.append(...partes.map(([classe, valor]) => {
    const s = document.createElement('span');
    s.className = classe;
    s.textContent = valor;
    return s;
  }));
  return li;
}

function atualizarPlacar() {
  $('placar').hidden = !partida.naves;
  if (!partida.naves) return;
  $('placar').replaceChildren(...partida.classificacao().map((n) => {
    const minha = n === partida.minha;
    const li = linha([['nome', minha ? 'Você' : n.nome], ['total', Math.max(0, n.pontuacao)]]);
    const cor = document.createElement('i');
    cor.style.setProperty('--c', minha ? '#fff' : corRival(n));
    li.prepend(cor);
    li.classList.toggle('fora', n.estado !== 'EM_ANDAMENTO' && n.estado !== 'VITORIA');
    return li;
  }));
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
  for (const n of partida.naves ?? []) {
    if (n !== partida.minha && n.estado === 'EM_ANDAMENTO') ponto(n, corRival(n), r * 0.7);
  }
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
  $('resultado-lista').hidden = true;
  $('resultado-dados').hidden = false;
  Object.assign($('jogar-de-novo'), { hidden: false, disabled: false, textContent: 'Jogar de novo' });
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

$('jogar-de-novo').addEventListener('click', () => {
  if (partida?.naves) sala.iniciar();
  else decolar();
});
$('voltar-menu').addEventListener('click', irParaMenu);

// ---------- Multiplayer ----------
let pendente = false;
const sala = new Sala(ouvirSala);

const SITUACAO = {
  EM_ANDAMENTO: 'na corrida', VITORIA: 'voltou', DERROTA_NAVE_DESTRUIDA: 'nave destruída',
  DERROTA_SEM_COMBUSTIVEL: 'sem combustível', ABORTADA: 'saiu', SEM_RESGATE: 'sem resgate',
};

function ouvirSala(tipo, dados) {
  switch (tipo) {
    case 'ENTROU':
      if (!partida) {
        avisarSala('');
        mostrarLobby();
      } else if (partida.encerrada) {
        avisarSala('');
      } else {
        avisar('Conexão de volta.', 'boa');
      }
      break;
    case 'SALA':
      desenharLobby();
      if (partida?.naves && document.body.dataset.tela === 'resultado') mostrarClassificacao();
      break;
    case 'INICIO': comecarCorrida(dados); break;
    case 'COMANDO': receberComando(dados); break;
    case 'CAIU':
      if (partida) avisar('Conexão perdida. Tentando voltar…', 'ruim');
      else avisarSala('Conexão perdida. Tentando voltar…');
      if (document.body.dataset.tela === 'resultado') $('envio').textContent = 'Conexão perdida. Tentando voltar…';
      break;
    case 'ERRO':
      pendente = false;
      if (document.body.dataset.tela === 'partida') avisar(dados.mensagem, 'ruim');
      else if (partida) $('envio').textContent = dados.mensagem;
      else avisarSala('', dados.mensagem);
      break;
    case 'FIM':
      irParaMenu();
      abrirSala(dados.mensagem);
      break;
    default:
  }
}

function comecarCorrida({ semente, dificuldade, raio, jogadores, comandos }) {
  clearTimeout(esperaResultado);
  seqEnvio++;
  pendente = false;
  for (const d of document.querySelectorAll('dialog[open]')) d.close();
  partida = new PartidaMulti({ semente, dificuldade: DIFICULDADES[dificuldade], raio, jogadores, voce: sala.voce });
  for (const c of comandos) partida.executar(c.jogador, c.comando);
  entrarEmCena();
  if (partida.encerrada) mostrarResultadoMulti();
  else if (!comandos.length) avisar('Corrida! O passageiro é de quem embarcar primeiro.');
}

function receberComando({ jogador, comando }) {
  if (!partida?.naves) return;
  const jaEncerrada = partida.encerrada;
  if (jogador === sala.voce) pendente = false;
  for (const r of partida.executar(jogador, comando)) {
    if (r.nave === partida.minha) {
      reagir(jogador === sala.voce ? comando : null, r);
    } else {
      cena.aplicarTurnoRival(jogador === r.nave.id ? comando : null, r);
      noticiarRival(r);
    }
  }
  atualizarHud();
  if (document.body.dataset.tela === 'resultado') {
    mostrarClassificacao();
  } else if (partida.encerrada && !jaEncerrada) {
    if (partida.estado === 'VITORIA') avisar('De volta à base! Decolando.', 'boa');
    const espera = partida.estado === 'VITORIA' ? 3000 : partida.estado === 'ABORTADA' ? 0 : 1700;
    esperaResultado = setTimeout(mostrarResultadoMulti, espera);
  }
}

function noticiarRival({ nave, embarcado }) {
  if (partida.encerrada) return;
  if (embarcado) avisar(`${nave.nome} embarcou ${embarcado.nome}.`);
  else if (nave.estado === 'VITORIA') avisar(`${nave.nome} voltou à base.`);
  else if (nave.estado !== 'EM_ANDAMENTO') avisar(`${nave.nome}: ${SITUACAO[nave.estado]}.`);
}

function mostrarResultadoMulti() {
  $('reenviar').hidden = true;
  $('resultado-dados').hidden = true;
  $('resultado-lista').hidden = false;
  mostrarClassificacao();
  mostrarTela('resultado');
  $('resultado-titulo').focus({ preventScroll: true });
}

function mostrarClassificacao() {
  const vencedor = partida.vencedor();
  if (!partida.terminou) {
    $('resultado-titulo').textContent = partida.estado === 'VITORIA' ? 'De volta à base' : 'Fora da corrida';
    $('resultado-texto').textContent = 'Os outros pilotos ainda estão na corrida.';
  } else if (!vencedor) {
    $('resultado-titulo').textContent = 'Ninguém voltou';
    $('resultado-texto').textContent = 'Nenhuma nave retornou à plataforma com passageiros.';
  } else {
    $('resultado-titulo').textContent = vencedor === partida.minha ? 'Você venceu' : `${vencedor.nome} venceu`;
    $('resultado-texto').textContent = 'Vence quem volta à plataforma com mais pontos.';
  }
  $('resultado-lista').replaceChildren(...partida.classificacao().map((n, i) => linha([
    ['lugar', i + 1],
    ['nome', n === partida.minha ? `${n.nome} (você)` : n.nome],
    ['extra', `${SITUACAO[n.estado]}, ${n.aBordo.length} a bordo`],
    ['total', Math.max(0, n.pontuacao)],
  ])));
  const acao = $('jogar-de-novo');
  acao.hidden = !partida.terminou;
  acao.textContent = sala.souAnfitriao ? 'Jogar de novo' : 'Aguardando o anfitrião';
  acao.disabled = !sala.souAnfitriao || conectados() < 2;
  $('envio').textContent = partida.terminou && sala.souAnfitriao && conectados() < 2
    ? 'Os outros pilotos saíram da sala.'
    : 'Partidas multiplayer não entram no ranking.';
}

const conectados = () => sala.estado?.jogadores.filter((j) => j.conectado).length ?? 0;

function avisarSala(aviso, erro = '') {
  $('sala-aviso').textContent = aviso;
  $('sala-erro').textContent = erro;
}

function abrirSala(erro = '') {
  avisarSala('', erro);
  const d = dificuldadeEscolhida();
  const raio = Math.max(Number($('raio').value), raioMinimo(d));
  $('sala-detalhe').textContent = `${d.nome}, mapa ${2 * raio + 1} × ${2 * raio + 1}, como no menu.`;
  $('campo-sala-nome').hidden = api.conectado;
  if (!$('sala-nome').value) $('sala-nome').value = $('piloto').value;
  mostrarEscolha();
  if (!$('dialogo-sala').open) $('dialogo-sala').showModal();
}

function mostrarEscolha() {
  $('sala-escolha').hidden = false;
  $('sala-espera').hidden = $('sala-iniciar').hidden = $('sala-convite').hidden = true;
  $('sala-sair').textContent = 'Cancelar';
  $('sala-criar').disabled = false;
  $('form-sala').querySelector('button').disabled = false;
}

function mostrarLobby() {
  $('sala-escolha').hidden = true;
  $('sala-espera').hidden = $('sala-convite').hidden = false;
  $('sala-atual').textContent = sala.codigo;
  $('sala-sair').textContent = 'Sair da sala';
  $('sala-convite').textContent = 'Copiar convite';
}

function desenharLobby() {
  const { jogadores, anfitriao, dificuldade, raio } = sala.estado;
  $('sala-config').textContent = `${DIFICULDADES[dificuldade].nome}, mapa ${2 * raio + 1} × ${2 * raio + 1}`;
  $('sala-jogadores').replaceChildren(...jogadores.map((j) => linha([
    ['nome', j.id === sala.voce ? `${j.nome} (você)` : j.nome],
    ['extra', !j.conectado ? 'reconectando' : j.id === anfitriao ? 'anfitrião' : ''],
  ])));
  $('sala-iniciar').hidden = !sala.souAnfitriao;
  $('sala-iniciar').disabled = conectados() < 2;
  if (partida) return;
  avisarSala(sala.souAnfitriao
    ? (conectados() < 2 ? 'Passe o código para outro piloto.' : '')
    : 'Aguardando o anfitrião iniciar. Se houver corrida em andamento, você entra na próxima.');
}

function conectar(pedir) {
  som.destravar();
  $('sala-criar').disabled = $('form-sala').querySelector('button').disabled = true;
  avisarSala('Conectando…');
  pedir(nomeDoPiloto($('sala-nome')));
}

function sairDaSala() {
  sala.sair();
  $('dialogo-sala').close();
}

$('abrir-sala').addEventListener('click', () => abrirSala());
$('sala-criar').addEventListener('click', () => conectar((nome) => {
  const d = dificuldadeEscolhida();
  sala.criar(nome, d.id, Math.max(Number($('raio').value), raioMinimo(d)));
}));
$('form-sala').addEventListener('submit', (e) => {
  e.preventDefault();
  const codigo = $('sala-codigo').value.trim();
  if (!/^[a-z]{4}$/i.test(codigo)) {
    avisarSala('', 'O código tem 4 letras.');
    return;
  }
  conectar((nome) => sala.entrar(codigo, nome));
});
$('sala-iniciar').addEventListener('click', () => sala.iniciar());
$('sala-sair').addEventListener('click', sairDaSala);
$('dialogo-sala').addEventListener('cancel', (e) => {
  e.preventDefault();
  sairDaSala();
});
$('sala-convite').addEventListener('click', async () => {
  const convite = `${location.origin}${location.pathname}?sala=${sala.codigo}`;
  try {
    await navigator.clipboard.writeText(convite);
    $('sala-convite').textContent = 'Convite copiado';
  } catch {
    avisarSala(convite); // sem permissão ou sem https: mostra para copiar à mão
  }
});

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
    return linha([
      ['lugar', i + 1],
      ['nome', item.piloto],
      ['extra', `${DIFICULDADES[item.dificuldade]?.nome ?? item.dificuldade}, ${formatarTempo(item.tempoSegundos)}`],
      ['total', item.pontuacao],
    ]);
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
    reiniciarGoogle();
    $('dialogo-conta').showModal();
    prepararGoogle();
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
for (const b of document.querySelectorAll('[data-fechar]')) b.addEventListener('click', () => $('dialogo-conta').close());

// ---------- Conta Google ----------
let googlePronto = null;
let credencialPendente = null; // ID token à espera do nome de piloto; só em memória

function carregarScriptGoogle() {
  return new Promise((ok, falha) => {
    const script = Object.assign(document.createElement('script'), {
      src: 'https://accounts.google.com/gsi/client?hl=pt-BR', async: true, onload: ok,
    });
    script.onerror = () => {
      script.remove();
      falha(new Error('Script do Google indisponível.'));
    };
    document.head.append(script);
  });
}

/** Só busca o script do Google quando alguém abre a conta; sem ele, nome e senha seguem funcionando. */
function prepararGoogle() {
  googlePronto ??= (async () => {
    const clientId = await api.clientIdGoogle();
    if (!clientId) return;
    await carregarScriptGoogle();
    google.accounts.id.initialize({ client_id: clientId, callback: ({ credential }) => entrarComGoogle(credential) });
    $('conta-google').hidden = credencialPendente !== null;
    google.accounts.id.renderButton($('botao-google'), {
      theme: 'outline', size: 'large', text: 'continue_with', locale: 'pt-BR', width: 260,
    });
  })().catch(() => { googlePronto = null; }); // tenta de novo na próxima abertura
}

/** Na abertura, e não no evento close: ele é assíncrono e pode chegar com o diálogo já reaberto. */
function reiniciarGoogle() {
  credencialPendente = null;
  $('google-nome').value = '';
  $('google-erro').textContent = '';
  pedirNomeGoogle(false);
}

function pedirNomeGoogle(pedir) {
  $('form-google').hidden = !pedir;
  $('form-conta').hidden = pedir;
  if (pedir) $('conta-google').hidden = true;
  else $('conta-google').hidden = !$('botao-google').hasChildNodes();
}

async function entrarComGoogle(credencial, nome = null) {
  if (!$('dialogo-conta').open) return;
  $('conta-erro').textContent = '';
  $('google-erro').textContent = '';
  const botao = $('form-google').querySelector('[type=submit]');
  botao.disabled = true;
  try {
    await api.entrarComGoogle(credencial, nome);
    credencialPendente = null;
    $('dialogo-conta').close();
    atualizarConta();
  } catch (falha) {
    if (!$('dialogo-conta').open) return;
    if (falha.codigo === 'NOME_NECESSARIO') {
      credencialPendente = credencial;
      pedirNomeGoogle(true);
      $('google-nome').focus();
    } else if (falha.codigo === 'CREDENCIAIS_INVALIDAS') {
      credencialPendente = null; // venceu enquanto o nome era escolhido: volta ao botão
      pedirNomeGoogle(false);
      $('conta-erro').textContent = falha.message;
    } else {
      $(credencialPendente ? 'google-erro' : 'conta-erro').textContent = falha.message;
    }
  } finally {
    botao.disabled = false;
  }
}

$('form-google').addEventListener('submit', (e) => {
  e.preventDefault();
  const nome = $('google-nome').value;
  const erro = validarNome(nome);
  $('google-erro').textContent = erro ?? '';
  if (!erro) entrarComGoogle(credencialPendente, nome);
});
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
const convite = new URLSearchParams(location.search).get('sala');
if (convite) {
  $('sala-codigo').value = convite.slice(0, 4);
  abrirSala();
}
