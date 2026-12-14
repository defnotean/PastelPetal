"""Original pixel tiles for the mixing counter. Run with Pillow, no source art needed."""
from __future__ import annotations
import math
import random
from PIL import Image,ImageDraw
from workshop import A

OUT=A/"textures/gui/journal/mixing"
INK="55314c"
BROWN="8c4850"
MILK="fff9e9"
WHITE="fffeff"
CREAM="ffebc3"
BARELY="ffe8dd"
GOLD="ffb448"
PINK="ffb8be"
ROSE="e84670"
BERRY="b1315f"
PLUM="7b407e"
SKY="9bcfd6"
DEW="ddfbec"
LEAF="689351"
SAGE="adce72"
MINT="79c09d"
PEACH="ffad6f"
SYRUPS=("berry","matcha","mocha","honey","orchard","twilight")
BOTTLES=(
    ("a32b53","e95675","ff999b","ffd3d1"),
    ("406137","7ead4b","b7d770","e7f0a4"),
    ("66332d","a35940","d78c63","ffcf93"),
    ("b96126","ed9a28","ffce45","fff39d"),
    ("bd4135","f77246","ffa46b","ffce9d"),
    ("533286","835fc8","bc95fb","ebcfff"),
)
BASES={"milk":("e2b8ad",CREAM,MILK),"coffee":("7b372d","9d5836","d5955a"),
       "tea":("ae5921","e89638","ffce69"),"soda":("3390aa","69cbd8","bdf3ec")}


def start(w=40,h=40):
    global im,g
    im=Image.new("RGBA",(w,h))
    g=ImageDraw.Draw(im)


def save(name):
    im.save(OUT/(name+".png"))


def r(c,*coords):g.rectangle(coords,"#"+c)
def rounder(c,*coords,d=2):g.rounded_rectangle(coords,d,"#"+c)
def o(c,*coords):g.ellipse(coords,"#"+c)
def p(c,*coords):g.polygon(coords,"#"+c)
def l(c,*coords,w=1):g.line(coords,"#"+c,width=w)
def point(c,x,y):g.point((x,y),"#"+c)


def star(x,y,color=GOLD,outline=False):
    if outline:
        l(INK,x-3,y,x+3,y,w=3)
        l(INK,x,y-4,x,y+4,w=3)
    r(color,x-2,y,x+2,y)
    r(color,x,y-3,x,y+3)
    r(MILK,x-1,y-1,x+1,y+1)
    point(WHITE,x,y)


def heart(x,y,color):
    for j,row in enumerate((".##.##.","#######","#######",".#####.","..###..","...#...")):
        for i,c in enumerate(row):
            if c=="#":point(color,x+i-3,y+j-2)


def fruit(x,y,c=ROSE,light=PINK):
    p(INK,x-4,y-3,x+4,y-3,x+5,y,x+3,y+4,x,y+6,x-3,y+4,x-5,y)
    p(c,x-4,y-1,x-2,y-3,x+2,y-3,x+4,y-1,x+3,y+2,x,y+5,x-3,y+2)
    l(light,x-3,y+1,x-3,y-1,x-1,y-2)
    for a,b in ((0,1),(2,-1),(-1,3),(2,2),(-2,0)):point(CREAM,x+a,y+b)
    p(LEAF,x-4,y-4,x-1,y-4,x,y-6,x+1,y-4,x+4,y-4,x+2,y-2,x+1,y-2,x,y,x-1,y-2)
    l(SAGE,x-2,y-4,x,y-3,x+2,y-4)


def branch(x,y,flip=False):
    k=-1 if flip else 1
    l("39644b",x,y+5,x+3*k,y-3)
    p("488554",x,y+1,x+k,y-4,x+5*k,y-6,x+5*k,y-2,x+3*k,y)
    l(SAGE,x+k,y,x+4*k,y-4)
    p("60963b",x,y+3,x-4*k,y+1,x-5*k,y-3,x-2*k,y-2,x,y)
    l("c6db55",x-k,y+1,x-4*k,y-2)


