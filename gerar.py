import json, os

def salvar(caminho, dados):
    caminho = "src/main/resources/" + caminho
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, "w", encoding="utf-8") as f:
        json.dump(dados, f, ensure_ascii=False)

def peca(de, ate, giro=None):
    e = {"from": de, "to": ate,
         "faces": {l: {"texture": "#t"} for l in ["north", "south", "east", "west", "up", "down"]}}
    if giro:
        e["rotation"] = {"origin": giro[0], "axis": giro[1], "angle": giro[2], "rescale": True}
    return e

pecas = []
for x in (0, 14):
    for z in (0, 14):
        pecas.append(peca([x, 0, z], [x + 2, 16, z + 2]))
for y in (0, 15):
    for z in (0, 15):
        pecas.append(peca([2, y, z], [14, y + 1, z + 1]))
    for x in (0, 15):
        pecas.append(peca([x, y, 2], [x + 1, y + 1, 14]))
for angulo in (45, -45):
    for z in (0, 15):
        pecas.append(peca([0, 7, z], [16, 9, z + 1], ([8, 8, z + 0.5], "z", angulo)))
    for x in (0, 15):
        pecas.append(peca([x, 7, 0], [x + 1, 9, 16], ([x + 0.5, 8, 8], "x", angulo)))

nome = "torre_reforcada"
base = "assets/analogaddon/"
salvar(base + "models/block/" + nome + ".json", {
    "parent": "minecraft:block/block",
    "textures": {"t": "minecraft:block/iron_block", "particle": "minecraft:block/iron_block"},
    "elements": pecas})
salvar(base + "models/item/" + nome + ".json", {"parent": "analogaddon:block/" + nome})
salvar(base + "blockstates/" + nome + ".json", {"variants": {"": {"model": "analogaddon:block/" + nome}}})
salvar(base + "lang/pt_br.json", {"block.analogaddon." + nome: "Torre Reforçada"})
salvar(base + "lang/en_us.json", {"block.analogaddon." + nome: "Reinforced Tower"})

salvar("data/analogaddon/loot_table/blocks/" + nome + ".json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "analogaddon:" + nome}],
               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
salvar("data/analogaddon/recipe/" + nome + ".json", {
    "type": "minecraft:crafting_shaped", "category": "building",
    "pattern": ["ICI", "CIC", "ICI"],
    "key": {"I": {"item": "minecraft:iron_ingot"}, "C": {"item": "minecraft:copper_ingot"}},
    "result": {"id": "analogaddon:" + nome, "count": 4}})
salvar("data/minecraft/tags/block/mineable/pickaxe.json", {"values": ["analogaddon:" + nome]})
