"""Pixel postcards for the fifteen first glasses. Offline, original art, generated with Pillow."""
import math
import random
import counter_art as art
from counter_art import (start,point,rounder,o,r,p,l,star,heart,fruit,branch,bean,flower,pearl,
                         badge,dollop,lerp,straw,INK,WHITE,BROWN,MILK,ROSE,PINK,GOLD,PLUM,
                         CREAM,LEAF,SAGE,BERRY,SKY,MINT,DEW,PEACH,OUT)

# Illustration color scripts for each story. Flavor order follows the sampler.
CARDS={
    "meadow":("ffd193","ace1db","e96483","9fcc66","leaf","fruit","layer",2),
    "truffle":("e98582","ffdda3","db4d77","98492e","glass","cream","swirl",1),
    "sundae":("ffd67d","ffecb1","ffad7b","ffdb9c","picnic","cream","shake",3),
    "picnic":("70bedc","e9f3cf","f55c83","ffa253","picnic","fruit","layer",2),
    "rain":("3e5990","cba9d8","ae58c2","d484c8","moon","pearls","shake",2),
    "fern":("3b7968","b7db86","90c365","9a5943","leaf","pearls","swirl",2),
    "apiary":("86c7bf","fff7c1","81b746","ffc64a","leaf","plain","layer",3),
    "grove":("5ea0a9","ffd991","b0c84b","c5dc71","leaf","fruit","shake",1),
    "wish":("563687","f69b9f","92d25d","965ccd","moon","starlight","swirl",2),
    "book":("8d4246","fcd391","91462c","ffb641","picnic","cream","swirl",3),
    "tart":("ee906a","ffe273","e38150","ffc482","glass","cream","shake",1),
    "dusk":("2b234d","8673ad","9b6042","9570cf","moon","pearls","layer",2),
    "sun":("fe9e61","fff3a9","ffad39","ffcd56","glass","plain","layer",1),
    "firefly":("232459","aa70a2","db739a","efadc1","moon","starlight","shake",2),
    "train":("241d49","d88297","f69653","9872dd","moon","starlight","layer",3),
}


def bread(x,y,spread=True):
    p(INK,x-13,y-6,x+5,y-10,x+18,y+1,x+18,y+5,x-2,y+10,x-13,y+1)
    p("d37a39",x-12,y-5,x+5,y-9,x+17,y+1,x+17,y+4,x-2,y+9,x-12,y)
    p("ffe196",x-12,y-5,x+5,y-9,x+17,y+1,x-2,y+6)
    p(MILK,x-10,y-5,x+4,y-8,x+14,y+1,x-2,y+5)
    if spread:
        p(ROSE,x-8,y-4,x+5,y-7,x+12,y,x-2,y+4)
        l(BERRY,x-7,y-3,x-4,y-2,x-5,y-1,x-3,y+1,x+1,y+1)
        l(PINK,x-2,y-4,x+3,y-5,x+6,y-4)
        r(WHITE,x+6,y-1,x+7,y-1)


def light(x,y):
    r(INK,x-2,y-7,x+2,y-5)
    r(INK,x-4,y-4,x+4,y+4)
    r(GOLD,x-3,y-3,x+3,y+3)
    r("ffeb83",x-2,y-2,x+2,y+2)
    l(INK,x,y-4,x,y+4)
    r("a45e45",x-3,y+4,x+3,y+5)


def moon(x,y):
    o("f29e84",x-12,y-11,x+12,y+13)
    o("fff098",x-11,y-11,x+11,y+11)
    o(CREAM,x-6,y-6,x-3,y-3)
    o("ffcd88",x+3,y+2,x+7,y+6)
    o("ffd482",x-4,y+5,x-2,y+7)


