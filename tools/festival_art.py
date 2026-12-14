"""Illustrated festival calendar, embroidered floor tiles, game sprites and collectible seals."""
from workshop import A,write
from PIL import Image, ImageDraw
from pathlib import Path
import json,random,math
from math import sin,pi,cos
root=A/'textures/gui/journal/festival'
T=root/'tiles'
T.mkdir(parents=True,exist_ok=True)
def start(w=32,h=32):
    global image,g
    image=Image.new('RGBA',(w,h))
    g=ImageDraw.Draw(image)
def c(color): return '#'+color if color else None
def b(x,y,X,Y,col,stroke=None,r=0):
    if r:g.rounded_rectangle((x,y,X,Y),r,c(col),c(stroke))
    else:g.rectangle((x,y,X,Y),c(col),c(stroke))
def o(x,y,u,v,col,stroke=None):g.ellipse((x-u,y-v,x+u,y+v),c(col),c(stroke))
def p(points,col,stroke=None):g.polygon(points,fill=c(col),outline=c(stroke))
def l(points,col,w=1):g.line(points,c(col),w)
def dot(x,y,col):g.point((x,y),c(col))
ink='552b48';mahogany='9d4955';paper='fff6db'; milk='ffffff'; pink='ee507a';blush='ff98ac'; peach='ffbe8e'
green='699944';leaf='aedd63';pine='22515a'; honey='ffce52';purple='8255aa';blue='48acc5'
def spark(x,y,col=paper,n=2):
    l((x-n+1,y,x+n-1,y),col)
    l((x,y-n,x,y+n),col)
def star(x,y,r=4,col=honey,out=ink):
    points=[]
    for n in range(10):
        a=pi*n/5-.5*pi
        s=r if n%2==0 else .54*r
        points+= [round(x+s*cos(a)),round(y+s*sin(a))]
    p(points,col,out)
def heart(x,y,h=1,col=pink):
    for j,row in enumerate(['0110110','1111111','1111111','0111110','0011100','0001000']):
        for i,v in enumerate(row):
            if v=='1':b(x+(i-3)*h,y+(j-3)*h,x+(i-2)*h-1,y+(j-2)*h-1,col)
