"""Prepare an offline compatibility fixture using the actual built jar and local dependencies."""
import json
import os
from pathlib import Path
import shutil
from zipfile import ZipFile

ROOT=Path(__file__).resolve().parents[1]
CONFIGS=("dynamic_fps.json","entityculling.json","immediatelyfast.json","modernfix-mixins.properties","moreculling.toml")
NETWORK=["-Dhttp.proxyHost=127.0.0.1","-Dhttp.proxyPort=9","-Dhttps.proxyHost=127.0.0.1",
         "-Dhttps.proxyPort=9","-Djava.net.useSystemProxies=false","-Djava.net.preferIPv4Stack=true"]

def stage(target, folder, *, client, without=(), paired=False, migration=False):
    base=ROOT/("build/visual-test/pairs" if paired else "build/pack-tests")
    if migration:
        if client or paired or not target.name.startswith("test-"):
            raise ValueError("Expected a dedicated upgrade test")
        base=ROOT/"build/upgrade-tests"
    if not target.resolve().is_relative_to(base.resolve()) or any(target.iterdir()):
        raise ValueError("Expected an empty isolated test folder")
    if not client:
        (target/"server.properties").touch(exist_ok=False)
    mods=target/"mods"
    mods.mkdir()
    ids={}
    for file in sorted(folder.glob("*.jar")):
        with ZipFile(file) as jar:
            meta=json.loads(jar.read("fabric.mod.json"))
        key=meta["id"]
        if key=="pastelpetal" or key in without:
            continue
        if key in ids:
            raise ValueError(f"Duplicate ID {key}")
        ids[key]=file.name
        shutil.copyfile(file,mods/file.name)
    if "fabric-api" not in ids:
        raise ValueError("Select a local mods directory including Fabric API")
    if client:
        (target/"config").mkdir()
        for name in CONFIGS:
            src=folder.parent/"config"/name
            if src.is_file():
                shutil.copyfile(src,target/"config"/name)
    template=ROOT/"build"/("visual-test" if client else "archive-tests/server")/"archive.args"
    params=[s.strip('"') for s in template.read_text(encoding="utf8").splitlines()]
    i=params.index("-cp")+1
    lib=next(Path(s.split("=",1)[1]) for s in params if s.startswith("-Dpetal.archive="))
    # An upgrade chooses the previous or current archive on the classpath per phase.
    if not migration:
        shutil.copyfile(lib,mods/lib.name)
        ids["pastelpetal"]=lib.name
    cp=[p for p in params[i].split(os.pathsep) if (migration or Path(p)!=lib) and
        ("/net.fabricmc.fabric-api/" not in p or "gametest-api-v1" in p)]
    params[i]=os.pathsep.join(cp)
    if not migration:
        params=[s if not s.startswith("-Dpetal.archive=") else "-Dpetal.archive="+(mods/lib.name).as_posix() for s in params]
    heap="2500m" if paired else "3000m" if client else "2100m"
    params=[s if not s.startswith("-Xmx") else "-Xmx"+heap for s in params]
    params=NETWORK+params
    (target/"included.json").write_text(json.dumps(ids,indent=2),encoding="utf8")
    (target/"archive.args").write_text("".join('"'+s+'"\n' for s in params),encoding="utf8")
    return ids
