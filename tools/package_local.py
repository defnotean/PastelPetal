"""Package a verified local build and existing, offline dependencies in build/dist.

Run after gradlew build and the compatibility checks. This deliberately refuses
to mix versions or choose a Minecraft instance. It never opens a network connection.
"""
from pathlib import Path
import os
import shutil
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo
from pack_outputs import LOCAL, activate, direct, prepare
import verify_release as audit
from verify_release import (ROOT, DIST, VERSION, JAR, DOCS, PROJECT_ZIP, CLIENT_ZIP, SERVER_ZIP,
                            ESSENTIAL_ZIP, contents, check)


def archive(dest: Path, members: dict[str,Path]):
    with tempfile.NamedTemporaryFile(dir=dest.parent, suffix=".zip", delete=False) as out:
        temp = Path(out.name)
    try:
        with ZipFile(temp,"w",compression=ZIP_DEFLATED,compresslevel=6) as package:
            for name,file in sorted(members.items()):
                entry = ZipInfo(name, (1980,1,1,0,0,0))
                entry.compress_type = ZIP_DEFLATED
                entry.create_system = 3
                entry.external_attr = (0o100755 if name=="gradlew" else 0o100644) << 16
                package.writestr(entry, file.read_bytes())
        audit.verify_matching_archive(temp,members)
        os.replace(temp,dest)
    finally:
        temp.unlink(missing_ok=True)


def local_build():
    info=audit.verify()
    project=audit.project_files()
    candidate = prepare()
    for name in ("client-pack","server-mods","client-staging"):
        source=direct(DIST/name,DIST)
        for entry in source.rglob("*"):
            direct(entry,entry.parent)
        shutil.copytree(source,candidate/name)
    client = candidate/"client-pack"
    server = candidate/"server-mods"
    lite = candidate/"client-staging"
    for folder in [client/"mods", server, lite]:
        check(folder.resolve().is_relative_to((ROOT/"build").resolve()), "Expected a build output directory")
        check(folder.is_dir() and len(list(folder.glob("fabric-api-*.jar")))==1, f"Supply Fabric API in {folder}")
        old = [p.name for p in folder.glob("pastelpetal-*.jar") if p.name!=JAR.name]
        check(not old,f"Move the old PastelPetal versions to your backup before packaging: {old}")
    for folder in [client/"mods", server, lite]:
        shutil.copyfile(JAR,folder/JAR.name)
    from build_modpack import write_client_readme
    write_client_readme(client)
    for name in DOCS:
        for destination in (client,lite):
            shutil.copyfile(ROOT/name,destination/name)
    (lite/"INSTALL_README.txt").write_text(
        f"PastelPetal {VERSION}  |  Minecraft 26.4\n\n"
        "1. Create a fresh Fabric 26.4 instance using Java 25 and Fabric Loader 0.20.1 or later.\n"
        "2. Back up your world. Place both JARs together in that instance's mods folder.\n"
        "3. Keep one copy each of Fabric API and PastelPetal. The same two mods work on a server.\n"
        "4. Open your Cozy Journal with J. Choose Profile and claim your Starter Basket.\n"
        "   Use K for photos. B opens a backpack. You can change these under Controls.\n"
        "5. Press V to visit the wishing pool. Use V and Sneak + V for your optional Petalborn gifts.\n"
        "6. This is the two-mod edition. Worlds with other mods still need those dependencies.\n"
        "Read GUIDE.md for your first day, MIXING.md for the espresso bar and PETALBORN.md for the origins.\n",
        encoding="utf8")
    check(set(contents(lite))=={JAR.name,next(lite.glob("fabric-api-*.jar")).name,"INSTALL_README.txt",*DOCS},
          "Unexpected files in essential pack")
    client_files=contents(client)
    server_files=contents(server)
    allowed={"config/"+name for name in audit.CONFIGS}|set(DOCS)|{"README-INSTALL.txt"}
    check(all(name in allowed or (name.startswith("mods/") and name.endswith(".jar") and name.count("/")==1)
              for name in client_files), "Unrecognized client file")
    check(all(name.endswith(".jar") and "/" not in name for name in server_files),"Unrecognized server file")
    archive(candidate/ESSENTIAL_ZIP.name, contents(lite))
    archive(candidate/CLIENT_ZIP.name, client_files)
    archive(candidate/SERVER_ZIP.name, server_files)
    archive(candidate/PROJECT_ZIP.name, project)
    info.update(audit.verify_dist(candidate))
    activate(candidate, LOCAL)
    import json
    target=ROOT/"build/reports/release-check.json"
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_text(json.dumps(info,indent=2,sort_keys=True)+"\n",encoding="utf8")
    print("Verified",VERSION,info["jar_sha256"])


if __name__=="__main__":
    local_build()
