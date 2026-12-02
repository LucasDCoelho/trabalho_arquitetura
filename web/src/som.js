// Sons sintetizados com WebAudio (sem arquivos). O contexto só nasce depois de um gesto do jogador.
export class Som {
  constructor() {
    this.ligado = true;
    this.ctx = null;
  }

  destravar() {
    const Contexto = window.AudioContext ?? window.webkitAudioContext;
    if (!Contexto) return;
    if (!this.ctx) {
      this.ctx = new Contexto();
      this.saida = this.ctx.createGain();
      this.saida.gain.value = this.ligado ? 0.5 : 0;
      this.saida.connect(this.ctx.destination);
      this.#vento();
    }
    if (this.ctx.state === 'suspended') this.ctx.resume();
  }

  alternar() {
    this.ligado = !this.ligado;
    if (this.saida) this.saida.gain.setTargetAtTime(this.ligado ? 0.5 : 0, this.ctx.currentTime, 0.05);
    return this.ligado;
  }

  #ruido(segundos) {
    const buffer = this.ctx.createBuffer(1, this.ctx.sampleRate * segundos, this.ctx.sampleRate);
    const d = buffer.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    const fonte = this.ctx.createBufferSource();
    fonte.buffer = buffer;
    return fonte;
  }

  #vento() {
    const fonte = this.#ruido(4);
    fonte.loop = true;
    const filtro = this.ctx.createBiquadFilter();
    filtro.type = 'bandpass';
    filtro.frequency.value = 260;
    filtro.Q.value = 0.8;
    const ganho = this.ctx.createGain();
    ganho.gain.value = 0.05;
    const lfo = this.ctx.createOscillator();
    lfo.frequency.value = 0.11;
    const profundidade = this.ctx.createGain();
    profundidade.gain.value = 120;
    lfo.connect(profundidade).connect(filtro.frequency);
    fonte.connect(filtro).connect(ganho).connect(this.saida);
    fonte.start();
    lfo.start();
  }

  #nota(freq, { tipo = 'sine', em = 0, dur = 0.15, vol = 0.2, ate = freq } = {}) {
    const t = this.ctx.currentTime + em;
    const o = this.ctx.createOscillator();
    const g = this.ctx.createGain();
    o.type = tipo;
    o.frequency.setValueAtTime(freq, t);
    o.frequency.exponentialRampToValueAtTime(Math.max(20, ate), t + dur);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol, t + 0.012);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    o.connect(g).connect(this.saida);
    o.start(t);
    o.stop(t + dur + 0.02);
  }

  #sopro(dur, freq, ate, vol) {
    const t = this.ctx.currentTime;
    const fonte = this.#ruido(dur);
    const filtro = this.ctx.createBiquadFilter();
    filtro.type = 'lowpass';
    filtro.frequency.setValueAtTime(freq, t);
    filtro.frequency.exponentialRampToValueAtTime(ate, t + dur);
    const g = this.ctx.createGain();
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    fonte.connect(filtro).connect(g).connect(this.saida);
    fonte.start(t);
  }

  tocar(evento) {
    if (!this.ctx || !this.ligado) return;
    switch (evento) {
      case 'NAVE_MOVEU': this.#sopro(0.18, 1400, 300, 0.16); break;
      case 'NAVE_BLOQUEADA_NA_BORDA':
      case 'NENHUM_PASSAGEIRO_AQUI':
      case 'NAVE_CHEIA': this.#nota(150, { tipo: 'square', dur: 0.12, vol: 0.08, ate: 110 }); break;
      case 'PASSAGEIRO_EMBARCOU':
        [523, 659, 988].forEach((f, i) => this.#nota(f, { tipo: 'triangle', em: i * 0.08, dur: 0.28, vol: 0.18 }));
        break;
      case 'TODOS_RESGATADOS_RETORNE':
        if (!this.avisou) [784, 988].forEach((f, i) => this.#nota(f, { em: 0.35 + i * 0.16, dur: 0.3, vol: 0.14 }));
        this.avisou = true;
        break;
      case 'COLISAO':
        this.#sopro(0.5, 1800, 80, 0.5);
        this.#nota(120, { tipo: 'sawtooth', dur: 0.35, vol: 0.2, ate: 40 });
        break;
      case 'NAVE_DESTRUIDA':
        this.#sopro(1.8, 2400, 50, 0.7);
        this.#nota(90, { tipo: 'sawtooth', dur: 1.2, vol: 0.25, ate: 25 });
        break;
      case 'SEM_COMBUSTIVEL':
        [330, 262, 196, 131].forEach((f, i) => this.#nota(f, { tipo: 'triangle', em: i * 0.2, dur: 0.35, vol: 0.18, ate: f * 0.9 }));
        break;
      case 'MISSAO_CUMPRIDA':
        this.#sopro(3, 500, 2600, 0.35);
        [392, 523, 659, 784, 1047].forEach((f, i) => this.#nota(f, { tipo: 'triangle', em: i * 0.13, dur: 0.5, vol: 0.2 }));
        break;
      default:
    }
  }
}
