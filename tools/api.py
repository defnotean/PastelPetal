"""Print local 26.4 API signatures using simple class names."""
from pathlib import Path
from zipfile import ZipFile
import subprocess,sys,re,os
work=Path(__file__).resolve().parents[1]
g=Path.home()/'.gradle/caches'
jars=[g/'fabric-loom/26.4'/n for n in ('minecraft-common.jar','minecraft-client-only.jar')]
for key in ['net.fabricmc.fabric-api','net.fabricmc/fabric-loader']:
    jars.extend(x for x in (g/'modules-2/files-2.1'/key).rglob('*.jar') if not x.name.endswith('-sources.jar'))
index={}
for jar in jars:
    with ZipFile(jar) as z:
        for k in z.namelist():
            if k.endswith('.class'):
                index.setdefault(k[:-6].split('/')[-1],[]).append(k[:-6].replace('/','.'))
names=[]
for a in sys.argv[1:]:
    if a.startswith('-') or '.' in a:names.append(a)
    elif a in index:names.extend(index[a])
    else:print('Candidates:',[k for k in index if a.lower() in k.lower()][:50])
if names:
    f=work/'build/dev'
    f.mkdir(parents=True,exist_ok=True)
    os.environ['CLASSPATH']=os.pathsep.join(str(j) for j in jars)
    result=subprocess.run([os.environ['JAVA_HOME']+'/bin/javap.exe']+names,capture_output=True,text=True,errors='replace')
    print(re.sub(r'\b(?:[a-z_][a-z_0-9]*\.)+([A-Z][a-zA-Z0-9_]*)(?=[\s<,(;.$\[\]>)])',r'\1',result.stdout))
    if result.stderr:print(result.stderr)
