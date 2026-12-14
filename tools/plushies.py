"""Twelve hand-stitched toys and six interchangeable fabric trims."""
from craft_art import *

toys=[('fox','Orchard Fox','orange','apricot'),('moose','Maple Moose','brown','caramel'),
      ('corgi','Honey Corgi','yellow','honey'),('fairy','Twinkle Fairy','pink','violet'),
      ('frog','Rainy Frog','lime','leaf'),('bee','Pollen Bee','black','sun'),
      ('hedgehog','Chestnut Hedgehog','gray','coffee'),('penguin','Pebble Penguin','blue','navy'),
      ('capybara','Yuzu Capybara','light_gray','russet')]
base=dict(apricot='ec8e64',caramel='b97855',honey='efac54',violet='aa87dd',leaf='93c96a',sun='ffce57',
          coffee='835153',navy='4c517e',russet='cb8a57',milk='fff6e5',pink='ffb7ad',pearl='fffafe',
          cream='ffdeab',dark='553345',gold='ffc556',choc='804237',skyblue='cce7ff',mintleaf='508d61',
          frost='e7faff',marmalade='ff8b36',plum='854795',blush='ec7496',lime='c6e68d')
trims=dict(sakura='ff92b1',lavender='b99bf1',mint='7de3ca',peach='fea37b',buttercream='ffdb73',sky='7dc8f4')
classics={'bunny':'fff8ed','bear':'ce8766','cat':'efdbce'}
for animal,fur in classics.items():
    toys.append((animal,animal.title(),None,animal+'_sakura'))
    for key,hem in trims.items():
        amount=0.62 if animal=='bunny' else .40 if animal=='bear' else .49
        base[animal+'_'+key]=bytes(round(x*(1-amount)+y*amount) for x,y in zip(bytes.fromhex(fur),bytes.fromhex(hem))).hex()
def cloth(col,t):
    r=random.Random(col)
    im=Image.new('RGB',(16,16))
    for y in range(16):
        for x in range(16):
            stitch=16 if (x+3*y)%9==0 and y%3==1 else -10 if (x+2*y)%9==5 and y%4==2 else 0
            im.putpixel((x,y),shade(col,r.randint(-5,5)+stitch))
    if t.startswith('hem_'):
        for x in range(0,16,4):
            for y in range(1,16,4):
                for i in (x,x+1):im.putpixel((i,y),shade(col,56))
    return im
tx={}
for key,col in dict(base,**{'hem_'+k:v for k,v in trims.items()}).items():
    save(cloth(col,key),A/'textures/block/plush'/(key+'.png'))
    tx[key]=P+'block/plush/'+key
tx['hem']=tx['hem_sakura']

