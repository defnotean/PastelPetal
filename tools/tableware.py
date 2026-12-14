"""PastelPetal tableware. Bake the original voxel geometry with python tools/tableware.py.
The journal and inventory retain the original sprite recipes. Run after cafe.py and perfume.py.
"""
from __future__ import annotations

from copy import deepcopy
import json
import random

from PIL import Image
from workshop import A, ROOT, write, rgb, tone

COLORS = dict(
    china="fff8e9", milk="fffdf9", shade="d6b9c6", sky="bde6e7", rim="91bec9", ink="493041",
    cream="fff2c2", gold="ecab50", lemon="ffdc64", butter="fff4a5", pale="ffe1a1", honey="f28939",
    dough="ffbd6b", crust="ba6338", toast="df8344", oat="f2cb8c", brown="9f5235", jam="c12b49",
    mocha="884633", fudge="67312d", latte="c07c51", cocoa="a45741", caramel="d7915c", velvet="ce4662",
    red="ec3652", ruby="de3254", watermelon="ff5465", rose="f46386", sorbet="ff9eaf", blush="ffcad1",
    cloud="ffe8dd", leaf="55954c", forest="367858", lime="9cc654", mint="9cdca9", pistachio="bde285",
    jade="5fbc8f", matcha="87ba56", dew="ccf1e8", violet="a776c9", lilac="dcb8ef", plum="8e5097",
    skyblue="88c9fa", aqua="5bc9de", tide="68dcda", ocean="4685ba", blueberry="6b559f", coral="f77859",
    peach="ffb26f", apricot="ffd193", seal="ba536a", grape="876cb6", vine="8db345", buttercup="fac336",
    glaze="ffe8b0", pearl="533045", silver="b1cdd1", cherry="c22b52", candy="ff8fa4", softpink="fcdddf",
)
ESSENCES=["ec7892","ffbb49","4dd2c9","ff7f4c","dcb9e8","82c7f7","ce4068","9474ee"]
for i,col in enumerate(ESSENCES):
    COLORS["essence"+str(i)]=col
UV={}
BLOCKS=[]
ATLAS="pastelpetal:item/tableware"
FACES=("north","east","south","west","up","down")
THIRD=dict(rotation=[68,0,0],translation=[0,2.25,1.3],scale=[.46,.46,.46])
FIRST=dict(rotation=[4,20,0],translation=[-.4,3.74,.7],scale=[.415,.415,.415])
DISPLAY={
    "ground":dict(translation=[0,2,0],scale=[.43]*3),
    "on_shelf":dict(translation=[0,-1,0],scale=[.82]*3),
    "thirdperson_righthand":THIRD, "thirdperson_lefthand":THIRD,
    "firstperson_righthand":FIRST, "firstperson_lefthand":FIRST,
}
PROFILE="minecraft:display_context"
INVENTORY=["gui","head"]

def swatches():
    # Each 16 by 16 cell has a one pixel guard. Low contrast noise keeps the glaze legible at a distance.
    rng=random.Random(811)
    atlas=Image.new("RGB",(256,256),rgb(COLORS["china"]))
    for i,(key,hexcode) in enumerate(COLORS.items()):
        x,y=i%16,i//16
        assert y<16
        UV[key]=[x+.0625,y+.0625,x+.9375,y+.9375]
        base=rgb(hexcode)
        for b in range(16):
            for a in range(16):
                shift=rng.choice([-4,-2,0,0,0,0,0,3,4])
                if b<3:shift+=11
                if b>=13:shift-=15
                if a<3:shift+=6
                if a>13:shift-=7
                if key in ("dough","oat","crust","toast","latte","velvet") and rng.randrange(13)==0:
                    shift+=rng.choice([-15,20])
                atlas.putpixel((x*16+a,y*16+b),tone(base,shift))
    atlas.save(A/"textures/item/tableware.png")

def box(c,x,y,z,w,h,d,top=None):
    assert all(u>0 for u in (w,h,d))
    lo=[round(a,4) for a in (x-w/2,y,z-d/2)]
    hi=[round(a,4) for a in (x+w/2,y+h,z+d/2)]
    assert all(0<=a<b<=16 for a,b in zip(lo,hi)),(c,lo,hi)
    faces={face:dict(texture="#paint",uv=UV[top if top and face=="up" else c]) for face in FACES}
    BLOCKS.append({"from":lo,"to":hi,"faces":faces})

