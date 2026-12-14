"""The wing patterns, tiny woodland coats and illustrated field notes."""
from craft_art import *
from PIL import ImageOps
kinds=['rose','azure','amber','clover','dusk','moon','lantern','lady','squirrel','hedgehog','mouse','badger']
def cc(s):return '#'+s
k=Image.new('RGBA',(16,16));d=ImageDraw.Draw(k)
d.line((1,14,9,6),'#5e3353',3);d.line((1,14,9,6),'#efb482')
d.polygon([(4,3),(8,0),(13,1),(15,4),(13,9),(8,9),(6,6)],'#dcf4ff','#493758')
d.line((7,4,12,8),'#7bc1c8');d.line((10,1,13,5),'#7bc1c8')
d.line((8,8,13,2),'#7bc1c8')
d.line((6,8,8,10),'#4a3253',4);d.line((6,8,8,10),'#ff7f99',2)
d.line((5,7,10,2,13,1),'#955376',2)
flat('butterfly_net',k,'Butterfly Net')
recipe('butterfly_net',[' SS',' IS','I  '],dict(S='string',I='stick'))
names({'entity.pastelpetal.flutter':'Garden insect','entity.pastelpetal.woodlander':'Woodland visitor'})
schemes=[
    ('633055','ef7191','ffb2b9','fff3cb','f8a144'),('2b356b','599ced','88e4fc','edfffb','455bda'),
    ('4d2932','fe873d','ffbf34','ffefbf','dc533e'),('28615a','50c594','bdeaab','ebfff7','498fa6'),
    ('4c2e61','8c65c0','ba95f5','fff1bd','ed755e'),('597883','92d69e','cde7b0','fff6b5','df8987'),
    ('463453','98c6d7','bbe8e8','fffde7','ffcb4f'),('632b49','dc3545','ff6f66','fff6cf','663044')]
def wings(i,key):
    ink,main,soft,white,gem=map(cc,schemes[i])
    w=Image.new('RGBA',(20,24));d=ImageDraw.Draw(w)
    if i<6:
        tip=i in (0,5)
        shape=[(0,11),(6,12),(13,12),(14,16),(11,19),(7,20),(1,16)]
        if tip:shape=[(0,11),(6,12),(14,12),(14,16),(12,18),(12,22),(10,23),(10,21),(8,18),(5,18),(1,15)]
        d.polygon(shape,main,ink,2)
        d.polygon([(2,12),(11,12),(10,16),(6,16)],soft)
        d.line((2,12,10,18),ink)
        d.rectangle((6,14,9,17),ink);d.rectangle((7,15,8,16),gem)
        d.point((7,15),white)
        if i in (1,3):d.line((4,15,6,17,10,17),white)
        shape=[(0,10),(7,4),(14,1),(18,1),(19,3),(17,10),(12,13),(7,13),(0,12)]
        if i==1:shape=[(0,10),(8,3),(15,2),(18,5),(18,10),(16,12),(10,14),(0,12)]
        if i==5:shape=[(0,9),(7,5),(14,3),(19,5),(17,11),(10,14),(0,12)]
        d.polygon(shape,main,ink,2)
        d.polygon([(1,10),(10,5),(13,4),(14,8),(11,11),(3,11)],soft)
        for x,y in ((4,9),(13,4),(12,10),(8,12)):d.line((0,11,x,y),ink)
        if i==3:
            d.polygon([(6,9),(12,5),(14,7),(11,9)],(220,255,236,95))
        if i in (4,5):
            d.ellipse((8,5,14,11),ink);d.ellipse((9,6,13,10),gem)
            d.ellipse((10,7,12,9),ink);d.point((10,7),white)
        elif i==0:d.line((9,8,12,5,10,8,10,6,12,6),white,2)
        elif i==2:
            for x,y in ((8,6),(11,6),(13,9)):d.rectangle((x,y,x+1,y+1),main)
        for x,y in [(15,5),(15,8),(14,10),(12,12),(10,12),(12,16),(9,18)]:d.point((x,y),white)
    elif i==6:
        d.polygon([(0,10),(6,6),(13,6),(14,8),(13,11),(6,13),(0,12)],soft,ink)
        d.polygon([(0,11),(5,11),(12,14),(11,17),(6,17)],main,ink)
        d.line((1,11,10,8),white)
        d.line((3,12,9,15),soft)
    else:
        d.polygon([(0,8),(4,7),(11,11),(13,17),(10,20),(5,19),(0,12)],soft,ink)
        d.polygon([(0,9),(6,5),(12,7),(15,11),(15,14),(12,15),(5,13),(0,12)],main,ink,2)
        for x,y in [(4,8),(8,10),(11,9)]:d.rectangle((x,y,x+1,y+1),ink)
        d.line((6,6,10,7),white)
    body=Image.new('RGBA',(10,24));g=ImageDraw.Draw(body)
    g.line((4,9,1,4),ink);g.line((5,9,8,4),ink)
    g.line((4,7,5,7),ink,3)
    g.rectangle((3,7,6,12),ink);g.rectangle((4,11,5,17),ink)
    if i>=6:g.ellipse((2,8,7,17),ink)
    if i==6:g.ellipse((2,11,7,17),gem);g.ellipse((3,13,6,16),white)
    elif i==7:g.rectangle((4,12,5,15),soft)
    else:g.line((4,10,4,13),gem)
    g.point((3,7),white);g.point((6,7),white)
    atlas=Image.new('RGBA',(32,32));atlas.paste(w);atlas.paste(body,(21,0))
    save(atlas,A/'textures/entity/field'/(key+'.png'))
    icon=Image.new('RGBA',(48,48))
    icon.alpha_composite(ImageOps.mirror(w),(4,12));icon.alpha_composite(w,(24,12));icon.alpha_composite(body,(19,12))
    if i>=6:icon=icon.crop((7,7,41,41)).resize((43,43),Image.Resampling.NEAREST)
    save(icon,ART/'field'/(key+'.png'))
