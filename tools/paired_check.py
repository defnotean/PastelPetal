"""Two private Fabric test clients on loopback. Run after prepareArchiveTests on Windows."""
from concurrent.futures import ThreadPoolExecutor
import argparse
from pack_setup import NETWORK,stage
from pathlib import Path
import os
import socket
import subprocess
import sys
import tempfile
import time

parser=argparse.ArgumentParser()
parser.add_argument('--mods',type=Path,help='Test with the local modpack on both clients')
parser.add_argument('--station',action='store_true',help='Use the Starling Station export and pay for both drinks')
opts=parser.parse_args()
root = Path(__file__).resolve().parents[1]
base = root/"build"/"visual-test"
args = (base/"archive.args").read_text(encoding="utf8")
if '"studio.DesktopCheck"' not in args.splitlines()[-3:]:
    raise RuntimeError("Missing private desktop guard")
pairs = base/"pairs"
pairs.mkdir(exist_ok=True)
case = Path(tempfile.mkdtemp(dir=pairs,prefix="duet-"))
with socket.socket() as reserve:
    reserve.bind(("127.0.0.1",0))
    (case/"port").write_text(str(reserve.getsockname()[1]), encoding="ascii")
print("Local two-client check",case.name,flush=True)
roles = ["pairhost","pairguest"]
for role in roles:
    target = case/role
    target.mkdir()
    if opts.mods:
        mods=stage(target,opts.mods,client=True,paired=True)
        print(role,len(mods),'local jars',flush=True)
        continue
    # No live accounts, external servers or update requests.
    options = NETWORK
    config = ''.join('"'+s+'"\n' for s in options)+args
    (target/"archive.args").write_text(config,encoding="utf8")

def launch(role):
    with (case/(role+".log")).open("wb") as log:
        proc=subprocess.run([sys.executable,str(root/"tools"/"visual_check.py"),role,"--jar","--duet",case.name]+(["--station"] if opts.station else []),
            cwd=root,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
    if opts.station and role=="pairhost":
        for line in (case/(role+".log")).read_text(encoding="utf8",errors="replace").splitlines():
            if line.startswith("Starling Station QA "):
                print(line[:96],flush=True)
    path=case/role/"trace.txt"
    trace=path.read_text(encoding="utf8",errors="replace") if path.is_file() else ""
    if proc.returncode or "Duet complete" not in trace or "Verified packaged client" not in trace:
        (case/"failed").touch()
        print(role,"failed",proc.returncode,flush=True)
        for line in trace.splitlines():
            if any(s in line for s in ["Caused by:", "AssertionError", "Duet:", "requires ", "eula.txt", "Failed to connect"]):
                print(line[:180].encode("ascii","replace").decode())
        return False
    print(role,"passed",flush=True)
    return True

with ThreadPoolExecutor(max_workers=2) as pool:
    host=pool.submit(launch,roles[0])
    # The station host must unpack a complete save. Let its world finish loading
    # before starting the second renderer. A failed host needs no guest.
    if opts.station:
        deadline=time.monotonic()+120
        while not host.done() and not (case/"ready").exists() and time.monotonic()<deadline:
            time.sleep(.25)
    guest=pool.submit(launch,roles[1]) if not host.done() else None
    results=[host.result(),guest is not None and guest.result()]
sys.exit(0 if all(results) else 1)