def bean(x,y):
    o("6f3c3a",x-4,y-5,x+4,y+5)
    o("a25e40",x-3,y-4,x+3,y+3)
    l("ea9b56",x-2,y+1,x-2,y-2,x-1,y-3)
    l("672e27",x+2,y-4,x+1,y-1,x-1,y+1,x-1,y+4)


def motif(i,x,y):
    if i==0:fruit(x,y)
    elif i==1:branch(x,y)
    elif i==2:bean(x,y)
    elif i==3:
        p("d6791f",x,y-6,x+5,y-3,x+5,y+3,x,y+6,x-5,y+3,x-5,y-3)
        p("ffc236",x,y-5,x+4,y-2,x+4,y+2,x,y+5,x-4,y+2,x-4,y-2)
        l("fff095",x-3,y+1,x-3,y-2,x,y-4,x+3,y-2)
        o("ee8026",x,y+1,x+2,y+3)
    elif i==4:
        o("c03230",x-5,y-3,x+5,y+5)
        o("fc6944",x-4,y-3,x+3,y+3)
        l("ffbf77",x-3,y+1,x-3,y-1,x-2,y-2)
        l(BROWN,x,y-3,x-1,y-6)
        p("508547",x,y-3,x+2,y-6,x+5,y-6,x+3,y-3)
    else:
        o("8050b1",x-5,y-5,x+4,y+5)
        o(CREAM,x-2,y-6,x+6,y+2)
        star(x+2,y-1,"e29c36")


def syrup(i):
    start()
    shade,full,mid,light=BOTTLES[i]
    # Turned cork, silk ribbon and a faceted apothecary bottle.
    rounder(INK,9,12,30,36,d=5)
    r(INK,14,7,25,14)
    r(INK,13,4,26,9)
    r(INK,15,2,24,5)
    r(BROWN,16,3,23,4)
    r(PEACH,17,3,22,4)
    point(CREAM,18,3)
    r(shade,14,5,25,8)
    r(mid,14,5,25,6)
    r(light,16,5,18,6)
    r(light,15,9,24,13)
    r(mid,22,9,24,13)
    rounder(shade,10,13,29,35,d=4)
    rounder(full,11,13,28,33,d=4)
    rounder(mid,11,13,28,23,d=4)
    r(light,13,13,25,15)
    l(WHITE,11,21,11,16,14,13,16,13)
    l(light,12,28,12,30,14,32)
    r(mid,15,33,22,33)
    r(shade,14,10,26,11)
    p(full,23,11,27,8,31,9,30,13,25,12,29,15,27,17)
    r(GOLD,23,10,24,12)
    o(shade,11,15,28,32)
    o(CREAM,12,15,27,30)
    o(MILK,13,16,26,29)
    motif(i,20,23)
    point(WHITE,12,23)
    l(WHITE,16,35,19,35)
    star(31,19,light)
    save(SYRUPS[i])


