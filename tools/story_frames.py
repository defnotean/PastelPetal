"""Hand-plotted story borders for the camera, including a square souvenir print for each epilogue."""
from petalborn_art import Art, OUT, motif, NAMES, DEEP, MAIN, LIGHT, IVORY, CREAM, CHEEK, INK, GOLD, MINT, mix, rgb
from PIL import Image, ImageDraw
from math import sin, cos, pi

EDGE = OUT.parent/"frames"
TWILIGHT = "32305d"
FIRST = 14


def edge(i):
    d, m, l = DEEP[i], MAIN[i], LIGHT[i]
    item=Art(128,128)
    def ring(k,c,width=1):
        item.g.rectangle((k,k,127-k,127-k),outline=rgb(c),width=width)
    def fish(a,x,y):
        a.dot(x,y,3,2,l)
        a.poly(l,(x-2,y),(x-5,y-2),(x-5,y+2))
        a.dot(x+2,y,0,0,d)
    def crescent(a,x,y):
        a.dot(x,y,4,4,GOLD)
        a.dot(x+1,y-1,3,3,d)
        a.glint(x+2,y-1,l,1)
    def tiny_leaf(a,x,y,w,c):
        a.poly(c,(x,y),(x-w*2,y-3),(x-w*5,y-3),(x-w*4,y),(x-w*1,y+1))
        a.stroke(l,[(x,y),(x-w*3,y-2)])
    ring(0,d,4)
    ring(1,m,2)
    strip=Art(128,128)
    a=strip
    p,r,e,g,t=a.poly,a.rec,a.dot,a.glint,a.stroke
    if i==0:
        t("458259",[(6,1),(18,4),(38,3),(73,4),(118,2)],3)
        for j,x in enumerate(range(12,125,15)):
            tiny_leaf(a,x+5,5,-1,MINT)
            a.flower(x,4,3,l,IVORY if j%2 else m,d)
    elif i==1:
        r(0,0,127,4,d)
        for x in range(16,124,24):
            for dx,dy in ((-2,0),(0,-1),(2,0)):e(x+dx,dy+2,1,1,l)
            e(x,5,2,1,m)
            g(x+10,3,GOLD,2)
    elif i==2:
        for x in range(8,120,16):
            e(x+7,2,7,4,m)
            e(x+7,1,6,3,d)
            g(x+1,5,l,1)
            fish(a,x+8,3)
    elif i==3:
        for x in range(8,120,14):
            tiny_leaf(a,x+6,4,1,MINT)
            tiny_leaf(a,x+6,5,-1,m)
            e(x+6,6,1,1,"f88669")
    elif i==4:
        r(0,0,127,4,TWILIGHT)
        pt=[(x,2+3*(k%2)) for k,x in enumerate(range(8,122,10))]
        t(m,pt)
        for k,(x,y) in enumerate(pt):g(x,y,l if k%2 else IVORY,2)
    elif i==5:
        for x in range(7,120,20):
            e(x+6,4,5,1,m)
            p(l,(x,2),(x+12,2),(x+9,5),(x+3,5))
            p(IVORY,(x+3,2),(x+7,0),(x+8,2))
            g(x+16,4,GOLD)
    elif i==6:
        for k,x in enumerate(range(4,124,8)):
            e(x,2,4,4,IVORY)
            e(x,1,4,3,l if k%2 else m)
            e(x,4,1,1,d if k%2 else GOLD)
    elif i==7:
        r(0,0,127,4,"53223f")
        for k,x in enumerate(range(9,124,11)):
            if k%2:g(x,3,GOLD)
            else:
                p(m,(x-3,3),(x-2,0),(x+2,1),(x+3,5),(x,8))
                p(l,(x-1,4),(x+1,3),(x,6))
    elif i==8:
        for k,x in enumerate(range(9,126,9)):
            p(d,(x,0),(x+5,2),(x+4,6),(x,8),(x-4,6),(x-5,2))
            p(m if k%3 else l,(x-3,2),(x+3,2),(x+3,5),(x,7),(x-3,5))
            t(IVORY,[(x-2,3),(x,3)])
    elif i==9:
        for k,x in enumerate(range(9,122,10)):
            a.gemstone(x,4,4,3,d,[m,"79d9c5","6aaafa",GOLD][k%4],l)
    elif i==10:
        r(0,0,127,4,m)
        for x in range(11,124,23):
            for dx,dy,rr in ((-4,0,2),(4,0,2),(0,-1,4)):
                e(x+dx,5+dy,rr,rr,m)
                e(x+dx,3+dy,rr,rr,IVORY)
            g(x+11,4,l,2)
    elif i==11:
        for x in range(10,121,16):
            r(x-1,1,x+1,7,d)
            tiny_leaf(a,x+1,6,1,m)
            tiny_leaf(a,x,4,-1,MINT)
            e(x,2,1,2,CHEEK)
            g(x+7,4,l)
    elif i==12:
        for k,x in enumerate(range(4,122,8)):
            r(x,1,x+5,4,l if k%2 else "d57159")
            t(d,[(x+1,4),(x+4,1)])
            t(CREAM,[(x,5),(x+3,5)])
    elif i==13:
        r(0,0,127,4,"48274c")
        for k,x in enumerate(range(4,125,15)):
            t(m,[(x+4,1),(x+7,3),(x+12,2)])
            r(x-2,1,x+2,7,d);r(x-1,2,x+1,6,GOLD)
            r(x,3,x,5,IVORY)
    elif i==14:
        for k,x in enumerate(range(11,124,20)):
            for rr in [6,3]:
                a.g.ellipse((x-rr,0,x+rr,6),outline=rgb(l if k%2 else IVORY))
            e(x+9,4,2,1,m)
    else:
        r(0,0,127,3,TWILIGHT)
        for offset,color in enumerate((m,MINT,l)):
            t(color,[(x,round(2.3+offset+1.9*sin((x+offset*3)*.14))) for x in range(128)])
        for x in range(12,119,17):g(x,4,GOLD)
    for turn in range(4):
        item.im.alpha_composite(strip.im.rotate(turn*90))

    a=item
    for x in (7,120):
        for y in (7,120):
            if i==0:a.flower(x,y,4,l,m,d)
            elif i==1:
                a.dot(x,y,6,6,d)
                crescent(a,x,y)
            elif i in (2,9):
                a.gemstone(x,y,6,7,d,m,l)
            elif i==3:
                a.dot(x,y+1,5,5,d)
                a.dot(x,y+2,2,4,CREAM)
                a.dot(x,y-2,6,4,"e46063")
                a.dot(x-2,y-3,1,1,IVORY)
                a.dot(x+2,y-2,1,1,IVORY)
            elif i in (4,7,13,15):
                a.dot(x,y,6,6,d)
                a.glint(x,y,m,6)
                a.glint(x,y,l,4)
            elif i in (5,10):
                for dx in (-3,3):
                    a.dot(x+dx,y-1,3,4,d)
                    a.dot(x+dx,y-2,3,3,l)
                    a.dot(x+dx,y+3,2,2,m)
                a.dot(x,y,1,4,d)
            elif i in (6,11,12):
                a.flower(x,y,4,IVORY,["e8577a",GOLD,"b9e6dc"][{6:0,11:1,12:2}[i]],d)
            elif i==8:
                a.dot(x-2,y-2,4,4,"7abedd")
                a.dot(x+1,y-3,3,3,IVORY)
                a.dot(x,y+1,5,3,d)
                a.rec(x-2,y-1,x-1,y+3,GOLD);a.rec(x+1,y-1,x+2,y+3,GOLD)
            else:
                a.dot(x,y,5,5,d)
                a.dot(x,y-1,4,4,"86dbcd")
                a.glint(x-1,y-2,IVORY,2)
    return a.im


