"""Layered pixel recipes for the café kitchen. No raster imports."""
from PIL import Image, ImageDraw
from pathlib import Path
from workshop import write, A, ROOT, rgb
import json

lang=json.loads((A/'lang/en_us.json').read_text(encoding='utf8'))
ink='523344'
bark='8f4b39'
caramel='d78049'
honey='ffbd64'
cream='fff0cc'
milk='fffaf4'
rose='e44368'
blush='ffacb6'
leaf='6da15c'
berry='904895'
melon='f7896c'
ocean='55aac2'
plum='72467b'
pistachio='b0d886'
def start():
    global im,g
    im=Image.new('RGBA',(32,32))
    g=ImageDraw.Draw(im)
def rect(c,*pos):g.rectangle(pos,'#'+c)
def oval(c,*pos):g.ellipse(pos,'#'+c)
def path(c,*pos,width=1):g.line(pos,'#'+c,width=width)
def poly(c,*pos):g.polygon(pos,'#'+c)
def roundrect(c,*pos,r=2):g.rounded_rectangle(pos,r,'#'+c)
def asset(key):
    stem='atelier/'+key
    path=A/'textures/item'/(stem+'.png');path.parent.mkdir(exist_ok=True,parents=True);im.save(path)
    write(A/'models/item'/(stem+'.json'),{'parent':'minecraft:item/generated','textures':{'layer0':'pastelpetal:item/'+stem}})
    return {'type':'minecraft:model','model':'pastelpetal:item/'+stem}
def sticker(id,label):
    write(A/'items'/(id+'.json'),dict(model=asset(id)))
    lang['item.pastelpetal.'+id]=label
def spark(x,y,col=milk):
    rect(col,x-1,y,x+1,y);rect(col,x,y-2,x,y+2)
def heart(x,y,t):
    for i,s in enumerate(['01010','11111','11111','01110','00100']):
        for j,c in enumerate(s):
            if c=='1':rect(t,x+j-2,y+i-2,x+j-2,y+i-2)
def fruit(x,y,c=rose):
    oval(ink,x-3,y-3,x+3,y+3);oval(c,x-2,y-2,x+2,y+2)
    rect(cream,x-1,y-1,x-1,y);rect(blush,x+1,y+1,x+1,y+1)
    rect(leaf,x,y-4,x+1,y-2);rect(pistachio,x-2,y-3,x,y-3)
def rosette(x,y,c=milk):
    oval(ink,x-3,y-2,x+3,y+2);oval(c,x-2,y-1,x+2,y+1);rect(c,x-1,y-3,x+1,y)
    rect(cream,x-2,y+1,x,y+1);rect(c,x,y-4,x+1,y-3)
def cherry(x,y):
    path(leaf,x,y,x+1,y-3,x+4,y-5);oval(ink,x-2,y-1,x+2,y+3);oval(rose,x-1,y,x+1,y+2);rect(milk,x-1,y,x-1,y)
def plate():
    oval(plum,2,18,29,30);oval('a0a2c8',3,19,28,29);oval(milk,3,17,28,27)
    oval('ffc6bc',6,19,25,26);oval(cream,6,18,25,25)
def layer(group,index,variants):
    cases=[]
    for name,fn in variants:
        start();fn()
        cases.append({'when':name,'model':asset(group+'_'+str(index)+'_'+name)})
    return dict(type='minecraft:select',property='minecraft:custom_model_data',index=index,cases=cases,fallback=cases[0]['model'])

