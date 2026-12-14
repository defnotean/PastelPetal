"""Original, quiet one-shots. Run offline with NumPy and soundfile. No playback device."""
from pathlib import Path
import json
import numpy as np
import soundfile as sf

BASE=Path(__file__).resolve().parents[1]/"src/main/resources/assets/pastelpetal"
OUT=BASE/"sounds"
SR=32000
TAU=np.pi*2
rng=np.random.default_rng(40)
events={}
labels={}

def delay(v,dt):
    n=int(SR*dt)
    return np.pad(v,(n,0))[:len(v)]

def render(name,label,notes,tail=.66,amp=.38):
    """Perform a score of (offset in seconds, key, length, instrument, gain)."""
    secs=max(at+dur for at,_,dur,_,_ in notes)+tail
    time=np.arange(int(SR*secs))/SR
    wave=np.zeros_like(time)
    for at,key,dur,voice,gain in notes:
        t=np.maximum(0,time-at)
        f=440*2**((key-69)/12)
        p=TAU*f*t
        s=np.sin
        shape=np.exp
        air=np.convolve(rng.standard_normal(len(time)),np.ones(35)/35,"same")
        if voice=="reed":
            ph=p+.064*s(31*t)-.32*s(7*t)*shape(-t*3)
            w=(s(ph)+.12*s(ph*2)+.09*s(ph*3)+.13*air)*np.minimum(1,t*18)
        elif voice=="whistle":
            # Shallow continuous glissando into the note.
            ph=p+TAU*f*.004*shape(-t*17)+.12*s(27*t)
            w=(s(ph)+.11*s(2*ph)+.11*air)*np.minimum(1,t*27)
        elif voice=="glass":
            w=(s(p)*shape(-3*t)+.23*s(p*2.003)*shape(-6*t)+.07*s(p*4.88)*shape(-14*t))*np.minimum(1,t*240)
        elif voice=="harp":
            w=(s(p)+.34*s(2*p)*shape(-t*3)+.13*s(3*p)*shape(-t*6)+air*shape(-t*55))*shape(-t*4)*np.minimum(1,t*192)
        elif voice=="drop":
            ph=p*(1+.28*np.minimum(t,.19))
            w=(s(ph)+.15*s(ph*3)+.32*air)*shape(-12*t)*np.minimum(1,t*170)
        elif voice=="flame":
            w=(s(p+.5*s(13*t))+.85*air+1.6*air*air*s(p*2.01))*shape(-9*t)*np.minimum(1,t*115)
        else:
            w=(s(p)+.24*s(p*3.14)*shape(-t*46)+2.4*air*shape(-t*76))*shape(-11*t)*np.minimum(1,t*350)
        wave+=gain*w*np.clip((dur-t)/min(.3,.43*dur),0,1)
    wave+=delay(wave,.047)*.117+delay(wave,.137)*.055
    wave*=np.minimum(1,np.minimum(time*200,(secs-time)*15))
    pcm=wave*(amp/np.max(abs(wave)))
    assert np.max(np.abs(pcm))<.77 and np.isfinite(pcm).all()
    sf.write(OUT/(name+".ogg"),pcm.astype("float32"),SR,format="OGG",subtype="VORBIS")
    events[name]={"subtitle":"subtitles.pastelpetal."+name,"sounds":["pastelpetal:"+name]}
    labels[events[name]["subtitle"]]=label

# Each family has an interval and a timbre. The repeated notes in a duet
# stay in the same pentatonic scale even when the two players take their time.
voices=[
    ("blossom","Petals flutter","harp",76,83,.087),
    ("feline","Moon song trills","reed",69,72,.12),
    ("siren","Siren sings","whistle",72,79,.182),
    ("sprite","Mushrooms pop","wood",64,76,.083),
    ("celestial","Stars align","glass",79,88,.19),
    ("dream","Butterfly wings rustle","flame",81,79,.135),
    ("sugar","Sugar sparkles","glass",84,81,.057),
    ("kitsune","Foxfire flickers","flame",67,76,.096),
    ("honey","A bee hums","reed",60,64,.078),
    ("crystal","A geode rings","glass",64,72,.066),
    ("cloud","A cloud lifts","whistle",67,69,.195),
    ("cottage","Garden charm stirs","harp",69,76,.122),
    ("human","A sewing box opens","wood",57,64,.059),
    ("moth","Lanterns answer","harp",81,72,.165),
    ("otter","A shell splashes","drop",69,79,.103),
    ("stag","An arch shimmers","reed",55,62,.196),
]

for id,sub,voice,a,b,d in voices:
    length=.53 if voice in ("whistle","reed") else .43
    render("gift_"+id,sub,[(0,a,length,voice,1),(d,b,length,voice,.88)],.21,.33)
render("wishing_pool","The wishing pool sings",[
    (0,57,.54,"drop",.63),(.08,57,2.51,"reed",.26),(.2,64,1.35,"harp",.72),
    (.37,69,1.3,"glass",.53),(.6,72,1.9,"reed",.27),(.75,76,1.2,"harp",.72),
    (1.06,74,.73,"whistle",.51),(1.35,79,1.1,"whistle",.4),(1.38,60,1.26,"harp",.63),
    (1.63,76,1.38,"glass",.87),(1.88,81,1.24,"glass",.42),(2.23,84,1.04,"harp",.74)
],.33,.48)
render("pond_bloom","A lily opens",[(0,72,.65,"harp",.88),(.04,84,.52,"glass",.32),(.062,60,.35,"drop",.53)],.23,.41)
render("pond_answer","A butterfly answers",[(0,72,.56,"whistle",.68),(.073,79,.55,"harp",.48)],.27,.35)
render("gem_note","A crystal chimes",[(0,72,1.63,"glass",1),(.019,60,1.11,"harp",.48)],.21,.46)
render("pond_close","The lilies sing together",[(0,60,1.27,"harp",.68),(.12,67,1.82,"reed",.35),(.18,72,1.36,"whistle",.33),(.31,76,1.82,"glass",.65),(.49,79,1.56,"harp",.51),(.71,84,1.41,"glass",.64)],.3,.46)
for file,extra in [(BASE/"sounds.json",events),(BASE/"lang/en_us.json",labels)]:
    doc=json.loads(file.read_text(encoding="utf8"))
    doc.update(extra)
    file.write_text(json.dumps(doc,indent=2,ensure_ascii=False)+"\n",encoding="utf8")
print("Wrote",len(events),"origin cues")
