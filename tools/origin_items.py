"""Original Petalborn icons, in-hand desserts and luminous collectable models."""
from __future__ import annotations
import json
from petalborn_art import Art, INK, IVORY, CREAM, GOLD, CHEEK, MINT
from workshop import A,D,write
from tableware import BLOCKS, DISPLAY, box, disk, dot, plate, cream, berry, mark, strip, swatches, save, item

FOODS = ("humming_pearl","river_shell","glow_morel","cloud_meringue","moon_soda","starlace_parfait",
         "winking_bun","meadow_tonic","sunleaf_tea")
BLOCKS_IDS = ("amethyst_bell","jade_fern","tideglass_spire","apricot_prism","hearth_knot","moonpool_lily")
PINK="ff8bb4"
ROSE="ce4768"
PEACH="ffc290"
GRAPE="8251aa"
LILAC="c597ed"
BLUE="48689c"
TEAL="267679"
POOL="65d5db"
SAGE="54af7c"
TOAST="bf6536"


def icon(key):
    a=Art(32,32)
    r,e,p,f=a.rec,a.dot,a.poly,a.stroke
    if key=="humming_pearl":
        for i,(x,y,u,c) in enumerate([(15,17,11,TEAL),(15,16,10,POOL),(16,15,9,LILAC),(15,14,8,PINK),
                                      (15,13,7,"ffddd2"),(13,12,5,IVORY)]):
            e(x,y,u,u,c)
        f(IVORY,[(10,21),(14,23),(19,23),(22,20)])
        a.glint(24,6,CREAM,4)
        a.glint(5,25,CREAM,2)
        e(12,11,2,2,"ffffff")
    elif key=="river_shell":
        for j in range(5):
            x=5+j*5
            y=8+(2-j)**2
            e(x,y,4,4,ROSE)
            e(x,y,3,3,IVORY)
            p(ROSE,(x-4,y),(x+4,y),(15,27))
            p(PEACH,(x-3,y-1),(x+3,y-1),(15,25))
            p(CREAM,(x-2,y-2),(x+1,y-1),(15,24))
        e(15,26,5,2,ROSE)
        e(15,25,4,2,PINK)
        a.glint(21,14,IVORY,3)
    elif key=="glow_morel":
        e(15,22,5,6,PEACH)
        e(14,21,4,6,CREAM)
        e(15,15,9,6,TOAST)
        e(15,11,7,7,TOAST)
        e(15,8,5,6,GOLD)
        e(14,14,7,5,GOLD)
        e(14,9,6,4,"ffdc6f")
        for x,y in [(15,6),(11,10),(18,10),(9,15),(15,15),(21,15)]:
            e(x,y,2,2,TOAST)
            r(x,y,x+1,y+1,CREAM)
        a.glint(23,6,IVORY,3)
        a.glint(6,22,GOLD,2)
    elif key=="cloud_meringue":
        for x,y,w,h in [(15,21,13,6),(14,15,10,5),(15,10,7,4),(18,6,4,3)]:
            e(x,y,w,h,BLUE)
            e(x,y-1,w-1,h-1,"b0edfb")
            e(x-1,y-2,w-2,h-2,IVORY)
        e(10,20,1,2,INK)
        e(19,20,1,2,INK)
        e(7,23,2,1,CHEEK)
        e(22,23,2,1,CHEEK)
        a.glint(22,8,GOLD,4)
    elif key=="starlace_parfait":
        e(16,28,8,1,BLUE)
        r(14,18,18,27,POOL)
        for y,c,w in [(19,BLUE,7),(16,"94dbfb",9),(13,ROSE,10),(10,PEACH,11),(7,LILAC,11)]:
            r(16-w,y,16+w,y+2,c)
            r(16-w,y,17-w,y+2,CREAM)
        for x in (9,16,23):
            e(x,8,4,3,PINK)
            e(x,7,4,3,IVORY)
        e(16,5,5,4,ROSE)
        e(15,4,2,1,PINK)
        a.glint(19,14,GOLD,5)
    elif key=="winking_bun":
        for x in [10,21]:
            e(x,9,4,7,TOAST)
            e(x,9,3,6,PEACH)
            e(x,10,1,4,ROSE)
        e(15,19,13,9,TOAST)
        e(15,18,12,8,PEACH)
        e(15,16,11,6,CREAM)
        e(10,17,1,2,INK)
        f(INK,[(18,18),(21,16),(22,17)],2)
        f(INK,[(13,20),(15,22),(17,20)])
        for x in (7,23):e(x,21,2,1,CHEEK)
        a.glint(15,12,IVORY,2)
    else:
        rim,c,glow=("2e6596","6d9bfa","b4ebff") if key=="moon_soda" else (
            (TEAL,SAGE,MINT) if key=="meadow_tonic" else (TOAST,"ea8c45","ffcb4c"))
        r(11,5,20,14,rim)
        r(12,6,19,14,glow)
        r(10,3,21,7,TOAST)
        r(11,3,20,5,PEACH)
        r(10,7,21,9,GOLD)
        e(15,19,11,10,rim)
        e(15,18,10,9,c)
        e(15,15,8,5,glow)
        r(7,15,8,21,IVORY)
        if key=="moon_soda":
            e(17,19,6,6,CREAM)
            e(19,17,5,5,c)
            a.glint(21,15,IVORY,2)
            a.glint(23,6,CREAM,2)
        elif key=="meadow_tonic":a.flower(16,19,4,IVORY,CREAM,PEACH)
        else:
            p("52723d",(10,24),(14,15),(23,14),(19,22))
            p(MINT,(10,24),(14,15),(23,14))
            a.glint(21,11,CREAM,2)
    a.outline(INK)
    a.im.save(A/f"textures/item/{key}.png")


