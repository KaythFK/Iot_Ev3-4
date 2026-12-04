"""Genera las animaciones Lottie de la app (inicio y carga) y una vista previa HTML.

Uso:  python generar_lottie.py
Crea en esta carpeta: inicio.json, cargando.json y vista_previa.html
"""
import json
import math
from pathlib import Path

AQUI = Path(__file__).parent
FPS = 30

# Paleta del diseño japonés de la app (colors.xml / logo.xml)
SHU = "#C0392B"      # rojo del sol
AI = "#2F3E55"       # azul del monte
WASHI = "#FFFDF7"    # blanco papel
BORDE = "#E2D9C8"
SAKURA = "#F4C2CF"
SAKURA_OSC = "#D9667F"
RAMA = "#5A3E36"


def color(hexa, alfa=1):
    h = hexa.lstrip("#")
    return [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)] + [alfa]


def fijo(v):
    return {"a": 0, "k": v}


def anim(claves, ease=(0.42, 0.58)):
    """claves: lista de (frame, valor). Valor escalar o lista."""
    k = []
    for n, (t, v) in enumerate(claves):
        s = v if isinstance(v, list) else [v]
        kf = {"t": t, "s": s}
        if n < len(claves) - 1:
            kf["o"] = {"x": [ease[0]], "y": [0]}
            kf["i"] = {"x": [ease[1]], "y": [1]}
        k.append(kf)
    return {"a": 1, "k": k}


def _lineal(claves):
    k = []
    for n, (t, v) in enumerate(claves):
        s = v if isinstance(v, list) else [v]
        kf = {"t": t, "s": s}
        if n < len(claves) - 1:
            kf["o"] = {"x": [0], "y": [0]}
            kf["i"] = {"x": [1], "y": [1]}
        k.append(kf)
    return {"a": 1, "k": k}


def transformacion(p=(0, 0), a=(0, 0), s=(100, 100), r=0, o=100):
    def val(x):
        return x if isinstance(x, dict) else fijo(list(x) if isinstance(x, tuple) else x)
    return {"ty": "tr", "p": val(p), "a": val(a), "s": val(s), "r": val(r), "o": val(o)}


def relleno(hexa, alfa=1):
    return {"ty": "fl", "c": fijo(color(hexa, alfa)), "o": fijo(100), "r": 1}


def trazo(hexa, ancho):
    return {"ty": "st", "c": fijo(color(hexa)), "o": fijo(100), "w": fijo(ancho), "lc": 2, "lj": 2}


def trazado(v, i=None, o=None, cerrado=True):
    ceros = [[0, 0] for _ in v]
    return {"ty": "sh", "ks": fijo({"v": v, "i": i or ceros, "o": o or ceros, "c": cerrado})}


def elipse(cx, cy, w, h=None):
    return {"ty": "el", "p": fijo([cx, cy]), "s": fijo([w, h if h is not None else w])}


def rect(cx, cy, w, h, radio):
    return {"ty": "rc", "p": fijo([cx, cy]), "s": fijo([w, h]), "r": fijo(radio)}


def grupo(items, tr=None, nombre="g"):
    return {"ty": "gr", "nm": nombre, "it": items + [tr or transformacion()]}


def capa(nombre, formas, ind, op, p=(0, 0), a=(0, 0), s=(100, 100), r=0, o=100, ip=0):
    def val(x, dims):
        if isinstance(x, dict):
            return x
        return fijo(list(x) + [0] * (dims - len(x)) if isinstance(x, tuple) else x)
    return {
        "ddd": 0, "ind": ind, "ty": 4, "nm": nombre, "sr": 1,
        "ks": {"o": val(o, 1), "r": val(r, 1), "p": val(p, 3), "a": val(a, 3), "s": val(s, 3)},
        "ao": 0, "shapes": formas, "ip": ip, "op": op, "st": 0, "bm": 0,
    }