def disk(c,y,h,size,x=8,z=8,depth=None,top=None):
    """Rounded slab with clipped corners, assembled edge to edge."""
    depth=size if depth is None else depth
    inset=min(size,depth)*.18
    box(c,x,y,z,size-2*inset,h,depth,top)
    for sign in (-1,1):
        box(c,x+sign*(size-inset)/2,y,z,inset,h,depth-2*inset,top)

def dot(c,x,y,z,s=1):
    box(c,x,y,z,s,s,s)

def plate(size=15):
    disk("shade",0,.5,size-3)
    disk("china",.5,.4,size)
    disk("gold",.9,.25,size+.15)
    disk("china",1.15,.18,size-.6)

def handle(c,x,y):
    for yy in [y,y+3.9]:box(c,x,yy,8,2.1,1,1.35)
    box(c,x+1.5,y+.35,8,1.1,4,1.35)

def berry(x,y,z,s=1):
    box("red",x,y,z,2*s,1.8*s,2*s)
    box("leaf",x,y+1.8*s,z,1.55*s,.42*s,.75*s)
    box("lime",x,y+1.8*s,z,.6*s,.59*s,1.4*s)
    box("softpink",x+.47*s,y+.85*s,z-1.03*s,.5*s,.6*s,.14*s)

def cream(x,y,z,s=1,c="milk"):
    if s<.85:
        box(c,x,y,z,3.17*s,1.28*s,3.17*s)
        box(c,x-.11*s,y+1.28*s,z,1.64*s,.91*s,1.63*s)
        return
    disk(c,y,.62*s,3.4*s,x,z)
    disk(c,y+.62*s,.71*s,2.66*s,x+.23*s,z+.09*s)
    box(c,x-.11*s,y+1.33*s,z,1.61*s,.63*s,1.91*s)
    box(c,x-.42*s,y+1.96*s,z,.86*s,.46*s,1.01*s)

def strip(x,y,z,c="rose"):
    for n in range(5):
        box(c if n%2==0 else "milk",x+n*.35,y+n*1.0,z,.87,1,.85)

def mark(kind,x,y,z,s,color,flat=False):
    pattern={"heart":[".#.#.","#####","#####",".###.","..#.."],
             "star":["...#...","..###..","#######",".#####.","..###..",".##.##.",".#...#."],
             "spark":["..#..","..#..","#####","..#..","..#.."],
             "moon":[".##..","##...","##...","##..#",".###."],
             "leaf":["..###",".####","####.","###..","#...."]}[kind]
    if kind=="star":s*=5/7
    mid=(len(pattern)-1)/2
    for i,row in enumerate(pattern):
        k=0
        while k<len(row):
            if row[k]!="#":k+=1;continue
            j=k
            while k<len(row) and row[k]=="#":k+=1
            xx=x+(mid+.5-(j+k)/2)*s
            if flat:box(color,xx,y,z+(mid-i)*s,(k-j)*s,.2,s)
            else:box(color,xx,y+(2*mid-i)*s,z,(k-j)*s,s,.19)

def save(key):
    assert 0<len(BLOCKS)<130
    model=dict(textures=dict(paint=ATLAS,particle="#paint"),display=DISPLAY,elements=BLOCKS)
    write(A/f"models/item/tableware/{key}.json",model)
    BLOCKS.clear()
    return {"type":"minecraft:model","model":"pastelpetal:item/tableware/"+key}