def food(key):
    if key=="cloud_meringue":
        plate()
        cream(8,1.33,8,3.45,"dew")
        for x in (5.7,10.3):
            box("ink",x,2.5,2.18,.97,1.32,.14)
            box("rose",x+(.98 if x>8 else -.98),2.2,2.18,.81,.43,.14)
        mark("spark",8.8,6.9,4.7,.51,"lemon")
    elif key=="winking_bun":
        plate()
        disk("crust",1.33,.89,9.42)
        disk("dough",2.22,3.47,11.52,top="pale")
        disk("pale",5.69,1.5,9.16,top="cream")
        for x in (5.45,10.55):
            box("dough",x,7.19,8,2.64,5.4,2.3,"pale")
            box("sorbet",x,7.77,6.8,1.26,3.96,.22)
            box("rose",x+(-.63 if x<8 else .63),3,2.2,1.24,.51,.21)
        box("ink",5.6,3.65,2.2,.82,1.47,.18)
        box("ink",10.05,3.85,2.2,1.16,.59,.18)
        box("ink",10.86,4.44,2.2,.74,.57,.18)
        box("jam",8,3.46,2.19,.78,.62,.22)
    elif key=="starlace_parfait":
        disk("rim",0,.6,7)
        disk("sky",.6,2.53,2.8)
        disk("gold",3.13,.49,4.51)
        disk("sky",3.62,1.31,7.72)
        for i,c in enumerate(["blush","velvet","cream","lilac","china"]):
            disk(c,4.93+i*1.1,1.1,8.95+i*.47)
        for x in (5.6,10.4):
            cream(x,10.43,6.23,1.25)
            berry(x,10.43,10.52,1.31)
        cream(8,10.43,8.52,1.69)
        mark("star",8,6.4,2.69,.84,"lemon")
    else:
        low,high,motif={"moon_soda":("ocean","skyblue","moon"),"sunleaf_tea":("honey","peach","leaf"),
                        "meadow_tonic":("forest","mint","heart")}[key]
        disk("rim",0,.48,7.4)
        disk(low,.48,1.5,9.2)
        disk(high,1.98,5.05,10)
        disk("dew",7.03,1.37,8.4)
        disk("sky",8.4,2.25,5)
        disk("gold",10.65,1.28,5.77)
        disk("toast",11.93,1.87,4.36,top="oat")
        box("milk",5.52,4.51,2.98,.48,1.82,.12)
        mark(motif,8,2.97,2.92,.72,"forest" if motif=="leaf" else "milk")
        if key=="moon_soda":strip(10.86,7.65,8.81,"lilac")
        else:
            berry(11.72,8.13,7,.82)
            box("mint",10.55,9.26,7.67,2.2,.56,1.47)

def crystal(i):
    low,mid,high,tip=[
        ("plum","violet","lilac","softpink"),("forest","jade","mint","pistachio"),
        ("ocean","aqua","skyblue","dew"),("honey","peach","lemon","butter")
    ][i]
    disk("grape",0,.57,10.84)
    disk("gold",.57,.4,11.4)
    disk(low,.97,.63,10.43,top=mid)
    for j,(x,z,h,w) in enumerate([
        [(8,8,12,5),(4,9,6,2.62),(11.8,6,7,2.53),(10,12,4,2.1)],
        [(8,9,12,3.22),(4.83,7,9,2.83),(11.24,9,7,3),(8.4,5.47,5,2.53)],
        [(8,8,12,4.45),(4.2,9,7,2.54),(11.77,7,9,2.5),(10,12,3.4,2.3)],
        [(8,8,11.83,5.1),(4.12,6,6,2.44),(12.06,10,6,2.68)]
    ][i]):
        def cut(color,a,b,ratio,shift=0):
            box(color,x+shift,1.6+a*h,z,w*ratio,(b-a)*h,w*ratio)
        cut(low,0,.23,.86)
        cut(mid,.23,.64,1)
        cut(high,.64,.87,.73)
        cut(tip,.87,1,.4)
        box(high,x-w*.29,1.6+h*.27,z-w*.5,w*.21,h*.31,.12)
        if j==0:mark("spark",x+w*.15,1.6+.34*h,z-w*.5-.07,.13*w,tip)
        if i==1:
            for delta in (-1,1):
                box(high,x+delta*w*.63,1.6+h*.59,z,w*.34,h*.17,w*.62)
                box(tip,x+delta*w*.81,1.6+h*.76,z,w*.31,h*.093,w*.49)
        if i==0 and j==0:
            disk("gold",10.6,.52,5.55)
            disk("lemon",11.12,.37,4.82)
    for x,z in ((4,5),(6,12),(12,5)):
        dot(tip,x,1.6,z,.81)


