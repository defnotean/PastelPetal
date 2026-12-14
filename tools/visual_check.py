"""Run Fabric client game tests on a private Windows desktop, never the user's desktop.

Needs pywin32 and gradlew prepareVisualTest. No input, focus or volume changes on
the interactive desktop. A second check inside the VM refuses an ordinary launch.
"""
from pathlib import Path
import os,sys,uuid,subprocess,msvcrt,win32service,win32process,win32con,win32event
root=Path(__file__).resolve().parents[1]
cwd=root/'build/visual-test'
if '--duet' in sys.argv:
    base=(cwd/'pairs').resolve()
    pair=(base/sys.argv[sys.argv.index('--duet')+1]).resolve()
    if pair.parent!=base or not pair.name.startswith('duet-') or '--jar' not in sys.argv or \
            sys.argv[1] not in ('pairhost','pairguest') or '--pack-dir' in sys.argv:
        raise ValueError("Expected an isolated pair of test clients")
    cwd=(pair/sys.argv[1]).resolve()
    if cwd.parent!=pair or not (pair/'port').is_file():
        raise ValueError("Missing paired test setup")
if '--pack-dir' in sys.argv:
    base=(root/'build/pack-tests').resolve()
    cwd=(base/sys.argv[sys.argv.index('--pack-dir')+1]).resolve()
    if cwd.parent!=base or not cwd.name.startswith('client-') or '--jar' not in sys.argv:
        raise ValueError("Expected an isolated client pack")
cfg=root/'.gradle/loom-cache/launch.cfg'
java=str(Path(os.environ['JAVA_HOME'])/'bin/java.exe')
name='PetalQA_'+uuid.uuid4().hex
desk=win32service.CreateDesktop(name,0,0xC7,None)
assert desk and name in win32service.GetProcessWindowStation().EnumDesktops()
si=win32process.STARTUPINFO()
si.lpDesktop=name
si.dwFlags=win32con.STARTF_USESHOWWINDOW | win32con.STARTF_USESTDHANDLES
si.wShowWindow=win32con.SW_HIDE
args=[java, '-Dfabric.dli.config='+str(cfg), '-Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotClient',
      '-Dfabric.dli.env=client', '-Dpetal.test='+(sys.argv[1] if len(sys.argv)>1 else 'core'),'@launch.args']
if '--jar' in sys.argv[2:]:
    args=[java,args[-2],'@archive.args']
    if sys.argv[1] in ('meadow','wildstart','cottagebuild','cottagetour','cottage','cottagestyle','cottagehomecoming','cottagetiming','stationbuild','station','stationtour','stationcards','stationorders'):
        args+=['--width','1600','--height','900']
    if sys.argv[1] in ('cottagebuild','stationbuild'):
        if '--pack-dir' in sys.argv or '--duet' in sys.argv:
            raise RuntimeError("Build from the essential edition only")
        prefix='StationQA' if sys.argv[1]=='stationbuild' else 'CottageQA'
        args+=['--username',prefix+uuid.uuid4().hex[:6]]
    if sys.argv[1] in ('walks','wildstart'):
        args+=['--username','WalkQA'+uuid.uuid4().hex[:8]]
    if '"studio.DesktopCheck"' not in (cwd/'archive.args').read_text(encoding='utf8').splitlines()[-3:]:
        raise RuntimeError('Missing private desktop guard')
    if '--duet' in sys.argv:
        args+=['--username','Fern' if sys.argv[1]=='pairhost' else 'Poppy']
env={**os.environ,'PETAL_QA_DESKTOP':name,'ALSOFT_DRIVERS':'null','ALSOFT_LOGLEVEL':'0'}
env.pop('JAVA_TOOL_OPTIONS',None)
env.pop('PETAL_QA_WORLD',None)
station=sys.argv[1] in ('station','stationtour','stationcards','stationorders')
if '--station' in sys.argv:
    if '--duet' not in sys.argv or sys.argv[1] not in ('pairhost','pairguest'):
        raise ValueError("Expected a guarded two-client station test")
    env['PETAL_QA_STATION_PAIR']='yes'
    station=sys.argv[1]=='pairhost'
