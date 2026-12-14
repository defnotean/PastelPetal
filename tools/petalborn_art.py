"""Draw Petalborn's little chapter plates, enamel pins and color swatches from scratch."""
from pathlib import Path
import math
import random
import re

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources/assets/pastelpetal/textures/gui/journal/origins"
CODE = ROOT / "src/main/java/ca/defnotean/pastelpetal/petalborn"
NAMES = re.findall(r'^    [A-Z]+\("([a-z]+)",', (CODE/"Origin.java").read_text("utf-8"), re.M)
DEEP, MAIN, LIGHT = [re.findall('0x([0-9a-f]{6})', x) for x in
    re.findall(r'int\[\] (?:DEEP|MAIN|LIGHT)=\{(.*?)\};', (CODE/"Traits.java").read_text("utf-8"), re.S)]
assert len(NAMES) == len(DEEP) == len(MAIN) == len(LIGHT) == 16

INK = "442741"
CREAM = "fff3cc"
IVORY = "fffce8"
GOLD = "ffbf54"
MINT = "85dbad"
CHEEK = "ff8d99"
BROWN = "904353"


def rgb(c):
    return tuple(bytes.fromhex(c)) if isinstance(c, str) else c


def mix(a, b, t):
    t = min(1, max(0, t))
    return tuple(int(x+(y-x)*t+.5) for x,y in zip(rgb(a),rgb(b)))


def rad(i, n=360):
    return math.tau*i/n