def face(animal,color):
    im=cloth(base[color],color).resize((24,18),Image.Resampling.NEAREST)
    d=ImageDraw.Draw(im)
    def box(x,y,X,Y,c):d.rectangle((x,y,X,Y),'#'+base[c])
    def eye(x,y):
        box(x,y,x+2,y+4,'dark');box(x,y,x,y+1,'pearl');box(x+2,y+3,x+2,y+4,'choc')
        box(x-1,y+5,x+2,y+6,'pink');box(x,y+5,x,y+6,'blush')
    if animal=='bunny':
        box(0,7,23,17,'milk')
        box(6,5,17,17,'milk');box(10,3,13,5,'milk')
    if animal=='cat':
        for x in [7,11,15]:box(x,1,x+1,5 if x==11 else 4,'cream' if 'peach' in color else 'choc')
        for x in [0,20]:
            box(x,10,x+3,10,'choc');box(x,13,x+3,13,'choc')
    if animal=='bear':
        for x in (4,16):box(x,5,x+3,5,'cream')
    if animal=='corgi':
        for y in range(18):
            s=1 if y<6 else 2 if y<10 else min(11,2+2*(y-9))
            box(11-s,y,12+s,y,'milk')
    if animal=='fox':
        for i in range(6):
            box(0,9+i,i+2,17,'milk');box(21-i,9+i,23,17,'milk')
        box(0,14,23,17,'milk')
    if animal in ('hedgehog','fairy','penguin'):
        col='milk' if animal!='fairy' else 'cream'
        box(2,6,21,16,col);box(1,8,22,14,col);box(4,3,19,17,col)
        if animal=='penguin':
            box(10,3,13,4,'navy');box(11,5,12,5,'navy')
        if animal=='fairy':
            box(3,2,19,4,'violet');box(4,4,6,6,'violet');box(5,7,5,7,'violet')
            box(7,2,12,5,'violet');box(8,4,9,6,'violet');box(14,4,17,5,'violet')
            box(15,1,16,6,'cream');box(13,3,18,4,'cream');box(15,3,16,4,'pearl')
    if animal=='capybara':
        for x in (4,16):
            box(x,8,x+3,9,'dark');box(x,10,x+2,10,'pink')
    elif animal=='frog':
        box(2,7,5,8,'pink');box(18,7,21,8,'pink')
    else:
        for x in (5,16):eye(x,7)
    if animal in ('fairy','frog','bee'):
        y=9 if animal=='frog' else 11
        box(10,y+1,13,y+1,'dark');box(9,y,9,y,'dark');box(14,y,14,y,'dark')
    if animal in ('bunny','cat'):
        box(10,10,13,10,'choc');box(11,10,12,11,'blush')
        box(11,12,12,12,'dark');box(9,13,14,13,'dark');box(8,12,8,12,'dark');box(15,12,15,12,'dark')
        if animal=='bunny':box(11,14,12,15,'pink')
    if animal=='penguin':
        box(10,11,13,13,'gold');box(11,13,12,14,'marmalade')
    if animal in ('corgi','moose','fox'):
        for x in (5,16):box(x,4,x+2,4,'cream')
    for x in range(1,24,3):
        if x not in (10,13):box(x,1,x+1,1,'cream' if color not in ('navy','coffee') else 'russet')
    # Fit 24 x 18 pixels into a 32px tile with a four-sided bleed for mipmapping.
    tile=Image.new('RGB',(32,32))
    for x in range(32):
        for y in range(32):tile.putpixel((x,y),im.getpixel((max(0,min(x-4,23)),max(0,min(y-7,17)))))
    key=(color if animal in classics else animal)+'_face'
    save(tile,A/'textures/block/plush'/(key+'.png'))
    return P+'block/plush/'+key