else:
    env.pop('PETAL_QA_STATION_PAIR',None)
if (station or sys.argv[1] in ('cottage','cottagetour','cottagestyle','cottagehomecoming','cottagetiming')) and '--jar' in sys.argv:
    from package_cottage import ARCHIVE,LABEL,STATION_ARCHIVE,STATION,verify
    import zipfile
    if station:
        ARCHIVE,LABEL=STATION_ARCHIVE,STATION
    print(LABEL+" QA",verify(ARCHIVE,LABEL),flush=True)
    save=cwd/'saves'/(('StarlingQA' if station else 'HoneybellQA')+uuid.uuid4().hex)
    if save.resolve().parent!=cwd/'saves':
        raise RuntimeError("Expected a disposable world")
    save.mkdir(parents=True,exist_ok=False)
    with zipfile.ZipFile(ARCHIVE) as archive:
        for item in archive.namelist():
            to=save/item.removeprefix(LABEL+'/')
            if not to.resolve().is_relative_to(save):
                raise RuntimeError("World archive contains an invalid path")
            to.parent.mkdir(exist_ok=True,parents=True)
            with to.open('xb') as output:
                output.write(archive.read(item))
    if '--duet' not in sys.argv:
        args+=['--username','AsterQA'+uuid.uuid4().hex[:7]]
    env['PETAL_QA_WORLD']=save.name
options=cwd/'options.txt'
if not options.exists():
    options.write_text('fullscreen:false\npauseOnLostFocus:false\nrenderDistance:3\nsimulationDistance:5\nmaxFps:30\nsoundCategory_master:0.0\nnarrator:0\nguiScale:2\n')
opts=[s for s in options.read_text(encoding='utf8').splitlines() if not s.startswith(('preferredGraphicsBackend:', 'soundCategory_master:', 'fullscreen:', 'maxFps:'))]
options.write_text('\n'.join(opts)+'\npreferredGraphicsBackend:"opengl"\nsoundCategory_master:0.0\nfullscreen:false\nmaxFps:30\n',encoding='utf8')
log=cwd/'trace.txt'
with log.open('wb') as out, open(os.devnull,'rb') as inp:
    si.hStdOutput=si.hStdError=msvcrt.get_osfhandle(out.fileno())
    si.hStdInput=msvcrt.get_osfhandle(inp.fileno())
    for h in [si.hStdOutput,si.hStdInput]:os.set_handle_inheritable(h,True)
    proc,thread,pid,tid=win32process.CreateProcess(java,subprocess.list2cmdline(args),None,None,True,
        win32process.CREATE_NO_WINDOW | win32process.BELOW_NORMAL_PRIORITY_CLASS,env,str(cwd),si)
    try:
        if win32event.WaitForSingleObject(proc,300000)==win32event.WAIT_TIMEOUT:
            win32process.TerminateProcess(proc,124)
            raise TimeoutError('Isolated test exceeded 5 minutes')
        code=win32process.GetExitCodeProcess(proc)
    finally:
        thread.Close()
        proc.Close()
        desk.CloseDesktop()
trace=log.read_text(encoding='utf8',errors='replace')
print(trace[-1400:].encode('ascii',errors='replace').decode())
scenario=sys.argv[1] if len(sys.argv)>1 else "core"
if f"Completed client scenario [{scenario}]" not in trace or "Client gametests failed with an exception" in trace:
    print("Incomplete client scenario:",scenario)
    code=code or 4
if "--jar" in sys.argv and "Verified packaged client origin " not in trace:
    print("The client never verified the built mod")
    code=code or 5
# A rejected model can still be placed and award progress. Treat bad art as a failed test.
for line in trace.splitlines():
    message=line.lower()
    if "pastelpetal:" in message and ("/warn]" in message or "/error]" in message) and any(
            term in message for term in ("rejecting block model","missing model","missing texture",
            "failed to load model","unable to load model","failed to load texture","missing sprite",
            "failed to load sound","does not exist, cannot add it to event","using missing model")):
        print(line[:480].encode('ascii',errors='replace').decode())
        code=code or 3
sys.exit(code)
