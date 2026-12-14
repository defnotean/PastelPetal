"""Small original glass, syrup and ice sounds, rendered offline. No playback."""
from pathlib import Path
import json
import numpy as np
import soundfile as sf

BASE=Path(__file__).resolve().parents[1]/"src/main/resources/assets/pastelpetal"
RATE=32000
TAU=2*np.pi
RNG=np.random.default_rng(137)
events={}
captions={}


def cue(name,label,seconds):
    clock=np.arange(round(seconds*RATE))/RATE
    wave=np.zeros_like(clock)

    def t0(at):
        return np.maximum(0,clock-at)

    def bell(at,hz,decay,volume):
        # Spoon nudging the rim. Two slightly inharmonic partials.
        t=t0(at)
        for n,gain in [(1,.81),(2.72,.16),(5.16,.03)]:
            wave[:]+=volume*gain*np.sin(TAU*hz*n*t)*np.minimum(t*760,1)*np.exp(-decay*n*t)

    def drop(at,hz,volume):
        t=t0(at)
        phase=TAU*hz*t*(1+2.7*t)
        wave[:]+=volume*(np.sin(phase)+.21*np.sin(phase*1.98))*np.exp(-29*t)*np.minimum(230*t,1)

    def wash(at,span,volume,grain):
        t=t0(at)
        smooth=np.convolve(RNG.standard_normal(len(t)),np.ones(grain)/grain,"same")
        wave[:]+=volume*smooth*np.sin(np.pi*np.minimum(1,t/span))**2

    if name=="mix_pour":
        wash(.03,.31,.72,15)
        for i in range(21):
            drop(.059+RNG.uniform(0,.218),RNG.uniform(185,520),RNG.uniform(.048,.133))
        drop(.035,147,.31)
        drop(.284,280,.31)
        drop(.336,412,.18)
    if name=="mix_stir":
        for j in range(3):
            start=.023+j*.203
            wash(start,.242,.61,18)
            bell(start+.062,920+j*39,19,.17)
            for i in range(8):drop(start+RNG.uniform(.012,.183),RNG.uniform(180,320),.043)
        bell(.643,1318,12,.179)
        bell(.654,658,8,.11)
    if name=="mix_shake":
        for i in range(5):
            start=i*.139
            wash(start,.154,.58,6)
            wash(start+.018,.132,.66,18)
            for j in range(4):
                bell(start+RNG.uniform(.027,.1),RNG.uniform(780,1590),RNG.uniform(32,78),.082)
            drop(start+.04,132+18*(i%2),.126)
        bell(.722,782,15,.161)
        drop(.735,245,.159)
    wave*=np.minimum(1,(seconds-clock)*12)
    wave*=.36/np.max(np.abs(wave))
    assert np.isfinite(wave).all()
    sf.write(BASE/"sounds"/(name+".ogg"),wave.astype("float32"),RATE,format="OGG",subtype="VORBIS")
    events[name]={"subtitle":"subtitles.pastelpetal."+name,"sounds":["pastelpetal:"+name]}
    captions[events[name]["subtitle"]]=label


if __name__=="__main__":
    cue("mix_pour","Syrup pours",.52)
    cue("mix_stir","Spoon clinks",.94)
    cue("mix_shake","Ice rattles",1.01)
    for path,extra in [(BASE/"sounds.json",events),(BASE/"lang/en_us.json",captions)]:
        source=json.loads(path.read_text(encoding="utf8"))
        source.update(extra)
        path.write_bytes((json.dumps(source,indent=2,ensure_ascii=False)+"\n").encode("utf8"))
