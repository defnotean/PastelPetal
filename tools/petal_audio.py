"""Offline synthesizer for original foley, music boxes and little environmental cues."""
from pathlib import Path
import numpy as np
import soundfile as sf
import json
base=Path(__file__).resolve().parents[1]/'src/main/resources/assets/pastelpetal'
audio=base/'sounds'
audio.mkdir(exist_ok=True)
sr=32000
rng=np.random.default_rng(180)
events={}
lang={}
def noise(t,blur=1):
    v=rng.normal(0,1,len(t))
    return np.convolve(v,np.ones(blur)/blur,'same')
def bell(t,f):
    return (np.sin(6.2831853*f*t)*np.exp(-t*4.5)+.26*np.sin(6.2831853*f*2.004*t)*np.exp(-t*8)+.18*np.sin(6.2831853*f*3.997*t)*np.exp(-t*12))*np.minimum(1,t*180)
def sound(key,label,sec,make,amp=.68):
    t=np.arange(int(sec*sr))/sr
    w=make(t)
    w*=np.clip(np.minimum(t*300,(sec-t)*35),0,1)
    pcm=(w*amp/max(.0001,abs(w).max())).astype('float32')
    assert np.isfinite(pcm).all()
    with sf.SoundFile(audio/(key+'.ogg'),mode='w',samplerate=sr,channels=1,format='OGG',subtype='VORBIS') as output:
        for i in range(0,len(pcm),8192):output.write(pcm[i:i+8192])
    events[key]={'subtitle':'subtitles.pastelpetal.'+key,'sounds':['pastelpetal:'+key]}
    lang['subtitles.pastelpetal.'+key]=label
