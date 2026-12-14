"""Offline checks for the built PastelPetal archives. Run after gradlew build.

Python 3.10+ and Pillow. This reads the project, never a Minecraft installation.
Pass --dist to additionally verify the assembled local modpack folders and ZIPs.
"""
from __future__ import annotations

import argparse
from collections import Counter
from hashlib import sha256
from io import BytesIO
import json
import math
from pathlib import Path, PurePosixPath
import re
import zipfile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = "assets/pastelpetal/"
DATA = "data/pastelpetal/"
MOD = "pastelpetal:"
PROPS = dict(line.split("=", 1) for line in
             (ROOT / "gradle.properties").read_text(encoding="utf8").splitlines()
             if "=" in line and not line.startswith("#"))
VERSION = PROPS["mod_version"]
JAR = ROOT / "build" / "libs" / f"pastelpetal-{VERSION}.jar"
SOURCE = JAR.with_name(JAR.stem + "-sources.jar")


def check(ok, reason):
    if not ok:
        raise ValueError(reason)


def parse(data, label):
    def unique(pairs):
        obj = {}
        for key, value in pairs:
            check(key not in obj, f"Duplicate JSON key {key} in {label}")
            obj[key] = value
        return obj

    def invalid(value):
        raise ValueError(f"{label} contains non-finite number {value}")

    return json.loads(data.decode("utf-8"), object_pairs_hook=unique, parse_constant=invalid)


def validate_zip(archive):
    names = [e.filename for e in archive.infolist() if not e.is_dir()]
    check(len(names) == len(set(s.casefold() for s in names)), "Duplicate/case-colliding archive paths")
    for key in names:
        check("\\" not in key and not key.startswith("/") and ":" not in key
              and ".." not in PurePosixPath(key).parts, f"Unexpected archive path {key}")
    bad = archive.testzip()
    check(bad is None, f"CRC failure in {bad}")
    return set(names)


def contents(folder):
    return {f.relative_to(folder).as_posix(): f for f in folder.rglob("*") if f.is_file()}


def crawl(obj):
    if isinstance(obj, list):
        for child in obj:
            yield from crawl(child)
    elif isinstance(obj, dict):
        yield obj
        for child in obj.values():
            yield from crawl(child)


def check_sources(binary, source):
    files = validate_zip(binary)
    srcfiles = validate_zip(source)
    permitted = {"META-INF/MANIFEST.MF"}
    resources = contents(ROOT / "src/main/resources")
    java = {}
    for kind in ["main", "client"]:
        for path, file in contents(ROOT / "src" / kind / "java").items():
            check(path.endswith(".java") and path not in java, f"Unexpected source {path}")
            java[path] = file
            check(source.read(path) == file.read_bytes(), f"Stale Java source {path}")
            check(path[:-5] + ".class" in files, f"Missing Java class for {path}")
    for name, file in resources.items():
        blob = file.read_bytes()
        check(source.read(name) == blob, f"Stale resource in sources archive {name}")
        if name == "fabric.mod.json":
            blob = blob.replace(b"${version}", VERSION.encode())
        check(binary.read(name) == blob, f"Stale resource in mod {name}")
    extra = srcfiles - permitted - set(resources) - set(java)
    check(not extra, f"Unexpected source entries {sorted(extra)[:5]}")
    classes = files - permitted - set(resources)
    for path in classes:
        owner = path[:-6].split("$")[0] + ".java"
        check(path.endswith(".class") and owner in java and binary.read(path)[0:4] == bytes.fromhex("CAFEBABE"),
              f"Unexpected binary entry {path}")
    return {"java_sources": len(java), "classes": len(classes), "resources": len(resources)}