def drink(layer,key):
    if layer==0:
        low,high=dict(berry=("rose","sorbet"),matcha=("matcha","pistachio"),
            mocha=("mocha","latte"),honey=("gold","lemon"),orchard=("coral","peach"),
            twilight=("grape","lilac"))[key]
        disk("rim",0,.4,6.6)
        disk("dew",.4,.4,7.1)
        disk(low,.8,2.2,7.45)
        disk(low,3,3.95,8.35)
        disk(high,6.95,1.8,8.85)
        box("milk",10.3,6.95,3.55,.52,1.3,.13)
        box("cloud",10.3,8.34,3.55,.52,.32,.13)
    if layer==1:
        c=dict(milk="milk",coffee="mocha",tea="honey",soda="aqua")[key]
        disk(c,8.75,1.3,8.85)
        disk("sky",10.05,.55,9.35)
        disk(c,10.6,.2,8.22)
        if key=="soda":
            for i in range(4):box("sky",6+i,10.8,6+(i%2)*4,.87,.3,.87)
        if key=="coffee":
            mark("heart",8,10.8,8,.87,"cream",True)
        if key=="tea":box("lemon",5.4,10.8,8,1.15,.27,3.3)
    if layer==2:
        if key=="plain":strip(9,10.76,8)
        if key=="cream":
            cream(8,10.8,8,1.97)
            dot("rose",7,12.56,5.9,.5)
        if key=="fruit":
            for x,z in [(6.4,8),(9.3,7),(8.4,9.5)]:berry(x,10.8,z,1.12)
        if key=="starlight":
            mark("star",8,10.81,8,1.02,"buttercup")
            for x,z in [(5.8,6),(10.2,9.8),(7.1,10.7)]:dot("lemon",x,10.8,z,.91)
        if key=="pearls":
            strip(9,10.76,7.45,"plum")
            for x,y in [(6.2,1.32),(7.7,2.34),(9.5,1.38),(10.2,2.49)]:
                box("pearl",x,y-.5,4.23,.94,.94,.28)
            for side in (-1,1):
                for i in range(3):box("pearl",8+side*3.77,1.09+i%2,6.62+i*1.43,.28,.86,.9)
    if layer==3:
        if key=="glass":
            mark("heart",8,3.85,3.8,.58,"milk")
            box("softpink",6,3.74,3.8,.37,2.53,.16)
        if key=="leaf":
            disk("pistachio",3.18,3.51,8.6)
            mark("leaf",8,3.53,3.66,.57,"china")
            handle("pistachio",13.15,3.37)
        if key=="moon":
            disk("plum",3.22,3.53,8.57)
            mark("moon",8,3.68,3.67,.53,"butter")
            for x in (5.88,10.11):box("milk",x,5.64,3.67,.5,.54,.17)
        if key=="picnic":
            disk("cloud",3.27,3.39,8.53)
            for i in range(5):
                for j in range(3):
                    box("rose" if (i+j)%2 else "sorbet",5.84+i*1.08,3.32+j*1.09,3.715,1.08,1.09,.13)
            mark("heart",8,3.84,3.59,.46,"milk")

def iced(layer,key):
    if layer==0:
        c=dict(vanilla="pale",cocoa="cocoa",velvet="velvet",matcha="matcha")[key]
        plate()
        disk("crust",1.33,.55,11.55)
        disk(c,1.88,2.25,11.7)
        disk("china",4.13,.73,11.86)
        disk(c,4.86,2.25,11.7)
        for x,y in [(6.2,2.6),(10,2.45),(9.7,5.5),(5.1,6.2),(6,5.76)]:
            box("glaze",x,y,2.13,.43,.4,.14)
    if layer==1:
        c=dict(cream="milk",berry="sorbet",chocolate="fudge",violet="lilac",lemon="butter")[key]
        disk(c,7.11,.99,12.13)
        for i in range(5):
            h=(1,.55,1.86,.7,1.18)[i]
            for z in (2.05,13.95):
                box(c,5.1+1.46*i,7.11-h,z,1.45,h,.27)
        for x in (2.05,13.95):
            for z,h in [(5,1.45),(7,1),(9,1.77),(11,.73)]:
                box(c,x,7.11-h,z,.27,h,1.99)
    if layer==2:
        for i,(x,z) in enumerate([(5.3,5),(8,4.5),(10.7,5),(4.05,8),(11.95,8),(5.3,11),(8,11.5),(10.7,11)]):
            if key=="swirl" or i in (1,4,6):cream(x,8.1,z,.74)
            elif key=="fruit":berry(x,8.1,z,.91)
            elif key=="cherries":
                dot("cherry",x,8.1,z,1.55)
                box("forest",x,9.65,z,.32,1.08,.32)
            elif key=="petals":
                for a,b in [(0,1),(1,0),(0,-1),(-1,0)]:box("blush",x+a*.84,8.1,z+b*.84,.84,.56,.84)
                dot("gold",x,8.1,z,.84)
    if layer==3:
        if key=="heart":mark(key,8,8.1,8,1,"rose")
        if key=="stars":
            mark("star",7.74,8.1,8,1.05,"gold",True)
            mark("spark",8,8.3,8,.65,"lemon")
        if key=="candles":
            for i,c in enumerate(["rose","mint","skyblue"]):
                x=5.87+2.13*i
                h=4.35 if i==1 else 3
                box(c,x,8.1,8,1,h,1)
                box("honey",x,8.1+h,8,.79,1.11,.79)
                box("lemon",x,9.21+h,8,.54,.74,.5)
        if key=="flags":
            for x in (4.3,11.7):box("latte",x,8.1,8,.45,6.9,.45)
            box("gold",8,14.11,8,7.5,.34,.37)
            for i,c in enumerate(["jade","sorbet","lilac"]):
                box(c,5.99+2*i,12.58,8,1.57,1.53,.35)
                box(c,5.99+2*i,11.84,8,.84,.74,.35)
