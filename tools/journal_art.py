"""Generate original, pixel-snapped stationery sprites for PastelPetal. No external art."""
from pathlib import Path
from PIL import Image,ImageDraw
import random,math
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/pastelpetal/textures/gui/journal'
OUT.mkdir(parents=True,exist_ok=True)
def canvas(w,h):
    global image,g
    image=Image.new('RGBA',(w,h))
    g=ImageDraw.Draw(image)
def rect(x,y,w,h,c):
    if w>0 and h>0:g.rectangle((x,y,x+w-1,y+h-1),'#'+c)
def dot(x,y,c):g.point((x,y),'#'+c)
def line(ps,c,w=1):g.line(ps,'#'+c,width=w)
def poly(ps,c):g.polygon(ps,'#'+c)
def oval(x,y,w,h,c):g.ellipse((x,y,x+w-1,y+h-1),'#'+c)
def box(x,y,w,h,c):
    rect(x+1,y,w-2,h,c)
    rect(x,y+1,w,h-2,c)
def store(key):image.save(OUT/(key+'.png'))
def bloom(x,y,c,core='ffda7b'):
    rect(x-1,y,3,1,c);rect(x,y-1,1,3,c);dot(x,y,core)
def star(x,y,c):
    rect(x-1,y,3,1,c);rect(x,y-2,1,5,c)
