"""Gera os recursos gráficos, sonoros e a fonte do jogo (tudo autoral, sem arquivos de terceiros).

Uso: python ferramentas/gerar_assets.py   (requer Pillow e numpy)
Saída: assets/
"""
import math
import random
import struct
import wave
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

RAIZ = Path(__file__).resolve().parent.parent / "assets"
IMG = RAIZ / "imagens"
SOM = RAIZ / "sons"
FONTE = RAIZ / "fontes"

# ---------------------------------------------------------------- sprites 32x32 (pixel art)

def sprite(desenho):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    desenho(ImageDraw.Draw(img))
    return img


def nave(d):
    d.polygon([(16, 2), (24, 14), (24, 24), (8, 24), (8, 14)], fill=(220, 225, 235))
    d.rectangle([12, 10, 20, 15], fill=(80, 170, 255))
    d.polygon([(8, 18), (2, 28), (8, 26)], fill=(230, 70, 60))
    d.polygon([(24, 18), (30, 28), (24, 26)], fill=(230, 70, 60))
    d.rectangle([12, 24, 20, 27], fill=(120, 120, 130))
    d.polygon([(12, 27), (20, 27), (16, 31)], fill=(255, 170, 40))


def pessoa(cor_corpo, cor_cabeca, extra=None):
    def desenhar(d):
        d.ellipse([11, 4, 21, 14], fill=cor_cabeca)
        d.rectangle([10, 15, 22, 25], fill=cor_corpo)
        d.rectangle([11, 25, 14, 30], fill=(60, 60, 70))
        d.rectangle([18, 25, 21, 30], fill=(60, 60, 70))
        if extra:
            extra(d)
    return desenhar


def capacete_obra(d):
    d.pieslice([10, 2, 22, 12], 180, 360, fill=(255, 190, 30))
    d.rectangle([9, 7, 23, 8], fill=(255, 190, 30))


def capacete_espacial(d):
    d.ellipse([8, 1, 24, 16], outline=(200, 230, 255), width=2)
    d.rectangle([12, 7, 20, 10], fill=(60, 120, 200))


def oculos(d):
    d.rectangle([12, 8, 15, 10], fill=(30, 30, 30))
    d.rectangle([17, 8, 20, 10], fill=(30, 30, 30))


def asteroide(d):
    rnd = random.Random(7)
    pontos = []
    for i in range(12):
        ang = i / 12 * 2 * math.pi
        r = 11 + rnd.randint(-3, 2)
        pontos.append((16 + r * math.cos(ang), 16 + r * math.sin(ang)))
    d.polygon(pontos, fill=(130, 110, 95))
    for cx, cy, r in [(12, 12, 3), (20, 18, 4), (13, 21, 2)]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(95, 80, 70))


def inimigo(d):
    d.ellipse([4, 10, 28, 24], fill=(200, 40, 60))
    d.ellipse([10, 5, 22, 16], fill=(250, 110, 120))
    for x in (8, 15, 22):
        d.rectangle([x, 22, x + 2, 28], fill=(150, 20, 40))
    d.rectangle([12, 9, 14, 11], fill=(255, 255, 255))
    d.rectangle([18, 9, 20, 11], fill=(255, 255, 255))


def plataforma(d):
    d.ellipse([2, 6, 30, 26], fill=(60, 70, 90), outline=(255, 210, 60), width=2)
    d.line([(11, 10), (11, 22), (21, 22)], fill=(255, 210, 60), width=3)


def coracao(d):
    d.ellipse([4, 6, 16, 18], fill=(235, 50, 70))
    d.ellipse([16, 6, 28, 18], fill=(235, 50, 70))
    d.polygon([(4, 13), (28, 13), (16, 28)], fill=(235, 50, 70))


def fundo():
    rnd = random.Random(42)
    img = Image.new("RGBA", (256, 256), (14, 10, 28, 255))
    d = ImageDraw.Draw(img)
    for _ in range(120):
        x, y = rnd.randrange(256), rnd.randrange(256)
        b = rnd.randint(120, 255)
        d.point((x, y), fill=(b, b, min(255, b + 30), 255))
    return img


