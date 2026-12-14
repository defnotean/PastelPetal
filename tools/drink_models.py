"""Bake transparent syrup layers, glass decals and tintable tabletop miniatures.

Run after tableware.py. Existing four-property drinks remain the fallback in both
display contexts. Each new item stores five RGB tints, so thousands of variants
share just nine small liquid models instead of a texture for every combination.
"""
from __future__ import annotations
import json
import math
from copy import deepcopy
from PIL import Image,ImageDraw
from workshop import A,write

ART=A/"textures/item/mixing"
MODELS=A/"models/item/mixing"
PREFIX="pastelpetal:item/mixing/"
CUPS=("glass","leaf","moon","picnic")
SHAPES=[v+str(n) for v in ("layer","swirl","shake") for n in range(1,4)]
DYES=(0xeb547b,0x7bb751,0xed9451,0xfff1da,0xac4950)
FACES=("north","south","east","west","up","down")
INK="#593344"
WHITE="#fffaf3"
GOLD="#ffcc5c"
SHADE="#9a6369"


def tinted(key,indices):
    tints=[dict(type="minecraft:custom_model_data",index=i,default=DYES[i]) if i>=0
           else dict(type="minecraft:constant",value=0xffffff) for i in indices]
    return dict(type="minecraft:model",model=PREFIX+key,tints=tints)


def sprite(key,pieces):
    textures={}
    indices=[]
    for tone,image in pieces:
        if not image.getbbox():
            continue
        label=f"{key}_{len(indices)}"
        image.save(ART/(label+".png"))
        textures[f"layer{len(indices)}"]=PREFIX+label
        indices.append(tone)
    assert 1<=len(indices)<=5
    write(MODELS/(key+".json"),dict(parent="minecraft:item/generated",textures=textures))
    return tinted(key,indices)


def liquid(key):
    n=int(key[-1])
    method=key[:-1]
    # A tapered glass behind the shared rim, base and toppings.
    masks={i:Image.new("RGBA",(32,32)) for i in (0,1,2,-1)}
    d=ImageDraw.Draw(masks[-1])
    d.polygon([5,9,26,9,23,27,21,29,10,29,8,27],INK)
    d.line([10,28,21,28],"#96b8c6")
    d.line([11,27,20,27],"#dcfff8")
    for y in range(10,27):
        inset=7+(y-10)//6+(1 if y==26 else 0)
        for x in range(inset,32-inset):
            w=1 if x in (inset,31-inset) else 0
            light=251-max(0,y-13)*3-26*w
            white=17 if 10<=x<=12 else 0
            shade=min(255,light+white)
            if method=="layer":
                edge=27-n*3.5-round(((x-15.5)/8)**2*1.9)
                tone=1 if y<edge else 0
                if y==math.floor(edge):
                    d.point((x,y),"#ffe3c2")
                    continue
            elif method=="swirl":
                # Three curved bands with the relative thickness of the two ingredients.
                wave=math.sin(.32*x+.13*y)*1.8
                k=(y+wave)%8
                tone=0 if k<2*n else 1
                if min(abs(k-2*n),abs(k-8))<.75:tone=2
            else:
                tone=2
                if (x,y) in [(9,14),(16,13),(20,14),(15,16),(22,16),(14,20),(12,23),(18,24),(21,20)]:
                    d.point((x,y),WHITE)
                    continue
            masks[tone].putpixel((x,y),(shade,shade,shade,255))
            d.point((x,y),(0,0,0,0))
    if method=="shake":
        for i in range(5):
            d.ellipse((7+i*3,11,11+i*3,14+(i+n)%2),WHITE)
    d.line([8,12,9,18],WHITE,1)
    d.line([10,19,10,20],"#ffe3db")
    d.line([23,13,22,18],"#ffecce")
    d.point((11,23),WHITE)
    return sprite(key,list(masks.items()))


