"""Stage a selected set of local jars for isolated Fabric GameTests (Windows, JDK 25).
Never use a live game directory. Never read server settings, account data or player worlds.
"""
from pathlib import Path
import argparse,os,subprocess,sys,tempfile
root=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument("side",choices=("server","client"))
parser.add_argument("folder",type=Path,help="Offline copy of the local pack's mods directory")
parser.add_argument("--scenario",default="core")
parser.add_argument("--without",action="append",default=[],help="Optional mod ID to omit in an isolated comparison")
opts=parser.parse_args()
client=opts.side=="client"
base=root/'build/pack-tests'
base.mkdir(exist_ok=True)
target=Path(tempfile.mkdtemp(dir=base,prefix=opts.side+"-"))
from pack_setup import stage
print('Isolated pack:',target.name,flush=True)
ids=stage(target,opts.folder,client=client,without=opts.without)
env={**os.environ,'ALSOFT_DRIVERS':'null','ALSOFT_LOGLEVEL':'0'}
env.pop('JAVA_TOOL_OPTIONS',None)
print('Local jars:',len(ids),flush=True)
if client:
    proc=subprocess.run([sys.executable,root/'tools/visual_check.py',opts.scenario,'--jar','--pack-dir',target.name],env=env)
else:
    java=str(Path(os.environ['JAVA_HOME'])/'bin/java.exe')
    with (target/'trace.txt').open('wb') as log:
        proc=subprocess.run([java,'@archive.args'],env=env,cwd=target,stdout=log,stderr=subprocess.STDOUT,timeout=240,
            creationflags=subprocess.CREATE_NO_WINDOW|subprocess.BELOW_NORMAL_PRIORITY_CLASS)
trace=(target/'trace.txt').read_text(encoding='utf8',errors='replace')
for line in trace.splitlines():
    if any(key in line for key in ('Verified packaged','Completed client scenario','required tests','Caused by:','Incompatible mod set','is incompatible','has failed','AssertionError','Mod resolution encounter')) and not any(
        key in line for key in ("Caused by: java.net.ConnectException","Caused by: java.nio.channels.ClosedChannelException")):
        print(line[:300].encode('ascii',errors='replace').decode())
completed=(f"Completed client scenario [{opts.scenario}]" in trace if client else 'required tests passed' in trace)
sys.exit(proc.returncode if proc.returncode else (0 if completed and 'Verified packaged' in trace else 2))