for i,key in enumerate(kinds[:8]):wings(i,key)
def furry(i,key):
    fur,coat,shine,cream=(
        ('c76640','933a31','f6ab58','ffe6b6'),
        ('ffc992','865347','b57a55','fff0d5'),
        ('d49765','a45e46','f8cb97','ffeccb'),
        ('53536a','343047','707790','f9eed9')
    )[i]
    ears='f9a096'; ink='3d2538'
    im=Image.new('RGB',(64,64));g=ImageDraw.Draw(im)
    r=random.Random(key)
    def box(x,y,X,Y,s):g.rectangle((x,y,X,Y),cc(s))
    def fill(x,y,w,h,s):
        for u in range(x,x+w):
            for v in range(y,y+h):
                im.putpixel((u,v),shade(s,r.randrange(-8,9)))
    fill(0,0,64,64,fur)
    fill(0,16,30,14,coat if i==1 else fur)
    if i==1:
        fill(0,0,28,6,coat)
        for x in range(0,30,3):box(x,17+x%4,x+1,19+x%4,shine)
    else:box(9,24,13,29,cream)
    fill(31,0,16,6,cream)
    box(34,3,37,4,cream);box(35,3,36,3,ink)
    fill(30,8,17,8,coat if i!=3 else ink);box(33,11,34,13,ears)
    if i==3:
        box(8,0,11,12,cream);box(9,2,10,12,cream)
        box(6,9,13,12,cream);box(17,8,24,10,cream)
        box(1,10,5,12,cream);box(14,10,19,12,cream)
        box(6,7,8,10,ink);box(11,7,13,10,ink)
    else:
        box(6,11,13,12,cream);box(8,10,11,11,cream)
    for x in [7,11]:
        box(x,8,x+1,10,ink);box(x,8,x,8,'fffafa')
        if i!=3:box(x if x==7 else x+1,11,x+1 if x==7 else x+2,11,'ec9391')
    fill(32,18,24,17,coat if i!=0 else fur)
    if i==0:
        fill(32,18,24,6,cream);fill(34,24,4,8,shine)
        for x in range(1,20):
            for y in range(2):im.putpixel((32+x,24+x%2+y),shade(shine,-10))
    fill(0,32,16,9,coat);fill(16,34,10,7,ears);fill(28,36,10,9,coat)
    box(30,38,31,38,shine)
    save(im,A/'textures/entity/field'/(key+'.png'))
    # Pocket portrait. Same markings as the 3D animal.
    pic=Image.new('RGBA',(32,32));g=ImageDraw.Draw(pic)
    def rect(x,y,X,Y,c):g.rectangle((x,y,X,Y),cc(c),cc(ink))
    if i==0:
        rect(20,4,29,24,fur);box(21,5,28,9,cream);box(23,11,27,20,shine)
    if i==2:g.line((19,24,28,24,30,20,29,18),cc(ears),2)
    rect(9,12,25,26,coat if i==1 else fur)
    if i==1:
        for x in (14,17,20,23):
            for y in (10,15,20):g.polygon([(x-1,y+2),(x+1,y-1),(x+3,y+3)],cc(shine))
    for x in (9,20):rect(x,24,x+4,27,coat)
    for x in [5,14]:
        rect(x,5 if i==0 else 7,x+4,13,coat);box(x+1,8,x+3,11,ears)
    rect(4,10,19,23,fur)
    head=im.crop((6,6,14,13)).resize((14,12),Image.Resampling.NEAREST)
    pic.paste(head,(5,11))
    box(10,18,13,20,cream);box(11,18,12,19,ink)
    if i==3:box(10,11,13,17,cream)
    save(pic,ART/'field'/(key+'.png'))
for i,key in enumerate(kinds[8:]):furry(i,key)
print('Painted twelve visitors')