def decal(key):
    # A small badge rather than a solid sleeve so both colors stay visible.
    img=Image.new("RGBA",(32,32))
    d=ImageDraw.Draw(img)
    x=16
    if key=="glass":
        d.line([7,14,7,17],WHITE)
        d.line([23,20,23,22],"#a3fffd")
        for j,row in enumerate([".##.##.","#######","#######",".#####.","..###..","...#..."]):
            for i,c in enumerate(row):
                if c=="#":d.point((x+i-3,16+j),WHITE)
        d.point((x-2,17),"#ffc6cb")
    elif key=="leaf":
        d.line([25,13,29,13,29,20,24,20],INK,3)
        d.line([25,13,29,13,29,20,24,20],GOLD)
        d.polygon([12,18,14,16,19,16,19,20,17,22,13,22],"#365837")
        d.polygon([13,18,15,17,19,16,18,19,16,21,13,21],"#aecd67")
        d.line([12,22,17,17],WHITE)
    elif key=="moon":
        d.line([10,26,21,26],"#b5a0e8")
        d.arc((12,15,19,22),52,294,"#623f87",3)
        d.arc((12,15,19,21),42,304,"#ffe384",2)
        d.line([19,16,19,18],WHITE)
        d.line([18,17,20,17],WHITE)
    else:
        d.rectangle((8,16,23,19),WHITE)
        for i in range(8):
            y=16+(i%2)*2
            d.rectangle((8+2*i,y,9+2*i,y+1),"#f5728a")
        d.rectangle((14,16,17,19),GOLD)
    return sprite("cup_"+key,[(-1,img)])


def syrup_ribbon(n):
    """Cutout decal. Sample the same height across all facets of the tapered drink."""
    surf=Image.new("RGBA",(64,64))
    for x in range(64):
        for y in range(64):
            u=x/64
            # A continuous curve between the edges and just over two turns of the spoon.
            phase=(y/64*2.4+.25*math.sin(2*math.pi*u+.55*y/64)+.1*u+.08)%1
            if phase>=n/4:continue
            v=255 if phase<.055 else 207 if phase>n/4-.05 else 236
            if x in (12,13,14):v=min(255,v+14)
            surf.putpixel((x,y),(v,v,v,255))
    surf.save(ART/f"ribbon{n}.png")


def voxel(key,display):
    elements=[]
    textures=dict(paint=PREFIX+"glaze",particle="#paint")
    def box(index,x,y,z,w,h,depth,light=False):
        faces={f:dict(texture="#paint",uv=[.5,.5,15.5,15.5],tintindex=3 if light and f=="up" else index)
               for f in FACES}
        lo=[round(v,4) for v in (x-w/2,y,z-depth/2)]
        hi=[round(v,4) for v in (x+w/2,y+h,z+depth/2)]
        assert all(0<=a<b<=16 for a,b in zip(lo,hi))
        elements.append({"from":lo,"to":hi,"faces":faces})
    def disk(index,y,h,size,light=False):
        edge=.18*size
        box(index,8,y,8,size-2*edge,h,size,light)
        for sign in (-1,1):
            box(index,8+sign*(size-edge)/2,y,8,edge,h,size-2*edge,light)
    def wrap(size):
        # Reuse the three blocks of a rounded disk. Decals only cover vertical outer faces.
        for slab in elements[-3:]:
            lo,hi=slab["from"],slab["to"]
            x0,y0,z0=lo
            x1,y1,z1=hi
            u0,u1=(x0-8)/size+.5,(x1-8)/size+.5
            w0,w1=(z0-8)/size+.5,(z1-8)/size+.5
            v0,v1=(8.75-y1)/7.52,(8.75-y0)/7.52
            faces={}
            uv={"north":(1-u1,1-u0),"south":(u0,u1)}
            if w1<.99:uv["west" if u0<.01 else "east"]=(w0,w1)
            for side,(a,b) in uv.items():
                coords=[round(.12+15.76*v,4) for v in (a,v0,b,v1)]
                faces[side]=dict(texture="#ribbon",uv=coords,tintindex=0)
            decal={"from":[round(x0-.015,4),y0,round(z0-.015,4)],
                   "to":[round(x1+.015,4),y1,round(z1+.015,4)],"faces":faces}
            elements.append(decal)
    def pattern(mark,color,x,y,z,scale):
        for row,line in enumerate(mark):
            for col,c in enumerate(line):
                if c=="#":box(color,x+scale*(col-(len(line)-1)/2),y+(len(mark)-row-1)*scale,z,scale,scale,.21)
    if key.startswith("cup_"):
        if key=="cup_glass":
            pattern([".#.#.","#####","#####",".###.","..#.."],5,8,3.85,3.76,.55)
            box(5,6,3.7,3.78,.36,2.42,.15)
        elif key=="cup_leaf":
            box(7,8,3.74,3.77,3.05,3.08,.16)
            pattern(["..###",".####",".###.","###..","#...."],5,8,3.9,3.60,.52)
            for y in (3.5,7.64):box(6,13,y,8,2.7,.82,1.04)
            box(6,14.27,4.32,8,.82,3.32,1.04)
        elif key=="cup_moon":
            pattern([".##..","##...","##...","##..#",".###."],6,8,3.85,3.76,.56)
            pattern([".#.","###",".#."],5,9,5.32,3.77,.4)
        else:
            for side in (0,1):
                for row in range(2):
                    for col in range(8):
                        box(5+(row+col)%2*3,6.04+col*.56,4.42+row*.56,3.76+8.48*side,.56,.56,.18)
        if key!="cup_picnic":
            for element in elements[:]:
                if element["to"][2]>4:continue
                mirror=deepcopy(element)
                for axis in (0,2):
                    mirror["from"][axis]=round(16-element["to"][axis],4)
                    mirror["to"][axis]=round(16-element["from"][axis],4)
                elements.append(mirror)
    else:
        n=int(key[-1])
        method=key[:-1]
        disk(9,0,.4,6.6)
        disk(5,.4,.4,7.1)
        # Avoid hidden faces directly against the decoration or an adjacent ring.
        disk(4,.8,.43,7.45)
        if method=="layer":
            for i in range(4):
                y=(1.23,3,4.98,6.95)[i]
                top=(3,4.98,6.95,8.75)[i]
                size=(7.45,8.35,8.35,8.85)[i]
                gap=.13 if i+1==n else 0
                disk(0 if i<n else 1,y,top-y-gap,size)
                if gap:disk(3,top-gap,gap,size)
        if method=="swirl":
            textures["ribbon"]=PREFIX+"ribbon"+str(n)
            for j in range(3):
                y=(1.23,3,6.95)[j]
                size=(7.45,8.35,8.85)[j]
                disk(1,y,(3,6.95,8.75)[j]-y,size)
                wrap(size)
        if method=="shake":
            disk(2,1.23,1.77,7.45)
            disk(2,3,3.95,8.35)
            disk(2,6.95,1.13,8.85)
            disk(3,8.08,.67,8.85)
            for i in range(6):
                box(5,5.87+i*.85,7.64+(i+n)%3*.15,3.56,.8,.57,.16)
                box(3,6.19+i*.7,3.51+(i+n)%3*1.15,12.18,.25,.25,.12)
        box(5,10.26,6.95,3.55,.48,1.27,.13)
        box(3,10.26,8.24,3.55,.48,.3,.13)
    name="table_"+key
    write(MODELS/(name+".json"),dict(textures=textures,
        display=display,elements=elements))
    result=tinted(name,range(5))
    for col in (0xfffdf8,0xffcd56,0xadcf68,0xe85373,0xa8c9d4):
        result["tints"].append(dict(type="minecraft:constant",value=col))
    return result