def meadow():
    canvas(160,96)
    rand=random.Random(12)
    ri=rand.randint;pick=rand.choice
    rect(0,0,160,96,'96c9ed')
    for i,col in enumerate(['a8d8ef','b6def3','c8e8f1','f9e7cf']):rect(0,10+9*i,160,10,col)
    oval(110,10,20,20,'fff2c3')
    for x,y in [(22,7),(99,23),(128,8),(61,14),(-4,25)]:
        for j in range(15):
            h=ri(3,9);oval(x+ri(1,22),y-h//3,ri(7,19),h,'fff8ec')
        rect(x-1,y+4,31,1,'ffe8df')
    for x,y in [(76,7),(94,12),(84,15)]:
        line([(x-3,y-1),(x,y+1),(x+3,y-1)],'7e90b1')
    for i,c in enumerate(['a5b5d9','8cbabe','79acaa']):
        for j in range(12):
            x=ri(-35,170);y=ri(21,32)+i*6
            poly([(x-29,y+23),(x,y),(x+30,y+23)],c)
            if i==0:poly([(x-8,y+6),(x,y),(x+10,y+8),(x+2,y+5),(x,y+7)],'eee8ef')
    def crown(x,y,w,h,colors):
        for k in range(20):
            cx=ri(x-w,x+w);cy=ri(y-h,y+h)
            r=ri(3,7)
            for i,c in enumerate(colors):oval(cx-r,cy-i*2,r*2,r+3,c)
        for j in range(22):rect(ri(x-w,x+w),ri(y-h-3,y+h),ri(1,3),1,pick(colors))
    for x in range(-5,165,6):crown(x,ri(41,50),4,6,['518e89','80b090','b4cf94'])
    rect(0,51,160,45,'add28c')
    poly([(0,57),(70,60),(102,66),(89,75),(53,85),(39,96),(0,96)],'7ab780')
    for j in range(200):
        rect(ri(0,159),ri(51,95),ri(1,4),1,pick(['8bc07e','e4dd89','c6df91','98c77f']))
    poly([(160,54),(134,55),(112,59),(113,63),(127,66),(138,69),(113,75),(77,85),(62,96),(160,96)],'74c6d8')
    for j in range(70):
        x,y=ri(69,158),ri(54,95)
        if image.getpixel((x,y))[:3]==(116,198,216):rect(x,y,ri(2,9),1,pick(['b8ecdf','fffeec','64b8d6']))
    poly([(64,57),(72,59),(84,64),(83,67),(53,77),(43,96),(12,96),(34,76),(73,65),(60,60)],'f4cf9a')
    for j in range(55):
        x,y=ri(18,80),ri(63,95)
        if image.getpixel((x,y))[:3]==(244,207,154):rect(x,y,ri(1,3),1,'e3ad84')
    for x in (6,112):
        for j in range(2):
            rect(x,56+j*3,38,2,'af8069');rect(x,56+j*3,38,1,'ffe9bb')
        for k in range(5):
            box(x+k*8,53,4,10,'b78369');box(x+k*8,52,4,9,'ffecc5')
    # Pocket-size cottage and glass porch
    for x,y in [(75,14),(73,10),(80,6),(86,5)]:oval(x,y,7,4,'fff5e3')
    rect(76,16,6,19,'89535e');rect(76,18,4,14,'e3a085');rect(75,15,8,3,'aa6270')
    rect(40,36,56,24,'8c5a62');rect(42,38,53,20,'ffd796');rect(43,41,51,16,'fff0c1')
    for x in (43,55,73,93):rect(x,38,2,21,'b47162')
    poly([(34,40),(52,19),(83,19),(101,39),(99,42),(36,42)],'7a4e61')
    for row in range(7):
        left=51-row*2;right=83+row*2
        rect(left,20+row*3,right-left,3,'bb526d')
        for xx in range(left,right,5):
            box(xx,20+row*3,5,3,pick(['ef8185','e3777c','f69989']))
    poly([(45,40),(63,22),(82,40)],'fbdcaa')
    for color,off in [('955264',0),('fff2c8',-2),('c06470',-4)]:
        line([(44,41+off),(63,21+off),(82,41+off)],color,2)
    oval(59,29,9,9,'975666');oval(60,30,7,7,'8ad7d9')
    rect(63,30,1,7,'fff3c7');rect(60,33,7,1,'fff3c7')
    for x in (46,80):
        rect(x,43,10,10,'9e6064');rect(x+1,44,8,8,'91cece')
        rect(x+4,43,2,10,'ffefbf');rect(x,47,10,1,'ffeebe')
        rect(x-1,52,12,2,'b7745f')
        for k in range(4):bloom(x+k*3,51,pick(['ff939f','ea6c86','ffbd93']))
    box(59,42,11,17,'965564');box(60,43,9,16,'5c9c94')
    rect(62,46,5,4,'ffe799');dot(67,52,'ffe799')
    for y in [58,60]:rect(57, y, 15, 2,'c68670');rect(57,y,15,1,'ffe9bf')
    for x,y in [(102,59),(35,61),(88,61),(52,60),(25,75),(109,91),(124,89),(149,82),(11,88)]:
        crown(x,y,6,2,['498a76','75b079','9fca74'])
        for k in range(6):bloom(x+ri(-8,8),y+ri(-4,2),pick(['fff4d1','ffa5a0','ffcd80']))
    # Blossom trees framing the view
    for x,y in [(21,64),(143,53),(4,77)]:
        line([(x,y),(x+3,y-17),(x-4,y-40)],'77495b',5)
        line([(x,y),(x+3,y-17),(x-4,y-40)],'b77569',2)
        for dx in [-17,12]:
            line([(x+1,y-13),(x+dx,y-32)],'845364',3)
        for dx,dy in [(0,-45),(-11,-30),(13,-33),(-3,-38)]:
            crown(x+dx,y+dy,9,7,['be647e','ec8796','ffb1ae','ffd0bb'])
    for x,y in [(3,4),(15,0),(37,1),(141,2),(159,15)]:
        crown(x,y,12,7,['d47c8d','f79d9e','ffc6b4','ffdbbf'])
    # Sleeping white bun
    oval(81,80,18,4,'688e6e')
    oval(84,72,13,11,'a86c68');oval(84,72,12,10,'fff3cf')
    oval(94,75,5,5,'fff6e4')
    for x in (81,86):
        box(x,66,4,9,'aa6d68');box(x+1,66,3,8,'fff1ce');rect(x+2,68,1,5,'ffada4')
    box(80,73,11,8,'a96b65');box(81,73,10,7,'fff4d2')
    for x in (82,87):rect(x,76,2,1,'683f52');rect(x,77,2,1,'ffada4')
    dot(85,77,'7b485c')
    for i in range(38):
        x,y=ri(0,159),ri(4,95)
        if not (40<x<95 and 27<y<60):rect(x,y,2,1,'ffe1d4');dot(x,y+1,'ff9aaf')
    for i in range(15):
        x,y=ri(0,159),ri(0,94)
        if x>99 or x<31:star(x,y,'fff8cf')
    store('meadow')
def icons():
    ink='76485b';cream='fff3c7';rose='ef839c';light='ffc8bd';gold='ffca63';mint='79b8a2';leaf='579982'
    def start():canvas(16,16)
    def tile(x,y,w,h,c):
        box(x,y,w,h,ink);box(x+1,y+1,w-2,h-2,c)
    def heart(x,y,c):
        rect(x+1,y,2,1,c);rect(x+4,y,2,1,c);rect(x,y+1,7,2,c)
        for i in range(3):rect(x+i+1,y+3+i,5-i*2,1,c)
    start();tile(2,1,12,14,rose);tile(4,2,9,12,cream);oval(6,4,5,5,'ad7666');box(5,9,7,3,mint);star(12,4,gold);store('profile')
    start();tile(5,0,6,6,gold);rect(5,3,3,2,'00000000');rect(7,4,2,4,ink)
    line([(7,6),(0,11),(0,13),(15,13),(15,11),(8,6)],ink,2)
    line([(7,6),(0,11),(1,12),(14,12),(15,11),(8,6)],gold)
    for x in [3,9]:tile(x,8,5,6,rose)
    rect(7,10,3,2,'aa5570');store('wardrobe')
    start()
    for x,y in [(0,4),(4,1),(8,1),(12,4)]:tile(x,y,4,5,light)
    tile(3,8,10,7,rose);box(5,7,6,3,rose);rect(5,10,2,1,'ffdfbc');store('pets')
    start();heart(0,3,ink);heart(8,3,ink);heart(4,7,ink);heart(0,2,rose);heart(8,2,mint);heart(4,6,gold);dot(1,3,cream);dot(9,3,cream);store('friends')
    start();tile(2,2,12,13,cream);tile(5,0,6,5,'ca8c69')
    for y in [6,9,12]:
        rect(5,y,2,1,rose);rect(8,y,4,1,'c4977f')
    line([(6,9),(9,12),(15,5)],leaf,2);store('quests')
    start();tile(5,0,6,8,'ce967d');rect(7,2,2,5,'00000000');tile(2,5,12,10,rose)
    rect(4,6,8,1,light);heart(5,8,cream);store('bag');store('boutique')
    start();tile(2,6,12,9,cream);poly([(0,8),(7,1),(8,1),(15,8)],ink);poly([(2,7),(7,2),(8,2),(13,7)],rose)
    rect(6,10,4,4,'b46b66');rect(4,8,2,2,mint);rect(10,8,2,2,mint);store('house');store('home')
    start();tile(5,1,6,5,mint);tile(0,4,16,10,'b5b6de');rect(1,7,14,4,ink)
    oval(4,5,8,8,'fff1c7');oval(5,6,6,6,ink);oval(6,7,4,4,'6ea5ac');dot(7,7,'ffffff');dot(13,5,cream);store('camera')
    start();tile(10,6,6,6,cream);rect(12,8,2,2,'00000000');tile(1,5,11,9,mint);rect(2,6,9,2,'a56455');rect(2,8,9,1,cream);rect(1,14,13,1,ink)
    for x in [4,8]:line([(x,4),(x-1,2),(x,1)],'d6a885')
    store('coffee')
    start();rect(7,6,2,9,leaf);oval(2,10,6,4,mint);oval(9,10,6,4,leaf)
    for x,y in ((5,0),(1,4),(9,4),(3,7),(7,7)):tile(x,y,6,5,rose)
    oval(5,4,6,5,gold);rect(6,5,2,1,cream);store('flower')
    start();tile(1,2,14,13,cream);rect(2,3,12,3,rose)
    for x in [4,10]:rect(x,0,2,4,ink)
    heart(5,7,rose);store('date')
    start()
    for i in range(8):
        a=i*math.pi/4;x=int(8+5*math.cos(a));y=int(8+5*math.sin(a));box(x-2,y-2,5,5,ink)
    oval(2,2,13,13,ink);oval(3,3,11,11,mint);oval(5,5,7,7,ink);oval(6,6,5,5,cream);store('settings')
    start();tile(1,6,14,9,rose);tile(0,4,16,5,light)
    for x in [3,8]:tile(x,0,5,6,gold)
    rect(7,4,2,10,gold);store('gift')
    start()
    for idx,c in [(0,ink),(1,gold)]:
        pts=[]
        for i in range(10):
            a=math.pi*i/5-math.pi/2;r=(8 if i%2==0 else 4.3)-idx
            pts.append((round(7.5+r*math.cos(a)),round(8+r*math.sin(a))))
        poly(pts,c)
    rect(6,6,2,1,cream);store('star')
    start();tile(2,2,12,12,gold);oval(4,4,8,8,'ec985a');bloom(8,8,cream);store('coin')
    start();tile(4,1,8,10,'d6b59c');rect(6,3,4,4,'00000000');tile(2,6,12,9,gold);rect(7,9,2,3,ink);store('lock')
    start();tile(1,3,14,11,cream);line([(2,4),(8,9),(13,4)],'c68678');heart(5,7,rose);store('note')
    for i,c in enumerate(['f496a7','91ac7c','9581c9','c28f6f','72c4d5','ba9ce3','a6bc80','c44f69']):
        start();tile(1,1,14,14,c);bloom(6,6,cream);star(10,10,gold);store('theme'+str(i))
def cotton():
    canvas(64,64)
    rand=random.Random(88)
    for y in range(64):
        for x in range(64):
            t=rand.choice([239,244,249,254,255])-(7 if x%4==1 and y%2==0 else 0)
            dot(x,y,('%02x'%t)*3)
    image.save(OUT.parent.parent/'entity/cotton.png')
if __name__=='__main__':meadow();icons();cotton()