def flower(x,y,r,t=blush,s=honey,outline=ink):
    for stage in range(2):
        for i in range(5):
            a=2*pi*i/5-pi/2
            xx=round(x+cos(a)*r);yy=round(y+sin(a)*r)
            rad=round(r*.75)-stage
            o(xx,yy,max(0,rad),max(0,rad),t if stage else outline)
    o(x,y,max(1,r//2),max(1,r//2),s,'d48132' if r>3 else None)
    if r>3:dot(x-1,y-1,milk)
def tile(key):image.save(T/(key+'.png'))
def leaf_pair(x,y):
    for d in [1,-1]:
        p([x,y,x+4*d,y-6,x+12*d,y-7,x+9*d,y-2,x+2*d,y+1],green,pine)
        l([x+3*d,y-1,x+8*d,y-5],leaf,2)
def make_tiles():
    start()
    b(5,2,26,29,ink,None,3);b(6,3,25,27,peach,None,2);b(7,4,24,26,paper,None,2)
    b(8,5,23,25,'b2558c',None,2)
    for i in [10,21]:
        spark(i,8,honey,1);spark(i,22,honey,1)
    heart(15,16,2,blush);heart(16,16)
    tile('card')
    for key,col,mid in [('bloom',blush,pink),('daisy',paper,honey),('tulip',pink,'db4868')]:
        start()
        leaf_pair(16,28)
        b(14,16,17,29,green,pine)
        if key=='tulip':
            p([(5,5),(12,11),(16,3),(21,11),(26,5),(25,17),(21,22),(11,22),(6,16)],pink,ink)
            p([(7,8),(20,21),(11,20),(7,15)],blush)
            l((11,11,16,16,24,8),'ad305c',2)
            l((8,11,9,16,12,18),paper,2)
        else: flower(16,13,7,col,mid)
        tile(key)
    for key,col,shade in [('bud','b3cb63','61814c'),('berry','ef425a','ab2751'),('gold',honey,'e89634')]:
        start()
        p([(4,13),(8,7),(23,7),(28,13),(25,22),(19,28),(13,28),(6,20)],shade,ink)
        p([(5,13),(9,8),(22,8),(25,12),(22,21),(18,25),(13,24),(7,18)],col)
        l((16,8,18,3,21,2),pine,3)
        p([(5,7),(12,7),(9,2),(16,6),(24,4),(22,8),(28,9),(19,11),(21,14),(14,10),(8,13),(10,10)],leaf,pine)
        for x,y in [(11,15),(15,13),(20,16),(16,18),(12,20),(17,23),(23,13)]:
            dot(x,y,shade);dot(x,y-1,paper)
        l((8,14,8,17),paper,2)
        if key=='gold':spark(26,6,paper,4);spark(5,22,paper,2)
        tile(key)
    for n,key in enumerate(['c','d','e','g','a','high']):
        start()
        col=[blush,'8ce1b7',honey,'c89ce5','85cffe',peach][n]
        o(16,17,12,12,ink)
        o(16,16,11,10,col)
        o(16,16,9,9,paper)
        b(16,8,18,20,ink);p([18,8,23,11,22,15,18,12],ink)
        o(14,20,4,3,ink)
        o(13,19,2,1,col)
        for j in range(n+1):dot(16-n+j*2,26,ink)
        digits=['111100100100111','110101101101110','111100110100111','111100101101111','010101111101101','111100100100111']
        b(1,17,13,30,ink,None,2);b(2,18,12,29,col,None,2)
        for i,val in enumerate(digits[n]):
            if val=='1':b(4+i%3*2,19+i//3*2,5+i%3*2,20+i//3*2,ink)
        if n==5:spark(11,19,ink,2)
        for x,d in [(9,-1),(23,1)]:
            o(x,6,4,4,'daf9ea',ink);l((x+d*2,5,x-d*2,8),blue)
        spark(5,22);spark(26,13)
        tile(key)
    for lit in [False,True]:
        start();b(14,2,18,11,green,pine)
        l((18,5,21,3,26,4,25,7,23,6),green,2)
        for x,y,w,h in [(10,17,8,10),(21,17,8,10),(16,17,8,11)]:
            o(x,y,w,h,'d86136',ink);o(x-1,y-1,w-2,h-2,'ff9a3f')
        glow='fff887' if lit else ink
        for x in (10,21):
            p([x,12,x-3,17,x+3,17],glow)
        l((8,20,12,23,15,21,18,23,23,20),glow,2)
        if lit:
            spark(6,7,honey,3);spark(28,5,paper,2)
        tile('jack' if lit else 'pumpkin')
    for n,key in enumerate(['one','two','three','four','five','six']):
        start();b(10,2,21,5,honey,ink);b(10,25,21,28,honey,ink)
        for x in [13,16,19]:l((x,28,x,30),mahogany)
        b(5,5,26,25,ink,None,5);b(6,6,25,24,pink,None,5);b(8,7,22,23,'ae3558',None,4)
        for x in [6,24]:l((x,10,x,19),blush)
        positions=[[(16,15)],[(12,11),(19,19)],[(12,10),(19,15),(12,20)],
                    [(12,11),(19,11),(12,19),(19,19)],[(12,10),(19,10),(16,15),(12,20),(19,20)],
                    [(x,y) for x in (12,19) for y in (10,15,20)]][n]
        for x,y in positions:spark(x,y,'ffef96',2);dot(x,y,milk)
        tile(key)
    start()
    b(6,5,25,27,mahogany,ink)
    for x in [7,16]:
        for y in [6,13,20]:b(x,y,x+7,y+5,'90604d',ink);l((x+1,y+1,x+5,y+1),peach)
    p([4,17,24,11,26,27,6,29],pink,ink);heart(15,21,1,paper)
    tile('chocolate')
    start()
    for col,width in [(ink,8),(paper,6)]:
        l((8,14,8,10,11,6,18,5,22,8,22,14,15,27),col,width)
    for x,y in [(8,12),(12,6),(21,9),(20,16),(17,23)]:l((x-2,y-2,x+2,y+1),pink,3)
    tile('cane')
    start()
    for x,y,w,h in [(16,23,13,5),(14,17,10,4),(17,12,8,4),(16,8,5,3)]:
        o(x,y,w,h,peach,ink);o(x,y-1,w-1,h-1,paper)
    p([11,8,18,2,21,9],paper,ink);o(16,9,4,1,paper)
    spark(6,12);tile('cream')
    start()
    p([14,24,14,14,19,7,28,3,29,13,25,20],green,pine)
    p([15,25,6,23,3,17,2,9,12,12,16,17],leaf,pine)
    for x,y in [(6,14),(25,8)]:l((x,y,15,23,15,28),pine,2)
    l((17,15,17,20,23,15),leaf)
    tile('mint')
    start();o(16,16,13,13,'b25b41',ink);o(15,15,12,11,'f0a855')
    for x,y in [(6,16),(13,8),(19,12),(12,19),(23,19),(17,23)]:
        o(x,y,2,2,mahogany,ink);dot(x,y-1,peach)
    tile('cookie')
    start()
    b(10,3,21,12,paper,ink,2)
    b(9,3,22,7,pink,ink,1)
    b(6,10,25,29,'b4dada',ink,4)
    b(8,12,23,27,paper,None,4)
    b(6,15,25,24,blue,ink);heart(15,20,1,paper)
    tile('milk')
    for n,key in enumerate(['heart','star','flower']):
        def emblem(x,y):
            if n==0:heart(x,y,1,pink)
            if n==1:star(x,y,5,honey)
            if n==2:flower(x,y,2,'b297ec',paper)
        col=[blush,'f8b752','b097dc'][n]
        start()
        b(2,7,29,24,peach,ink,2);b(3,8,28,22,paper,None,1)
        l((3,23,15,13,28,23),mahogany)
        p([3,8,28,8,16,19],col,ink)
        b(10,11,21,21,paper,ink,3)
        emblem(16,16);tile(key+'_note')
        start()
        b(13,19,18,30,mahogany,ink);b(5,3,26,24,col,ink,6);b(5,15,26,25,col,ink)
        b(8,8,23,11,ink);b(8,12,23,23,paper,ink,2);emblem(16,18)
        tile(key+'_box')
    start()
    o(16,16,13,13,honey,ink);o(17,15,11,11,paper)
    o(21,11,10,10,'00000000')
    spark(21,9,honey,4);spark(24,17,paper,2)
    tile('moon')
    start();star(16,16,15,honey);star(16,16,10,'ffef9b',None)
    for x in [13,18]:b(x,15,x+1,17,ink)
    l((15,19,16,19),mahogany);tile('star')
    start()
    o(16,16,13,13,'83be90',pine);o(16,16,11,11,'45a888')
    l((8,15,14,21,24,11),paper,4);tile('check')
    start()
    b(1,1,30,30,'674057',None,4);b(2,2,29,29,'ffffff',None,3);b(4,4,27,27,'c8c1ca',None,3)
    b(5,5,26,26,'e8e2ed',None,2)
    for i in range(6,26,4):
        for k in (3,28):
            l((i,k,i+1,k),'8b7589');l((k,i,k,i+1),'8b7589')
    for d in [0,1]:
        for j in [0,1]:spark(7+d*17,7+j*17,'ffffff',2)
    tile('mat')
    start()
    b(0,0,31,31,'cc8272',None,5);b(1,1,30,30,'fff285',None,5);b(3,3,28,28,'f69738',None,4)
    b(5,5,26,26,'fff8b3',None,4)
    star(16,16,10,'ffde65',None)
    for d in [0,1]:
        for j in [0,1]:star(6+d*19,6+j*19,4,'ffffff','a46535')
    tile('active')
    for n,key in enumerate(['bloom','berry','g','jack','five','milk','heart_note','star']):
        start();pal=[blush,'ed5868','64bbba','ed883c','d86435','a1bcf4','ed678f','7b689f'][n]
        p([6,15,16,20,26,15,29,31,18,27,14,27,3,31],pal,ink)
        o(16,14,14,14,pal,ink);o(16,14,12,12,paper,mahogany)
        stamp=Image.open(T/(key+'.png')).resize((22,22),Image.Resampling.NEAREST)
        image.alpha_composite(stamp,(5,3))
        image.save(root/('seal_'+str(n)+'.png'))
def make_scene(n):
    rng=random.Random(391+n)
    start(144,74)
    sky,haze,turf,grass,shrub,cloth,trim=[
        ('80c5df','ffddd5','a9d470','88bd6c','59846d','ff9cb8','effcd4'),
        ('ffc37d','fff1dd','b6d267','78ac5a','676d4d','ef585d','fff1c1'),
        ('2e2867','e095a2','eab187','c48d84','443467','6dc6cf','fff3b7'),
        ('482258','fc8257','905278','683e6b','49365f','f58344','fff1c8'),
        ('a64668','ffd383','d49348','af6756','664262','f2b453','b83254'),
        ('6570bf','ffe3ed','e2efff','9aafd6','5a6091','e24662','effdfe'),
        ('c884dd','ffc2c3','ffd4b5','f293a4','a35d93','fb7e9e','fff9d6'),
        ('280d4b','977dc3','7291ab','5f6b9c','302c5d','a490de','ffedac')][n]
    for y in range(54):
        t=y/54
        rgb=''.join('%02x'%round(a*(1-t)+z*t) for a,z in zip(bytes.fromhex(sky),bytes.fromhex(haze)))
        l((0,y,143,y),rgb)
    o(37,26,12,12,honey);o(37,26,11,11,paper)
    for _ in range(32):spark(rng.randrange(144),rng.randrange(3,40),paper,rng.randrange(1,3))
    for j in range(2):
        for i in range(9):
            x=i*19-6
            o(x,54,rng.randint(12,28),rng.randint(10,22)-j*4,grass if not j else shrub)
    b(0,51,143,73,turf)
    for _ in range(88):
        x,y=rng.randrange(142),rng.randrange(53,74)
        l((x,y,x+rng.randrange(3),y),grass)
    if n==2:
        b(0,45,143,57,'547ea2')
        for _ in range(48):
            x,y=rng.randrange(142),rng.randrange(46,58)
            l((x,y,x+rng.randrange(5),y),rng.choice(['7ec5c1','89b7de','ffc880']))
    if n==7:
        for j in range(7):
            x=42+j*9
            b(x,31,x+9,51,'c0a2cd',shrub)
            for y in [33,49]:l((x,y,x+9,y),'dfb1cc')
        o(74,30,34,5,'d6ace0',shrub)
        for j in range(7):spark(48+j*9,27,'ffdd94',2)
    for x in (5,132):
        b(x-3,23,x+4,56,mahogany,ink)
        for i in range(15):
            y=rng.randint(9,34)
            o(x+rng.randint(-10,10),y,rng.randint(6,14),rng.randint(4,8),rng.choice([cloth,trim,grass]) if n in (0,5,6) else shrub)
        for i in range(5):flower(x+rng.randint(-8,9),rng.randint(21,35),2,cloth,paper,mahogany)
    for j in range(13):
        x=12+j*10
        y=round(1+sin(j/12*pi)*10)
        l((x-5,round(1+sin((j-.5)/12*pi)*10),x+5,round(1+sin((j+.5)/12*pi)*10)),ink)
        if n in (0,1,5,6):
            p([x-4,y+1,x+4,y+1,x,y+8],trim if j%2 else cloth,mahogany)
        else:
            o(x,y+4,3,4,cloth,ink)
            b(x-1,y+2,x+1,y+5,paper);l((x,y+8,x,y+9),honey)
    for x in (17,97):
        b(x,39,x+32,57,'ac5d50',ink)
        b(x+2,40,x+30,49,'633f59')
        p([x-3,38,x+1,29,x+30,29,x+35,38],cloth,ink)
        for j in range(6):
            k=x-2+6*j
            p([k+2-j,30,k+7-j,30,k+5,38,k,38],trim if j%2 else cloth)
            b(k,37,k+5,40,trim if j%2 else cloth,ink,1)
        b(x-1,48,x+33,51,trim,ink)
        for j in range(3):o(x+6+j*10,46,3,2,[blush,honey,cloth][j])
    # A cloth, a lantern and two event mascots.
    p([43,55,99,55,118,71,27,71],cloth,mahogany)
    for j in range(7):l((46+8*j,56,33+13*j,70),trim,2)
    l((37,62,108,62),trim,2)
    for k,key in enumerate([('card','bloom'),('berry','gold'),('g','a'),('pumpkin','jack'),('two','three'),
        ('milk','cane'),('heart_note','flower_box'),('moon','star')][n]):
        icon=Image.open(T/(key+'.png'))
        image.alpha_composite(icon,(42+k*28,31 if k else 33))
    for j in range(10):
        x=rng.randint(0,26)+rng.choice([0,115])
        y=rng.randrange(57,76)
        flower(x,y,2,trim if j%2 else cloth,honey,shrub)
    image.save(root/(str(n)+'.png'))

make_tiles()
for i in range(8):make_scene(i)
lang=json.loads((A/'lang/en_us.json').read_text(encoding='utf8'))
lang['entity.pastelpetal.festival_piece']='Festival tile'
write(A/'lang/en_us.json',lang,True)