def classic(key):
    if key=="boba_tea":
        disk("rim",0,.42,7)
        disk("caramel",.42,3.18,7.4)
        disk("sorbet",3.6,5.4,8.36)
        disk("blush",9,1,8.96)
        disk("cream",10,.6,9.46)
        disk("milk",10.6,.3,8.7)
        mark("heart",8,4.3,3.78,.74,"gold")
        for i in range(3):
            for j in range(2):
                for sign in (-1,1):
                    box("pearl",6.3+1.67*i+.24*j,.69+1.54*j,8+sign*3.68,1.28,1.28,.28)
                    box("pearl",8+sign*3.68,.61+1.51*j,6.4+1.62*i, .3,1.21,1.21)
        cream(7.75,10.9,8.4,1.6)
        berry(10,10.9,6.2,1.11)
        strip(10.37,10.9,9.38)
    elif key=="matcha_latte":
        plate(13)
        disk("china",1.33,1.1,6.32)
        disk("china",2.43,6.1,9.21)
        disk("milk",8.53,.78,9.46)
        disk("matcha",9.31,.23,8.2)
        handle("china",13.19,3.15)
        cream(8,9.54,8,1.8)
        for i in range(4):box("leaf",6+i,9.54,5.75,.59,.35,.49)
        for x,y in ((10.8,8.2),(12.8,8.2),(11.8,7.2),(11.8,9.2)):dot("sorbet",x,y,4.88,1)
        dot("lemon",11.8,8.2,4.88,1)
    elif key=="star_cookie":
        plate()
        for y,h,c in [(1.33,1.91,"toast"),(3.24,.7,"sorbet")]:
            size=2.48 if y<3 else 2.13
            for i,row in enumerate(["..#..",".###.","#####",".###.",".#.#."]):
                for j,ch in enumerate(row):
                    if ch=="#":box(c,8+size*(2-j),y,8+size*(i-2),size,h,size)
        for x in (6.2,9.8):box("ink",x,3.94,7,.68,.2,1)
        box("ink",8,3.94,8,.9,.15,.45)
        for x,z,c in [(8,4,"milk"),(4,8,"lemon"),(12,8,"cream"),(10.36,12,"mint"),(6,12,"china")]:
            box(c,x,3.94,z,.87,.16,.45)
    elif key=="strawberry_cake":
        plate()
        for n in range(2):
            t=1.33+n*4.61
            w=12-3.55*n
            disk("dough",t,1.41,w)
            disk("candy",t+1.41,.69,w+.25)
            disk("pale",t+2.1,1.61,w)
            disk("milk",t+3.71,.9,w+.42)
            for sign in (-1,1):
                for dx in (-2,0,2):
                    cream(8+dx,t+4.61,8+sign*(w/2-.65),.63,"blush")
                for dz in (-1.47,1.47):
                    cream(8+sign*(w/2-.6),t+4.61,8+dz,.53)
        for dx,dz in [(0,0),(-2,-1.45),(2,-1.4),(0,2.21)]:
            berry(8+dx,10.55,8+dz,1.12)
    elif key=="macaron_box":
        box("cloud",8,0,8,14,3.62,9)
        for x in (5,11):
            box("sorbet",x,0,3.44,1.5,3.62,.32)
        box("peach",8,3.62,8,14.45,.59,9.45)
        box("cloud",8,4.21,12.35,14,5.91,.95)
        box("blush",8,5.1,11.79,12,4.07,.25)
        mark("heart",8,5.51,11.63,.64,"rose")
        for n,c in enumerate(["sorbet","lilac","mint","apricot","candy"]):
            x=2.84+n*2.58
            for sign in (-1,1):box(c,x+.69*sign,4.21,7.8,.89,3.55,5.52)
            box("milk",x,4.21,7.8,.49,3.14,5.17)
    elif key=="strawberry":
        for y,height,w,c in [(0,1.9,4,"ruby"),(1.9,3.12,7,"red"),(5.02,4.21,9,"red"),(9.23,2.05,7,"watermelon")]:
            disk(c,y,height,w)
            for i in range(3):
                x=8+(i-1)*w*.23
                box("lemon",x,y+height*.32,8-w/2-.05,.49,.67,.17)
                box("cream",8-w/2-.04,y+height*.48,x,.16,.67,.49)
        box("leaf",8,11.28,8,10,.89,3.43)
        box("lime",8,11.36,8,3.18,.98,9.91)
        box("leaf",8,12.34,8,1.35,2.23,1.3)
    elif key=="bakery_box":
        box("apricot",8,0,8,12,6.5,12)
        box("cloud",8,6.5,8,12.61,2.1,12.61)
        box("rose",8,0,8,2.21,8.73,12.77)
        box("rose",8,8.6,8,12.82,.2,2.09)
        mark("heart",11,1.82,1.94,.56,"rose")
        for n in (-1,1):
            disk("candy",8.8,2.17,4.37,8+n*2.64,8,3.63)
            box("rose",8+n*2.64,10.97,8,2.29,.35,1.8)
        box("red",8,8.81,8,2.1,2.02,2.6)
    else:raise KeyError(key)