def drinks():
    def fill(a,b):
        poly(ink,5,9,26,9,23,27,21,29,10,29,8,27)
        poly(a,7,10,24,10,22,26,20,27,11,27,9,26)
        poly(b,9,18,23,18,22,26,20,27,11,27,9,26)
        path(cream,8,16,11,16,13,17,18,17,21,16,23,16)
        rect(milk,9,11,10,15);rect(cream,10,17,10,20);rect(milk,11,22,11,22)
    liquid=[(k,lambda a=a,b=b:fill(a,b)) for k,a,b in [('berry','ffb9c0','ec6d88'),('matcha','d4e997','8cc463'),('mocha','d59872','985039'),('honey','ffe694','e9983a'),('orchard','ffd9ac','ff9965'),('twilight','c4acee','837cce')]]
    def base(t,u):
        oval(ink,5,6,26,13);oval(u,6,7,25,12);oval(t,8,8,23,11)
        path(milk,10,9,13,9,14,10,17,10,18,9,21,9)
    tops=[(k,lambda a=a,b=b:base(a,b)) for k,a,b in [('milk',cream,milk),('coffee',bark,honey),('tea','a5653e','ffde94'),('soda','6fc8da','defaff')]]
    def garnish(i):
        if i==0:
            path(ink,20,9,22,2,27,2,width=4);path(blush,20,9,22,2,27,2,width=2);rect(milk,21,5,22,6)
        elif i==1:
            for x,y in [(10,7),(15,7),(20,6),(13,5),(17,4)]:rosette(x,y)
        elif i==2:
            for x,y in [(11,25),(14,24),(17,25),(20,24),(19,21),(12,21),(15,20)]:
                oval(ink,x-1,y-1,x+1,y+1);rect(bark,x,y-1,x,y-1)
            path(ink,18,9,21,1,width=4);path(rose,18,9,21,1,width=2)
        elif i==3:
            fruit(14,6);fruit(20,6)
        else:
            for x,y in [(10,6),(15,4),(21,7)]:spark(x,y,'fff484')
            spark(24,3,cream)
    accents=[(k,lambda i=i:garnish(i)) for i,k in enumerate(('plain','cream','pearls','fruit','starlight'))]
    def cup(i):
        if i==0:
            rect(milk,6,12,7,18);rect(cream,24,13,24,17)
            rect(milk,10,27,20,27);heart(16,18,rose)
        elif i==1:
            rect(ink,25,12,29,20);rect('00000000',25,14,27,18);path(honey,25,13,28,13,28,19,24,19)
            rect(leaf,8,14,23,20);rect(pistachio,9,14,22,19);heart(16,16,milk)
        elif i==2:
            rect(ink,7,13,24,20);rect('955ab5',8,14,23,19);spark(14,16);spark(19,17,cream)
            rect('d1b9ee',10,26,21,27)
        else:
            rect(cream,8,14,23,20)
            for x in (10,14,18,22):rect(blush,x,14,x+1,20)
            for y in (15,19):rect('ee8587',9,y,22,y)
            heart(16,17,rose)
    cups=[(k,lambda i=i:cup(i)) for i,k in enumerate(('glass','leaf','moon','picnic'))]
    write(A/'items/house_drink.json',dict(model=dict(type='minecraft:composite',models=[layer('drink',0,liquid),layer('drink',1,tops),layer('drink',3,cups),layer('drink',2,accents)])))
    lang['item.pastelpetal.house_drink']='House Drink'
def cakes():
    def sponge(a,b):
        plate();roundrect(ink,4,8,27,25,r=4);roundrect(a,5,9,26,24,r=3)
        rect(b,24,12,26,21);rect(b,22,21,24,23);rect(b,10,24,21,24)
        for x,y in [(7,17),(11,21),(13,16),(17,22),(23,19),(20,16)]:rect(b,x,y,x+1,y)
        path(milk,5,17,7,18,11,19,20,19,24,18,26,17,width=2)
    bases=[(k,lambda a=a,b=b:sponge(a,b)) for k,a,b in [('vanilla',honey,caramel),('cocoa','ad6040','7f4435'),('velvet','de6270','b13953'),('matcha','b3d573','709a5c')]]
    def ice(t,u):
        oval(ink,4,6,27,16);oval(t,5,7,26,15)
        for x,y in [(5,14),(8,17),(12,16),(16,18),(20,17),(24,15)]:
            roundrect(u,x,11,x+2,y,r=1);rect(t,x,11,x+1,y-1)
        path(milk,7,11,11,9,19,9,23,10)
    frostings=[(k,lambda a=a,b=b:ice(a,b)) for k,a,b in [('cream',milk,cream),('berry',blush,'e5738b'),('chocolate',bark,'623546'),('violet','d8b7ef','ac7ece'),('lemon','ffe080','ec913a')]]
    def topping(i):
        if i==0:
            for x,y in [(8,10),(13,9),(18,9),(23,10)]:rosette(x,y)
        elif i==1:
            fruit(10,9);fruit(20,9);rosette(15,7)
        elif i==2:
            for x,y in [(8,11),(12,9),(19,8),(23,10)]:cherry(x,y)
        else:
            for x,y in [(8,9),(15,7),(22,9)]:
                for dx,dy in [(-2,0),(0,2),(2,0),(0,-2)]:oval(blush,x+dx-1,y+dy-1,x+dx+1,y+dy+1)
                oval(honey,x-1,y-1,x+1,y+1)
    accents=[(k,lambda i=i:topping(i)) for i,k in enumerate(('swirl','fruit','cherries','petals'))]
    def detail(i):
        if i==0:heart(16,19,rose)
        if i==1:
            for x in (11,16,21):
                rect(ink,x-1,4,x+1,11);rect('ffd3ba',x,4,x,10)
                oval(honey,x-1,0,x+1,3);rect(milk,x,1,x,2)
        if i==2:
            path(bark,9,9,9,3,21,3,21,9)
            for x,c in [(10,rose),(14,ocean),(18,honey)]:poly(c,x,3,x+3,3,x+1,6)
        if i==3:
            for x,y in [(8,5),(14,3),(21,6),(24,3)]:spark(x,y)
    choices=[(k,lambda i=i:detail(i)) for i,k in enumerate(('heart','candles','flags','stars'))]
    write(A/'items/iced_cake.json',dict(model=dict(type='minecraft:composite',models=[layer('cake',i,v) for i,v in enumerate((bases,frostings,accents,choices))])))
    lang['item.pastelpetal.iced_cake']='Decorated Cake'