def tree(x,y,h,dark):
    trunk="653b51" if dark else "855746"
    r(trunk,x-2,y-h+9,x+2,y)
    for n in range(3):
        c=("353454","423963","624470")[n] if dark else ("376461","527a55","82ad60")[n]
        z=y-h//4-n*h//6
        width=h//4-n
        p(c,x-width,z,x,z-h//2,x+width,z,x,z-3)


def frog(x,y):
    o("28534e",x-9,y-2,x+9,y+6)
    o(LEAF,x-8,y-1,x+8,y+5)
    o("6e9e55",x-5,y-5,x+5,y+6)
    o("dbe37d",x-4,y,x+4,y+5)
    for dx in (-5,5):
        o("25564e",x+dx-4,y-8,x+dx+4,y)
        o("a4d755",x+dx-3,y-7,x+dx+3,y-1)
        o(WHITE,x+dx-2,y-7,x+dx+2,y-3)
        o(INK,x+dx-1,y-6,x+dx+1,y-4)
        r(PINK,x+dx-1,y,x+dx+1,y)
    l(INK,x-2,y-2,x,y,x+2,y-2)


def bee(x,y):
    for dx in (-3,2):
        o(INK,x+dx-2,y-7,x+dx+3,y-1)
        o("e6fffc",x+dx-1,y-6,x+dx+2,y-1)
    rounder(INK,x-8,y-3,x+8,y+5)
    r("ffcc45",x-7,y-2,x+7,y+4)
    for dx in (0,4):r(BROWN,x+dx,y-2,x+dx+1,y+4)
    r(INK,x-6,y,x-5,y+1)
    r(ROSE,x-4,y+2,x-3,y+2)


def apple(x,y):
    o("993549",x-6,y-4,x+6,y+7)
    o("ef4944",x-5,y-4,x+5,y+5)
    o("ff7059",x-5,y-4,x+1,y+1)
    l(CREAM,x-4,y+1,x-4,y-1,x-2,y-2)
    l(BROWN,x,y-3,x-2,y-8,w=2)
    p("528745",x,y-4,x+2,y-8,x+7,y-8,x+5,y-5)
    l(SAGE,x+1,y-4,x+5,y-7)


def flowers(seed,night):
    for i in range(27):
        x=seed.randrange(144)
        y=seed.randrange(31,58) if x<18 or x>125 else seed.randrange(46,57)
        l("326854" if not night else "43325f",x,y,x+1,59,w=2)
        branch(x,y+4,seed.choice((True,False)))
        flower(x,y,seed.choice([MILK,PINK,"fff097","f97b86"] if not night else ["d795e1","e55e92","8678d9"]))


def sky(key,seed):
    a,b=CARDS[key][:2]
    night=key in ("rain","wish","train","dusk","firefly")
    for y in range(74):r(lerp(a,b,min(1,y/52)),0,y,143,y)
    if night:
        for i in range(49):
            x,y=seed.randint(4,140),seed.randint(3,40)
            if i%11==0:star(x,y,"fda9b1")
            else:point(MILK,x,y)
        moon(49 if key!="train" else 72,19)
    else:
        o("ffe38b",26,7,47,28);o("fff3b4",28,8,45,25)
        for pos in [(14,13,12),(65,16,12),(114,18,17)]:
            art.cloud(*pos)
    for x in range(144):
        y=round(38+4*math.sin(x*.074)+3*math.sin(x*.1))
        r("584878" if night else "75b992",x,y,x,61)
        z=round(43+4*math.sin(x*.047))
        r("41385d" if night else "a3cb6c",x,z,x,61)
    for i in range(16):
        x=seed.randrange(144)
        if 24<x<80:continue
        tree(x,51,seed.randrange(17,39),night)
    if key=="rain":
        r("5575a9",0,37,143,59)
        for i in range(35):
            x,y=seed.randrange(140),seed.randint(38,58)
            l("8ec9cf",x,y,x+4,y)
        for i in range(32):
            x,y=seed.randrange(140),seed.randint(0,34)
            l("87ade0",x,y,x-2,y+3)
        for x,y in ((18,34),(38,44),(64,37)):
            o("27726b",x-14,y+2,x+14,y+9)
            o(MINT,x-14,y+1,x+14,y+6)
            frog(x,y-1)
            l(INK,x-6,y-13,x-6,y-19,x-3,y-18)
            o(INK,x-9,y-14,x-6,y-12)
    elif key=="train":
        for i in range(2):
            x=i*35-4
            r(INK,x,29,x+34,48);r("ab435c",x+1,31,x+32,45)
            r(PEACH,x+1,42,x+32,43)
            for j in range(4):r("ffce68",x+3+8*j,33,x+8+8*j,40)
            for j in (0,21):o(INK,x+2+j,44,x+10+j,52)
        r("393052",67,31,87,46);r(BERRY,67,42,88,45);r(INK,76,24,80,34)
        o(INK,68,39,80,52);o(ROSE,70,41,78,50)
        r("70445d",0,52,143,56)
        for j in range(4):o("d3b5ca",73-j*8,17-j*5,80-j*7,23-j*4)
    else:
        if key=="meadow":
            for y in (36,44):r("b1634c",0,y,82,y+3);r("ffd096",0,y,82,y)
            for x in (10,31,52,73):
                r("b55b4c",x,26,x+5,54)
                p("ffde94",x-1,26,x+2,21,x+6,26)
                r(PEACH,x+1,27,x+3,49)
                if x in (31,52):l(BROWN,x+4,27,x+12,27,x+12,31);light(x+12,34)
        if key=="apiary":
            for i in range(5):
                a=round(6*math.sin(i*.79))
                rounder("a7652f",23-a,18+i*5,51+a,25+i*5,d=4)
                rounder("ffc946",24-a,18+i*5,50+a,23+i*5,d=3)
            o(INK,32,32,42,43)
            bee(19,26);bee(62,33);bee(57,12)
        if key=="grove":
            for x in (13,47,79,140):
                r("86453b",x-4,14,x+3,51)
                o("4e9256",x-21,-13,x+20,24)
                o("82ba61",x-21,-9,x+17,15)
                apple(x-10,14);apple(x+7,4)
                l(BROWN,x,12,x,27);light(x,31)
        flowers(seed,night)
        if key=="wish":
            for x,y in [(36,31),(60,41)]:
                l(LEAF,x-4,y+19,x,y,w=2)
                for a,b in ((-6,-3),(5,-4),(-5,6),(5,6)):
                    o("396249",x+a-5,y+b-5,x+a+5,y+b+5)
                    o("8ec65f",x+a-4,y+b-4,x+a+4,y+b+4)
                star(x,y,MILK)
        if key=="firefly":
            for x,y in ((18,32),(37,43),(47,37),(68,29),(79,18),(63,47),(28,10),(133,30)):
                o("957469",x-4,y-4,x+4,y+4)
                star(x,y,"fff672")

def window(key):
    if key in ("book","sun","sundae","truffle","tart"):
        for x in (0,74,137):
            r("8a4c45",x,0,x+6,58)
            r("ffd78c",x+1,0,x+3,58)
        r("b56656",0,29,143,34)
        r("ffcc8e",0,29,143,31)
        for x0,k in ((0,1),(143,-1)):
            p(BERRY,x0,0,x0+26*k,0,x0+12*k,30,x0+22*k,60,x0,60)
            for x in (4,12,20):l("f87875",x0+x*k,0,x0+7*k,29,x0+(x//2)*k,58,w=2)
            l(GOLD,x0,29,x0+10*k,30,w=3)
    if key=="sun":
        for x in (23,36,54):star(x,31+(x%8),GOLD)
        p("fff0a3",20,14,30,17,61,49,37,53)
        o("fff4c4",21,9,37,25)
    if key=="fern":
        for x in (14,43,72):
            for y in range(8,50,6):
                xx=round(x+math.sin(y*.09)*9)
                l("256156",xx,y,xx+2,y+7,w=2)
                branch(xx,y+3)
                branch(xx+5,y+1,True)
        for i in range(9):
            a=i*.7
            o("cee593",35+round((10-i)*math.sin(a)),24+round((10-i)*math.cos(a)),
              38+round((10-i)*math.sin(a)),27+round((10-i)*math.cos(a)))


def still_life(key,seed):
    r("94464a",0,54,143,73);r("da805f",0,55,143,73)
    for i in (55,64,72):r("ffbe79",0,i,143,i+1)
    for i in range(38):
        x,y=seed.randrange(140),seed.randrange(55,73)
        r("ee9c6e",x,y,x+seed.randrange(4,10),y)
    if key=="picnic":
        for i in range(19):
            for j in range(4):
                r(("fff4c7",PINK,ROSE)[i%2+j%2],i*8,53+j*6,i*8+7,58+j*6)
        art.g.arc((16,23,60,61),180,360,"#8a4640",4)
        for x,y in ((24,42),(34,41),(51,41)):apple(x,y)
        fruit(39,39)
        rounder(BROWN,12,42,63,63,d=6)
        for i in range(4):
            for j in range(5):r("ffbf64" if (i+j)%2 else "e5944b",15+i*12,44+j*3,25+i*12,45+j*3)
        heart(39,49,ROSE);fruit(58,60);apple(67,57)
    elif key=="truffle":
        rounder(INK,15,31,64,61,d=5)
        rounder("9c4e43",16,32,63,60,d=4)
        for i in range(4):
            for j in range(3):
                x,y=18+11*i,34+9*j
                r("672f36",x,y,x+10,y+7);r("b06b4c",x,y,x+8,y+6);r("eb996c",x,y,x+7,y+1)
        for x,y in ((24,61),(35,62),(31,54),(57,51),(60,58),(68,60)):
            fruit(x,y)
            o("763139",x-4,y,x+4,y+5)
            r(PEACH,x-2,y+1,x,y+1)
    elif key=="sundae":
        rounder(INK,13,32,34,61)
        rounder(BERRY,14,33,33,60)
        r(PINK,15,36,32,38);r(MILK,14,44,33,53)
        heart(24,48,ROSE)
        rounder(BROWN,11,29,36,34);r(ROSE,12,30,35,32)
        for j in range(4):r(WHITE,13+6*j,30,15+6*j,32)
        bread(48,56,False);bread(49,52);fruit(72,58)
    elif key=="book":
        for i,c in enumerate((BERRY,PLUM,"397562")):
            a,b=11+3*i,53-10*i
            rounder(INK,a,b,a+48,b+10)
            r(c,a+1,b+1,a+47,b+9)
            r(CREAM,a+10,b+3,a+46,b+7)
            r(GOLD,a+4,b+2,a+6,b+8)
        p(ROSE,44,37,49,37,49,49,46,46,44,49)
        r(MILK,24,27,53,32)
        art.g.arc((37,27,50,31),0,355,"#b8683d")
        bean(17,61);bean(29,63)
    elif key=="tart":
        o(BROWN,12,40,70,67);o(CREAM,13,41,69,65)
        rounder("a04c34",19,38,61,58,d=7)
        o("fdab59",18,31,62,55);o("b54d2e",22,34,58,52)
        for i in range(3):
            l(CREAM,24+i*8,48,35+i*8,35,w=2);l(GOLD,25+i*9,36,37+i*9,49,w=2)
        apple(60,56);branch(67,55)
    elif key=="sun":
        # Window-seat kitten.
        o("bb6b43",14,45,69,65)
        o("ffa767",16,43,66,61)
        for x in (36,43,49):l("ed7542",x,45,x+3,52,w=2)
        p(INK,9,49,13,31,22,40,36,40,44,32,45,53)
        p(PEACH,11,50,14,34,22,42,36,42,43,35,43,51)
        rounder("ffb974",9,42,46,60,d=7)
        o(CREAM,17,49,39,60)
        for x in (19,36):
            l(INK,x-3,47,x,49,x+3,47,w=2)
            r(PINK,x-3,51,x,52)
        l(PEACH,63,48,73,51,67,58,55,59,48,55,w=5)
        heart(28,53,ROSE);heart(62,27,ROSE)
    elif key=="dusk":
        for x in (16,24,31,52,46,41,66):pearl(x,55+x%9)
        for i in (13,31,48,61):star(i,34+i%9,"ffe07b")
    else:
        for i in range(3):
            x,y=seed.randrange(7,76),seed.randrange(57,66)
            if key=="meadow":fruit(x,y)
            elif key=="grove" and i==1:apple(x,y-3)
            else:flower(x,y,PINK if i==0 else WHITE)

def glass(key):
    _,_,a,b,cup,top,method,parts=CARDS[key]
    o("a6554c",74,50,133,69)
    o("fff8eb",73,49,132,68)
    o("fca867",76,52,129,66)
    o(CREAM,77,53,128,65)
    o("d49269",83,55,122,64)
    if cup=="leaf":
        rounder(INK,110,29,128,53,d=4)
        rounder(GOLD,111,31,126,51,d=3)
        rounder(INK,113,33,124,49,d=2)
        rounder("fce8ae",114,34,123,48,d=2)
    p(INK,84,20,121,20,117,57,113,62,92,62,88,57)
    p(SKY,86,20,119,20,115,57,112,60,93,60,90,57)
    for j in range(22,58):
        dx=(j-22)//9
        for x in range(87+dx,119-dx):
            if method=="swirl":c=a if (j+math.sin(.22*x)*4)%15<15*parts/4 else b
            elif method=="shake":c=lerp(b,a,(j-22)/35)
            else:c=a if j>=58-9*parts else b
            if x<89+dx or x>116-dx:c=lerp(c,"632b42",.23)
            point(c,x,j)
    if method=="layer":
        y=57-9*parts
        l(CREAM,91,y-1,98,y,109,y,114,y-1)
    if method=="shake":
        for x,y in [(96,28),(99,32),(112,35),(94,49),(102,52),(110,46),(115,27),(105,30)]:
            point(MILK,x,y)
    l(WHITE,94,59,111,59)
    l(WHITE,88,25,90,38,w=2)
    l("fff9d2",115,29,114,39)
    o(INK,83,15,122,26)
    o("e3feef",85,17,120,24)
    o(CREAM,87,18,118,23)
    if top=="plain" or top=="pearls":straw(107,20)
    if top=="cream":dollop(103,20)
    if top=="starlight":
        for x,y in ((92,17),(100,11),(104,18),(115,15),(120,8)):
            star(x,y,GOLD,True)
    if top=="fruit":
        fruit(95,17);fruit(108,17);fruit(103,11)
    if top=="pearls":
        for x,y in ((96,53),(103,52),(110,53),(100,47),(109,46)):pearl(x,y)
    badge(cup,103,39)
    for x,y in ((78,25),(124,12),(133,42),(84,48)):star(x,y,MILK)


def card(key,n):
    start(144,74)
    seed=random.Random(11+n*77)
    sky(key,seed)
    window(key)
    still_life(key,seed)
    glass(key)
    # Pale stitched border and brass corner pins.
    for i in (1,72):r(CREAM,1,i,142,i)
    for i in (1,142):r(CREAM,i,2,i,71)
    for x in (2,141):
        for y in (2,71):
            r(BROWN,x-1,y-1,x+1,y+1);point(GOLD,x,y)
    return art.im


def sampler():
    start(144,74)
    for y in range(74):r(lerp("83c7c1","fded9d",y/74),0,y,143,y)
    art.cloud(31,29,12);art.cloud(110,28,18)
    for i in range(17):
        x=i*9
        o("74a56d",x-8,39-i%4,x+9,60)
        flower(x,42-i%4,WHITE if i%3==0 else ROSE)
    for j in range(0,144,12):
        c=PINK if (j//12)%2 else CREAM
        o(BROWN,j,3,j+12,14);o(c,j,1,j+11,12);r(c,j,0,j+11,8)
    r(BROWN,0,49,143,73);r("ffb181",0,51,143,73)
    for i in range(3):
        l("dd8760",0,52+i*9,143,52+i*9)
    for i in range(6):
        x=12+24*i
        y=41+round(5*math.sin(i*1.5))
        shade,color,light,_=art.BOTTLES[i]
        o(BROWN,x-11,y+14,x+11,y+18)
        rounder(INK,x-10,y-8,x+10,y+15,d=4)
        rounder(color,x-9,y-7,x+9,y+14,d=4)
        r(shade,x-7,y+12,x+7,y+14)
        r(INK,x-5,y-13,x+5,y-8)
        r(INK,x-6,y-16,x+6,y-12)
        r(color,x-4,y-11,x+4,y-7)
        r(light,x-5,y-15,x+5,y-13)
        o(MILK,x-7,y-5,x+7,y+10)
        art.motif(i,x,y+2)
        r(WHITE,x-8,y-5,x-8,y+2)
        star(x+7,y-12)
    return art.im


def generate():
    folder=OUT/"tastes"
    folder.mkdir(parents=True,exist_ok=True)
    for i,key in enumerate(CARDS):card(key,i).save(folder/(key+".png"))
    sampler().save(folder/"sampler.png")


if __name__=="__main__":
    generate()
    print("Baked",len(CARDS),"flavor postcards and the sampler")