def pastry(key):
    plate()
    if key=="butter_croissant":
        for i in range(-3,4):
            k=abs(i)
            h=6.1-k*1.28
            box("toast",8+i*1.71,1.33,9.6-k*k*.42,1.71,h,6.8-k,"dough")
            box("gold",8+i*1.71,1.33+h,9.65-k*k*.42,1.09,.38,5.34-k)
        for x in (2.87,13.13):box("dough",x,1.33,3.16,1.39,1.49,1.87)
    elif key in ("cinnamon_swirl","sakura_roll"):
        rose=key=="sakura_roll"
        disk("blush" if rose else "dough",1.33,4.5,11)
        disk("candy" if rose else "toast",5.83,.61,9.58)
        for x,z,dx,dz in [(8,4,6,1),(4,7.5,1,7),(7.5,12,7,1),(12,9.5,1,5),
                            (9.5,7,4,1),(7,8.5,1,2),(8.5,9,2,1)]:
            box("milk" if rose else "cream",x,6.44,z,dx,.42,dz)
        if rose:berry(5.54,6.44,5.65,1.16)
    elif key in ("berry_waffle","honey_toast"):
        waffle=key=="berry_waffle"
        box("crust",8,1.33,8,10.8,3.15,10.8,"dough")
        box("oat",8,4.48,8,9.72,.61,9.72)
        if waffle:
            for a in range(5):
                box("gold",4+2*a,5.09,8,.59,.46,8.61)
                box("gold",8,5.09,4+2*a,8.61,.5,.59)
            cream(8,5.59,7.1,1.63)
            for x,z in [(5.5,6.92),(10.65,8),(7,10.5)]:berry(x,5.59,z)
        else:
            box("honey",8,5.09,8,8.1,.51,7.21)
            box("butter",8,5.6,8,4,1.84,4)
            for x in (6,9):
                box("honey",x,4.54,4.22,1.53,.94,3.81)
                box("honey",x,3.33,2.54,1.53,1.22,.31)
    elif key in ("peach_mochi","marble_bun","pumpkin_bun"):
        c={"peach_mochi":"sorbet","marble_bun":"oat","pumpkin_bun":"honey"}[key]
        disk(c,1.33,1.72,8.62)
        disk(c,3.05,3.34,10.23)
        disk(c,6.39,1.56,8.6)
        disk(c,7.95,.95,5.9)
        if key=="pumpkin_bun":
            for x in (4.92,6.95,9.05,11.08):
                for z in (2.85,13.15):box("toast",x,3.07,z,.51,3.3,.29)
            box("forest",8,8.9,8,1.9,2.7,1.54)
            mark("leaf",9.24,8.9,8,.92,"lime",True)
        if key=="peach_mochi":berry(8,8.9,8,1.2)
        if key=="marble_bun":
            mark("heart",8,8.91,8,1.02,"milk",True)
            for n in (-1,1):
                box("mocha",8+n*2,3.43,2.83,1.03,1.69,.25)
            box("milk",8,3.2,2.79,1.59,.89,.41)
    elif key in ("star_parfait","sunshine_sundae"):
        star=key=="star_parfait"
        disk("rim",1.33,.68,5.4)
        disk("sky",2.01,2.1,2.2)
        disk("dew",4.11,2.24,5.8)
        disk("sorbet" if star else "apricot",6.35,2.75,8.59)
        disk("sky",9.10,.56,10.86)
        disk("lilac" if star else "pale",9.66,1.52,8.8)
        cream(7,11.18,8.14,1.81)
        berry(10.47,11.18,6.9,1.05)
        if star:mark("star",7,12,5.44,.73,"lemon")
    elif key=="rose_cupcake":
        disk("candy",1.33,4.73,8.55)
        for x in (5.55,7.16,8.88,10.49):
            for sign in (-1,1):box("rose",x,1.35,8+sign*4.23,.73,4.66,.32)
        disk("cloud",6.06,1.91,11)
        disk("blush",7.97,1.85,7.75)
        cream(8,9.82,8,1.64)
        berry(10.76,9.82,7.3,1.05)
    elif key in ("cookie_sandwich","midnight_macaron"):
        night=key=="midnight_macaron"
        c="grape" if night else "oat"
        disk(c,1.33,1.63,10.5)
        disk("milk",2.96,2.31,10.1)
        disk(c,5.27,1.54,10.8)
        disk("violet" if night else "dough",6.81,.98,9.45)
        if night:
            mark("moon",8,7.79,8,1,"butter",True)
            for x,z in [(5.3,8.2),(6.11,6.24),(11.44,7.61)]:dot("milk",x,7.8,z,.74)
        else:
            for x,z in [(5.2,6.2),(9.2,5.2),(9.3,8.4),(6.4,10.5),(11,9.7)]:box("fudge",x,7.79,z,1.27,.36,1.37)
    elif key in ("berry_cheesecake","beehive_tart"):
        jam=key=="berry_cheesecake"
        disk("toast",1.33,1.52,11.77)
        disk("cloud" if jam else "pale",2.85,4.14,11.77)
        disk("plum" if jam else "honey",6.99,.92,11.89)
        for x in (4.48,8,11.52):cream(x,7.91,8,1.04,"sorbet" if jam else "dough")
        if jam:berry(8,10.42,8,1.1)
        else:box("butter",8,7.91,5.26,3.75,1.54,2.05)
    elif key=="dango":
        box("brown",8,2.11,8,14.74,.69,.68)
        for x,c in [(4.76,"pistachio"),(8.65,"milk"),(12.5,"sorbet")]:
            disk(c,1.33,3.51,3.68,x,8)
            disk(c,4.84,.61,2.57,x,8)
    elif key=="garden_sandwich":
        y=1.33
        for c,h,w in [("toast",1.32,10.77),("cream",.55,10.77),("leaf",.8,11.52),("red",.88,10.3),
                      ("lemon",.67,11.14),("jade",.67,10.5),("cream",.52,10.67),("dough",1.61,10.73)]:
            box(c,8,y,8,w,h,w)
            y+=h
        for x,z in [(5,8),(8.5,11),(11,7),(8,6)]:box("cream",x,y,z,.91,.19,.54)
    elif key=="tide_cookie":
        disk("oat",1.33,1.84,10.6)
        disk("tide",3.17,.96,10.2)
        mark("spark",8,4.13,8,1.14,"milk",True)
        for x,z in [(5,7.6),(6,11),(10.5,6.23)]:dot("sky",x,4.13,z,.94)
    elif key=="lantern_mooncake":
        disk("brown",1.33,1.09,11)
        disk("dough",2.42,4.12,10.61)
        disk("toast",6.54,1.02,11.04)
        mark("moon",8,7.56,8,1.45,"butter",True)
        for x in range(5,12,2):
            for z in (2.63,13.37):box("gold",x,2.42,z,.65,4.12,.76)
    elif key=="snowflake_cocoa":
        disk("velvet",1.33,7.32,9)
        disk("milk",8.65,.73,9.4)
        disk("fudge",9.38,.28,8.59)
        for x,z in [(6.5,6.5),(9.1,9.6),(9.45,6.69)]:box("china",x,9.66,z,1.94,1.23,1.76)
        mark("spark",8,2.78,3.49,.88,"milk")
        handle("red",13.27,2.72)
    else:raise KeyError(key)