def validate_art(binary, data, files):
    textures = {name for name in files if name.endswith(".png")}
    for key in textures:
        with Image.open(BytesIO(binary.read(key))) as image:
            check(image.format == "PNG" and min(image.size) > 0, f"Invalid PNG {key}")
            image.verify()
    models = {name[len(ASSETS+"models/"):-5]: row for name, row in data.items()
              if name.startswith(ASSETS+"models/")}
    seen = set()

    def texture(ref, mapping, context):
        chain = set()
        while True:
            if isinstance(ref,dict):
                ref = ref["sprite"]
            if not ref.startswith("#"):
                break
            check(ref not in chain and ref[1:] in mapping, f"{context} unresolved texture {ref}")
            chain.add(ref)
            ref = mapping[ref[1:]]
        if ref.startswith(MOD):
            dest = ASSETS+"textures/"+ref.removeprefix(MOD)+".png"
            check(dest in textures, f"{context} missing {dest}")
            if context.startswith("block/"):
                check(not ref.startswith(MOD+"item/"), f"{context} uses an item-only sprite {ref}")

    for name, model in models.items():
        current = name
        chain = []
        while current in models:
            check(current not in chain, f"Model parent cycle {name}")
            chain.append(current)
            parent = models[current].get("parent", "")
            if not parent.startswith(MOD):
                break
            current = parent.removeprefix(MOD)
            check(current in models, f"{name} missing parent {current}")
        layers = {}
        elements = []
        for key in reversed(chain):
            layers.update(models[key].get("textures", {}))
            elements = models[key].get("elements", elements)
        for ref in layers.values():
            texture(ref, layers, name)
        for box in elements:
            for coord in (*box["from"], *box["to"]):
                check(math.isfinite(coord), f"Invalid model coordinate in {name}")
            for face in box["faces"].values():
                texture(face["texture"], layers, name)

    for path, obj in data.items():
        if not path.startswith(ASSETS):
            continue
        for node in crawl(obj):
            for field in ("parent", "model"):
                ref = node.get(field)
                if isinstance(ref, str) and ref.startswith(MOD):
                    key = ref.removeprefix(MOD)
                    check(key in models, f"{path} missing {key}")
                    seen.add(key)
            if node.get("type") == "minecraft:select":
                options = [value for case in node["cases"] for value in
                           (case["when"] if isinstance(case["when"],list) else [case["when"]])]
                check(len(set(options)) == len(options) and "fallback" in node, f"Invalid select {path}")

    return {"png": len(textures), "models": len(models), "referenced_models": len(seen)}