def documento(nombre, w, h, op, capas):
    return {"v": "5.7.4", "fr": FPS, "ip": 0, "op": op, "w": w, "h": h, "nm": nombre,
            "ddd": 0, "assets": [], "layers": capas}


# Pétalo de sakura: punta abajo (0,10), muesca arriba (0,-7)
PETALO_V = [[0, 10], [-7, -3], [-3, -10], [0, -7], [3, -10], [7, -3]]
PETALO_I = [[4, -2], [0, 5], [-3, 0], [-1, -1], [-1.5, 0], [0, -4]]
PETALO_O = [[-4, -2], [0, -4], [1.5, 0], [1, -1], [3, 0], [0, 5]]


def petalo(dx=0.0, dy=0.0, escala=1.0):
    v = [[x * escala + dx, y * escala + dy] for x, y in PETALO_V]
    i = [[x * escala, y * escala] for x, y in PETALO_I]
    o = [[x * escala, y * escala] for x, y in PETALO_O]
    return trazado(v, i, o)


# ---------------------------------------------------------------- inicio.json
def animacion_inicio():
    W, H, OP = 400, 400, 96
    capas = []
    ind = iter(range(1, 100))

    # Pétalos cayendo (capas de arriba)
    caidas = [  # x inicial, deriva x, frame inicio, duración, giro, escala
        (70, 60, 0, 80, 300, 1.1), (150, -40, 12, 84, 260, 0.9),
        (300, 50, 4, 78, -320, 1.2), (360, -70, 22, 74, 280, 0.8),
        (230, 40, 30, 66, -240, 1.0), (30, 80, 40, 56, 220, 0.9),
    ]
    for x0, dx, t0, dur, giro, esc in caidas:
        t1 = min(t0 + dur, OP)
        capas.append(capa(
            "petalo", [grupo([petalo(escala=esc), relleno(SAKURA), trazo(SAKURA_OSC, 0.8)])],
            next(ind), OP,
            p=_lineal([(t0, [x0, -20, 0]), (t1, [x0 + dx, 300, 0])]),
            r=_lineal([(t0, 0), (t1, giro)]),
            o=_lineal([(t0, 0), (t0 + 6, 100), (t1 - 8, 100), (t1, 0)]),
        ))

    # Barra de carga (relleno rojo que crece desde la izquierda)
    capas.append(capa(
        "barra_relleno", [grupo([rect(100, 0, 200, 8, 4), relleno(SHU)])],
        next(ind), OP, p=(100, 352), a=(0, 0),
        s=anim([(8, [0, 100, 100]), (84, [100, 100, 100])], ease=(0.45, 0.55)),
    ))
    capas.append(capa(
        "barra_fondo", [grupo([rect(200, 352, 200, 8, 4), relleno(BORDE)])],
        next(ind), OP, o=anim([(0, 0), (8, 100)]),
    ))

    # Nubes que entran desde los lados
    capas.append(capa(
        "nube_izq", [grupo([rect(0, 0, 70, 12, 6), relleno(WASHI, 0.95)])],
        next(ind), OP, p=anim([(14, [70, 226, 0]), (44, [112, 226, 0])]), o=anim([(14, 0), (34, 100)]),
    ))
    capas.append(capa(
        "nube_der", [grupo([rect(0, 0, 84, 12, 6), relleno(WASHI, 0.95)])],
        next(ind), OP, p=anim([(20, [340, 200, 0]), (50, [292, 200, 0])]), o=anim([(20, 0), (40, 100)]),
    ))

    # Monte Fuji con nieve
    monte = trazado([[40, 300], [182, 126], [218, 126], [360, 300]],
                    [[0, 0], [0, 0], [-8, -6], [0, 0]], [[0, 0], [8, -6], [0, 0], [0, 0]])
    nieve = trazado([[182, 126], [218, 126], [240, 152], [229, 145], [218, 158], [206, 145],
                     [194, 158], [182, 145], [160, 152]],
                    [[0, 0], [-8, -6], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0]],
                    [[8, -6], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0], [0, 0]])
    capas.append(capa("nieve", [grupo([nieve, relleno(WASHI)])], next(ind), OP,
                      p=anim([(0, [0, 24, 0]), (22, [0, 0, 0])]), o=anim([(0, 0), (16, 100)])))
    capas.append(capa("monte", [grupo([monte, relleno(AI)])], next(ind), OP,
                      p=anim([(0, [0, 24, 0]), (22, [0, 0, 0])]), o=anim([(0, 0), (16, 100)])))

    # Sol que sube por detrás del monte
    capas.append(capa(
        "sol", [grupo([elipse(0, 0, 112), relleno(SHU)])], next(ind), OP,
        p=anim([(6, [262, 236, 0]), (46, [262, 122, 0])], ease=(0.3, 0.2)),
        o=anim([(6, 0), (24, 100)]),
    ))
    return documento("inicio", W, H, OP, capas)


