"""Check an upgrade from a trusted previous local JAR. No launcher paths or existing saves.
Example, after prepareArchiveTests and build with JDK 25:
    python tools/upgrade_check.py path/to/pastelpetal-1.0.1+26.4.jar
    python tools/upgrade_check.py path/to/pastelpetal-2.0.0+26.4.jar
"""
import argparse
import json
import os
import shutil
import subprocess
import tempfile
import uuid
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile
from pack_setup import NETWORK,stage

ROOT=Path(__file__).resolve().parents[1]
BUILD=ROOT/"build"
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("previous",type=Path)
parser.add_argument("--full",action="store_true",help="Use the staged Full server dependencies for all three phases")
args=parser.parse_args()
old=args.previous.resolve(strict=True)
template=(BUILD/"archive-tests/server/archive.args").read_text(encoding="utf8").splitlines()
template=[s.strip('"') for s in template]
current=Path(next(s.split("=",1)[1] for s in template if s.startswith("-Dpetal.archive="))).resolve(strict=True)

def version(jar):
    with ZipFile(jar) as package:
        meta=json.loads(package.read("fabric.mod.json"))
        if meta["id"]!="pastelpetal":
            raise RuntimeError("Expected a PastelPetal binary")
        return meta["version"]

source=version(old)
cafe=source=="2.0.0+26.4"
if source not in {"1.0.1+26.4","2.0.0+26.4"} or version(current)==source:
    raise RuntimeError("Supply a previous 1.0.1 or 2.0.0 binary and build the new one")
base=BUILD/"upgrade-tests"
base.mkdir(parents=True,exist_ok=True)
case=Path(tempfile.mkdtemp(dir=base,prefix="test-"))
edition="full" if args.full else "essential"
if args.full:
    ids=stage(case,BUILD/"dist/server-mods",client=False,migration=True)
    if len(ids)!=35 or "pastelpetal" in ids:
        raise ValueError("Expected the 35 Full dependencies without a duplicate PastelPetal")
    template=[s.strip('"') for s in (case/"archive.args").read_text(encoding="utf8").splitlines()]
else:
    template=NETWORK+template
    (case/"server.properties").touch(exist_ok=False)
classpath=template[template.index("-cp")+1].split(os.pathsep)
test_dir=BUILD/"classes/java/gametest"
remove={test_dir,BUILD/"resources/gametest",current}
libraries=[part for part in classpath if Path(part).resolve() not in remove]
if len(libraries)!=len(classpath)-3 or any("pastelpetal-" in Path(s).name.lower() for s in libraries):
    raise RuntimeError("Expected one mod JAR, class folder and resource folder to replace")
(case/"isolated").touch()
print("Upgrade test",edition,case.name,flush=True)
fixture=case/"checks"
fixture.mkdir()
relative=Path("ca/defnotean/pastelpetal/tests")
(fixture/relative).mkdir(parents=True)
for name in ("Players.class","UpgradeChecks.class","UpgradeChecks$Next.class"):
    shutil.copyfile(test_dir/relative/name,fixture/relative/name)
(fixture/"fabric.mod.json").write_text(json.dumps({
    "schemaVersion":1,"id":"pastelpetal_tests","version":"1.0","name":"Isolated upgrade",
    "environment":"server","entrypoints":{"fabric-gametest":["ca.defnotean.pastelpetal.tests.UpgradeChecks"]}}),encoding="utf8")
config=case/"launch.cfg"
config.write_text("\n".join(line for line in (BUILD/"archive-tests/launch.cfg").read_text(encoding="utf8").splitlines()
                            if not line.strip().startswith("fabric.classPathGroups="))+"\n",encoding="utf8")
user=uuid.uuid4()
java=Path(os.environ["JAVA_HOME"])/"bin"/("java.exe" if os.name=="nt" else "java")
flags=(subprocess.CREATE_NO_WINDOW | subprocess.BELOW_NORMAL_PRIORITY_CLASS) if os.name=="nt" else 0
for phase,jar in [("seed",old),("update",current),("reload",current)]:
    original=phase=="seed"
    options=[o for o in template[:template.index("-cp")] if not o.startswith(("-Dpetal.archive=","-Dfabric.dli.config=",
             "-Dfabric-api.gametest.report-file="))]
    options.extend([f"-Dpetal.archive={jar.as_posix()}",f"-Dfabric.dli.config={config.as_posix()}",f"-Dpetal.identity={user}",
                    f"-Dpetal.upgrade={phase}",f"-Dpetal.previous={source}",f"-Dpetal.expected={version(jar)}",f"-Dfabric-api.gametest.report-file=reports/{phase}.xml",
                    "-cp",os.pathsep.join([jar.as_posix(),fixture.as_posix(),*libraries]),*template[template.index("-cp")+2:]])
    if any('"' in o or "\n" in o or "\r" in o for o in options):
        raise ValueError("Unexpected quoting in launch data")
    launch=case/(phase+".args")
    launch.write_text("".join('"'+o.replace("\\","/")+'"\n' for o in options),encoding="utf8")
    log=case/(phase+".log")
    with log.open("wb") as stream:
        proc=subprocess.run([java,"@"+launch.name],cwd=case,stdout=stream,stderr=subprocess.STDOUT,
                            creationflags=flags,timeout=180)
    trace=log.read_text(encoding="utf8",errors="replace")
    summary=[line for line in trace.splitlines() if any(x in line for x in ("Upgrade passed","required tests","Caused by:",
             "AssertionError","has failed","Exception in thread","[main/ERROR]","[Server thread/ERROR]"))]
    for line in summary[:15]:
        print(line.encode("ascii","replace").decode()[:240],flush=True)
    if (proc.returncode or "Upgrade passed "+phase+" with "+version(jar) not in trace
            or "required tests passed" not in trace or "java.lang.AssertionError:" in trace
            or not (case/"reports"/(phase+".xml")).is_file()):
        raise SystemExit("Upgrade check failed at "+phase+". See "+log.name)
    paths=list(case.glob("*/pastelpetal_profiles.json"))
    if len(paths)!=1:
        raise SystemExit("Expected one isolated saved world")
    profiles=json.loads(paths[0].read_text(encoding="utf8"))
    if str(user) not in profiles or ("diary" in profiles[str(user)])!=(cafe or not original):
        raise SystemExit("Saved profile schema mismatch at "+phase)
    if cafe:
        notebook=profiles[str(user)]["diary"]
        if len(notebook.get("recipes",[]))!=(2 if original else 3) or notebook["recipeNames"].get("d/twilight/tea/pearls/moon")!="Evening fog":
            raise SystemExit("Saved café schema mismatch at "+phase)
    shutil.copyfile(paths[0],case/(phase+".json"))
def digest(path):
    return sha256(path.read_bytes()).hexdigest()

receipt={"edition":edition,"version":version(current),"sha256":digest(current),"from":version(old),
         "from_sha256":digest(old),"fixture":case.relative_to(BUILD).as_posix(),
         "traces":{phase:digest(case/(phase+".log")) for phase in ("seed","update","reload")}}
output=BUILD/"reports/playtests"/receipt["sha256"]/edition
output.mkdir(parents=True,exist_ok=True)
(output/("upgrade2.json" if cafe else "upgrade.json")).write_text(json.dumps(receipt,indent=2)+"\n",encoding="utf8")
print("Verified three independent server processes and saved profiles.")