def validate_content(binary, data, files):
    manifest = data["fabric.mod.json"]
    check(manifest["version"] == VERSION and manifest["id"] == "pastelpetal", "Version mismatch")
    check(manifest["icon"] in files, "Missing icon")
    for values in manifest["entrypoints"].values():
        for cls in values:
            check(cls.replace(".", "/") + ".class" in files, f"Missing class {cls}")
    for mixin in manifest["mixins"]:
        config = data[mixin["config"]]
        for key in ("mixins", "server", "client"):
            for cls in config.get(key, []):
                path = (config["package"]+"."+cls).replace(".", "/") + ".class"
                check(path in files, f"Missing mixin {cls}")

    def registry(prefix):
        return {name[len(prefix):-5]:obj for name,obj in data.items() if name.startswith(prefix)}

    items = registry(ASSETS+"items/")
    blocks = registry(ASSETS+"blockstates/")
    lang = data[ASSETS+"lang/en_us.json"]
    recipes = registry(DATA+"recipe/")
    loot = registry(DATA+"loot_table/blocks/")
    unlocks = registry(DATA+"advancement/")
    check(blocks.keys() == loot.keys(), f"Block loot mismatch {blocks.keys() ^ loot.keys()}")
    for name in blocks:
        check(lang.get("block.pastelpetal."+name), f"No block label for {name}")
        check(loot[name].get("type") == "minecraft:block", f"Loot type {name}")
        check(loot[name].get("random_sequence") == MOD+"blocks/"+name, f"Loot random sequence {name}")
        for pool in loot[name]["pools"]:
            check("conditions" not in pool, f"Legacy condition in {name}")
            if "condition" in pool:
                check("type" in pool["condition"], f"Condition missing type in {name}")
            for row in pool["entries"]:
                if row.get("name","").startswith(MOD):
                    check(row["name"].removeprefix(MOD) in items, f"Unknown drop in {name}")
    for name in items:
        check(lang.get("item.pastelpetal."+name) or lang.get("block.pastelpetal."+name), f"No item label {name}")
    for name, obj in data.items():
        if not name.startswith("data/minecraft/tags/"):
            continue
        keys = items if "/item/" in name else blocks
        for value in obj["values"]:
            if value.startswith(MOD):
                check(value.removeprefix(MOD) in keys, f"Unknown value in {name}")
    rewards = Counter()
    for name, advancement in unlocks.items():
        rewards.update(advancement["rewards"]["recipes"])
        check(any(c["trigger"] == "minecraft:inventory_changed" for c in advancement["criteria"].values()),
              f"Recipe {name} has no material unlock")
        for group in advancement["requirements"]:
            check(set(group) <= advancement["criteria"].keys(), f"Bad criteria in {name}")
    check(rewards == Counter(MOD+name for name in recipes), "Missing or duplicate recipe unlock")
    for name, recipe in recipes.items():
        result = recipe["result"]
        valid = result["id"].startswith("minecraft:") or result["id"].removeprefix(MOD) in items
        check(valid and result.get("count",1) > 0, f"Invalid result {name}")
        if "pattern" in recipe:
            pattern = recipe["pattern"]
            check(0 < len(pattern) <= 3 and 0 < len(pattern[0]) <= 3 and len(set(map(len,pattern))) == 1,
                  f"Pattern size {name}")
            check(set("".join(pattern))-{" "} == recipe["key"].keys(), f"Ingredient keys {name}")
            ingredients = recipe["key"].values()
        else:
            ingredients = recipe["ingredients"]
        for ingredient in ingredients:
            if isinstance(ingredient,str) and ingredient.startswith(MOD):
                check(ingredient.removeprefix(MOD) in items, f"Unknown ingredient in {name}")
    for key, row in data[ASSETS+"sounds.json"].items():
        check(row["subtitle"] in lang, f"Missing subtitle for {key}")
        for wave in row["sounds"]:
            name = wave if isinstance(wave,str) else wave["name"]
            dest = ASSETS+"sounds/"+name.removeprefix(MOD)+".ogg"
            check(dest in files and binary.read(dest).startswith(b"OggS"), f"Invalid sound {name}")
    workshop = {row["id"]:row for row in data["pastelpetal/workshop.json"]}
    check(len(workshop) == len(data["pastelpetal/workshop.json"]), "Duplicate workshop IDs")
    check(set(workshop) == {v["when"] for v in items["blueprint"]["model"]["cases"]}, "Missing sheet")
    plans = set()
    previews=0
    for name, row in workshop.items():
        check(name in blocks and name in items and name in recipes, f"Incomplete piece {name}")
        selection=items[name]["model"]
        if row["kind"]=="bed":
            check(selection["model"]==MOD+"block/atelier/"+name, f"Wrong bed preview {name}")
            previews+=1
        else:
            actual={c["when"]:c["model"]["model"] for c in selection["cases"]}
            expected={}
            for shade in ("sakura","lavender","mint","peach","buttercream","sky"):
                for on in ([False,True] if row["active"] else [False]):
                    state=f"color={shade},facing=north"+(f",open={str(on).lower()}" if row["active"] else "")
                    expected["preview/"+shade+("/active" if on else "")]=blocks[name]["variants"][state]["model"]
            check(actual==expected and selection["fallback"]["model"]==expected["preview/sakura"],
                  f"Inspect models differ from placed designs {name}")
            previews+=len(actual)
        check(recipes[name]["pattern"] == row["pattern"] and
              recipes[name]["result"].get("count",1) == row["count"], f"Unsynchronized recipe {name}")
        for folder in ["item","gui/journal"]:
            path = ASSETS+"textures/"+folder+"/plans/"+name+".png"
            check(path in files, f"No blueprint {path}")
        plans.add(sha256(binary.read(ASSETS+"textures/item/plans/"+name+".png")).digest())
    check(len(plans) == len(workshop), "Duplicate blueprint preview")
    for name, cases in (("house_drink",480),("iced_cake",320),("perfume",32),
                        ("pressed_flower",24),("keepsake_card",58)):
        model = items[name]["model"]
        if name in ("house_drink","iced_cake","perfume"):
            check(model["property"]=="minecraft:display_context" and model["cases"][0]["when"]==["gui","head"],
                  f"Missing inventory art {name}")
            contexts=[model["cases"][0]["model"],model["fallback"]]
        else:
            contexts=[model]
        sets=[]
        for context in contexts:
            layers=context.get("models",[context])
            if name=="house_drink":
                shapes={method+str(n) for method in ("layer","swirl","shake") for n in (1,2,3)}
                liquid,rim,cups,topping=layers
                check(liquid["index"]==cups["index"]==5 and {case["when"] for case in liquid["cases"]}==shapes
                      and set(cups["cases"][0]["when"])==shapes, "Missing mixing technique or ratio")
                badges=cups["cases"][0]["model"]
                check(badges["index"]==3 and {o["when"] for o in badges["cases"]}=={"glass","leaf","moon","picnic"},
                      "Incomplete glass decoration")
                for entry in liquid["cases"]+badges["cases"]:
                    layer=entry["model"]
                    tints=layer["tints"]
                    check(all(t["type"]=="minecraft:constant" or
                          (t["type"]=="minecraft:custom_model_data" and 0<=t["index"]<5) for t in tints),"Invalid drink tint")
                    content=data[ASSETS+"models/"+layer["model"].removeprefix(MOD)+".json"]
                    if "elements" in content:
                        check(all(face["tintindex"] in range(len(tints)) for e in content["elements"]
                                  for face in e["faces"].values()),"Invalid table drink face")
                    else:
                        check(len(tints)==len(content["textures"])<=5,"Invalid drink sprite")
                layers=[liquid["fallback"],rim,cups["fallback"],topping]
            choices={layer.get("index",0):sorted(case["when"] for case in layer["cases"]) for layer in layers}
            check(math.prod(len(keys) for keys in choices.values())==cases, f"Incomplete options {name}")
            sets.append(choices)
        check(sets[0]==sets[-1],f"Inconsistent in-world and menu choices for {name}")
    origins = [
        "blossom","feline","siren","sprite","celestial","dream","sugar","kitsune",
        "honey","crystal","cloud","cottage","human","moth","otter","stag"
    ]
    check(lang.get("key.pastelpetal.gift"),"Missing origin control")
    sound_keys=data[ASSETS+"sounds.json"]
    check({"mix_pour","mix_stir","mix_shake"}<=sound_keys.keys(),"Missing counter cue")
    check(set("gift_"+name for name in origins)=={k for k in sound_keys if k.startswith("gift_")},
          "Origin sounds disagree with paths")
    check({"wishing_pool","pond_bloom","pond_answer","pond_close","gem_note"}<=sound_keys.keys(),
          "Missing ceremony or duet cue")
    def illustrations(folder,names,size):
        stamps=set()
        for key in names:
            path=ASSETS+"textures/gui/journal/"+folder+"/"+str(key)+".png"
            check(path in files,f"Missing {path}")
            with Image.open(BytesIO(binary.read(path))) as sample:
                pixels=sample.convert("RGBA")
                check(pixels.size==size and pixels.getbbox() is not None,f"Empty or missized artwork {path}")
                identity=sha256(pixels.tobytes()).digest()
                check(identity not in stamps,f"Repeated illustration {path}")
                stamps.add(identity)
    illustrations("origins",origins+["pond","pool","dawn","twilight"]+["dream_"+str(i) for i in range(4)],(192,112))
    illustrations("mixing",("berry matcha mocha honey orchard twilight milk coffee tea soda layer swirl shake "
                            "glass leaf moon picnic plain cream pearls fruit starlight").split(),(40,40))
    illustrations("mixing",["cat0","cat1","cat2"],(48,48))
    illustrations("mixing",["counter"],(192,144))
    illustrations("mixing/tastes",("sampler meadow truffle sundae picnic rain fern apiary grove wish "
                                   "book tart dusk sun firefly train").split(),(144,74))
    illustrations("mixing",["spoon"],(20,60))
    illustrations("mixing",("behind handle reflection badge_glass badge_leaf badge_moon badge_picnic "
                            "top_plain top_cream top_pearls top_fruit top_starlight").split(),(96,112))
    illustrations("origins",(name+"_seal" for name in origins),(48,48))
    illustrations("origins",("tint_"+str(i) for i in range(16)),(32,32))
    trait_pins=[f"{slot}_{i}" for slot in ("wings","ears","tail","antlers","marks") for i in range(1,8)]
    illustrations("origins/traits",["none",*trait_pins],(40,40))
    illustrations("frames",range(1,30),(128,128))
    illustrations("frames",("preview_"+str(i) for i in [*range(6),*range(14,30)]),(128,128))
    illustrations("trips",range(8),(128,128))
    illustrations("stickers",range(58),(48,48))
    illustrations("cards",range(58),(64,64))
    printed=items["keepsake_card"]["model"]["cases"]
    for number in range(58):
        art=ASSETS+"textures/gui/journal/cards/"+str(number)+".png"
        copy=ASSETS+"textures/item/cards/"+str(number)+".png"
        check(binary.read(art)==binary.read(copy),f"Card {number} mismatches print")
        check(printed[number]["when"]==str(number) and printed[number]["model"]["model"]==MOD+"item/cards/"+str(number),
              f"Card index drift for {number}")
    return {"items":len(items),"blocks":len(blocks),"loot":len(loot),"recipes":len(recipes),
            "origins":len(origins),"cards":len(printed),
            "advancements":len(unlocks),"workshop":len(workshop),"furniture_previews":previews,
            "audio":sum(f.endswith(".ogg") for f in files),"language_keys":len(lang)}


