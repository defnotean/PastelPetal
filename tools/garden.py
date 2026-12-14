"""Eight seasonal flowers, a growing window box and twenty-four page specimens."""
from craft_art import *
import math
# id, name, center, petals, trim, silhouette, field note, dye
catalog=[
 ('ribbon_primrose','Ribbon Primrose','ffcc53','ff96ab','da4f7d','heart','Soft pink petals fold into little bows. The orchard smells of almond blossom.','pink'),
 ('honeybell','Honeybell','e67b25','ffdc63','efa936','bell','Listen for bees just after breakfast. A single stem holds three drops of honey.','yellow'),
 ('tide_iris','Tide Iris','ffe589','56dfd9','3e8dc3','iris','Tiny ripples mark the lower petals like waves across a clear pool.','cyan'),
 ('copper_cosmos','Copper Cosmos','7e343a','ff975a','d74736','star','Sparks of orange in the pumpkin patch. Especially bright against dark leaves.','orange'),
 ('moon_daisy','Moon Daisy','ffb54d','fff1c9','bea5dd','daisy','Round as a harvest moon and pale enough to find on the walk home.','white'),
 ('frostbell','Frostbell','efbfee','bce5ff','6f9ae3','bell','The petals look like icicles. A warm windowsill suits them just as well.','light_blue'),
 ('velvet_heart','Velvet Heart','ffc887','fa557e','91275d','heart','Two deep-red curls meet in a perfect point. Leave one inside a letter.','red'),
 ('wish_star','Wish Star','fde68f','b995f5','6754b7','star','A tiny purple star. It opens just in time for the last dance.','purple'),
 ('dandelion','Dandelion','c88922','ffdf5e','e69429','pom','Look for drops of yellow in a sunny field.',None),
 ('poppy','Poppy','50223e','ff655e','bf283d','round','Scarlet, with a dark center. The Rose Swallowtail loves this one.',None),
 ('cornflower','Cornflower','3b3e95','769dff','4046b8','star','A blue star among tall grasses. A favorite of the Teacup Blue.',None),
 ('oxeye_daisy','Oxeye Daisy','ffbd2f','fffceb','deb8c1','daisy','Golden buttons with a fringe of snow. Follow the glasswings.',None),
 ('blue_orchid','Blue Orchid','fff8ec','67dcf5','209bad','iris','Bring a pair of boots. These little blue orchids love swampy ground.',None),
 ('allium','Allium','cd7dec','e0aeff','944bba','pom','A sphere of violet florets in a meadow or flower forest.',None),
 ('azure_bluet','Azure Bluet','ffd367','fffce4','91b4cd','cluster','A few white stars hidden low in the grass. Try the plains.',None),
 ('lily_of_the_valley','Lily of the Valley','f2d789','fffef3','bbccad','bell','A string of porcelain bells under the trees.',None),
 ('pink_tulip','Pink Tulip','fb9cb4','ffc1cf','e878a1','tulip','Find tulips in bright patches of plains or flower forests.',None),
 ('orange_tulip','Orange Tulip','fa9958','ffac5d','e76c36','tulip','A splash of tangerine tucked between the other tulips.',None),
 ('white_tulip','White Tulip','ffffdf','fff6ef','b6acce','tulip','Almost silver against a dark garden wall.',None),
 ('red_tulip','Red Tulip','ee363d','ff6569','be293e','tulip','Try a single tulip in a tall, narrow vase.',None),
 ('sunflower','Sunflower','6e412c','ffde3d','ed8827','daisy','A field of these faces east. Look for sunflower plains.',None),
 ('lilac','Lilac','da98e0','f3c4fa','a55bb8','spike','Bundles of purple florets keep dusk moths nearby.',None),
 ('rose_bush','Rose Bush','973139','ee475c','99273e','cluster','Press a spray of forest roses for a friend.',None),
 ('peony','Peony','ffb28d','ffb5cc','d96491','pom','Two layers of soft petals. Tall stems make them easy to spot in a forest.',None)]