# Descriptive flavors and ingredient list also drive the in-game recipe notes.
recipes=[
 ('butter_croissant','Butter Croissant','wheat wheat egg','Flaky pastry with a honey-colored crust.'),
 ('cinnamon_swirl','Cinnamon Swirl','wheat sugar cocoa_beans','Chocolate curls in a soft bun.'),
 ('berry_waffle','Berry Waffle','wheat egg pastelpetal:strawberry','Sweet pockets filled with strawberries.'),
 ('honey_toast','Honey Toast','bread honey_bottle','Golden toast with a runny honey center.'),
 ('peach_mochi','Orchard Mochi','wheat apple sugar','Pillowy rice cakes with an apple center.'),
 ('star_parfait','Starlight Parfait','glass_bottle sweet_berries glow_berries','Fruit, cream and a tiny star.'),
 ('rose_cupcake','Blossom Cupcake','wheat pink_petals sugar','A piped rose with a sugar leaf.'),
 ('cookie_sandwich','Cookie Sandwich','cookie cookie milk_bucket','Two chocolate cookies with cool cream.'),
 ('berry_cheesecake','Berry Cheesecake','milk_bucket wheat sweet_berries','A blackberry ribbon over vanilla cream.'),
 ('dango','Meadow Dango','wheat sugar fern','Three little dumplings on a stick.'),
 ('marble_bun','Marble Bun','wheat cocoa_beans','A cocoa bun with a sleepy bear face.'),
 ('garden_sandwich','Garden Sandwich','bread carrot beetroot','Crisp vegetables between two triangles of bread.'),
 ('sakura_roll','Sakura Roll','wheat pink_petals egg','A swirl of cream and cherry petals.'),
 ('beehive_tart','Beehive Tart','honey_bottle egg wheat','Layers of custard topped with honey.'),
 ('sunshine_sundae','Sunshine Sundae','milk_bucket melon_slice sugar','Watermelon and cream to cool you down.'),
 ('tide_cookie','Sea Glass Cookie','cookie sugar blue_orchid','Blue sugar in a soft shell pattern.'),
 ('lantern_mooncake','Lantern Mooncake','wheat glow_berries egg','A moon motif pressed into golden pastry.'),
 ('pumpkin_bun','Pumpkin Bun','pumpkin wheat sugar','Soft pumpkin pastry with a little stem.'),
 ('midnight_macaron','Midnight Macaron','sugar egg cocoa_beans','Two violet shells with a dusting of stars.'),
 ('snowflake_cocoa','Snowfall Cocoa','milk_bucket cocoa_beans snowball','A warm cup dotted with marshmallows.')]