DIST = ROOT / "build/dist"
RELEASE = VERSION.split("+")[0]
CLIENT_ZIP = DIST / "pastelpetal-client.zip"
SERVER_ZIP = DIST / f"pastelpetal-server-mods-{RELEASE}.zip"
PROJECT_ZIP = DIST / f"pastelpetal-project-{RELEASE}.zip"
ESSENTIAL_ZIP = DIST / f"pastelpetal-essential-{RELEASE}.zip"
DOCS = ["GUIDE.md", "MIXING.md", "PETALBORN.md", f"RELEASE-{RELEASE}.md"]
CONFIGS = {"dynamic_fps.json","entityculling.json","immediatelyfast.json",
           "modernfix-mixins.properties","moreculling.toml"}


def project_files():
    paths = ["build.gradle", "gradle.properties", "gradlew", "gradlew.bat", "settings.gradle",
             "README.md", "TESTING.md", "RELEASE-1.0.1.md", "RELEASE-2.0.0.md", *DOCS]
    result = {name:ROOT/name for name in paths}
    for folder in ["src","gradle"]:
        for key, path in contents(ROOT / folder).items():
            if "__pycache__" not in path.parts:
                result[folder+"/"+key] = path
    for file in sorted((ROOT/"tools").glob("*.py")):
        # The original local renderers reference a separate private reference library.
        if file.name in {"baseline.py","run_da3_items.py","build_depth_items.py",
                         "build_wearables_3d.py","build_pastel_assets.py"} or file.name.startswith("render_"):
            continue
        result["tools/"+file.name] = file
    for name,file in result.items():
        check(file.is_file() and not file.is_symlink(), f"Missing or unexpected source file {name}")
        check(file.suffix in {".png",".ogg",".jar",".java",".json",".gradle",".py",".properties",
                              ".bat",".md",""}, f"Unexpected type in source {name}")
        if file.suffix not in {".png",".ogg",".jar"}:
            body = file.read_text(encoding="utf8")
            check(not re.search(r"[A-Za-z]:[\\/]+Users[\\/]",body,re.I), f"Local user path in {name}")
    return result