assert len(catalog)==24
manifest=[]
def flowerhead(v):
    id,n,c,p,q,kind,*_=v
    ink='#693a52';c,p,q=['#'+a for a in (c,p,q)]
    im=Image.new('RGBA',(15,15))
    g=ImageDraw.Draw(im)
    if kind in ('round','daisy','star','pom','iris','cluster','spike'):
        pts={'round':5,'pom':10,'iris':3,'star':7,'daisy':11,'cluster':5,'spike':7}[kind]
        for i in range(pts):
            a=i*math.tau/pts-math.pi/2
            x,y=round(math.cos(a)*4)+7,round(math.sin(a)*4)+7
            if kind=='star':
                g.line((7,7,x,y),q,4);g.line((7,7,x,y),p,2)
                g.line((x,y,round(6*math.cos(a))+7,round(6*math.sin(a))+7),p)
            elif kind=='daisy':
                g.line((7,7,x,y),q,3);g.line((7,7,round(6*math.cos(a))+7,round(6*math.sin(a))+7),p,2)
            else:
                r=3 if kind in ('round','iris') else 2
                g.ellipse((x-r,y-r,x+r,y+r),p,q)
                g.point((x-1,y-1),'#fff4dd')
        if kind=='iris':g.polygon([(6,6),(12,5),(9,10),(4,11),(3,5)],p,q)
        if kind=='pom':
            g.ellipse((3,3,11,11),p,q);g.line((6,8,6,5,9,6),q)
        r=3 if id=='sunflower' else 2
        g.ellipse((7-r,7-r,7+r,7+r),c,q)
        g.point((6,6),'#fff8cb')
    elif kind=='tulip':
        g.polygon([(2,2),(5,5),(7,1),(9,5),(12,2),(12,9),(9,12),(5,12),(2,9)],p,q)
        g.line((4,4,10,9,8,11,5,11),q);g.line((4,5,4,7),'#fffbe0')
    elif kind=='heart':
        g.polygon([(1,4),(4,1),(7,4),(10,1),(13,4),(13,7),(7,13),(1,7)],p,q)
        g.line((3,4,4,3,5,4),'#fff1db');g.line((10,3,11,4),'#fff1db')
        g.line((6,7,7,9,9,6),c,2)
    else:
        g.polygon([(5,2),(9,2),(11,5),(11,8),(13,11),(11,12),(7,11),(3,12),(1,11),(3,8),(3,5)],p,q)
        g.line((5,4,5,7),'#fff4df',2);g.line((7,11,7,13),c,2)
    out=Image.new('RGBA',(15,15))
    for dx,dy in [(-1,0),(1,0),(0,-1),(0,1)]:
        base=Image.new('RGBA',(15,15),ink);base.putalpha(im.getchannel('A'));out.alpha_composite(base,(dx,dy))
    out.alpha_composite(im)
    return out