def gerar_imagens():
    IMG.mkdir(parents=True, exist_ok=True)
    sprites = {
        "nave": nave,
        "professor": pessoa((70, 110, 200), (240, 200, 160), oculos),
        "engenheiro": pessoa((240, 130, 40), (210, 160, 120), capacete_obra),
        "astronauta": pessoa((235, 235, 240), (240, 200, 160), capacete_espacial),
        "asteroide": asteroide,
        "inimigo": inimigo,
        "plataforma": plataforma,
        "vida": coracao,
    }
    for nome, desenho in sprites.items():
        sprite(desenho).save(IMG / f"{nome}.png")
    fundo().save(IMG / "fundo.png")

# ---------------------------------------------------------------- sons (WAV 16 bits mono)

TAXA = 44100


def tom(freq, dur, vol=0.4, forma="seno"):
    t = np.linspace(0, dur, int(TAXA * dur), endpoint=False)
    if forma == "quadrada":
        onda = np.sign(np.sin(2 * np.pi * freq * t))
    else:
        onda = np.sin(2 * np.pi * freq * t)
    env = np.minimum(1, np.minimum(t / 0.005, (dur - t) / 0.03))
    return onda * env * vol


def ruido(dur, vol=0.5):
    n = int(TAXA * dur)
    t = np.arange(n) / TAXA
    return np.random.default_rng(1).uniform(-1, 1, n) * np.exp(-t * 18) * vol


def salvar(nome, amostras):
    dados = (np.clip(amostras, -1, 1) * 32767).astype("<i2").tobytes()
    with wave.open(str(SOM / f"{nome}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(TAXA)
        w.writeframes(dados)


def gerar_sons():
    SOM.mkdir(parents=True, exist_ok=True)
    salvar("passo", tom(660, 0.05, 0.2, "quadrada"))
    salvar("bloqueio", tom(110, 0.12, 0.35, "quadrada"))
    salvar("embarque", np.concatenate([tom(f, 0.07, 0.35) for f in (523, 659, 784)]))
    salvar("colisao", ruido(0.35, 0.6) + tom(80, 0.35, 0.3))
    salvar("vitoria", np.concatenate([tom(f, d, 0.35) for f, d in
                                      ((523, .12), (659, .12), (784, .12), (1047, .35))]))
    salvar("derrota", np.concatenate([tom(f, 0.18, 0.35, "quadrada") for f in (392, 330, 262, 196)]))

# ---------------------------------------------------------------- fonte BMFont com acentos

CARACTERES = [chr(c) for c in range(32, 127)] + [chr(c) for c in range(160, 256)]
FONTE_TTF = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def gerar_fonte(tamanho, nome):
    FONTE.mkdir(parents=True, exist_ok=True)
    fonte = ImageFont.truetype(FONTE_TTF, tamanho)
    ascent, descent = fonte.getmetrics()
    largura_atlas = 512
    atlas = Image.new("RGBA", (largura_atlas, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(atlas)
    x, y, linha = 1, 1, 0
    linhas = []
    for ch in CARACTERES:
        l, t, r, b = fonte.getbbox(ch)
        w, h = max(0, r - l), max(0, b - t)
        if x + w + 2 > largura_atlas:
            x, y, linha = 1, y + linha + 2, 0
        if w and h:
            d.text((x - l, y - t), ch, font=fonte, fill=(255, 255, 255, 255))
        avanco = round(fonte.getlength(ch))
        linhas.append(f"char id={ord(ch)} x={x} y={y} width={w} height={h} "
                      f"xoffset={l} yoffset={t} xadvance={avanco} page=0 chnl=15")
        x += w + 2
        linha = max(linha, h)
    altura = 1 << math.ceil(math.log2(y + linha + 2))
    atlas = atlas.crop((0, 0, largura_atlas, altura))
    atlas.save(FONTE / f"{nome}.png")
    cabecalho = [
        f'info face="DejaVu Sans Bold" size={tamanho} bold=1 italic=0 charset="" unicode=1 '
        f'stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=2,2',
        f"common lineHeight={ascent + descent} base={ascent} scaleW={largura_atlas} "
        f"scaleH={altura} pages=1 packed=0",
        f'page id=0 file="{nome}.png"',
        f"chars count={len(linhas)}",
    ]
    (FONTE / f"{nome}.fnt").write_text("\n".join(cabecalho + linhas) + "\n", encoding="utf-8")


if __name__ == "__main__":
    gerar_imagens()
    gerar_sons()
    gerar_fonte(18, "fonte-texto")
    gerar_fonte(40, "fonte-titulo")
    print("assets gerados em", RAIZ)
