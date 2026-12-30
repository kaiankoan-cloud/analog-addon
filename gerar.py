import json, os, struct, zlib

RES = "src/main/resources/"

def salvar(caminho, dados):
    caminho = RES + caminho
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, "w", encoding="utf-8") as f:
        json.dump(dados, f, ensure_ascii=False)

# Desenho do item, 16x16
DESENHO = [
    "................",
    "...........k....",
    "..........k.....",
    ".........k......",
    "........k.......",
    ".kkkkkkkkkkkkkk.",
    ".kmmmmmmmmmmmmk.",
    ".kmgggggggmmmmk.",
    ".kmmmmmmmmmoomk.",
    ".kmkmkmkmmmoomk.",
    ".kmmkmkmkmmmmmk.",
    ".kmkmkmkmmmrmmk.",
    ".kmmmmmmmmmmmmk.",
    ".kkkkkkkkkkkkkk.",
    "................",
    "................",
]
CORES = {".": (0, 0, 0, 0), "k": (30, 30, 34, 255), "m": (120, 86, 60, 255),
         "g": (170, 215, 140, 255), "o": (215, 215, 215, 255), "r": (210, 60, 50, 255)}

def bloco(tipo, dados):
    return struct.pack(">I", len(dados)) + tipo + dados + struct.pack(">I", zlib.crc32(tipo + dados))

pixels = b"".join(b"\0" + b"".join(bytes(CORES[c]) for c in linha) for linha in DESENHO)
png = (b"\x89PNG\r\n\x1a\n" + bloco(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
       + bloco(b"IDAT", zlib.compress(pixels)) + bloco(b"IEND", b""))
textura = RES + "assets/analogaddon/textures/item/radio_portatil.png"
os.makedirs(os.path.dirname(textura), exist_ok=True)
with open(textura, "wb") as f:
    f.write(png)

salvar("assets/analogaddon/models/item/radio_portatil.json",
       {"parent": "minecraft:item/generated", "textures": {"layer0": "analogaddon:item/radio_portatil"}})
salvar("assets/analogaddon/lang/pt_br.json", {"item.analogaddon.radio_portatil": "Rádio Portátil"})
salvar("assets/analogaddon/lang/en_us.json", {"item.analogaddon.radio_portatil": "Portable Radio"})
salvar("data/analogaddon/recipe/radio_portatil.json", {
    "type": "minecraft:crafting_shaped", "category": "equipment",
    "pattern": ["  C", "III", "IRI"],
    "key": {"C": {"item": "minecraft:copper_ingot"}, "I": {"item": "minecraft:iron_ingot"},
            "R": {"item": "minecraft:redstone"}},
    "result": {"id": "analogaddon:radio_portatil", "count": 1}})
