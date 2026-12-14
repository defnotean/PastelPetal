"""Export one clean, generated example world. Requires nbtlib and Pillow.

Use the Essential cottagebuild or stationbuild test, then run this script with the matching option.
Never reads a launcher instance. Does not modify the input, user settings, or a live world.
"""
from hashlib import sha256
import argparse
import gzip
import io
import os
from pathlib import Path
import re
import tempfile
from zipfile import ZipFile, ZIP_DEFLATED, ZipInfo

from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
QA=(ROOT/"build/visual-test").resolve()
DIST=ROOT/"build/dist"
LABEL="Honeybell Cottage"
STATION="Starling Station"
STEMS={LABEL:"honeybell", STATION:"starling"}
VERSION=next(line.split("=")[1].split("+")[0] for line in (ROOT/"gradle.properties").read_text().splitlines()
             if line.startswith("mod_version="))
ARCHIVE=DIST/f"Honeybell-Cottage-{VERSION}.zip"
STATION_ARCHIVE=DIST/f"Starling-Station-{VERSION}.zip"
DIM="dimensions/minecraft/overworld/"
PERSISTENT={
    "data/fabric/registry_entries.dat",
    "data/minecraft/game_rules.dat",
    "data/minecraft/world_gen_settings.dat",
    "data/minecraft/world_clocks.dat",
    "data/minecraft/weather.dat",
    "data/minecraft/random_sequences.dat",
    DIM+"data/minecraft/world_border.dat",
    DIM+"data/minecraft/scheduled_events.dat",
}
REGION=re.compile(r"dimensions/minecraft/overworld/(?:region|entities|poi)/r\.-?\d+\.-?\d+\.mca")


def need(ok,label):
    if not ok:
        raise ValueError(label)


def template(label=LABEL):
    folder=(QA/(STEMS[label]+"-world.txt")).read_text(encoding="utf-8").strip()
    need(re.fullmatch(re.escape(label)+r"(?: \(\d+\))?",folder),"No matching test generation")
    source=(QA/"saves"/folder).resolve(strict=True)
    need(source.parent==QA/"saves" and not source.is_symlink(),"Unexpected world path")
    return source


def world_data(source,label=LABEL):
    import nbtlib
    nbt=nbtlib.load(source/"level.dat")
    data=nbt["Data"]
    need(data["LevelName"]==label and data["Version"]["Name"]=="26.4","Unexpected example world")
    need(int(data["GameType"])==0 and not data["allowCommands"],"Example must be Survival without commands")
    need(tuple(map(int,data["spawn"]["pos"]))==(-44,65,-46),"Wrong entry path")
    data.pop("singleplayer_uuid",None)
    data.pop("Player",None)
    active=data["DataPacks"]["Enabled"]
    if "fabric-gametest-api-v1" in active:
        active.remove("fabric-gametest-api-v1")
    need(set(active)=={"vanilla","fabric-convention-tags-v2","pastelpetal"},"Generate with the essential pack")
    stream=io.BytesIO()
    nbt.write(stream)
    result=stream.getvalue()
    need(b"CottageQA" not in result and b"StationQA" not in result and b"gametest" not in result and b"singleplayer_uuid" not in result,
         "Test-only settings in export")
    return gzip.compress(result,mtime=0)


def verify(path,label=LABEL):
    need(label in STEMS,"Unexpected world")
    with ZipFile(path) as release:
        need(release.testzip() is None,"Corrupt world archive")
        names=release.namelist()
        need(len(names)==len(set(x.casefold() for x in names)),"Duplicate archive path")
        need(1<len(names)<=180,"Unexpected number of files")
        seen=set()
        for name in names:
            need(name.startswith(label+"/"),"Wrong archive root")
            key=name[len(label)+1:]
            need(key in PERSISTENT or key in {"level.dat","icon.png"} or REGION.fullmatch(key),"Unexpected file "+name)
            seen.add(key)
        need({"level.dat","icon.png","data/minecraft/game_rules.dat","data/minecraft/world_gen_settings.dat",
              "data/minecraft/world_clocks.dat",DIM+"region/r.-1.-1.mca"}.issubset(seen),"Incomplete example world")
        with gzip.GzipFile(fileobj=io.BytesIO(release.read(label+"/level.dat"))) as metadata:
            raw=metadata.read(8*1024*1024+1)
        need(len(raw)<=8*1024*1024 and label.encode() in raw and b"pastelpetal" in raw,
             "Unexpected example metadata")
        need(all(tag not in raw for tag in (b"CottageQA",b"StationQA",b"gametest",b"singleplayer_uuid",b"\x0A\x00\x06Player")),
             "Test identity or test data in example metadata")
        with Image.open(io.BytesIO(release.read(label+"/icon.png"))) as icon:
            need(icon.size==(64,64),"Unexpected save thumbnail")
            icon.verify()
    return sha256(path.read_bytes()).hexdigest()


def export(label=LABEL):
    source=template(label)
    target=STATION_ARCHIVE if label==STATION else ARCHIVE
    DIST.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=DIST,suffix=".zip",delete=False) as temp:
        path=Path(temp.name)
    try:
        with ZipFile(path,"w",compression=ZIP_DEFLATED,compresslevel=6) as archive:
            for file in sorted(source.rglob("*")):
                if not file.is_file():
                    continue
                key=file.relative_to(source).as_posix()
                if not (key in PERSISTENT or key in {"level.dat","icon.png"} or REGION.fullmatch(key)):
                    continue
                need(file.resolve()==file and not file.is_symlink(),"Unexpected linked file")
                info=ZipInfo(label+"/"+key,(1980,1,1,0,0,0))
                info.compress_type=ZIP_DEFLATED
                info.create_system=3
                info.external_attr=0o100644<<16
                data=world_data(source,label) if key=="level.dat" else file.read_bytes()
                if key=="icon.png":
                    custom=source/(STEMS[label]+"-icon.png")
                    need(custom.resolve()==custom and custom.is_file(),"Missing sample thumbnail")
                    data=custom.read_bytes()
                archive.writestr(info,data)
        digest=verify(path,label)
        os.replace(path,target)
        print(target.name,target.stat().st_size,digest)
    finally:
        path.unlink(missing_ok=True)


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--station",action="store_true",help="Export Starling Station instead of Honeybell Cottage")
    export(STATION if parser.parse_args().station else LABEL)