class Art:
    def __init__(self, w=48,h=48):
        self.im = Image.new("RGBA", (w,h))
        self.g = ImageDraw.Draw(self.im)

    def rec(self, x,y,xx,yy,c):
        self.g.rectangle((x,y,xx,yy),rgb(c))

    def dot(self, x,y,r,s,c):
        self.g.ellipse((x-r,y-s,x+r,y+s),rgb(c))

    def stroke(self, c, pts, width=1):
        self.g.line(pts,rgb(c),width,"curve")

    def poly(self, c, *pts):
        self.g.polygon(pts,rgb(c))

    def glint(self, x,y,c=CREAM,k=2):
        self.rec(x,y-k,x,y+k,c)
        self.rec(x-max(1,k-1),y,x+max(1,k-1),y,c)
        if k>=4:
            self.rec(x-1,y-1,x+1,y+1,c)
            self.rec(x,y,x,y,IVORY)

    def outline(self, col, width=1):
        layer = Image.new("RGBA", self.im.size, rgb(col))
        layer.putalpha(self.im.getchannel("A").filter(ImageFilter.MaxFilter(1+2*width)))
        layer.alpha_composite(self.im)
        self.im = layer
        self.g = ImageDraw.Draw(self.im)

    def gemstone(self,x,y,w,h,d,m,l):
        for c,p in [(d,[(0,-1),(1,-.3),(.85,.44),(0,1),(-.85,.44),(-1,-.3)]),
                    (m,[(0,-1),(.4,-.37),(0,.68),(-.82,.2),(-1,-.3)]),
                    (l,[(0,-1),(-.14,-.35),(-.4,.23),(-1,-.3)]),
                    (l,[(1,-.3),(.44,.32),(.02,.67),(.38,-.37)])]:
            self.poly(c,*[(round(x+w*a),round(y+h*b)) for a,b in p])
        self.glint(x-int(w*.4),y-int(h*.34),IVORY, min(w//2,3))

    def flower(self,x,y,r,pale,pink,shade,n=5):
        petals = [(int(x+math.sin(rad(a,n))*r),int(y-math.cos(rad(a,n))*r)) for a in range(n)]
        for dx,dy in petals:
            self.dot(dx,dy,r*3//4,r*3//4,shade)
        for dx,dy in petals:
            self.dot(dx,dy-1,r*3//4-1,r*3//4-1,pink)
            self.dot(dx-1,dy-r//3,max(1,r//3),r//3,pale)
        self.dot(x,y,r*2//3,r*2//3,"ca604c")
        self.dot(x,y-1,r//2,r//2,GOLD)
        self.dot(x-1,y-2,r//4,r//4,CREAM)

    def puff(self,x,y,s,d,m,l):
        for a,b,r in ((-9,1,6),(9,1,6),(5,-3,6),(-3,-5,8),(0,0,7)):
            u,v=x+a*s,y+b*s
            self.dot(u,v,s*r,s*r,d)
            self.dot(u,v-2*s,s*r-1,s*r-2,m)
            self.dot(u-s,v-s*(r//2),s*(r//2),s*2,l)
        self.rec(x-10*s,y-2*s,x+10*s,y+3*s,m)
        self.rec(x-9*s,y+4*s,x+9*s,y+6*s,d)


def motif(name):
    a = Art()
    i = NAMES.index(name)
    d,m,l = DEEP[i],MAIN[i],LIGHT[i]
    r,e,p,f = a.rec,a.dot,a.poly,a.stroke

    def face(x,y,gap=6):
        for u in [-1,1]:
            b = x+u*gap
            e(b,y,2,3,INK)
            r(b-1,y-2,b,y-1,IVORY)
            e(b+u*3,y+4,2,1,CHEEK)
        f(INK,[(x-2,y+3),(x,y+5),(x+2,y+3)],2)

    def leaf(x,y,s):
        p("448977",(x,y),(x+s*10,y-1),(x+s*14,y-10),(x+s*4,y-7))
        p(MINT,(x,y),(x+s*12,y-8),(x+s*4,y-7))

    if name=="blossom":
        for s in [-1,1]:
            leaf(23,39,s)
            p("ad599b",(23,28),(23+s*12,23),(23+s*18,10),(23+s*7,14))
            p("ffe8f2",(23,28),(23+s*11,21),(23+s*17,11),(23+s*7,16))
        a.flower(24,23,9,"fff7e9",m,d)
    elif name in ("feline","otter","kitsune"):
        cat,fox = name=="feline",name=="kitsune"
        for s in [-1,1]:
            x = 23+12*s
            if cat or fox:
                p(d,(x+s*3,8),(x+s*4,26),(x-s*10,18))
                p(m,(x+s*2,9),(x+s*3,25),(x-s*9,18))
                p(CHEEK if cat else BROWN,(x+s,13),(x+s*2,22),(x-s*5,18))
            else:
                e(x,17,5,5,"ba7651")
                e(x,18,3,3,INK)
        c = m if cat or fox else "b7714d"
        e(23,26,16,13,d)
        e(23,25,16,12,c)
        e(23,18,10,5,mix(c,CREAM,.28))
        if fox:
            for s in [-1,1]:
                p(CREAM,(23+s*17,22),(23+s*16,31),(23,39),(23,32))
                p(BROWN,(23+s*13,19),(23+s*6,23),(23+s*8,20))
        if not cat:
            e(23,32,10,6,CREAM)
        face(23,25,7)
        if not cat:e(23,30,3,2,INK)
        if cat:
            e(24,18,4,4,GOLD)
            e(26,16,3,3,mix(c,CREAM,.28))
        for s in [-1,1]:
            for y in [28,31]:
                f(INK,[(23+s*11,y),(23+s*17,y-1)])
        if not cat and not fox:
            a.gemstone(23,38,6,5,d,m,l)
    elif name=="siren":
        for s in [-1,1]:
            for j in range(3):
                x,y = 24+(14-5*j)*s,23-4*j
                e(x,y,5+j,7,d)
                e(x,y-1,4+j,6,"a0ece6")
                p(m,(x-4,y+2),(24,37),(x+3,y))
        e(24,30,16,9,d)
        e(24,30,14,6,m)
        e(24,25,10,10,"855aa5")
        e(24,24,9,9,"ffb4cf")
        e(23,22,7,6,"ffe4e6")
        a.glint(20,21,IVORY,4)
        for j in range(5):
            e(12+j*6,34-(j-2)**2,4,3,m)
            e(12+j*6,33-(j-2)**2,3,2,l)
    elif name=="sprite":
        for s in [-1,1]:
            leaf(23,40,s)
        e(23,31,9,10,"d8a26c")
        e(23,30,8,9,CREAM)
        e(23,20,16,11,"942f43")
        e(23,18,16,10,"e35a51")
        e(23,14,12,6,"ff8271")
        for x,y,k in [(14,17,3),(23,12,3),(31,20,4),(20,23,2)]:
            e(x,y,k,k-1,IVORY)
        face(23,33,4)
    elif name=="celestial":
        for offset,c in [(3,d),(1,m),(0,GOLD)]:
            p(c,*[(int(24+math.sin(rad(j,10))*(18 if j%2==0 else 9)),
                   int(offset+23-math.cos(rad(j,10))*(18 if j%2==0 else 9))) for j in range(10)])
        a.glint(24,23,l,9)
        e(24,23,3,3,IVORY)
    elif name in ("moth","dream"):
        for s in [-1,1]:
            x=24
            p(d,(x,26),(x+9*s,14),(x+17*s,10),(x+18*s,18),(x+13*s,28),(x+6*s,32))
            p(m,(x+2*s,25),(x+10*s,15),(x+16*s,13),(x+13*s,24),(x+8*s,28))
            e(x+s*10,22,4,4,l)
            e(x+s*10,22,2,2,d if name=="moth" else "ed8cba")
            e(x+s*8,32,7,6,d)
            e(x+s*8,32,5,4,m)
            e(x+s*9,33,3,2,l)
            if name=="moth":
                p(m,(x+10*s,32),(x+5*s,41),(x+2*s,32))
            f(INK,[(x,27),(x+3*s,14),(x+6*s,12)],2)
            e(x+6*s,12,2,2,GOLD)
        e(24,29,3,8,INK)
        e(24,21,4,4,GOLD)
        a.glint(24,27,CREAM,4)
    elif name=="sugar":
        p(d,(10,24),(14,38),(34,38),(38,24))
        p(m,(12,25),(15,36),(33,36),(36,25))
        for j in range(4):
            r(17+j*5,26,18+j*5,35,"ffa788")
        for x,y,b in ((16,22,8),(30,22,9),(23,14,8)):
            e(x,y,b,b,BROWN)
            e(x,y-1,b,b-1,"ffcfbb")
            e(x,y-3,b-1,b-3,IVORY)
        e(24,10,6,5,d)
        e(24,9,5,4,"f34e66")
        e(22,8,1,1,CREAM)
        f("347455",[(25,8),(30,4)],2)
        for x,y,c in [(14,23,CHEEK),(32,20,MINT),(25,17,GOLD),(21,25,m)]:
            r(x,y,x+2,y+1,c)
    elif name=="honey":
        for s in [-1,1]:
            e(24+s*9,17,7,8,"649a98")
            e(24+s*9,16,6,7,"cafffa")
            e(24+s*9,14,3,3,IVORY)
        p(INK,(31,31),(42,25),(31,20))
        e(23,27,16,12,INK)
        e(22,27,15,11,m)
        e(21,23,12,5,l)
        for x in (23,32):
            f("70394a",[(x,17),(x+2,23),(x+2,31),(x,36 if x==23 else 34)],4)
        face(16,27,4)
        f(INK,[(12,21),(10,16),(7,16)],2)
        e(7,16,2,2,INK)
    elif name=="crystal":
        for x,y,w,h,main in [(14,27,8,10,"ff8daf"),(32,25,9,12,"68e3ed"),(23,22,10,18,m)]:
            a.gemstone(x,y,w,h,d,main,l)
    elif name=="cloud":
        for x,y in [(14,35),(23,39),(32,34)]:
            p(d,(x,y-5),(x-3,y+1),(x+3,y+1))
            e(x,y+1,3,3,"57bbef")
            e(x-1,y,1,1,IVORY)
        a.puff(23,22,1,d,m,l)
        face(23,20)
    elif name=="cottage":
        f("c88355",[(27,24),(34,9),(38,10),(32,25)],5)
        for s in [-1,1]:
            leaf(20,27,s)
        e(23,28,16,12,"705471")
        e(22,29,13,10,d)
        e(23,23,17,6,INK)
        e(23,22,16,5,m)
        e(23,21,12,3,MINT)
        for x,y,b in [(18,21,4),(24,15,3),(15,10,2)]:
            e(x,y,b,b,l)
            e(x,y,b-1,b-1,m)
        a.glint(23,31,GOLD,4)
    elif name=="human":
        r(10,22,37,38,BROWN)
        r(12,22,35,36,"efac64")
        r(30,11,34,21,d)
        p(d,(5,25),(23,7),(42,25))
        p(m,(7,23),(23,7),(40,23))
        p("d44352",(23,7),(40,22),(36,22),(23,12),(9,23),(6,23))
        r(16,22,28,38,d)
        r(18,23,26,38,CREAM)
        r(17,23,21,38,m)
        e(20,31,1,1,GOLD)
        e(23,16,3,3,GOLD)
        a.glint(23,16,IVORY)
        a.flower(33,33,3,l,CHEEK,d)
    elif name=="stag":
        for s in [-1,1]:
            f(d,[(24+s*5,26),(24+s*14,14),(24+s*11,7)],4)
            f(l,[(24+s*5,25),(24+s*14,14),(24+s*11,7)],2)
            f(m,[(24+s*11,17),(24+s*7,14),(24+s*7,10)],3)
            f(m,[(24+s*13,14),(24+s*17,10)],2)
            e(24+s*12,24,6,4,d)
            e(24+s*12,24,4,2,CHEEK)
        e(24,29,12,11,d)
        e(24,28,11,10,m)
        e(24,34,8,5,CREAM)
        face(24,28,6)
        e(24,33,3,2,INK)
        a.glint(24,23,l,4)
    a.outline(INK)
    return a.im

# Five colors per plate. Horizon, sky, distant relief, near relief and shade.
PALETTES = [
    "ffddac f986ac ee8d95 b4607c 773d65", "fac8af 4d4587 946b9f 56487d 302444",
    "dcffc4 36bbc8 45bcad 2085aa 155078", "ffeda2 89cd9a 8cc068 489168 175054",
    "f6c0c9 283172 845db0 423d80 272251", "ffdeb6 7950b6 ce98ce 965cb4 4e3a84",
    "fff3b9 f394bc f1ab8b c46a88 82355e", "ffcf82 d64165 b84458 7a3453 442440",
    "fff4b4 ffab40 e49d39 b87944 754135", "e2cffa 68489a b480d6 7063b1 423163",
    "fff4c1 77bde7 bdd9f4 6e9ec7 3e6490", "ffc37b 388597 73a18c 317974 22465a",
    "ffe192 81d3cf c3ba62 759b61 316359", "ffb688 45294d 944567 6e395e 321d42",
    "fffab3 69d9c4 74baa4 28958d 125477", "5dabb1 24285d 5a789a 364e82 222545"
]
SPLASH = ["feddbd 486299 a67bb3 62619c 392a60",
          "ffe991 ff7d92 f69480 b75d82 713560",
          "f2a2a0 362649 99507b 6b467a 312443",
          "7ef3ea 2b3584 56a4bc 3689a4 262752"]
RIVER = {0,1,2,4,5,7,10,11,13,14,15,16,17,18,19,20,21,22,23}


def plate(name):
    bonus = ["pool","dawn","twilight","pond"] + [f"dream_{i}" for i in range(4)]
    i = (NAMES+bonus).index(name)
    p = i if i<20 else 5
    cream,sky,far,mid,shadow = (PALETTES+SPLASH)[p].split()
    a = Art(192,112)
    r,e,f,b = a.rec,a.dot,a.stroke,a.poly
    rng=random.Random(i+13376)
    n=rng.randint
    river=i in RIVER
    night = i in (1,4,5,7,9,11,13,15,16,18,19,20,21,22,23)
    sx,sy = (139 if i%3 else 47),n(21,37)
    if i in (16,17,18):sx,sy=96,32
    for y in range(72):
        r(0,y,191,y,mix(sky,cream,(y/70)**1.36))
    if name=="stag":
        for x in range(192):
            cy=int(16+13*math.sin(x*.052))
            for y in range(0,cy+12):
                a.g.point((x,y),mix(a.im.getpixel((x,y))[:3],"6ce6d1",y/(cy+12)*(.53+.11*math.cos(x*2))))
            for y in range(2):
                a.g.point((x,cy+12+y),mix("f69bd3","7ff4cd",x/192))
    if night:
        for _ in range(110):
            x,y = n(0,191),n(0,43)
            if rng.random()<.08:a.glint(x,y,IVORY,2)
            else:r(x,y,x,y,mix(sky,IVORY,rng.random()*.6+.3))
        if i in (4,5,13,16):
            f(IVORY,[(151,17),(171,9)])
            a.glint(151,17,IVORY,3)
    for rr in range(25,10,-1):
        color = mix(mix(sky,cream,sy/84),GOLD,(25-rr)*.025)
        if rr<23:e(sx,sy,rr,rr,color)
    e(sx,sy,12,12,mix(GOLD,CREAM,.5))
    e(sx,sy,11,11,IVORY)
    if i in (1,4,13,18,20):
        e(sx-4,sy-4,10,10,mix(sky,cream,.28))
    for u in range(9):
        x,y=n(-15,175),n(8,51)
        if abs(x-sx)<26 or abs(x+26-sx)<15:continue
        for v in range(3):
            xx=x+n(0,19)
            w=n(4,13)
            c=mix(far,IVORY,.35 if night else .62)
            e(xx,y-1,w,n(1,3),c)
            r(xx-w-7,y,xx+w+5,y+1,c)
            r(xx-5,y+2,xx+w+2,y+2,mix(c,cream,.65))
    if not night:
        for k in range(4):
            x,y=n(11,174),n(8,47)
            f(mid,[(x-3,y-2),(x,y),(x+2,y-2)])
    for t in range(2):
        col = far if t==0 else mid
        for x in range(192):
            y = round(54+t*11+math.sin(x*.04+i+t*8)*5+math.sin(x*.12+t)*2+n(-1,1))
            r(x,y,x,111,col)
            if t==1 and n(0,5)==2 and i not in (2,9,10,19):
                h=n(3,11)
                b(col,(x-3,y+3),(x,y-h),(x+3,y+3))

    def house(x,y,s,with_pipe=True):
        if with_pipe:
            r(x+4*s,y-16*s,x+6*s,y-6*s,shadow)
            for j in range(3):e(x+(6+j*j)*s,y-(18+j*3)*s,s+j,s+1,mix(cream,IVORY,.43))
        r(x-7*s,y-8*s,x+7*s,y,shadow)
        r(x-6*s,y-8*s,x+1*s,y,mix(cream,shadow,.5))
        b(mid,(x-9*s,y-8*s),(x-3*s,y-15*s),(x+4*s,y-15*s),(x+9*s,y-8*s))
        b(shadow,(x-9*s,y-8*s),(x-3*s,y-15*s),(x+3*s,y-8*s))
        f(mix(cream,CHEEK,.5),[(x-9*s,y-8*s),(x-3*s,y-15*s),(x+4*s,y-15*s)])
        r(x-4*s,y-6*s,x-2*s,y-3*s,CREAM)
        r(x+3*s,y-7*s,x+5*s,y-4*s,GOLD)
        r(x-1*s,y-4*s,x+1*s,y,shadow)

    if name in ("human","cottage","sugar","feline","moth","dream_0"):
        for k in range(3):
            house(35+18*k,69+n(-1,4),1,k==0)
        house(151,76,2)
        if name=="feline":
            for k in range(10):
                x=k*21
                b(shadow,(x-13,82),(x,72),(x+13,82))
                f(far,[(x-12,81),(x,71),(x+12,81)],2)
    if name=="kitsune":
        for x in (34,155):
            for delta in (-10,10):
                r(x+delta,38,x+delta+3,71,shadow)
                r(x+delta,42,x+delta+1,68,"ed6654")
            r(x-15,40,x+18,42,shadow)
            r(x-17,31,x+20,36,shadow)
            r(x-15,34,x+18,35,"ee644e")
            for delta in (-6,6):
                r(x+delta,43,x+delta,48,shadow)
                e(x+delta,48,2,3,GOLD)
    if river:
        for y in range(72,112):
            r(0,y,191,y,mix(mix(far,sky,.36),shadow,((y-70)/42)**.8))
            for k in range(6):
                x=n(0,191)
                r(x,y,x+n(1,10),y,mix(shadow,cream,n(2,7)/10 if y<90 else n(1,4)/10))
            if y<100 and n(1,6)>1:
                x=sx+n(-6,6)
                r(x-n(1,12),y,x+n(1,12),y,mix(cream,IVORY,(y-70)/40))
    if i==10:
        for x in range(-7,225,34):
            a.puff(x,n(68,90),2,"8388c4","ebdcf1","fff3ce")
    if i in (0,3,5,7,8,11,12,13,15,16,17,18,19,21,22):
        for s in (1,-1):
            x=8 if s==1 else 183
            f(shadow,[(x,88),(x+4*s,62),(x,31),(x+13*s,4)],10)
            f(shadow,[(x+1*s,48),(x+15*s,29),(x+43*s,16)],5)
            f(mid,[(x+5*s,67),(x+3*s,37),(x+12*s,32)],2)
            for _ in range(46):
                delta=n(-8,51)
                xx=x+delta*s
                yy=n(-10,32-min(29,delta//2))
                c=mix(mid,shadow,rng.random()*.9)
                e(xx,yy,n(4,12),n(4,8),c)
                for u in range(6):
                    v=n(-6,6)
                    tip=yy+n(3,9)
                    r(xx+v,tip,xx+v+2,tip+1,mix(c,cream,.18))
                if name in ("blossom","pool","dawn","twilight"):
                    e(xx+3,yy+4,2,2,"ff9fb0")
                    r(xx+2,yy+3,xx+3,yy+4,"fff4cf")
                if name=="pond" and rng.random()>.66:
                    f(shadow,[(xx,yy),(xx,yy+n(8,28))])
    if name=="crystal":
        for s in (1,-1):
            for x in range(0,192):
                k=int(14+math.sin(x*.3)*5+(95-abs(x-95))*(-.17))
                r(x,0,x,max(0,k),shadow)
            for h in range(23):
                xx=h*2 if s==1 else 191-h*2
                y=n(48,75)+h
                a.gemstone(xx,y,n(4,8),n(10,21),shadow,n(0,1) and "7adaee" or "b190e1","ffe5fc")
    for s in (-1,1):
        for u in range(69 if river else 100):
            x=u if s==1 else 191-u
            y=round((78 if river else 69)+u*(.53 if river else .15)+math.sin(u*.16)*3+n(-1,1))
            if y<=111:r(x,y,x,111,shadow)
            h=n(2,13)
            if n(0,2)>0:
                f(shadow,[(x,y+1),(x+s*2,y-h)])
                if i in (2,14,19):
                    e(x+s*2,y-h,1,4,mix(far,cream,.4))
                elif n(0,3)==0:
                    e(x+s*2,y-h,2,2,[GOLD,MINT,CHEEK,CREAM][n(0,3)])
        for _ in range(53):
            x=n(0,59) if s==1 else n(133,191)
            y=n(84,118)+round((x if s==1 else 191-x)*.28)
            e(x,y,n(1,4),n(1,2),mix(shadow,mid,rng.random()*.8))
            if rng.random()<.23:a.glint(x,y,CREAM,n(1,2))

    def lily(x,y,k=5):
        e(x,y,k*2,k//2+1,"18515f")
        e(x,y-1,k*2-1,k//2,"59b5a4")
        for s in (1,-1):
            b("fff0df",(x,y-1),(x+s*k//2,y-3*k//2),(x+s*k//2,y-4))
            b("ef80ba",(x,y),(x+s*k,y-k),(x+s*k*2//3,y-1))
            b("ffd2d8",(x,y-2),(x+s*k,y-k),(x+s*k//2,y-3))
            b("ffbcc9",(x,y),(x+s*3*k//2,y-k//2),(x+s*k//2,y))
        b(CREAM,(x,y-k*3//2),(x-k//3,y-k//3),(x,y-1),(x+k//3,y-k//3))
        a.glint(x,y-k,GOLD,max(2,k//4))
        e(x,y-2,k//3,1,IVORY)

    def wing(x,y,s):
        e(x-2*s,y,s*2,s*2,"d677c0")
        e(x+2*s,y,s*2,s*2,"d677c0")
        e(x-3*s,y-2*s,s*2,s*2,"ffdfa1")
        e(x+3*s,y-2*s,s*2,s*2,"ffdfa1")
        r(x,y-1,x,y+3,"624770")
    if name in ("pond","pool","dawn","twilight","siren","dream_3","otter","blossom"):
        for x,y,k in [(43,84,5),(61,98,6),(135,92,5),(151,81,4)]:lily(x,y,k)
    if i in (16,17,18):
        for s in (-1,1):
            x=96+s*32
            r(x-4,45,x+4,72,shadow)
            r(x-5,44,x+5,48,mid)
            r(x-6,43,x+6,45,CREAM)
            r(x-3,50,x-1,70,mix(cream,shadow,.45))
            e(x,39,4,4,GOLD)
            a.glint(x,38,IVORY,5)
            for xx in range(4):
                y=67+xx*2
                r(x-5-xx,y,x+5+xx,y+1,far)
            for k in range(8):
                angle=rad(k*11)
                a.glint(96+s*round(math.cos(angle)*29),44-round(math.sin(angle)*30),IVORY,k%2+1)
        for h in [3,6,9]:
            a.g.ellipse((96-h*3,84-h//2,96+h*3,84+h//2),outline=rgb(CREAM))
        lily(96,81,10)
        if i==16:
            jewel=Art()
            jewel.gemstone(24,24,9,15,"704982","ee8fc9","fff4cc")
            jewel.outline(CREAM)
            a.im.alpha_composite(jewel.im,(72,19))
    if name=="pond":
        lily(96,78,16)
        for x,y,k in [(51,50,1),(75,39,2),(116,31,2),(133,51,1),(99,17,1)]:
            wing(x,y,k)
    if name in ("dream","dream_0","dream_1","dream_2","dream_3"):
        for x,y in [(26,54),(42,47),(67,31),(135,48),(159,55)]:wing(x,y,1)
    if name=="dream_1":
        for s in (-1,1):
            x=96+s*20
            c="8bedbd" if s==-1 else "78def7"
            e(x,48,14,15,IVORY)
            r(x-14,47,x+14,71,IVORY)
            e(x,48,12,12,c)
            r(x-12,47,x+12,69,c)
            r(x-10,49,x+10,69,mix(c,mid,.43))
            e(x+s*8,56,2,2,GOLD)
            a.glint(x,45,CREAM,4)
            for j in range(6):r(x-15-j,72+2*j,x+15+j,72+2*j,c)
    if name=="dream_2":
        a.flower(96,54,14,IVORY,"f890bb","ce5694")
    if name in ("dream_0","dream_3"):
        b(IVORY,(67,59),(122,59),(110,73),(82,73))
        b("e39190",(77,59),(95,36),(110,59))
        b(CREAM,(77,59),(95,36),(94,59))
        b("db6e91",(82,73),(122,59),(110,73))
        a.glint(96,39,IVORY,3)
    for _ in range(23):
        x,y=n(4,187),n(21,103)
        if abs(x-96)>34:
            a.glint(x,y,GOLD if night else IVORY,n(1,2))
    if name in NAMES:
        x,y=96,47
        for rr in range(31,22,-1):
            layer=Image.new("RGBA",a.im.size)
            ImageDraw.Draw(layer).ellipse((x-rr,y-rr,x+rr,y+rr),fill=(*rgb(CREAM),16))
            a.im.alpha_composite(layer)
        for k in range(16):
            cx = x+round(math.cos(rad(k,16))*32)
            cy = y+round(math.sin(rad(k,16))*31)
            a.glint(cx,cy,CREAM,1 if k%2 else 2)
        sigil=Art()
        sigil.im=motif(name)
        sigil.outline(IVORY,1)
        a.im.alpha_composite(sigil.im,(x-24,y-24))
        for dx,dy in ((-25,9),(21,-15),(20,20),(-17,-22)):
            a.glint(x+dx,y+dy,IVORY,3)
    return a.im


def main():
    OUT.mkdir(exist_ok=True,parents=True)
    for i,name in enumerate(NAMES):
        pin=Art()
        pin.im=motif(name)
        pin.outline(CREAM)
        pin.im.save(OUT/f"{name}_seal.png")
        tint=Art(32,32)
        tint.gemstone(15,15,11,13,DEEP[i],MAIN[i],LIGHT[i])
        tint.outline(INK,2)
        tint.im.save(OUT/f"tint_{i}.png")
    for name in NAMES+["pool","dawn","twilight","pond"]+[f"dream_{i}" for i in range(4)]:
        plate(name).save(OUT/(name+".png"))


if __name__=="__main__":
    main()
