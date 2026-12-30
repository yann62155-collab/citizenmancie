"""Génère apercu-particules.html : un aperçu 3D autonome des particules de chaque sort.

    python generer.py <client-1.21.1-extra.jar> <ars_nouveau.jar> <sortie.html>

Relus à chaque génération : les fiches @Sort de sorts/, Mancie.java, particle_definitions/*.json et les textures.
Le mouvement des effets est porté à la main dans sorts.js : à mettre à jour si une animation change.
"""
import base64, io, json, re, sys, zipfile
from pathlib import Path
from PIL import Image

ICI = Path(__file__).resolve().parent
MOD = ICI.parents[1] / "src/main"
JAVA = MOD / "java/fr/citizen/mancie/spell"
mc_jar, ars_jar, sortie = sys.argv[1:4]

# --- sorts
mancies = [
    {"id": m[1], "nom": m[2], "sym": m[3], "coul": "#%06x" % (int(m[4]) & 0xFFFFFF), "cle": m[0]}
    for m in re.findall(r'(\w+)\("(\w+)", "([^"]+)", "([^"]+)", (-?\d+)', (JAVA / "Mancie.java").read_text("utf-8"))
]
FICHIERS_JS = ("sorts.js", "ameliore.js", "hereditaires.js", "necromancie.js")
dessins = "".join((ICI / f).read_text("utf-8") for f in FICHIERS_JS)
sorts = []
for f in (JAVA.parent / "sorts").rglob("*.java"):
    fiche = re.search(r"@Sort\((.*?)\n\)", f.read_text("utf-8"), re.S)
    if fiche:
        c = dict(re.findall(r'(?m)^\s*(\w+) = "?(.*?)"?,?$', fiche[1]))
        sorts.append({"id": c["id"], "mancie": c["mancie"].split(".")[1], "nom": c["nom"], "desc": c["description"], "cd": float(c["recharge"]), "vie": float(c.get("vie", 0)), "mana": 2 * int(c["mana"]), "ordre": int(c["ordre"])})
sorts.sort(key=lambda s: ([m["cle"] for m in mancies].index(s["mancie"]), s.pop("ordre"), s["id"]))
# Les deux dragons partagent leurs dessins, nommés sans leur couleur.
for s in [s for s in sorts if not re.search(r"\b" + re.sub(r"_dragon_(blanc|noir)$", "", s["id"]) + r"(_dragon_\w+)?\b", dessins)]:
    print("Sans dessin dans l'aperçu, ignoré :", s["id"])
    sorts.remove(s)
assert len(mancies) >= 6 and sorts, (len(mancies), len(sorts))
# Sorts héréditaires : dessinés dans hereditaires.js, sans version « avant la 1.8.0 ».
for s in sorts:
    if s["id"] in ("renaissance_du_phenix", "cathedrale_celeste", "nuit_sans_fin", "ere_glaciaire", "ragnarok", "comete_de_feu", "laser_divin", "appel_des_heros"):
        s["heritage"] = True
    elif s["mancie"] == "NECROMANCIE":
        s["seul"] = True

# --- émetteurs ParticleStorm
storm = {}
for f in sorted((MOD / "resources/assets/citizenmancie/particle_definitions").glob("*.json")):
    e = json.loads(f.read_text("utf-8"))["particle_effect"]
    c = {k.split(":")[1]: v for k, v in e["components"].items()}
    rendu = e["description"]["basic_render_parameters"]
    disque = "emitter_shape_disc" in c
    forme = c["emitter_shape_disc" if disque else "emitter_shape_sphere"]
    vie = re.fullmatch(r"([\d.]+) \+ variable\.particle_random_1 \* ([\d.]+)", c["particle_lifetime_expression"]["max_lifetime"])
    taille = re.fullmatch(
        r"([\d.]+) \* \(1 - variable\.particle_age / variable\.particle_lifetime \* 0\.75\) \* \(0\.6 \+ variable\.particle_random_2 \* 0\.8\)",
        c["particle_appearance_billboard"]["size"][0])
    grad = c["particle_appearance_tinting"]["color"]["gradient"]
    cles = sorted(grad, key=float)
    debit = c.get("emitter_rate_steady", {})
    storm[f.name.split(".")[0]] = {
        "tex": rendu["texture"].split(":")[1], "add": rendu["material"] == "particles_add",
        "active": c["emitter_lifetime_once"]["active_time"], "num": c.get("emitter_rate_instant", {}).get("num_particles", 0),
        "rate": debit.get("spawn_rate", 0), "max": debit.get("max_particles", 0),
        "shape": "disc" if disque else "sphere", "radius": forme["radius"], "offset": forme.get("offset", [0, 0, 0]), "dir": forme["direction"],
        "life": [float(vie[1]), float(vie[2])], "size": float(taille[1]), "speed": c["particle_initial_speed"],
        "acc": c["particle_motion_dynamic"]["linear_acceleration"], "drag": c["particle_motion_dynamic"]["linear_drag_coefficient"],
        "spin": c.get("particle_initial_spin", {}).get("rotation_rate", 0), "grad": {"k": [float(k) for k in cles], "v": [grad[k] for k in cles]},
    }

# --- atlas de textures
noms = ["flame", "soul_fire_flame", "lava", "flash", "heart", "glow", "glint", "damage", "critical_hit"]
for base, n in (("generic", 8), ("glitter", 8), ("spark", 8), ("explosion", 16), ("sonic_boom", 16), ("sweep", 8)):
    noms += [f"{base}_{i}" for i in range(n)]
images = {}
for jar, prefixe, liste in ((mc_jar, "assets/minecraft/textures/particle/", noms),
                            (ars_jar, "assets/ars_nouveau/textures/particle/", ["particle_glow"] + [f"sparkle_{i}" for i in range(4)])):
    with zipfile.ZipFile(jar) as z:
        for n in liste:
            im = Image.open(io.BytesIO(z.read(prefixe + n + ".png"))).convert("RGBA")
            images[n] = im.crop((0, 0, im.width, min(im.width, im.height)))
COTE = 512
atlas, uv, x, y, h = Image.new("RGBA", (COTE, COTE)), {}, 0, 0, 0
for n, im in sorted(images.items(), key=lambda t: -t[1].height):
    if x + im.width > COTE:
        x, y, h = 0, y + h, 0
    assert y + im.height <= COTE, "atlas trop petit"
    atlas.paste(im, (x, y))
    uv[n] = [x / COTE, y / COTE, (x + im.width) / COTE, (y + im.height) / COTE]
    x, h = x + im.width, max(h, im.height)
tampon = io.BytesIO()
atlas.save(tampon, "PNG")

donnees = {"mancies": mancies, "sorts": sorts, "storm": storm, "uv": uv, "atlas": "data:image/png;base64," + base64.b64encode(tampon.getvalue()).decode()}
html = (ICI / "gabarit.html").read_text("utf-8")
html = html.replace("/*DONNEES*/", "const DATA = " + json.dumps(donnees, ensure_ascii=False) + ";").replace("/*SORTS*/", "".join((ICI / f).read_text("utf-8") for f in FICHIERS_JS))
Path(sortie).write_text(html, "utf-8", newline="\n")
print(f"{sortie} : {len(html) // 1024} Ko, {len(sorts)} sorts, {len(storm)} émetteurs, {len(images)} textures")