def souvenir(i, border):
    sky=Art(128,128)
    night=i in (1,4,5,7,13,15)
    d,m,l=DEEP[i],MAIN[i],LIGHT[i]
    for y in range(128):
        shade=mix(d if night else mix(m,IVORY,.51),l,(y/128)**1.9)
        sky.rec(0,y,127,y,shade)
    for k in range(14):
        sky.glint(13+((17+31*k)%102),11+(k*23+i*8)%65,IVORY,k%2+1)
    for x,y,size,color in ((13,124,43,d),(91,122,46,m),(50,139,45,l)):
        sky.dot(x,y,size*2,size,color)
    seal=Art()
    seal.im=motif(NAMES[i])
    seal.outline(IVORY,1)
    sky.im.alpha_composite(seal.im.resize((76,76),Image.Resampling.NEAREST),(26,23))
    sky.im.alpha_composite(border)
    return sky.im


def main():
    EDGE.mkdir(exist_ok=True,parents=True)
    for i,name in enumerate(NAMES):
        img=edge(i)
        assert img.crop((16,16,112,112)).getbbox() is None
        img.save(EDGE/f"{FIRST+i}.png")
        souvenir(i,img).save(EDGE/f"preview_{FIRST+i}.png")


if __name__=="__main__":
    main()