def base_icon(key):
    start()
    shade,c,high=BASES[key]
    if key=="milk":
        p(INK,11,36,7,32,9,12,14,7,14,3,25,3,25,8,30,13,32,31,29,36)
        p(SKY,12,35,8,31,10,12,15,7,15,4,24,4,24,8,29,13,31,31,28,35)
        p(DEW,14,34,10,31,11,13,16,8,22,8,27,14,29,30,27,34)
        rounder(MILK,10,16,29,33,d=4)
        r(SKY,10,19,29,29)
        o(CREAM,14,18,25,29)
        heart(20,23,ROSE)
        r(INK,12,3,27,7)
        r(ROSE,13,4,26,6)
        r(PINK,14,4,17,6)
        l(WHITE,12,21,12,14,15,10,w=2)
    elif key=="soda":
        rounder(INK,9,6,30,35,d=3)
        rounder(SKY,10,7,29,34)
        r(MILK,12,9,27,32)
        r(c,10,13,29,30)
        r(high,13,14,26,26)
        for x,y in ((14,15),(19,26),(25,19),(26,10),(20,6),(12,29),(17,20)):
            o(shade,x-2,y-2,x+2,y+2)
            o(DEW,x-1,y-2,x+2,y+1)
            point(WHITE,x,y-1)
        r(WHITE,11,9,12,19)
        star(31,12)
    else:
        o(INK,22,13,37,29)
        o(PEACH,23,14,36,27)
        o(INK,24,16,34,25)
        o("00000000",25,17,33,24)
        o(INK,3,28,35,35)
        o(MILK,4,29,34,34)
        rounder(INK,5,11,31,32,d=6)
        rounder("e49873" if key=="coffee" else MINT,6,12,30,30,d=5)
        rounder(PINK if key=="coffee" else "c9ecad",7,12,27,28,d=4)
        o(INK,5,7,31,17)
        o(MILK,6,8,30,16)
        o(shade,7,9,29,16)
        o(c,9,10,28,14)
        if key=="coffee":
            l(MILK,12,12,14,11,18,12,21,11,24,12)
            heart(18,23,BERRY)
        else:
            l(MILK,20,12,25,15,25,21)
            r(BROWN,22,20,28,26)
            r(GOLD,23,21,27,25)
            l(LEAF,11,11,16,13,18,12,w=2)
        r(WHITE,8,17,9,21)
        for j in (10,18):l(CREAM,j,5,j+2,3,j+1,1)
    save(key)

def straw(x,y,color=ROSE):
    l(INK,x,y,x+5,y-18,x+12,y-18,w=5)
    l(color,x,y,x+5,y-18,x+12,y-18,w=3)
    for i in range(4):l(WHITE,x-1+i,y-2-i*4,x+1+i,y-2-i*4,w=2)
    l(WHITE,x+8,y-19,x+8,y-17,w=2)


def pearl(x,y):
    o(INK,x-3,y-3,x+3,y+3)
    o("804050",x-2,y-2,x+2,y+1)
    r(CREAM,x-1,y-2,x,y-1)


def dollop(x,y,s=1):
    def ball(c,a,b,m,n):o(c,x+s*a,y+s*b,x+s*m,y+s*n)
    for dx,dy in ((-7,-1),(0,0),(7,-1),(-4,-6),(4,-6),(0,-11)):
        ball(INK,dx-6,dy-4,dx+6,dy+4)
    for dx,dy in ((-7,-1),(0,0),(7,-1),(-4,-6),(4,-6),(0,-11)):
        ball("edb998",dx-5,dy-4,dx+5,dy+3)
        ball(MILK,dx-5,dy-3,dx+4,dy+1)
        ball(WHITE,dx-3,dy-3,dx,dy-2)
    p(INK,x-4*s,y-11*s,x+4*s,y-18*s,x+5*s,y-11*s)
    p(MILK,x-3*s,y-10*s,x+3*s,y-16*s,x+4*s,y-10*s)


def topping(key):
    start()
    if key=="plain":
        straw(15,31)
        star(8,16)
        star(28,27,"f68693")
    else:
        o(INK,4,23,35,34)
        o(MILK,5,23,34,33)
        o(PINK,7,24,32,31)
        if key=="cream":
            dollop(19,25)
            for x,y in ((13,23),(20,19),(24,23),(19,14)):r(ROSE,x,y,x+1,y+1)
        if key=="pearls":
            for j in range(3):
                for i in range(4-j):pearl(10+i*6+j*3,26-6*j)
            star(29,13,"b25ab2")
        if key=="fruit":
            fruit(13,22)
            fruit(25,21)
            fruit(19,14,"fb6176")
            branch(27,13)
        if key=="starlight":
            for j,(x,y) in enumerate(((13,23),(18,13),(26,21),(29,10),(8,14))):
                star(x,y,GOLD if j<3 else PINK,True)
    save(key)