# -------------------------------------------------------------- cargando.json
def animacion_cargando():
    W, H, OP = 120, 120, 60
    n = 5
    capas = []
    # Centro de la flor
    capas.append(capa("centro", [grupo([elipse(0, 0, 12), relleno(SAKURA_OSC)])], 1, OP, p=(60, 60)))
    # Pétalos que se iluminan en secuencia
    petalos = []
    for k in range(n):
        claves = []
        for t in range(0, OP + 1, 5):
            fase = 2 * math.pi * (t - k * OP / n) / OP
            claves.append((t, round(30 + 70 * max(0.0, math.cos(fase)) ** 2, 1)))
        petalos.append(grupo(
            [petalo(dy=-22, escala=1.7), relleno(SAKURA), trazo(SAKURA_OSC, 1.4)],
            transformacion(r=k * 360 / n, o=_lineal(claves)), f"petalo{k}"))
    capas.append(capa("flor", petalos, 2, OP, p=(60, 60), r=_lineal([(0, 0), (OP, 72)])))
    return documento("cargando", W, H, OP, capas)


# ------------------------------------------------------- cargando_sakura.json
def animacion_sakura():
    """Toma el spinner descargado de LottieFiles y lo pasa a rosado sakura:
    un trazo en rosa intenso y el otro en rosa claro (también en el eco)."""
    datos = json.loads((AQUI / "original_loading_bar.json").read_text(encoding="utf-8"))
    tonos = [color(SAKURA_OSC), color("#F2A7B8")]
    for capa_ in datos["layers"]:
        for n, grupo_ in enumerate(capa_["shapes"]):
            for item in grupo_["it"]:
                if item["ty"] == "fl":
                    item["c"]["k"] = tonos[n % 2]
    datos["nm"] = "cargando sakura"
    return datos


def vista_previa(inicio, cargando, sakura):
    plantilla = (AQUI / "plantilla_vista_previa.html").read_text(encoding="utf-8")
    return (plantilla.replace("__INICIO__", json.dumps(inicio))
            .replace("__CARGANDO__", json.dumps(cargando))
            .replace("__SAKURA__", json.dumps(sakura)))

if __name__ == "__main__":
    inicio = animacion_inicio()
    cargando = animacion_cargando()
    (AQUI / "inicio.json").write_text(json.dumps(inicio, separators=(",", ":")), encoding="utf-8")
    (AQUI / "cargando.json").write_text(json.dumps(cargando, separators=(",", ":")), encoding="utf-8")
    sakura = animacion_sakura()
    (AQUI / "cargando_sakura.json").write_text(json.dumps(sakura, separators=(",", ":")), encoding="utf-8")
    (AQUI / "vista_previa.html").write_text(vista_previa(inicio, cargando, sakura), encoding="utf-8")
    print("Listo:", ", ".join(p.name for p in sorted(AQUI.glob("*.json"))), "y vista_previa.html")
