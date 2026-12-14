"""A die-cut sticker and illustrated trading card for each garden discovery and milestone."""
from craft_art import *
from PIL import ImageFilter
import petalborn_art as origin
from math import sin
import random
ink='#512b4d';wood='#984663';cream='#fff8df';sun='#ffce60';rose='#fd7e93';white='#fffdf3'
def read(p):return Image.open(p).convert('RGBA')
def fit(sprite,side):
    im=sprite.crop(sprite.getbbox())
    sc=min(side/im.width,side/im.height)
    return im.resize((round(im.width*sc),round(im.height*sc)),Image.Resampling.NEAREST)
def outline(pic,n,c):
    outline=Image.new('RGBA',pic.size,c)
    outline.putalpha(pic.getchannel('A').filter(ImageFilter.MaxFilter(n*2+1)))
    outline.alpha_composite(pic)
    return outline
def sticker(im):
    im=fit(im,39)
    page=Image.new('RGBA',(48,48))
    page.alpha_composite(im,((48-im.width)//2,(48-im.height)//2))
    return outline(outline(outline(page,1,ink),2,white),1,ink)
def animal(i):
    # Small individual embroidered portraits of the player companions.
    im=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(im)
    def box(p,c,b=None):d.rectangle(p,c,b)
    fur=['#ffcfdf','#f2aa54','#ffb1ce','#c69cef','#ff9975','#cf8a67'][i]
    snout=['#fff0ea','#ffe4ad','#fff9ed','#ffd2aa','#fff6e4','#ffa989'][i]
    if i==5:
        for x in (6,23):
            box((x,4,x+2,15),'#774654',ink)
            box((x-5,2,x+7,7),sun,ink)
            for a in (-5,0,5):box((x+a,0,x+a+2,5),cream,ink)
    if i==3:
        for x in (0,23):
            d.polygon([(x,6),(x+8,10),(x+7,18),(x+1,23),(x+1,17),(x+3,16),(x,12)],'#91f7f3',ink)
    if i==0:
        for x in (7,19):
            box((x,0,x+5,14),fur,ink);box((x+2,2,x+3,11),rose)
    elif i!=3:
        for x in (4,20):
            y=6 if i==5 else 2 if i in (4,1) else 4
            d.polygon([(x,y),(x+3,y-1),(x+7,y+6),(x+7,15),(x,15)],fur,ink)
            box((x+2,y+3,x+4,12),rose)
    if i==3:
        box((5,6,26,24),fur,ink);box((9,9,22,21),snout)
        box((6,15,25,24),snout,ink);box((8,14,23,20),snout)
        d.polygon([(15,0),(17,4),(21,5),(18,8),(18,11),(15,9),(11,11),(12,7),(10,4),(14,4)],sun,wood)
    else:
        box((5,10,26,25),fur,ink)
        box((6,19,25,24),snout)
        if i==1:box((14,11,17,20),snout)
    for x in (10,19):
        box((x,14,x+2,18),ink);box((x,14,x,15),white)
        box((x-2,19,x+1,20),rose)
    if i==5:box((11,18,20,24),'#ffe6b3',ink)
    if i==2:
        for x in [0,26]:
            for y in (18,21):box((x,y,x+5,y),wood)
    if i!=3:
        box((14,18,17,19),ink);box((15,20,16,21),wood)
    else:box((15,20,17,20),wood)
    d.polygon([(10,24),(16,26),(21,24),(21,29),(16,28),(10,29)],rose,ink)
    box((14,25,17,28),sun,wood)
    return im
def regular(i):
    costume=read(A/f'textures/entity/visitor_{i}.png')
    im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im)
    fur=costume.getpixel((11,13));shirt=costume.getpixel((6,24));collar=costume.getpixel((4,26))
    for x in (5,14):
        y=0 if i==0 else 3
        d.rectangle((x,y,x+4,10),fur,ink);d.rectangle((x+2,y+1,x+3,7),rose)
        if i==4:d.rectangle((x+1,4,x+3,7),ink);d.point((x+1,5),white)
    if i==5:
        for x in (2,16):d.line((x,1,x,4,x+6,4,x+6,0),sun,2)
    if i==3:d.rectangle((5,3,17,7),shirt,ink);d.rectangle((10,1,13,2),collar)
    d.rectangle((6,13,17,23),shirt,ink)
    d.rectangle((3,6,20,19),fur,ink)
    im.alpha_composite(costume.crop((10,10,22,20)).resize((16,12),Image.Resampling.NEAREST),(4,7))
    d.polygon([(7,18),(12,20),(16,18),(15,22),(12,21),(7,22)],collar,ink)
    d.rectangle((11,19,12,21),sun)
    if i in (0,2,5):
        d.rectangle((2,5,8,8),shirt,ink);d.rectangle((5,6,6,7),sun)
    return im
def badge(i):
    if i==0:
        im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im)
        d.polygon([(2,5),(8,10),(12,2),(16,10),(22,5),(19,19),(5,19)],sun,ink)
        d.rectangle((5,16,19,20),'#f6a044',ink)
        d.polygon([(12,8),(15,12),(12,16),(9,12)],'#8c97ff',ink)
        return im
    if i==1:
        im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im)
        for x in (1,15):
            d.ellipse((x,1,x+7,8),'#b77654',ink);d.ellipse((x+2,3,x+5,7),rose)
        d.rounded_rectangle((2,5,21,21),radius=6,fill='#db9359',outline=ink)
        d.ellipse((7,12,16,19),cream)
        for x in (6,15):
            d.rectangle((x,9,x+2,12),ink);d.point((x,9),white)
        d.rectangle((10,13,13,14),ink)
        d.polygon([(6,18),(12,20),(17,18),(17,23),(12,21),(6,23)],rose,ink)
        return im
    if i==2:
        im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im)
        d.polygon([(0,5),(6,10),(12,4),(18,5),(23,10),(23,15),(14,19),(6,14),(0,19)],'#6fdadb',ink)
        d.polygon([(7,9),(13,5),(16,6),(11,16),(8,14)],'#f48590',ink)
        d.rectangle((18,9,20,11),ink);d.point((18,9),white)
        return im
    if i==3:
        im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im)
        d.rectangle((1,3,22,20),'#58517b',ink);d.rectangle((4,6,19,17),'#ffbcad',white)
        d.polygon([(9,8),(9,15),(16,12)],ink)
        for x in range(3,21,4):d.point((x,4),white);d.point((x,19),white)
        return im
    return read(ART/(['bloom/ribbon_primrose','fragrance/29','house','coffee','camera'][i-4]+'.png'))