def sew(animal,label,wool,col):
    m=[]
    def b(*args,**kw):cube(m,*args,**kw)
    # A pear-shaped body, small paws and contrasting belly.
    b(col,4.6,.2,5.2,11.4,6.9,11.6)
    b('cream' if animal=='capybara' else 'milk',5.2,.65,5,10.8,5.2,5.3)
    b(col,5,0,5.5,11,1,11)
    for x in (3.5,9.65):
        paw='marmalade' if animal=='penguin' else 'choc' if animal in ('capybara','moose','fox','hedgehog') else col
        b(paw,x,.05,3.3,x+2.85,2.38,6.5)
        if animal!='penguin':b('cream',x+.56,.55,3.2,x+2.3,1.55,3.35)
    for x in (3.28,10.62):b(col,x,2.3,4.62,x+2.1,5.36,7.55)
    b('hem',4.1,4.8,4.28,11.9,5.9,11.7)
    b('hem',5.46,3.9,3.76,7.65,5.26,4.5);b('hem',8.35,3.9,3.76,10.54,5.26,4.5)
    b('gold',7.39,3.92,3.45,8.61,5.22,4.51)
    # White eye highlights, blush, embroidery. The front UV is the whole face.
    b(col,3.2,5.55,3.55,12.8,12.75,12,full=['north'],north='face')
    m[-1]['faces']['north']['uv']=[2,3.5,14,12.5]
    b(col,3.8,12.64,4.1,12.2,13.18,11.66)
    if animal in ('fox','corgi','hedgehog','capybara','moose'):
        w=3.1 if animal in ('capybara','moose') else 1.8
        b('caramel' if animal=='capybara' else 'cream' if animal=='moose' else 'milk',8-w,5.83,2.5,8+w,8.73,4)
        if animal=='moose':
            for x in (6,9):b('choc',x,7.2,2.32,x+1,8.18,2.6)
        else:
            b('dark',7.13,7.93,2.19,8.87,8.91,2.8)
            b('choc',7.78,7,2.37,8.22,8.2,2.57)
            if animal=='corgi':b('blush',7.39,6.32,2.31,8.61,7.2,2.58)
    if animal in ('fox','corgi','capybara','moose','hedgehog'):
        for x in (3.19,10.21):
            pointed=animal in ('fox','corgi')
            b(col,x,12.07,5,x+2.6,14.92 if pointed else 13.91,7.55)
            b('choc' if animal=='capybara' else 'pink',x+.55,12.33,4.88,x+2.03,14.25 if pointed else 13.44,5.26)
            if pointed:
                b('coffee' if animal=='fox' else col,x+.37,14.82,5.11,x+2.16,15.67,7.4)
    if animal=='bunny':
        for x in (4.04,9.34):
            b(col,x,12,6.01,x+2.62,16.64,8.51)
            b(col,x+.43,16.42,6.07,x+2.19,17.27,8.47)
            b('hem',x+.55,13.01,5.91,x+2.07,16.14,6.31)
            b('milk',x+.77,13.28,5.86,x+1.29,15.64,6.08)
        b('milk',6.32,1.31,10.55,9.68,4.42,13.22)
        b('hem',8.53,11.53,3.12,10.05,13.02,4.54)
        b('hem',10.89,11.53,3.12,12.41,13.02,4.54)
        b('milk',9.98,11.78,3,10.96,12.84,4.26)
    elif animal=='cat':
        for x in (3.18,9.97):
            b(col,x,12.03,5.11,x+2.85,14.1,7.55)
            b(col,x+.56,14,5.24,x+2.29,15.03,7.31)
            b('hem',x+.62,12.66,4.91,x+2.23,13.71,5.48)
            b('hem',x+.98,13.61,5.05,x+1.78,14.52,5.38)
        b(col,10.51,.83,9.66,14.22,2.36,11.66)
        b(col,12.51,2.01,9.41,14.35,6,11.62)
        b('hem',12.45,3.62,9.32,14.41,4.46,11.68)
        b('milk',12.48,5.72,9.34,14.31,7.03,11.51)
        b('dark',7.82,4.15,3.34,8.18,4.83,3.51)
    elif animal=='bear':
        for x in (2.45,10.18):
            b(col,x,11.8,5.24,x+3.37,14.5,8.3)
            b(col,x+.53,14.31,5.36,x+2.84,15.07,8.21)
            b('cream',x+.54,12.68,5.05,x+2.83,14.32,5.4)
        b('cream',6.06,6.06,2.61,9.94,9.03,4.06)
        b('dark',7,8.05,2.36,9,8.86,2.84)
        b('choc',7.78,7.08,2.41,8.22,8.32,2.57)
        b('choc',7.24,6.93,2.43,8.76,7.27,2.63)
        b(col,6.87,1.88,10.44,9.13,4.06,12.85)
    elif animal=='moose':
        for s in (-1,1):
            x=8+4.4*s
            b('cream',x-3,13.05,8,x+3,14.21,9.81)
            for part in (-1.88,0,2.46):
                a=x+part*s-.6
                b('cream',a,14.1,8,a+1.2,15.2+part*.29,9.81)
            b('cream',x-.37,12.25,8.2,x+.83,13.71,9.5)
    elif animal=='fox':
        b(col,9.6,1.4,10.4,13.3,4.1,14.35)
        b(col,11.8,3.6,10.82,14.36,6.7,14)
        b('milk',12.07,6.42,11.03,14.28,8.28,13.7)
    elif animal=='frog':
        for x in (3.46,9.3):
            b(col,x,11.5,4,x+3.24,14.78,7.3)
            b('milk',x+.25,11.73,3.36,x+3,14.55,4.5)
            b('dark',x+.84,12.14,3.11,x+2.42,14.37,3.58)
            b('pearl',x+1,13.66,3,x+1.59,14.22,3.3)
        b('mintleaf',6.42,13,6.4,9.89,13.52,9.91)
        b('pink',7,13.4,6.7,9.1,14.25,8.67)
    elif animal=='capybara':
        b('marmalade',6.5,12.97,6,9.5,15.24,9)
        b('mintleaf',7.9,15.15,6.84,10.18,15.77,8.3)
        b('gold',7,14.35,5.89,7.6,14.97,6.12)
    elif animal in ('bee','fairy'):
        for x in (.63,11.68):
            b('skyblue',x,4,9,x+3.69,9.12,10.4)
            b('frost',x+.9,5.8,8.8,x+2.39,8.16,9.25)
            b('frost',x+.86,2.31,9.3,x+3,4.2,10.2)
        for x in (5.29,9.93):
            b('dark' if animal=='bee' else 'gold',x,13,6,x+.76,14.86,6.8)
            b('hem',x-.38,14.22,5.69,x+1.13,15.54,7.1)
        if animal=='bee':
            b('dark',4.43,2.39,4.8,11.57,3.42,11.8)
            b('dark',5,1,11,11,1.85,11.95)
        else:
            b('hem',4.36,1,4.7,11.64,2.68,11.91)
            for x in (3.09,11.14):b('violet',x,4.9,3.51,x+1.77,7.68,5.7)
    elif animal=='hedgehog':
        for x in (3.2,5.85,8.5,11.15):
            for y in (4.8,7.27,9.74,12.21):
                b('caramel',x,y,10.43,x+1.66,y+1.91,13.17)
                b('coffee',x+.38,y+1.86,11.07,x+1.33,y+2.42,12.7)
    elif animal=='penguin':
        b('hem',2.9,11.8,3.29,13.1,13.41,12.51)
        b('hem',3.72,13.17,4,12.27,14.6,11.78)
        b('milk',7,14.5,6.33,9,15.98,8.5)
    tag=animal+'_plushie'; root=tag+'_sakura' if animal in classics else 'plush/'+animal
    s=min(.84,10.8/max(v['to'][1] for v in m))
    model(root,m,dict(tx,face=face(animal,col)),col,dict(rotation=[17,148,0],translation=[0,.55,0],scale=[s]*3))
    variants={}
    for key in trims:
        variant=root if key=='sakura' else root+'_'+key
        if animal in classics:variant=tag+'_'+key
        if key!='sakura':
            updated=dict(hem=tx['hem_'+key])
            if animal in classics:
                tint=animal+'_'+key
                updated[col]=tx[tint]
                updated['face']=face(animal,tint)
            write(A/'models/block'/(variant+'.json'),dict(parent=P+'block/'+root,textures=updated))
        for i,f in enumerate(['north','east','south','west']):
            variants[f'color={key},facing={f}']=dict(model=P+'block/'+variant,y=i*90)
    if animal in classics:return # Preserve established recipe, drop, translation and item IDs
    write(A/'blockstates'/(tag+'.json'),dict(variants=variants))
    item(tag,'block/'+root)
    drops(tag)
    names({'block.pastelpetal.'+tag:label+' Plushie'})
    recipe(tag,[' S ','WWW',' PC'],dict(S='string',W=wool+'_wool',P='white_wool',C='pink_dye'))
for toy in toys:sew(*toy)
print('Sewn',len(toys),'toys in',len(trims),'colorways')