def charm():
    disk("fudge",0,.65,11,depth=5)
    disk("gold",.65,.4,10.5,depth=4.4)
    disk("toast",1.05,.61,10,depth=4.2)
    for s in (-1,1):
        box("oat",8+s*4.38,1.66,8,.81,10.7,1)
        box("jam",8+s*3.72,5.92,8,1.31,3.3,1.22)
        for k in range(3):
            box("velvet",8+s*(k+1),5.37-k*.9,8,.92,1.29,1.4)
            box("rose",8+s*(k+1),8.46+k*.9,8,1.07,1.16,1.47)
            box("forest",8+s*4.07,2+k*1.62,7.44,1.11,1.1,.74)
            box("mint",8+s*4.8,2.7+k*1.62,7.55,1.19,.82,.81)
        dot("jade",8+s*4.73,13.3,8,1.63)
        dot("lemon",8+s*4.73,14.93,8,.94)
        box("gold",8+s*1.71,11.55,8,.7,1.9,.71)
        box("gold",8,10.27,8,.81,1.72,.85)
    box("toast",8,12.4,8,11.55,.96,1.55,"oat")
    box("gold",8,6.13,8,4.71,2.23,1.9)
    box("gold",8,4.88,8,2.24,4.58,1.8)
    for z in (6.96,9.04):mark("heart",8,5.61,z,.64,"cream")
    dot("red",8,3.35,8,1.54)
    dot("honey",8,2.42,8,.93)


def lily():
    disk("forest",0,.48,14,top="jade")
    for s in (-1,1):
        box("mint",8+s*4.2,.48,8,3.45,.18,.77)
        for t in (-1,1):
            box("mint",8+s*2.4,.48,8+t*2.47,1,.21,1.53)
            box("rose",8+s*2.84,.65,8+t*2.84,1.92,1,1.92,"blush")
            box("blush",8+s*3.44,1.65,8+t*3.44,1.49,1,1.49,"softpink")
            box("milk",8+s*3.91,2.65,8+t*3.91,.79,.5,.79)
        for k in range(3):
            c=["candy","blush","milk"][k]
            delta=s*(2.54+k*.66)
            length=3.4-k*.83
            box(c,8+delta,.72+k,8,1.57,1,length)
            box(c,8,.72+k,8+delta,length,1,1.57)
    disk("gold",.48,1.74,3.26)
    disk("lemon",2.22,.96,2.87,top="butter")
    dot("milk",8,3.18,8,1.09)


def main():
    lang=A/"lang/en_us.json"
    labels=json.loads(lang.read_text(encoding="utf-8"))
    labels["key.pastelpetal.gift"]="Petalborn Gift"
    swatches()
    # Placed models can only sample the blocks atlas in 26.4. Give the paints a block sprite too.
    (A/'textures/block/petal_glaze.png').write_bytes((A/'textures/item/tableware.png').read_bytes())
    for i,key in enumerate(FOODS):
        labels["item.pastelpetal."+key]=key.replace("_"," ").title()
        icon(key)
        path="pastelpetal:item/"+key
        write(A/f"models/item/{key}.json",dict(parent="minecraft:item/generated",textures=dict(layer0=path)))
        gui={"type":"minecraft:model","model":path}
        if i>=3:
            food(key)
            item(key,gui,save(key))
        else:write(A/f"items/{key}.json",dict(model=gui))
    for i,key in enumerate(BLOCKS_IDS):
        labels["block.pastelpetal."+key]=key.replace("_"," ").title()
        if i<4:crystal(i)
        elif i==4:charm()
        else:lily()
        path="pastelpetal:block/"+key
        assert 0<len(BLOCKS)<90
        gui=dict(rotation=[30,225,0],translation=[0,2.9 if i==5 else .4,0],scale=[.84]*3)
        model=dict(textures=dict(paint="pastelpetal:block/petal_glaze",particle="#paint"),display={**DISPLAY,"gui":gui},elements=BLOCKS)
        write(A/f"models/block/{key}.json",model)
        BLOCKS.clear()
        variants={"":dict(model=path)}
        if key=="hearth_knot":
            variants={"facing="+face:dict(model=path,y=90*n) for n,face in enumerate(("north","east","south","west"))}
        write(A/f"blockstates/{key}.json",dict(variants=variants))
        icon_model={"type":"minecraft:model","model":path}
        write(A/f"items/{key}.json",dict(model=icon_model))
        entry=dict(type="minecraft:item",name="pastelpetal:"+key)
        pool=dict(condition=dict(type="minecraft:survives_explosion"),entries=[entry],rolls=1)
        write(D/f"loot_table/blocks/{key}.json",dict(type="minecraft:block",pools=[pool],random_sequence="pastelpetal:blocks/"+key))
    write(lang,labels,pretty=True)


if __name__=="__main__":
    main()