def tune(notes,bpm,repeat=False):
    def f(t):
        w=np.zeros(len(t))
        step=60/bpm
        for i,n in enumerate(notes):
            if not n:continue
            for offset,pitch,vol in [(0,n,1),(.009,n+12,.09)]:
                a=np.maximum(0,t-i*step-offset)
                w+=bell(a,440*2**((pitch-69)/12))*vol
            if i%2==0:w+=bell(np.maximum(0,t-i*step),440*2**((notes[i//4*4]-81)/12))*.38
        return w
    return f
sound('turn','Paper flutters',.36,lambda t:noise(t,9)*np.exp(-((t-.125)/.072)**2)*(.4+np.sin(t*49)**2)+noise(t,16)*np.exp(-((t-.228)/.023)**2)*1.6,.38)
sound('stamp','Journal stamp',.61,lambda t:noise(t,16)*np.exp(-t*65)*1.5+bell(t,880)*.18+bell(np.maximum(0,t-.06),1318)*.16)
sound('shutter','Camera clicks',.42,lambda t:(noise(t,6)+np.sin(t*950)*.4)*(np.exp(-t*54)+.8*np.exp(-abs(t-.122)*90)))
sound('chimes','Wind chimes',3.2,tune([76,83,88,0,78,81,83,0,95],290),.35)
sound('birds','Songbirds chirp',2.1,lambda t:np.sin(t*16100+28*np.sin(t*41))*(np.exp(-((t-.24)/.085)**2)+np.exp(-((t-.48)/.095)**2)+.6*np.exp(-((t-1.29)/.1)**2)),.22)
sound('crickets','Crickets sing',3.6,lambda t:np.sin(t*23700)*np.sin(96*t)**4*np.maximum(0,np.sin(7.4*t))**3,.1)
sound('frogs','Frogs croak',2.6,lambda t:(np.sin(t*2250+np.sin(t*22)*4)+.4*np.sin(t*3390))*np.sin(t*67)**2*np.maximum(0,np.sin(t*5))**4,.28)
sound('hearth','Firewood crackles',3.3,lambda t:noise(t,75)*.55+noise(t,4)*np.maximum(0,np.sin(19*t))**48*np.maximum(0,np.sin(47*t))**12)
sound('tea','Milk steams',1.4,lambda t:noise(t,8)*np.maximum(0,np.sin(2.8*t))**2+np.sin(6.28*t*(310+t*420))*.08,.44)
sound('camera_timer','Camera timer',.34,lambda t:bell(t,1047)*np.exp(-t*12),.28)
for key,label,notes,bpm in [
 ('apple_lane','Apple Lane',[72,76,79,83,81,79,76,0,74,77,81,84,83,79,77,74,72,76,79,84,88,84,81,79,77,76,74,71,72,0,0,0],153),
 ('tidal_pool','Tidal Pool',[69,76,81,0,72,79,84,83,67,74,79,0,71,78,83,0,69,76,81,84,88,86,84,81,67,74,79,76,69,0,0,0],168),
 ('lavender_sky','Lavender Sky',[77,81,84,88,86,0,81,84,76,79,83,86,84,0,79,76,74,77,81,84,86,84,81,77,72,76,79,84,77,0,0,0],142)]:
    sound(key,'Music box plays '+label,len(notes)*60/bpm+1,tune(notes,bpm),.46)
sound('ivory','A porcelain key rings',.88,lambda t:bell(t,523.251)*np.exp(-t*1.6),.51)
sound('buzz','Bees hum',1.84,lambda t:(np.sin(t*1300+3*np.sin(t*22))+.25*np.sin(t*2560+2*np.sin(t*31)))*
      (np.exp(-((t-.45)/.21)**2)+.57*np.exp(-((t-1.2)/.29)**2)),.097)
sound('breeze','Leaves rustle',3.9,lambda t:noise(t,114)*np.sin(t*.79)**2+noise(t,8)*.1*np.sin(5*t)**2,.24)
sound('stream','Water trickles',2.6,lambda t:noise(t,25)*.16+noise(t,9)*(.03+.08*np.sin(t*11)**6)+
      .18*sum(np.sin(2*np.pi*t*f+np.cos(21*t)*4)*np.exp(-((t-x)/.042)**2) for x,f in
      [(.13,710),(.41,623),(.84,540),(1.42,697),(1.78,850),(1.95,617),(2.15,785)]),.25)
sound('shimmer','A star shimmers',2.5,tune([83,86,90,95,0,0,90,86],420),.34)

def score(melody,bass,pace,swing):
    """Play 12 bars. Tiny timing accents separate the melody, bass and arpeggios."""
    def make(t):
        mix=np.zeros(len(t))
        def note(at,midi,vol,length,voice):
            if not midi:return
            off=int(at*sr)
            dst=mix[off:off+int(sr*length)]
            if len(dst)==0:return
            u=t[:len(dst)]
            freq=440*2**((midi-69)/12)
            phase=2*np.pi*freq*u
            gate=np.minimum(1,u*120)*np.minimum(1,(length-u)*12)
            if voice=='bell':
                tone=bell(u,freq)
            elif voice=='reed':
                tone=(np.sin(phase+.04*np.sin(29*u))+.11*np.sin(2*phase)+.065*np.sin(3*phase))*np.minimum(1,u*25)*np.exp(-1.95*u)
            elif voice=='pad':
                tone=(np.sin(phase)+np.sin(phase*1.003)*.45)*np.minimum(1,u*3)*np.maximum(0,np.minimum(1,(length-u)*2))
            else:
                tone=(np.sin(phase)+.27*np.sin(phase*2.005)+.14*np.sin(phase*3))*np.exp(-5.15*u)
            dst+=tone*vol*gate
        for bar,(root,third) in enumerate(bass):
            at=bar*2
            chord=[root,root+third,root+7,root+12]
            for p in chord[:3]:
                note(at,p+12,.085,2.12,'pad')
            for beat in range(4):
                note(at+.5*beat,root+(7 if beat==2 else 0),.34 if beat%2==0 else .14,.81,'bass')
                note(at+.5*beat+.255,chord[(beat+1)%4]+12,.18,.92,'bell')
            for i,n in enumerate(melody[bar%len(melody)]):
                off=at+i*pace+(swing if i%2 else 0)
                note(off,n,.54 if i%2==0 else .43,.8,'bell' if bar<6 else 'reed')
                if bar>=6 and n:note(off+.009,n+12,.23,.87,'bell')
        return mix*np.clip((24-t)*1.55,0,1)
    return make

sound('overture_0','The Last Ferry plays',24,score(
    [[69,76,81,0],[72,79,84,83],[67,74,79,0],[71,78,83,0],[69,76,81,84],[88,86,84,81],
     [74,77,81,86],[72,79,84,0],[71,79,83,86],[76,80,83,0],[81,84,88,93],[81,0,0,0]],
    [(45,3),(48,4),(43,4),(47,3),(45,3),(41,4),(50,3),(48,4),(43,4),(40,4),(45,3),(45,3)],.5,.018),.58)
sound('overture_1','Cake on the Run plays',24,score(
    [[72,76,79,83,81,79,76,0],[74,77,81,84,83,79,77,74],
     [72,76,79,84,88,84,81,79],[77,76,74,71,72,0,0,0],
     [76,79,83,88,86,84,83,79],[74,77,81,86,84,81,77,0],
     [77,81,84,89,88,84,81,77],[74,79,83,86,89,86,83,79],
     [76,79,84,0,88,86,84,79],[77,81,84,0,89,88,86,84],
     [79,83,86,0,89,86,83,79],[84,0,0,0,72,0,0,0]],
    [(48,4),(50,3),(48,4),(43,4),(40,3),(50,3),(41,4),(43,4),(48,4),(41,4),(43,4),(48,4)],.25,.053),.58)
sound('overture_2','Post for Spring plays',24,score(
    [[77,81,84,88],[86,0,81,84],[76,79,83,86],[84,0,79,76],[74,77,81,84],[86,84,81,77],
     [72,76,79,84],[77,81,84,0],[77,81,84,88],[86,91,89,86],[84,88,91,96],[89,0,0,0]],
    [(41,4),(50,3),(40,3),(48,4),(50,3),(41,4),(48,4),(41,4),(41,4),(43,3),(48,4),(41,4)],.5,.04),.58)
for file,data in [(base/'sounds.json',events),(base/'lang/en_us.json',lang)]:
    existing=json.loads(file.read_text(encoding='utf8')) if file.exists() else {}
    existing.update(data)
    file.write_text(json.dumps(existing,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