def badge(key,x,y):
    if key=="glass":
        for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):heart(x+dx,y+dy,BERRY)
        heart(x,y,WHITE)
        r(PINK,x-2,y-1,x-1,y)
    elif key=="leaf":
        o(LEAF,x-7,y-7,x+7,y+7)
        o(CREAM,x-6,y-6,x+6,y+6)
        branch(x,y)
    elif key=="picnic":
        for j in range(2):
            for i in range(-3,3):
                r(ROSE if (i+j)%2 else MILK,x+3*i,y-3+j*3,x+2+3*i,y-1+j*3)
        heart(x,y,BERRY)
    elif key=="moon":
        o(PLUM,x-7,y-7,x+7,y+7)
        o(GOLD,x-5,y-5,x+4,y+5)
        o(PLUM,x-2,y-6,x+6,y+1)
        star(x+3,y-2)


def cup(key):
    start()
    if key=="leaf":
        rounder(INK,22,12,36,28,d=3)
        rounder(GOLD,23,13,35,27)
        rounder(INK,24,15,33,25)
        r("00000000",25,16,32,24)
    c,shade={"glass":(BARELY,PINK),"leaf":("eff4b6","aecf81"),
             "moon":("e3d2ff","b999ee"),"picnic":("ffdfb0","ec936f")}[key]
    p(INK,5,8,32,8,29,32,26,35,11,35,8,32)
    p(shade,6,9,31,9,28,31,25,34,12,34,9,31)
    p(c,6,10,28,10,25,31,12,31,9,29)
    o(INK,5,5,32,13)
    o(MILK,6,6,31,12)
    o(shade,9,8,28,11)
    l(WHITE,8,12,9,23,w=2)
    l(MILK,13,32,24,32)
    badge(key,19,22)
    star(31,12)
    save(key)


def technique(key):
    start()
    if key=="layer":
        for i,color in enumerate((BERRY,ROSE,PEACH)):
            y=28-i*9
            p(INK,4,y,20,y-7,35,y,20,y+8)
            p(color,6,y,20,y-6,33,y,20,y+6)
            l(PINK if i<2 else MILK,7,y,20,y+5,32,y)
    elif key=="swirl":
        for size,color in ((8,INK),(6,ROSE),(3,PINK)):
            pts=[]
            for i in range(86):
                a=-i*.135
                rad=1.8+i/6.2
                pts.extend((round(20+math.cos(a)*rad),round(21+math.sin(a)*rad*.77)))
            l(color,*pts,w=size)
        star(28,8,GOLD,True)
    else:
        p(INK,5,15,21,5,33,30,25,36)
        p("78a1b8",7,15,20,7,32,29,25,34)
        p("b8ece4",8,15,17,9,29,31,26,33)
        p(INK,6,6,13,2,16,6,21,4,25,10,7,21,3,15,8,9)
        p(PLUM,7,7,12,4,15,9,20,6,23,10,7,19,5,15,10,10)
        l(PINK,6,14,19,6,w=2)
        heart(20,22,ROSE)
        for x,y in ((29,10),(6,24)):
            l(BERRY,x,y,x+5,y+5,w=2)
            l(ROSE,x,y+5,x+3,y+8,w=2)
    save(key)

def lerp(a,b,t):
    return "".join("%02x"%round(i+(j-i)*t) for i,j in zip(bytes.fromhex(a),bytes.fromhex(b)))


def flower(x,y,color):
    o("e9916b",x-3,y-2,x+3,y+3)
    r(color,x-3,y-1,x+3,y+1)
    r(color,x-1,y-3,x+1,y+3)
    r("f4ac40",x-1,y-1,x+1,y+1)
    point(CREAM,x,y-1)