def icon(i):
    if i not in [5,6,9,14,19]:plate()
    if i==0:
        for x,y,r in [(8,18,5),(24,18,5),(10,14,6),(22,14,6),(16,12,7)]:
            oval(ink,x-r,y-r,x+r,y+r);oval(caramel,x-r+1,y-r+1,x+r-1,y+r-1)
            oval(honey,x-r+1,y-r+1,x+r-2,y+r-2);rect(cream,x-2,y-r+2,x,y-r+2)
    elif i in (1,4,10,12,16,17):
        t=[honey,blush,caramel,'ffb6c8',honey,'ec8841'][(1,4,10,12,16,17).index(i)]
        if i==10:
            for x in (8,23):oval(ink,x-4,6,x+4,14);oval(t,x-3,7,x+3,13)
        oval(ink,4,6,27,26);oval(bark,5,7,26,25);oval(t,5,7,26,23)
        path(cream,8,13,11,10,17,9,width=2)
        if i in (1,12):path(bark if i==1 else milk,6,17,12,21,20,21,24,16,21,11,13,11,10,15,13,18,18,17,17,15,width=2)
        elif i==10:
            for x in (11,20):rect(ink,x,15,x+1,17)
            oval(cream,13,16,18,20);rect(ink,15,17,16,18)
        elif i==17:
            for x in (10,17,23):path(caramel,x,8,x-2,12,x-2,20,x,24,width=2)
            rect(leaf,14,3,17,9)
        elif i==4:fruit(19,10)
        else:
            oval(milk,11,10,20,20);oval(t,15,9,21,17);spark(21,16)
    elif i in (2,3,7,15,18):
        t=berry if i==18 else ocean if i==15 else caramel
        for y in ([15,8] if i in (7,18) else [10]):
            roundrect(ink,4,y,27,y+11,r=5)
            roundrect(t,5,y+1,26,y+10,r=4)
            roundrect(honey if i not in (15,18) else ('cf98fa' if i==18 else '91e6e5'),5,y+1,26,y+8,r=4)
            if i in (7,18):rect(milk,6,17,25,19)
        if i==2:
            for x in range(8,25,4):path(caramel,x,12,x,19)
            for y in (13,17):path(caramel,6,y,25,y)
            fruit(11,11);rosette(16,9)
        elif i==3:
            roundrect(cream,7,11,23,18);rect(honey,12,11,17,20);rect('fff494',13,9,19,14)
        elif i==7:
            for x,y in [(11,11),(20,13),(10,15),(14,14),(22,10)]:rect(bark,x,y,x+2,y+1)
        else:
            for x,y in [(10,12),(16,10),(22,13),(14,16)]:spark(x,y)
    elif i in (5,14):
        rect(ink,14,20,17,28);oval(ink,9,26,22,30);oval('8bcada',10,27,21,29)
        poly(ink,4,10,27,10,20,23,11,23);poly(milk,6,11,25,11,19,21,12,21)
        poly(blush if i==5 else honey,8,15,23,15,21,18,10,18)
        for x,y,t in [(10,10,blush),(19,10,cream),(15,7,'bda9fc' if i==5 else honey)]:oval(ink,x-5,y-4,x+5,y+4);oval(t,x-4,y-3,x+4,y+3)
        cherry(16,6);spark(24,5,'ffe46b')
    elif i==6:
        poly(ink,5,13,26,13,22,28,9,28);poly(blush,7,15,24,15,21,27,10,27)
        for x in (11,15,19):rect(rose,x,16,x+1,25)
        for y,w in [(13,11),(10,9),(7,6),(4,3)]:
            roundrect(ink,16-w,y,16+w,y+4);roundrect(cream,17-w,y+1,15+w,y+3)
        cherry(17,3)
    elif i in (8,13):
        roundrect(ink,4,10,27,25);roundrect(honey,5,11,26,24);roundrect(cream,5,11,26,21)
        oval(ink,4,6,27,16);oval(berry if i==8 else caramel,5,7,26,15)
        for x in (10,16,22):rosette(x,10,blush if i==8 else honey)
        if i==8:fruit(14,7)
        else:rect(cream,14,6,17,9)
    elif i==9:
        path(bark,4,29,24,7,width=3);path(honey,4,29,24,7)
        for x,y,t in [(11,20,pistachio),(18,14,milk),(24,8,blush)]:
            oval(ink,x-5,y-5,x+5,y+5);oval(t,x-4,y-4,x+4,y+4);rect(cream,x-2,y-2,x,y-2)
    elif i==11:
        for y,t in [(18,bark),(16,honey),(14,leaf),(12,rose),(10,caramel),(9,cream)]:poly(t,4,6+y,24,y,28,6+y,24,9+y)
    elif i==19:
        roundrect(ink,19,10,30,22);roundrect(blush,20,11,29,21);roundrect('00000000',21,13,27,19)
        roundrect(ink,3,7,24,27,r=4);roundrect(rose,4,8,23,26,r=4)
        oval(ink,3,5,24,13);oval(bark,4,6,23,12)
        for x,y in [(7,8),(11,6),(17,8)]:roundrect(milk,x,y,x+4,y+3)
        spark(13,19);spark(16,18);spark(10,20);spark(24,3,'9acaed')
def generate():
    drinks();cakes()
    menu=[]
    for i,(id,title,ingredients,desc) in enumerate(recipes):
        start();icon(i);sticker(id,title)
        menu.append(dict(id=id,name=title,ingredients=[k if ':' in k else 'minecraft:'+k for k in ingredients.split()],note=desc,festival=[0,1,6,2,4,3,7,5][i-12] if i>=12 else -1))
    write(ROOT/'pastelpetal/cookbook.json',menu,True)
    start()
    roundrect(ink,3,9,28,27);rect('d08357',4,10,27,26);rect('ffd28e',4,10,26,23)
    rect(ink,2,8,29,15);rect(cream,3,9,28,14);rect(rose,13,8,17,26)
    for x in (11,19):oval(ink,x-5,3,x+5,11);oval(blush,x-4,4,x+4,10);oval(rose,x-3,6,x+3,9)
    heart(15,10,milk);heart(21,19,rose)
    sticker('bakery_box','Bakery Box')
    lang['entity.pastelpetal.visitor']='Woodland Visitor'
    write(A/'lang/en_us.json',lang,True)
if __name__=='__main__':generate()