def subject(i):
    if i>=42:return origin.motif(origin.NAMES[i-42])
    if i<8:return read(ART/f'festival/seal_{i}.png')
    if i<20:return read(ART/'field'/(['rose','azure','amber','clover','dusk','moon','lantern','lady','squirrel','hedgehog','mouse','badger'][i-8]+'.png'))
    if i<27:return regular(i-20)
    if i<33:return animal(i-27)
    return badge(i-33)
def serial(g,i):
    # Three-wide stitched numerals
    digits=['75557','26227','71747','71717','55711','74717','74757','71111','75757','75717']
    for n,t in enumerate('%02d'%i):
        for y,row in enumerate(digits[int(t)]):
            for x in range(3):
                if int(row)&(4>>x):g.point((9+n*4+x,54+y),cream)
def story(i,seal):
    # A little gilded theatre surrounds the keepsake. Five points recall the five growth stages.
    k=i-42
    deep,main,pale=["#"+x[k] for x in (origin.DEEP,origin.MAIN,origin.LIGHT)]
    im=Image.new("RGBA",(64,64))
    g=ImageDraw.Draw(im)
    for edge,tint in enumerate([ink,deep,main,deep,cream,deep]):
        g.rounded_rectangle((edge,edge,63-edge,63-edge),radius=max(0,6-edge),fill=tint)
    scene=read(ART/"origins"/(origin.NAMES[k]+".png"))
    scene=scene.crop((32,0,160,110)).resize((50,43),Image.Resampling.NEAREST)
    im.alpha_composite(scene,(7,8))
    for x in (6,57):
        g.line((x,6,x,52),sun)
        g.line((x,6,x,42),pale)
        for y in (13,25,37,48):
            g.polygon([(x-2,y),(x,y-2),(x+2,y),(x,y+2)],main,deep)
            g.point((x,y),white)
    g.line((6,7,57,7),pale)
    g.line((6,51,57,51),sun)
    for x in (6,57):
        for y in (7,51):
            g.ellipse((x-2,y-2,x+2,y+2),sun,ink)
            g.point((x,y),white)
    for x,y in ((15,17),(47,16),(15,42),(45,39)):
        g.line((x-2,y,x+2,y),cream)
        g.line((x,y-3,x,y+3),cream)
        g.point((x,y),sun)
    face=fit(seal,30)
    im.alpha_composite(face,((64-face.width)//2,28-face.height//2))
    serial(g,i+1)
    for x in range(23,57,7):
        g.polygon([(x-2,56),(x,54),(x+2,56),(x,58)],sun)
        g.point((x,55),white)
    return im

def card(i,seal):
    if i>=42:return story(i,seal)
    group=0 if i<8 else 1 if i<20 else 2 if i<27 else 3 if i<33 else 4
    night=i in (2,3,4,5,7,12,13,14,17,18,19,33,36)
    main,light,dark,grass=[
        ('eb7789','ffe0bb','8c375e','fcaf9a'),('68b9a3','d3f0c6','2a565d','91c969'),
        ('eb974e','fff1ba','8e4752','b58256'),('a38bea','ffe5f5','644779','cf99c8'),
        ('638ede','c0fafa','373377','a07ac5')][group]
    im=Image.new('RGBA',(64,64));g=ImageDraw.Draw(im)
    r=random.Random(i)
    def rect(a,c):g.rectangle(a,c)
    rect((2,0,61,63),ink);rect((0,2,63,61),ink);rect((1,1,62,62),ink)
    rect((2,2,61,61),'#'+main);rect((3,3,60,60),'#'+dark);rect((4,4,59,59),cream)
    rect((5,5,58,58),'#'+dark)
    if group==0:
        scene=read(ART/f'festival/{i}.png').crop((34,1,110,72)).resize((52,46),Image.Resampling.NEAREST)
        im.alpha_composite(scene,(6,6))
    else:
        rect((6,6,57,51),'#'+('424581' if night else '93d3e2'))
        sky='#7462aa' if night else '#bfede4'
        rect((6,24,57,35),sky);rect((6,36,57,51),'#'+grass)
        g.ellipse((38,10,49,21),cream if night else sun)
        if night:g.ellipse((42,8,51,18),'#424581')
        if group==2:
            rect((6,6,57,14),'#'+main)
            for x in range(6,55,8):
                rect((x,6,x+3,13),cream)
                rect((x,14,x+3,15),'#'+light)
            for x in (8,53):
                rect((x,15,x+2,45),'#'+dark);rect((x-1,24,x+3,28),cream)
            rect((6,41,57,51),'#'+dark);rect((6,42,57,44),'#'+light)
        else:
            for u in range(5):
                x=11+10*u;h=r.randrange(5,13)
                g.polygon([(x-5,36),(x,36-h),(x+5,36)],'#'+('5e7f92' if night else '8ac398'))
            if group==1:
                for x in (10,14,49,54):
                    h=r.randint(7,18)
                    rect((x-1,35,x,42),'#664452')
                    g.polygon([(x-3,38),(x,38-h),(x+3,38)],'#'+dark)
            for t in range(21):
                x,y=r.randrange(8,55),r.randrange(40,50)
                rect((x,y,x+1,y),r.choice([cream,rose,'#'+dark]))
        for n in range(16):
            x,y=r.randrange(8,54),r.randrange(7,32)
            g.point((x,y),white)
    # Flecks of gilding down the sides.
    for x in (3,60):
        for y in range(7,57,5):rect((x,y,x,y+1),sun)
    for x,y in ((5,5),(58,5),(5,58),(58,58),(11,20),(52,36)):
        g.line((x-2,y,x+2,y),cream);g.line((x,y-2,x,y+2),cream);g.point((x,y),sun)
    size=42 if group!=1 else 48
    seal=fit(seal,size)
    im.alpha_composite(seal,((64-seal.width)//2,30-seal.height//2))
    serial(g,i+1)
    for x in range(21,53,6):
        g.polygon([(x,56),(x+1,54),(x+3,56),(x+1,58)],sun if x<=21+group*6 else '#'+main)
    return im
motifs=[[".##...##.","#pp#.#pp#","#pww#ppp#","#pwppppp#",".#ppppp#.","..#ppp#..","...#p#...","....#...."],
        ["...www...","..wwwww..","wwwwwwwww","wwwyyywww","wwyyyyyww","wwwyyywww","wwwwwwwww","..wwwww..","...www..."],
        ["....#....","...#y#...","...#y#...","###yyy###","#yyyyyyy#",".#yyyyy#.","..#yyy#..",".#yy#yy#.",".###.###."],
        ["..pp.pp..","..pp.pp..","pp.....pp","pp..p..pp","...ppp...","..ppppp..",".ppppppp.",".ppp.ppp."],
        ["###...###","#pp#.#pp#","#pw###wp#","#pp#y#pp#","#pp###pp#","###p.p###","..pp.pp..",".pp...pp."],
        ["....gggg.","...ggggg.","..g..g...","..g...g..",".###.###.","#wpp#wpp#","#ppp#ppp#","#ppp#ppp#",".###.###."],
        ["...yyyy..","..yyy....",".yyy...w.","yyy...www","yyy....w.","yyy.....y",".yyy...yy","..yyyyyy.","...yyyy.."],
        [".##...##.","#yy###yy#",".#yyyyy#.","#yyyyyyy#","#y#yyy#y#","#yywwwyy#","#yyw#wyy#",".#yyyyy#.","..#####.."],
        [".w.w.w...",".w.w.w...","#######..","#bbbbb###","#wwwww#w#","#wwpww###","#wwwww#..",".#####..."]]
for i,m in enumerate(motifs):
    pix=Image.new('RGBA',(9,9))
    for y,line in enumerate(m):
        for x,ch in enumerate(line):
            if ch=='.':continue
            color={'p':'f15887','w':'fff9e5','y':'ffc254','g':'57a679','b':'96533a','#':'56304a'}[ch]
            pix.putpixel((x,y),shade(color,0)+(255,))
    save(sticker(pix),ART/'stickers'/f'start_{i+1}.png')
cases=[]
for i in range(42+len(origin.NAMES)):
    seal=sticker(subject(i))
    save(seal,ART/'stickers'/f'{i}.png')
    paper=card(i,seal)
    path='item/cards/'+str(i)
    save(paper,A/('textures/'+path+'.png'))
    save(paper,ART/'cards'/f'{i}.png')
    write(A/('models/'+path+'.json'),dict(parent='minecraft:item/generated',textures=dict(layer0=P+path)))
    cases.append({'when':str(i),'model':dict(type='minecraft:model',model=P+path)})
write(A/'items/keepsake_card.json',dict(model=dict(type='minecraft:select',property='minecraft:custom_model_data',index=0,cases=cases,fallback=cases[0]['model'])))
names({'item.pastelpetal.keepsake_card':'Keepsake Card'})
print(len(cases),'illustrated cards with matching stickers')