def cloud(x,y,s):
    for k,color in [(3,"fff0ef"),(0,"fffdf3")]:
        o(color,x-s,y-s//2+k,x+s,y+s//2+k)
        o(color,x-8,y-10+k,x+4,y+2+k)
        o(color,x-1,y-7+k,x+9,y+4+k)
        r(color,x-s-6,y+k,x+s+6,y+k+2)


def counter():
    start(192,144)
    rand=random.Random(16338)
    def pick(seq):return rand.choice(seq)
    for j in range(108):r(lerp("77cddf","ffe9cd",j/108),0,j,191,j)
    # Window in the meadow. Keep the work area calm behind the glass.
    for x,y,s in ((26,39,19),(53,42,10),(140,30,18),(162,47,14),(78,57,7)):
        cloud(x,y,s)
    for x in range(192):
        y=int(66+math.sin(.05*x+1)*5+math.sin(.12*x)*4)
        l("a9d9c3",x,y,x,99)
        y=int(74+math.sin(.042*x)*7+math.cos(.178*x)*2)
        l("d0e6a0",x,y,x,104)
        if x%3==1:l("ffe8ad",x,y+1,x,y+3)
    # Tiny bakery along the path.
    r("ffeabd",39,59,60,76)
    r("fff2d2",39,59,50,76)
    for x in (41,47,55):
        r("c58073",x,64,x+3,69)
        r("d3eff6",x+1,65,x+2,67)
    r("c38074",55,49,58,57)
    p("c36361",34,60,45,50,59,50,65,60)
    p("eb8581",34,60,45,50,55,60)
    l("ffdab5",37,60,45,53,52,60,w=2)
    for x in range(0,192,3):
        if 56<x<136:continue
        s=rand.randint(4,10)
        o("84b488",x-s,80-s,x+s,95)
        o("97ca90",x-s,79-s,x+s,89)
    for x in range(0,192,4):
        y=rand.randint(79,94)
        r(pick(("fdaa98",MILK,"ffe690")),x,y,x+1,y+1)
    # Timber posts, brass brackets and two lightly reflected sunbeams.
    for x in (6,181):
        r(BROWN,x,0,x+5,106)
        r("bf6660",x+1,2,x+4,96)
        r("eb9367",x+2,6,x+3,82)
        r(INK,x-2,78,x+7,101)
        r("d57b5a",x-1,79,x+6,95)
        r("ffcd78",x-1,80,x+6,82)
    r("9c5552",0,89,191,107)
    r("f1ae75",0,90,191,94)
    r("ffe8ae",0,90,191,90)
    r("b15b51",0,96,191,103)
    # Flowering vine.
    for k in (1,-1):
        for j in range(30):
            x=rand.randrange(1,35)
            y=rand.randrange(6,58-x)
            if k<0:x=191-x
            radius=rand.randrange(3,10)
            o("51856d",x-radius,y-radius,x+radius,y+radius)
            o(pick(("77b675","84be72","9ec87c")),x-radius+1,y-radius,x+radius,y+radius-2)
            l("b8d67a",x+2,y-4,x-1,y)
        for i in range(13):
            x=rand.randrange(0,27)
            y=rand.randrange(9,56-x)
            flower(x if k>0 else 191-x,y,pick((PINK,MILK,"fff094")))
    # Canvas awning with a scalloped edge and little stitched hem.
    for j,x in enumerate(range(-8,199,16)):
        a,b,c=("c75068","f98187","ffa499") if j%2 else ("efbb88","fff2c7","fff8e1")
        o("914354",x,5,x+16,21)
        o(a,x,4,x+15,19)
        r(a,x,0,x+15,12)
        o(b,x,1,x+14,16)
        r(b,x,0,x+14,10)
        r(c,x+2,1,x+4,10)
        for i in (2,6,10):r(c,x+i,12,x+i+1,12)
    # Little string of lights.
    for mid,k in ((48,1),(144,-1)):
        last=None
        for x0 in range(-27,28):
            x=mid+x0*k
            y=int(31-((x0+5)/8)**2)
            if last:l("a56855",*last,x,y)
            last=x,y
            if x0 in (-22,-8,6,20):
                r("a56855",x-1,y,x+1,y+2)
                o("fdba62",x-2,y+2,x+2,y+7)
                r("ffeb90",x-1,y+2,x+1,y+5)
                point(MILK,x-1,y+3)
    # Countertop with a woven cloth.
    r("883e49",0,101,191,143)
    r("d97d61",0,103,191,141)
    r("efa472",0,105,191,141)
    for j in (104,114,127,140):
        r("c46f59",0,j,191,j)
        r("ffcb8b",0,j+1,191,j+1)
    for i in range(92):
        x=rand.randrange(192)
        y=rand.randrange(105,140)
        l(pick(("f5b578","f5b578","e69367")),x,y,x+rand.randrange(2,12),y)
    p("bd5760",53,106,138,106,155,144,36,144)
    p("ffb2a1",54,106,137,106,154,144,37,144)
    for x in range(56,137,13):
        l("ffdfbc",x,106,x+round((x-96)/3),144,w=6)
    for y in (110,120,133,141):
        d=round((y-105)*.45)
        r("ffedd1",54-d,y,137+d,y+2)
    o("c26c62",49,110,143,135)
    o("fcfff2",49,108,143,132)
    o("ffcf7e",52,110,140,130)
    o("fcecd0",54,111,138,129)
    o("edb783",58,113,134,127)
    o("ffefd7",59,114,133,126)
    o("d7a68e",66,115,126,125)
    # Fresh strawberries and a little jug of flowers.
    o("d27a59",145,107,198,126)
    rounder(INK,159,80,184,110,d=7)
    rounder("d07892",160,81,183,108,d=6)
    rounder(PINK,161,82,180,106,d=6)
    r(INK,163,76,180,83)
    r(CREAM,164,77,179,82)
    r(MILK,162,89,164,99)
    heart(172,96,MILK)
    for dx,dy in ((-13,-6),(-8,-11),(-1,-17),(7,-18),(13,-9),(5,-5)):
        x=172+dx
        y=78+dy
        l("467960",172,78,x,y,w=2)
        branch(x+1,y+2)
        flower(x,y,pick(("ff807a","fff5a2",WHITE)))
    o(INK,139,101,169,118)
    o("fbd68a",140,101,168,116)
    o("f9efda",141,101,167,113)
    for x,y in ((145,105),(162,105),(154,108),(152,101)):
        fruit(x,y)
    for x,y in ((176,127),(188,112),(161,130),(35,130),(6,123),(29,137)):
        l("ce705b",x-2,y+1,x+2,y)
        l(MILK,x-2,y,x+1,y-1,w=2)
    save("counter")

def cat(mode):
    start(48,48)
    # House cat peeking over the counter.
    o("c97357",3,36,45,44)
    p(INK,5,22,8,4,11,3,20,11,29,11,39,3,42,4,44,24)
    p("f59954",7,22,9,6,11,5,19,13,30,13,39,5,41,6,42,24)
    p("de635c",10,9,12,9,17,16,10,19)
    p("de635c",38,8,40,16,33,16)
    rounder(INK,3,13,45,38,d=10)
    rounder("f49858",4,12,44,36,d=10)
    rounder("ffc07e",6,13,43,34,d=10)
    o(MILK,12,23,36,36)
    for x in (17,23,29):l("e78648",x,13,x+1,17-(x%3),w=3)
    for x in (15,34):
        if mode==0:
            o(INK,x-1,21,x+2,26)
            point(WHITE,x+1,22)
        elif mode==1:l(INK,x-2,24,x+2,24,w=2)
        else:l(INK,x-2,24,x,22,x+2,24,w=2)
        r("fb8681",x-2,27,x+2,28)
    l(BROWN,21,28,23,29,25,27,27,29,29,28)
    p("e47772",23,26,26,26,25,28)
    for x in (9,32):
        rounder(INK,x-3,32,x+7,41,d=4)
        rounder(CREAM,x-2,33,x+6,40,d=3)
        rounder(MILK,x-1,33,x+5,38,d=2)
        for j in (1,4):r("f6c491",x+j,36,x+j,39)
    if mode==2:heart(25,4,BERRY)
    save("cat"+str(mode))


def glass():
    # 96 x 112 drawing plane. The live drink is rendered between these two passes.
    start(96,112)
    rounder(INK,60,43,90,80,d=8)
    rounder(GOLD,60,45,88,78,d=7)
    rounder(CREAM,60,46,86,76,d=6)
    rounder(INK,60,48,85,74,d=5)
    rounder("00000000",60,50,83,72,d=4)
    save("handle")
    start(96,112)
    p("613245",20,32,75,32,69,91,64,97,31,97,26,91)
    p("8fbed0",22,34,73,34,67,91,63,95,32,95,28,91)
    p("e4fffa",23,34,72,34,66,90,63,93,32,93,29,90)
    p("f0fbff99",24,34,71,34,65,89,62,91,33,91,30,89)
    o(INK,19,26,76,39)
    o("f7fffa",21,28,74,37)
    o("96b0c8",24,29,71,36)
    o("fff4df",25,30,70,35)
    save("behind")
    start(96,112)
    l("fffeff99",25,39,29,76,w=2)
    l(WHITE,27,42,28,55,w=2)
    l("ffffffca",29,59,30,63,w=2)
    l("ffffffbb",70,40,67,65,w=2)
    l("ffffffee",69,39,68,48,w=1)
    l("ffedc5",31,86,32,90,36,92,60,92,64,90,65,85,w=2)
    r(WHITE,35,94,59,94)
    r(WHITE,27,28,32,29)
    l(WHITE,22,34,26,37,34,38)
    l("fff2e4",73,34,69,37,63,38)
    save("reflection")
    for key in ("glass","leaf","moon","picnic"):
        start(96,112)
        if key=="picnic":
            for j in range(2):
                for i in range(-5,5):
                    r(ROSE if (i+j)%2 else MILK,48+4*i,59+j*4,51+4*i,62+j*4)
        badge(key,48,63)
        save("badge_"+key)
    for key in ("plain","cream","pearls","fruit","starlight"):
        start(96,112)
        if key=="plain":straw(60,33)
        if key=="cream":
            dollop(48,27)
            dollop(37,32)
            dollop(58,32)
            dollop(48,21)
            for x,y in ((33,30),(44,23),(46,13),(54,17),(61,31),(48,28),(38,26)):
                r(ROSE,x,y,x+2,y+1)
        if key=="pearls":
            straw(57,33,PLUM)
            for x,y in ((35,82),(43,85),(51,84),(60,82),(57,74),(48,75),(39,73),(61,69),(36,68)):pearl(x,y)
        if key=="fruit":
            branch(60,24)
            for x,y in ((33,28),(42,30),(52,29),(61,29),(46,23),(55,21)):fruit(x,y)
        if key=="starlight":
            for j,(x,y) in enumerate(((32,25),(47,22),(58,28),(42,31),(61,15),(36,11))):
                star(x,y,GOLD if j%2 else PINK,True)
            for x,y in ((40,27),(45,15),(67,23),(26,28),(59,20),(50,29)):
                r(GOLD,x,y,x+1,y+1)
        save("top_"+key)
    start(20,60)
    l(INK,10,6,10,49,w=5)
    l("c88261",10,4,10,50,w=3)
    l(GOLD,9,6,9,48)
    o(INK,4,40,16,58)
    o("ef9966",5,41,15,57)
    o(CREAM,6,42,13,54)
    heart(10,6,ROSE)
    save("spoon")


def generate():
    OUT.mkdir(exist_ok=True,parents=True)
    for i in range(6):syrup(i)
    for key in BASES:base_icon(key)
    for key in ("plain","cream","pearls","fruit","starlight"):topping(key)
    for key in ("glass","leaf","moon","picnic"):cup(key)
    for key in ("layer","swirl","shake"):technique(key)
    counter()
    for i in range(3):cat(i)
    glass()


if __name__=="__main__":
    generate()
    print(len(list(OUT.glob("*.png"))),"mixing counter illustrations")