def perfume(i):
    essence,n=divmod(i,4)
    c="essence"+str(essence)
    w=[10,7,11,9][n]
    disk("rim",0,.66,w-2)
    disk("dew",.66,.74,w-1)
    disk(c,1.4,6.34,w,depth=6.49)
    disk("sky",7.74,1.41,w-.61,depth=6.12)
    disk("dew",9.15,1.45,4)
    disk("gold",10.6,1.6,4.39)
    box("cream",8,2.94,4.69,4.03,3.21,.25)
    mark("heart",8,3.36,4.53,.46,c)
    box("china",8+w*.27,5.32,4.74,.42,1.86,.22)
    for sign in (-1,1):box(c,8+sign*2.45,9.89,8,2.09,1.8,1.61)
    if n==0:disk("gold",12.2,1.97,6)
    elif n==1:
        for sign in (-1,1):box("jade",8+sign*1.91,12.2,8,3.82,2.62,2.56)
        box("gold",8,12.2,8,1.65,1.94,2.81)
    elif n==2:mark("heart",8,12.2,8,.75,"rose")
    elif n==3:
        disk("skyblue",12.2,2.93,4.5)
        box("gold",11.54,11.18,8,4,.54,.76)
        box("rose",13.55,9.73,8,2.75,2.75,2.75)