def specimen(v):
    kind=v[5]
    im=Image.new('RGBA',(32,32));g=ImageDraw.Draw(im)
    head=flowerhead(v)
    for off,shade in [(0,'#285451'),(1,'#87b55b')]:
        g.line((16+off,28,16+off,22,14+off,17,15+off,8),shade,2)
    for x,y,di in ((16,26,-1),(16,24,1),(14,20,-1),(15,17,1)):
        g.polygon([(x,y),(x+7*di,y-2),(x+9*di,y-7),(x+3*di,y-5)],'#65b278','#365b50')
        g.line((x+2*di,y-2,x+6*di,y-4),'#c3e489')
    layout={'cluster':[(9,12,11),(21,13,11),(15,6,12)],'bell':[(13,6,11),(21,12,10),(9,13,9)],
            'spike':[(12,14,10),(19,12,9),(14,8,10),(17,4,8)]}.get(kind,[(15,9,16)])
    for x,y,n in layout:im.alpha_composite(head.resize((n,n),Image.Resampling.NEAREST),(x-n//2,y-n//2))
    return im
def pressed(v):
    # Patterned paper with two pieces of washi tape.
    im=Image.new('RGBA',(40,40))
    g=ImageDraw.Draw(im)
    for i,t in enumerate(['#663e55','#ffd58d','#fff4dd','#c58c81','#fff8e7']):g.rectangle((i,i,39-i,39-i),t)
    for x in (4,34):
        for y in (4,34):
            g.line((x-1,y,x+2,y),'#cd7c7e');g.line((x,y-1,x,y+2),'#cd7c7e')
    pic=specimen(v)
    im.alpha_composite(pic,(4,4))
    g.rectangle((14,31,24,33),'#' + v[3])
    for x in range(15,24,3):g.point((x,32),'#fff8e1')
    return im
def export(im,file):
    save(im,A/'textures/item/garden'/(file+'.png'))
    name='item/garden/'+file
    write(A/'models'/(name+'.json'),dict(parent='minecraft:item/generated',textures=dict(layer0=P+name)))
    return dict(type='minecraft:model',model=P+name)
def layer(i,cases):
    return dict(type='minecraft:select',property='minecraft:custom_model_data',index=i,cases=cases,fallback=cases[0]['model'])
def pattern(id,n):
    tray=[]
    for i in range(3):
        picks=[]
        for v in catalog:
            pos=((8,11),(24,10),(16,6))[i];head=flowerhead(v)
            im=Image.new('RGBA',(32,32));g=ImageDraw.Draw(im)
            g.line((16,25,*pos),'#38654d',2)
            g.line((17,24,pos[0]+1,pos[1]),'#a5cf69')
            if i==0:g.polygon([(13,20),(5,19),(2,15),(7,14)],'#7eb560','#396350')
            if i==1:g.polygon([(18,20),(27,18),(30,14),(24,15)],'#80bd64','#396350')
            im.alpha_composite(head,(pos[0]-7,pos[1]-6))
            if i==2:
                g.polygon([(5,17),(16,20),(27,17),(19,27),(20,30),(12,30),(13,27)],'#fff2d5','#603a51')
                g.line((6,18,17,22,25,18),'#d4ab76')
                g.polygon([(9,22),(16,24),(22,22),(22,27),(16,25),(9,27)],'#ff7f91','#a6405b')
                g.rectangle((15,24,17,26),'#f2b558')
            picks.append({'when':v[0],'model':export(im,'bouquet_'+str(i)+'_'+v[0])})
        tray.append(layer(i,picks))
    write(A/'items'/(id+'.json'),dict(model=dict(type='minecraft:composite',models=tray)))
    names({'item.pastelpetal.'+id:n})
tx={k:P+'block/atelier/'+k for k in ('sage','jade','brass','gold','oak','bark','maple','paper','ink','pink','teal','lime','meadow','plum')}
def tint(key,color):
    r=random.Random(color)
    sw=Image.new('RGB',(16,16))
    for y in range(16):
        for x in range(16):sw.putpixel((x,y),shade(color,r.randint(-11,12)))
    save(sw,A/'textures/block/garden'/(key+'.png'))
    return P+'block/garden/'+key
def geometry(m,x,y,z,n,s,age,kind):
    def cut(t,a,b,c,w,h,l):cube(m,t,round(x+a*s,3),round(y+b*s,3),round(z+c*s,3),round(x+(a+w)*s,3),round(y+(b+h)*s,3),round(z+(c+l)*s,3))
    cut('jade',-.45,0,-.45,.9,n,.9)
    for i in [-1,1]:
        h=n*(.4+.12*i)
        cut('sage' if i==1 else 'meadow',-2.4 if i<0 else .2,h,-.75,2.2,1.05,1.5)
        cut('lime',-2.7 if i<0 else 1.8,h+.9,-.67,1.02,1.13,1.36)
    if age<2:return
    if age==2:
        cut('trim',-1,n-1,-1,2,1.5,2);cut('petal',-.75,n+.4,-.75,1.5,.7,1.5)
        return
    if kind=='bell':
        cut('trim',-1.8,n,-1.8,3.6,1,3.6);cut('petal',-1.3,n+.8,-1.3,2.6,2.3,2.6)
        cut('center',-.58,n-.63,-.82,1.16,1.25,1.62)
    elif kind=='heart':
        cut('trim',-1.2,n,-1,2.4,1,2)
        cut('petal',-2.2,n+.95,-1.23,4.4,1.6,2.46)
        for xx in [-2.1,.4]:cut('petal',xx,n+2.49,-1,1.7,.97,2)
        cut('center',-.6,n+.7,-1.4,1.2,1.03,1.21)
    else:
        cut('center',-1,n-.1,-1,2,2,2)
        for a,c in [(-2.4,-.92),(.64,-.92),(-.92,-2.4),(-.92,.64)]:
            cut('trim',a,n-.2,c,1.79,1,1.79);cut('petal',a,n+.76,c,1.79,1 if kind!='iris' else 2.32,1.79)
        if kind=='star':
            for a in (-2.07,1):
                for c in (-2.07,1):cut('petal',a,n+.33,c,1,1.82,1)
def box(age,v):
    m=[]
    def b(*args):cube(m,*args)
    b('bark',.96,.16,3,15.04,5,13)
    b('maple',.9,.7,2.8,15.1,4.42,13.2)
    b('oak',0,4,2,16,5.4,14)
    b('bark',1,5.35,3,15,5.58,13)
    for z in (2.48,13):
        b('paper',5,1,z,11,3.9,z+.48)
        b('trim',7.2,1.9,z-.07,8.8,3,z+.6)
        for x in (1.7,13.33):b('brass',x,2,z,x+1,3,z+.53)
    for x,z,n in [(3.5,7,6),(8,9,8),(12.5,7,5.7)]:
        geometry(m,x,5.51,z,n*(.32 if age==0 else .64 if age==1 else 1),.85,age,v[5])
    return m
variants={};pieces=[];stamps=[]
gui=dict(rotation=[23,148,0],translation=[0,.4,0],scale=[.77]*3)
for i,v in enumerate(catalog):
    id,title,mid,base,edge,kind,note,dye=v
    manifest.append(dict(id=id,name=title,story=note))
    page=pressed(v)
    save(page,ART/'flora'/(id+'.png'))
    stamps.append({'when':id,'model':export(page,'press_'+id)})
    save(specimen(v),ART/'bloom'/(id+'.png'))
    if i>=8:continue
    pieces.append(P+id)
    tx.update(petal=tint(id+'_petals',base),trim=tint(id+'_shade',edge),center=tint(id+'_heart',mid))
    m=[];geometry(m,8,0,8,9,1.24,3,kind)
    model('garden/'+id,m,tx,'petal',gui)
    write(A/'blockstates'/(id+'.json'),dict(variants={'':dict(model=P+'block/garden/'+id)}))
    out=export(specimen(v),id)
    write(A/'items'/(id+'.json'),dict(model=out))
    names({'block.pastelpetal.'+id:title})
    drops(id)
    write(D/'recipe'/(id+'_dye.json'),dict(type='minecraft:crafting_shapeless',ingredients=[P+id],result=dict(id='minecraft:'+dye+'_dye',count=1)))
    for age in range(4):
        path='garden/box_'+str(i)+'_'+str(age)
        model(path,box(age,v),tx,'maple',gui)
        for turn,face in enumerate(('north','east','south','west')):
            variants[f'age={age},bloom={i},facing={face}']=dict(model=P+'block/'+path,y=90*turn)
write(ROOT/'pastelpetal/garden.json',manifest,True)
for tag in ('item','block'):write(ROOT/f'data/minecraft/tags/{tag}/small_flowers.json',dict(values=pieces))
write(A/'blockstates/bloom_box.json',dict(variants=variants))
item('bloom_box','block/garden/box_0_3')
names({'block.pastelpetal.bloom_box':'Seasonal Window Box','item.pastelpetal.pressed_flower':'Pressed Flower'})
drops('bloom_box')
recipe('bloom_box',[' F ','WDW',' W '],{'W':'#minecraft:planks','F':'#minecraft:small_flowers','D':'dirt'})
write(A/'items/pressed_flower.json',dict(model=layer(0,stamps)))
pattern('bouquet','Hand-tied Bouquet')
print('Eight growable flowers and',len(stamps),'herbarium pages')
