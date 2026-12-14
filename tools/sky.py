"""Sky ribbon and meteor, synthesized with quantized light and wispy, vertical folds."""
from pathlib import Path
from PIL import Image
import math,random
a=Path(__file__).resolve().parents[1]/'src/main/resources/assets/pastelpetal/textures/sky'
a.mkdir(parents=True,exist_ok=True)
r=random.Random(138)
def clamp(a):return min(1,max(0,a))
def rgb(a,b,t):
    return [round(x+(y-x)*clamp(t)) for x,y in zip(a,b)]
def write(name,w,h,f):
    im=Image.new('RGBA',(w,h))
    im.putdata([f(x,y) for y in range(h) for x in range(w)])
    im.save(a/(name+'.png'))
sin,cos,exp=math.sin,math.cos,math.exp
fibers=[r.random() for _ in range(512)]
def aurora(x,y):
    t=2*math.pi*x/512
    knot=.6*sin(3*t+.8)+.48*cos(7*t)+.13*sin(23*t)+.09*sin(54*t)
    end=101+9*knot+3*sin(t*13)+fibers[x]*2
    arc=(end-y)/100
    light=.76+.22*sin(8*t+2*knot)+.13*cos(19*t)+.16*sin(70*t)+.35*(.6*fibers[x]+.4*fibers[x-1])
    band=exp(-((arc-.085)/.117)**2)*.68+.72*exp(-((arc-.27)/(.39+.06*knot))**2)
    intensity=band*light*clamp(8*arc+.39)*clamp((1-arc)*7)
    color=rgb([119,255,167],[94,226,246],arc*3+sin(t*4)*.4)
    color=rgb(color,[133,115,246],(arc-.22)*2+.02*sin(3*t))
    color=rgb(color,[242,111,205],(arc-.51)*3)
    return (*color,round(244*clamp(intensity)))
write('veil',512,128,aurora)
def meteor(x,y):
    d=abs(y-11.5)
    core=exp(-(((x-114)/2.85)**2+(d/2.85)**2))
    halo=exp(-(((x-114)/10)**2+(d/10)**2))
    ray=exp(-((x-114)/.85)**2)*max(0,1-d/11)
    tail=clamp(x/114)**1.6*clamp(115-x)
    fall=exp(-d*d/5)
    a=clamp(core*2+halo*.38+ray+tail*(.9*fall+.22*exp(-d*d/19)))
    c=rgb([124,159,255],[255,218,144],x/114)
    return (*rgb(c,[255,255,238],clamp(2*core+ray+tail*fall)),round(a*255))
write('meteor',128,24,meteor)