def current(key):
    model=json.loads((A/f"items/{key}.json").read_text(encoding="utf8"))["model"]
    if model.get("property")==PROFILE:
        assert model["cases"][0]["when"]==INVENTORY
        model=model["cases"][0]["model"]
    return model

def item(key,gui,world):
    outer=dict(type="minecraft:select",property=PROFILE,cases=[dict(when=INVENTORY,model=gui)],fallback=world)
    write(A/f"items/{key}.json",dict(model=outer))

def models():
    import drink_models
    swatches()
    menu=json.loads((ROOT/"pastelpetal/cookbook.json").read_text(encoding="utf8"))
    for entry in menu:
        key=entry["id"]
        pastry(key)
        item(key,current(key),save(key))
    for key in ("boba_tea","strawberry_cake","star_cookie","strawberry","matcha_latte","macaron_box","bakery_box"):
        classic(key)
        item(key,current(key),save(key))
    for key in ["house_drink","iced_cake","perfume"]:
        icons=current(key)
        if key=="house_drink":drink_models.legacy(icons)
        world=deepcopy(icons)
        for layer in world.get("models",[world]):
            index=layer.get("index",0)
            for option in layer["cases"]:
                v=option["when"]
                if key=="perfume":perfume(int(v))
                else:(drink if key=="house_drink" else iced)(index,v)
                option["model"]=save(f"{key}_{index}_{v}")
            layer["fallback"]=layer["cases"][0]["model"]
        item(key,icons,world)
    drink_models.render()
    print(len(list((A/"models/item/tableware").glob("*.json"))),"tableware models")

if __name__=="__main__":
    models()