def select(index,cases,fallback):
    return dict(type="minecraft:select",property="minecraft:custom_model_data",
                index=index,cases=cases,fallback=fallback)


def legacy(composite):
    """Unwrap our two selectors before rebuilding tableware or re-running this generator."""
    for i,layer in enumerate(composite["models"]):
        if layer.get("index")==5:composite["models"][i]=layer["fallback"]
    return composite


def render():
    ART.mkdir(exist_ok=True,parents=True)
    for n in range(1,4):syrup_ribbon(n)
    tex=Image.new("RGB",(16,16))
    for x in range(16):
        for y in range(16):
            v=250-(12 if x<3 or x>12 else 0)-(20 if y>12 else 0)-(x+7*y)%3
            tex.putpixel((x,y),(v,v,v))
    tex.save(ART/"glaze.png")
    doc=json.loads((A/"items/house_drink.json").read_text(encoding="utf8"))
    root=doc["model"]
    for i,group in enumerate([root["cases"][0]["model"],root["fallback"]]):
        layers=legacy(group)["models"]
        assert [l.get("index",0) for l in layers]==[0,1,3,2]
        if i:
            source=A/"models/item/tableware/house_drink_0_berry.json"
            display=json.loads(source.read_text(encoding="utf8"))["display"]
        liquid_cases=[dict(when=k,model=voxel(k,display) if i else liquid(k)) for k in SHAPES]
        layers[0]=select(5,liquid_cases,layers[0])
        cups=[dict(when=c,model=voxel("cup_"+c,display) if i else decal(c)) for c in CUPS]
        detailed=select(3,cups,cups[0]["model"])
        layers[2]=select(5,[dict(when=SHAPES,model=detailed)],layers[2])
    write(A/"items/house_drink.json",doc)


if __name__=="__main__":
    render()
    print("Baked",len(SHAPES),"drink finishes and",len(CUPS),"glass badges per display context")