def verify_matching_archive(path, expected):
    with zipfile.ZipFile(path) as archive:
        members = validate_zip(archive)
        diff = members ^ expected.keys()
        check(not diff, f"Unexpected contents of {path.name}: {sorted(diff)[:10]}")
        for name, file in expected.items():
            check(archive.read(name) == file.read_bytes(), f"{path.name} does not match {name}")


def verify_dist(folder=DIST, *, full_only=False):
    from build_modpack import audit_mod_folder
    from package_cottage import ARCHIVE as cottage, STATION, STATION_ARCHIVE, verify as verify_cottage

    summary = {}
    if not full_only and cottage.exists():
        summary["cottage_sha256"] = verify_cottage(cottage)
        summary["cottage_bytes"] = cottage.stat().st_size
    if not full_only and STATION_ARCHIVE.exists():
        summary["station_sha256"] = verify_cottage(STATION_ARCHIVE, STATION)
        summary["station_bytes"] = STATION_ARCHIVE.stat().st_size
    def jars(folder, side):
        found = {}
        files = contents(folder)
        for name,file in files.items():
            check(name.endswith(".jar") and "/" not in name, f"Non-mod file {name}")
            with zipfile.ZipFile(file) as jar:
                check(jar.testzip() is None, f"CRC failure {name}")
                manifest = json.loads(jar.read("fabric.mod.json"))
                key = manifest["id"]
                check(key not in found, f"Duplicate {key} in {side}")
                found[key] = file
        check(found.get("pastelpetal")==folder/JAR.name and found["pastelpetal"].read_bytes()==JAR.read_bytes(),
              f"Unmatched mod on {side}")
        check("fabric-api" in found, f"Missing Fabric API for {side}")
        errors=audit_mod_folder(side,folder,"client" if side=="server" else "server")
        check(not errors, f"Metadata check for {side}: {errors[:5]}")
        summary[side+"_mods"] = len(files)
        return files,found

    client = folder/"client-pack"
    client_jars, cmods = jars(client/"mods","client")
    server_jars, smods = jars(folder/"server-mods","server")
    for key in cmods.keys() & smods.keys():
        check(cmods[key].read_bytes()==smods[key].read_bytes(), f"Mismatched common dependency {key}")
    config = contents(client/"config")
    check(config.keys()==CONFIGS, "Unexpected client settings")
    for name,file in config.items():
        if name.endswith(".json"):
            obj=parse(file.read_bytes(),name)
            if name == "dynamic_fps.json":
                check(set(obj["states"])=={"hovered","unfocused","invisible"},"Dynamic FPS states")
    expected = {"mods/"+name:file for name,file in client_jars.items()}
    expected.update({"config/"+name:file for name,file in config.items()})
    expected.update({name:ROOT/name for name in DOCS})
    expected["README-INSTALL.txt"] = client/"README-INSTALL.txt"
    check(contents(client).keys()==expected.keys(),"Unexpected file in client release")
    for name,file in expected.items():
        check((client/name).read_bytes()==file.read_bytes(),f"Client file drift in {name}")
    verify_matching_archive(folder/CLIENT_ZIP.name,expected)
    verify_matching_archive(folder/SERVER_ZIP.name,server_jars)
    if full_only:
        return summary
    lite=contents(folder/"client-staging")
    only={name:file for name,file in lite.items() if name.endswith(".jar")}
    check(len(only)==2 and only[JAR.name].read_bytes()==JAR.read_bytes() and
          any(name.startswith("fabric-api-") for name in only) and
          set(lite)==set(only)|{"INSTALL_README.txt",*DOCS}, "Unexpected essential pack contents")
    for name in DOCS:
        check(lite[name].read_bytes()==(ROOT/name).read_bytes(),f"Stale guide {name} in essential pack")
    api=next(file for name,file in only.items() if name.startswith("fabric-api-"))
    with zipfile.ZipFile(api) as zip_api:
        check(zip_api.testzip() is None and json.loads(zip_api.read("fabric.mod.json"))["id"]=="fabric-api",
              "Missing Fabric API in essential pack")
    verify_matching_archive(folder/ESSENTIAL_ZIP.name,lite)
    source=project_files()
    verify_matching_archive(folder/PROJECT_ZIP.name,source)
    summary["project_files"] = len(source)
    for kind,path in [("client_pack",CLIENT_ZIP),("server_pack",SERVER_ZIP),("project",PROJECT_ZIP),
                      ("essential_pack",ESSENTIAL_ZIP),("sources",SOURCE)]:
        if kind!="sources":
            path=folder/path.name
        summary[kind+"_sha256"] = sha256(path.read_bytes()).hexdigest()
    return summary



def verify(dist=False):
    with zipfile.ZipFile(JAR) as binary, zipfile.ZipFile(SOURCE) as source:
        stats = check_sources(binary, source)
        files = set(binary.namelist())
        data = {n:parse(binary.read(n),n) for n in files if n.endswith(".json")}
        stats["json"] = len(data)
        stats.update(validate_art(binary, data, files))
        stats.update(validate_content(binary, data, files))
    stats["version"] = VERSION
    stats["jar_sha256"] = sha256(JAR.read_bytes()).hexdigest()
    if dist:
        stats.update(verify_dist())
    return stats


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dist", action="store_true")
    result = verify(parser.parse_args().dist)
    report = json.dumps(result, sort_keys=True, indent=2)
    print(report)
    dest = ROOT/"build/reports/release-check.json"
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(report+"\n",encoding="utf8")
