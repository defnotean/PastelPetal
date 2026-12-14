"""Original miniature furniture. Generates block models, swatches, recipes, and a shared server catalogue."""
from pathlib import Path
from PIL import Image, ImageDraw
import json, math, random
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
A=ROOT/'assets/pastelpetal'
D=ROOT/'data/pastelpetal'
def write(path,obj,pretty=False):
    path.parent.mkdir(parents=True,exist_ok=True)
    text=json.dumps(obj,indent=2 if pretty else None,ensure_ascii=False,separators=None if pretty else (',',':'))+'\n'
    if not path.exists() or path.read_bytes()!=text.encode(): path.write_bytes(text.encode())
def rgb(s): return tuple(bytes.fromhex(s))
def tone(c,n):return tuple(max(0,min(255,int(x+n))) for x in c)
def blend(a,b,t):return tuple(round(x+(y-x)*t) for x,y in zip(a,b))
colors={'sakura':'f7aac6','lavender':'bda6eb','mint':'8fd8bd','peach':'ffb491','buttercream':'f8d785','sky':'86c9ee'}
ink='4a374a'
palette=dict(oak='c28666',maple='e8b988',bark='925e52',paper='fff5dd',milk='fffafa',brass='f6b655',gold='ffdc86',
             ink=ink,black='33273d',pink='f482a7',rose='d84e77',peach='ffb393',melon='e27665',custard='ffdc89',
             teal='478377',sage='84bb84',lime='beda82',jade='3d685c',ice='9ec9dd',metal='a39cb1',coral='f17d6e',
             mist='cfebf4',pool='6bcfda',ocean='4383a8',blue='426093',night='433567',plum='8a5688',lilac='b5a1e6',
             sand='f6deae',coffee='77433b',latte='b37d55',clay='b86056',ash='5a5360',moss='69825b',olive='779246',
             lemon='ffed76',straw='ebc17e',meadow='65bca9',pearl='f3ebed',halo='fff4ac',jadeite='56a884')
rng=random.Random(770144)
def texture(name,c,kind='grain'):
    im=Image.new('RGB',(16,16),c)
    for y in range(16):
        for x in range(16):
            d=rng.choice([-4,-2,0,0,0,0,3,4])
            if kind=='wood': d+=(-4,2,1,-2,3,-1,0,-2)[y%8]+(rng.choice([-9,-5,8]) if (x+y*3)%13<3 else 0)
            if kind=='cloth':d+=3*((x+y)%2)-2
            if kind=='water':d+=9*math.cos((x+3*y)*.75)+6*math.sin(y)
            if kind=='shine':d+= 16 if (x+y)%12 in (0,1,4) else -6
            if kind=='cord':d+= 9 if (y+x//4)%3==1 else -8
            if kind=='brick':d+= -25 if y%4==0 or (x+(y//4%2)*4)%8==0 else 2
            im.putpixel((x,y),tone(c,d))
    g=ImageDraw.Draw(im)
    if kind in ('quilt','tile'):
        for y in (0,8):
            for x in (0,8):
                g.rectangle((x,y,x+7,y+7),outline=tone(c,-15))
                g.line([(x+1,y+6),(x+1,y+1),(x+6,y+1)],tone(c,15))
                if kind=='quilt':
                    g.point((x+4,y+4),tone(c,-30))
                    for dx,dy in ((2,2),(5,2),(5,5),(2,5)):g.point((x+dx,y+dy),tone(c,8))
    elif kind in ('sprig','starry','gingham'):
        if kind=='gingham':
            for x in range(16):
                for y in range(16):
                    im.putpixel((x,y),blend(im.getpixel((x,y)),rgb('fff6ec'),.32*((x//4)%2+(y//4)%2)))
        else:
            for x,y in [(3,4),(11,12)]:
                if kind=='sprig':
                    g.line([(x,y),(x,y+3)],rgb('71a08a'))
                    g.point([(x-1,y+2),(x+1,y+1)],rgb('71a08a'))
                    g.rectangle((x-1,y-2,x+1,y-1),rgb('fff5eb'));g.point((x,y-1),rgb('ed8d84'))
                else:
                    g.line([(x-1,y),(x+1,y)],rgb('fff6af'));g.line([(x,y-2),(x,y+2)],rgb('fff6af'))
                g.point([(x+4,y-2),((x+2)%16,(y+5)%16)],rgb('fffaff'))
    elif kind=='screen':
        g.rectangle((0,0,15,7),rgb('9373cb'));g.rectangle((0,8,15,15),rgb('e894b2'))
        g.ellipse((4,4,11,11),rgb('ffe2a0'))
        for x,y in [(1,2),(11,1),(13,4),(2,6)]:g.point((x,y),rgb('fffafa'))
        for y in range(8,16,2):g.line([(5+(y%3),y),(11-y%3,y)],rgb('ffeeb0'))
        g.polygon([(0,9),(6,15),(0,15)],rgb('4f4973'));g.polygon([(15,7),(10,15),(15,15)],rgb('4f4973'))
    elif kind=='keys':
        for y in range(1,16,4):
            for x in range(0,16,3):g.rectangle((x,y,x+1,y+2),rgb('fff6ea' if y<9 else 'c2a7e6'))
    elif kind=='weave':
        for y in range(0,16,4):
            for x in range(0,16,4):
                g.rectangle((x,y,x+2,y+1),fill=tone(c,9));g.line((x,y+2,x+3,y+2),tone(c,-15))
    path=A/'textures/block/atelier'/(name+'.png');path.parent.mkdir(exist_ok=True,parents=True);im.save(path)
for k,v in palette.items():
    texture(k,rgb(v),'wood' if k in ['oak','maple','bark'] else 'shine' if k in ['gold','metal','mist','pearl'] else 'water' if k=='pool' else 'grain')
for name,base in [('brick','clay'),('screen','night'),('keys','ash'),('cord','straw'),('weave','latte')]:
    texture(name,rgb(palette[base]),name)
swatches=['cloth','piping','soft','panel','quilt','tile','sprig','starry','gingham']
for name,col in colors.items():
    col=rgb(col)
    for k in swatches:
        v=blend(col,rgb('914363'),.42) if k=='piping' else blend(col,rgb('fffaf0'),.54) if k in ['soft','sprig'] else col
        texture(k+'_'+name,v,'wood' if k=='panel' else k)
def model():return []
def b(m,t,x,y,z,X,Y,Z,**faces):
    assert x<X and y<Y and z<Z and -16<=min(x,y,z) and max(X,Y,Z)<=32, (x,y,z,X,Y,Z)
    fs={}
    for side in ['north','south','west','east','up','down']:
        mat=faces.get(side,t)
        if not mat:continue
        w,h=(X-x,Z-z) if side in ('up','down') else (Z-z if side in ('east','west') else X-x,Y-y)
        uv=[0,0,16,16] if mat in ('screen','keys') else [0,0,max(1,min(16,w)),max(1,min(16,h))]
        fs[side]=dict(texture='#'+mat,uv=uv)
    m.append(dict(**{'from':[x,y,z]},to=[X,Y,Z],faces=fs))
def out(m,stem,color=None):
    # A shared, fully textured parent per geometry keeps resource usage modest.
    used={f['texture'][1:] for v in m for f in v['faces'].values()}
    height=max(v['to'][1] for v in m)
    low=min(v['from'][1] for v in m)
    span=max(max(v['to'][i] for v in m)-min(v['from'][i] for v in m) for i in range(3))
    sc=round(min(1.12,.66*16/span),3)
    offset=round((8-(height+low)*.5)*sc*.83,2)
    draw=dict(gui=dict(rotation=[26,222,0],translation=[0,offset,0],scale=[sc]*3))
    if height>19:
        for hand in ('firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand'):
            draw[hand]=dict(rotation=[10,48,0],translation=[0,1,0],scale=[.3]*3)
    base='pastelpetal:block/atelier/'
    def mats(c):return {k:base+k+('_'+c if k in swatches else '') for k in sorted(used)}
    tx=mats(color or 'sakura')
    tx['particle']='#'+next((k for k in ('cloth','panel','soft','oak','paper') if k in used),sorted(used)[0])
    write(A/'models/block/atelier'/(stem+'.json'),dict(parent='minecraft:block/block',textures=tx,elements=m,display=draw))
    if not color:
        for c in list(colors)[1:]:
            write(A/'models/block/atelier'/(stem+'_'+c+'.json'),dict(parent=base+stem,textures={k:v for k,v in mats(c).items() if k in swatches}))
def variants(id,models):
    variants={}
    for state,stem in models:
        for i,dir in enumerate(('north','east','south','west')):
            for c in ([''] if state.startswith('part=') else colors):
                key=','.join(filter(None,[('color='+c) if c else '','facing='+dir,state]))
                v=dict(model='pastelpetal:block/atelier/'+stem+('_'+c if c and c!='sakura' else ''))
                if i:v['y']=90*i
                variants[key]=v
    write(A/'blockstates'/(id+'.json'),dict(variants=variants))
def full(id):
    if id.startswith('#'):return '#minecraft:'+id[1:]
    return id if ':' in id else 'minecraft:'+id
entries=[]
lang=json.loads((A/'lang/en_us.json').read_text(encoding='utf-8-sig'))
recipes=[]
def overlap(a,b):
    if a==b:return True
    for tag,item in ((a,b),(b,a)):
        if tag=='#minecraft:planks' and item.endswith('_planks'):return True
        if tag=='#minecraft:wool' and item.endswith('_wool'):return True
    return False
def distinct(grid):
    for placed in recipes:
        if len(placed)!=len(grid) or len(placed[0])!=len(grid[0]):continue
        for flip in (False,True):
            if all(overlap(a,b) for row,other in zip(placed,grid)
                   for a,b in zip(row,reversed(other) if flip else other)):return False
    return True
beds=[]
def item_preview(id,bed,active):
    # Only the client creates these temporary strings, while inspecting a journal design.
    def ref(stem):
        return dict(type="minecraft:model",model="pastelpetal:block/atelier/"+stem)
    model=ref(id)
    if not bed:
        choices=[]
        for c in colors:
            for lit in range(2 if active else 1):
                stem=id+("_on" if lit else "")+("_"+c if c!="sakura" else "")
                choices.append(dict(when="preview/"+c+("/active" if lit else ""),model=ref(stem)))
        model=dict(type="minecraft:select",property="minecraft:custom_model_data",index=0,cases=choices,fallback=model)
    write(A/'items'/(id+'.json'),dict(model=model))

def put(id,name,cat,m,shape,ingredient,kind='decor',base='#planks',price=6,on=None,lit=0,top=0,tip='',count=1,flags='',bed=None,shade='sakura'):
    assert not any(e['id']==id for e in entries)
    path='pastelpetal:'+id
    lang['block.pastelpetal.'+id]=name
    if kind=='bed':
        beds.append(path)
        out(m,id+'_head',shade);out(bed,id+'_foot',shade)
        variants(id,[('part=head',id+'_head'),('part=foot',id+'_foot')])
        mini=[]
        for half,move in [(m,0),(bed,16)]:
            for piece in half:
                p=piece.copy()
                for k in ('from','to'):
                    x,y,z=piece[k];p[k]=[4+x*.5,y*.5,(z+move)*.5]
                mini.append(p)
        out(mini,id,shade)
    else:
        out(m,id)
        if on is not None:
            out(on,id+'_on');variants(id,[('open=false',id),('open=true',id+'_on')])
        else:variants(id,[('',id)])
    item_preview(id,kind=='bed',on is not None)
    entry=dict(type='minecraft:item',name=path)
    if kind=='bed':entry['condition']=dict(type='minecraft:match_block',blocks=path,state=dict(part='head'))
    write(D/'loot_table/blocks'/(id+'.json'),dict(type='minecraft:block',pools=[dict(condition=dict(type='minecraft:survives_explosion'),entries=[entry],rolls=1)],random_sequence='pastelpetal:blocks/'+id))
    ingredient=full(ingredient);base=full(base)
    patterns=[[' A ','BBB'],['BAB',' B '],[' B ','BAB'],[' A ','B B'],['BA','B '],[' A ','BBB','B B'],['BBB',' A '],[' B ',' A ',' B '],['BAB','BBB'],[' A ',' B ','BBB'],['BBB','BAB',' B ']]
    for pattern in patterns:
        grid=[[{'A':ingredient,'B':base,' ':''}[c] for c in row] for row in pattern]
        if distinct(grid):
            recipes.append(grid)
            break
    else:raise ValueError(f'No free layout for {id}')
    write(D/'recipe'/(id+'.json'),dict(type='minecraft:crafting_shaped',show_notification=False,pattern=pattern,key={'A':ingredient,'B':base},result=dict(id=path,count=count)))
    write(D/'advancement/recipes/atelier'/(id+'.json'),dict(parent='minecraft:recipes/root',criteria=dict(material=dict(conditions=dict(items=[dict(items=ingredient)]),trigger='minecraft:inventory_changed'),learned=dict(conditions=dict(recipes=path),trigger='minecraft:recipe_unlocked')),requirements=[['material','learned']],rewards=dict(recipes=[path])))
    entries.append(dict(id=id,name=name,category=cat,kind=kind,cost=price,boxes=shape if isinstance(shape[0],(list,tuple)) else [shape],light=lit,top=top,tip=tip,flags=flags,active=on is not None,ingredient=ingredient,base=base,pattern=pattern,count=count))

# Reusable joinery and finishing details.
def feet(m,h=4,side=1,front=1,back=15,t='oak',w=2):
    for x in (side,16-side-w):
        for z in (front,back-w):
            b(m,t,x,0,z,x+w,h,z+w);b(m,'brass',x-.04,.2,z-.04,x+w+.04,.86,z+w+.04)
def heart(m,x,y,z,t='rose',s=1):
    for dx,dy,w,h in [(-2,1,1,1),(1,1,1,1),(-2.5,0,5,1),(-1.5,-1,3,1),(-.5,-2,1,1)]:
        b(m,t,x+dx*s,y+dy*s,z,x+(dx+w)*s,y+(dy+h)*s,z+.5*s)
def flower(m,x,y,z,t='pink',s=1):
    for dx,dy in [(0,1),(0,-1),(-1,0),(1,0)]:
        b(m,t,x+(dx-.55)*s,y+(dy-.55)*s,z,x+(dx+.55)*s,y+(dy+.55)*s,z+s)
    b(m,'custard',x-.5*s,y-.5*s,z-.15*s,x+.5*s,y+.5*s,z+s)
def vase(m,x,y,z,t='cloth'):
    b(m,t,x-1.6,y,z-1.6,x+1.6,y+2.4,z+1.6);b(m,'paper',x-1,y+2.4,z-1,x+1,y+3,z+1)
    for dx,h,c in [(-1,5,'rose'),(.5,6,'peach'),(1.3,4.6,'lilac')]:
        b(m,'sage',x+dx-.22,y+2.5,z,x+dx+.22,y+h,z+.35)
        flower(m,x+dx,y+h,z-.5,c,.73)
def cabinet(m,h=15,z=1,back=15,t='panel',rows=2):
    feet(m,2,1,z+1,back-1)
    b(m,t,.5,2,z,15.5,h-1,back);b(m,'paper',0,h-1,z-.5,16,h,back+.5)
    for i in range(rows):
        y=2+i*(h-3)/rows;H=y+(h-3)/rows
        b(m,'soft',1,y+.28,z-.38,15,H-.28,z);b(m,'brass',6,(y+H)/2-.38,z-1,10,(y+H)/2+.38,z-.38)
def cushion(m,x,y,z,t='cloth'):
    b(m,t,x-2.5,y,z,x+2.5,y+4.5,z+2);b(m,'soft',x-2,y+4.5,z+.1,x+2,y+5,z+1.9);b(m,'brass',x-.5,y+2,z-.25,x+.5,y+3,z)
def table(m,h=13,t='maple',z=0):
    feet(m,h-2,1,z+1)
    b(m,'piping',.5,h-2.5,z+.5,15.5,h-1,15.5)
    b(m,t,0,h-1.5,z,16,h,16)
def mug(m,x,y,z,t='paper',tea='coffee'):
    b(m,t,x-1.5,y,z-1.5,x+1.5,y+2.7,z+1.5,up=tea)
    b(m,t,x+1.5,y+.55,z-.5,x+2.45,y+2.25,z+.5)
def lamp(m,x,y,z,t='cloth'):
    b(m,'brass',x-2,y,z-2,x+2,y+.75,z+2);b(m,'gold',x-.6,y+.75,z-.6,x+.6,y+5,z+.6)
    b(m,t,x-2.8,y+4,z-2.8,x+2.8,y+7.5,z+2.8);b(m,'soft',x-2,y+7.5,z-2,x+2,y+8,z+2)


def bedrooms():
    cat='Bedroom'
    for id,name,cloth,shade,part in [('canopy_bed','Rosewater Canopy','sprig','sakura','pink_bed'),('cloud_bed','Cloud Quilt Bed','quilt','sky','light_blue_bed'),('star_bed','Stargazer Bed','starry','lavender','purple_bed')]:
        head=[];foot=[]
        for m,ishead in [(head,True),(foot,False)]:
            end=0 if ishead else 14
            for x in (.4,13.6):
                b(m,'oak',x,0,end,x+2,4,end+2)
            b(m,'maple',0,3,0,16,5,16);b(m,'milk',0,5,0,16,8,16)
            b(m,cloth,-.15,6,9 if ishead else 0,16.15,9,16)
            if ishead:
                b(m,'piping',-.22,5.8,8.1,16.22,9.3,10)
                b(m,'panel',0,3,0,16,13,1.35);b(m,'soft',2,13,.25,14,15,1.4)
                b(m,'paper',1.4,8,1.65,14.6,10.15,6.85)
                b(m,'cloth',1.35,8.2,2,2.85,10.2,6.55);b(m,'cloth',13.15,8.2,2,14.65,10.2,6.55)
            else:
                b(m,'piping',-.2,5.5,11,16.2,9.2,13);b(m,'soft',-.2,5.5,13,16.2,9.15,15)
            if id=='canopy_bed':
                for x in (0,14.5):
                    b(m,'maple',x,0,end,x+1.5,29,end+1.5)
                    b(m,'gold',x-.22,26,end-.15,x+1.72,28,end+1.7)
                    b(m,'soft',x,27,0,x+1.5,30,16)
                    b(m,'cloth',x-.25,22,end-.3,x+1.75,30,end+2.3)
                    b(m,'piping',x-.4,21.2,end-.4,x+2,22.3,end+2.4)
                    b(m,'soft',x-.4,14,end-.1,x+2,21.2,end+2.2)
                    b(m,'panel',x,25,0,x+1.5,27,4);b(m,'panel',x,25,12,x+1.5,27,16)
                b(m,'sprig',.5,26,end,15.5,30,end+2);b(m,'cloth',3,25,end-.15,13,27,end+2.1)
                b(m,'gold',7.4,24,end-.3,8.6,26,end+2.3)
            elif ishead:
                for x,h in [(1,15),(5,17),(10,15)]:
                    b(m,'milk' if id=='cloud_bed' else 'gold',x,12,0,x+5,h,1.45)
        put(id,name,cat,head,(0,0,0,16,9,16),part,'bed',base='cherry_planks',price=20,bed=foot,shade=shade,tip='Sleep here to set your spawn. Leave space above both halves.')
    m=[];cabinet(m,14,2,14)
    put('nightstand','Ribbon Nightstand',cat,m,(0,0,1,16,14,15),'stick','storage',price=7)
    m=[];cabinet(m,15,3,14,rows=3)
    put('dresser','Cedar Dresser',cat,m,(0,0,2,16,15,15),'chest','storage')
    m=[];feet(m,2,1,3,14)
    # Closet doors, cotton sateen and brass handles
    b(m,'panel',0,2,2,16,22,15.6)
    for x in (1,8.2):
        b(m,'sprig',x,3,1.65,x+6.8,21,2.05)
        k=6.5 if x<2 else 8.6;b(m,'gold',k,10,1,k+1,13,1.7)
    b(m,'paper',-.35,22,1.5,16.35,23,16)
    put('armoire','Garden Wardrobe',cat,m,(0,0,1,16,16,16),'leather','salon',price=10,tip='Open your outfit book and change in front of the mirror.')
    m=[];cabinet(m,11,2,14,rows=1);lamp(m,10,11,9);mug(m,4,11,5)
    dim=[];cabinet(dim,11,2,14,rows=1);lamp(dim,10,11,9,'piping');mug(dim,4,11,5)
    put('reading_lamp','Bedside Tea Lamp',cat,dim,[(0,0,1,16,11,15),(7,11,6,13,17,12)],'torch','light',lit=12,on=m,price=5)
    m=[];b(m,'panel',0,0,12,16,16,16)
    for z,y,w in [(11,0,3),(10,12,1),(11,15,1)]:b(m,'paper',0,y,z,16,y+w,12)
    b(m,'quilt',1,4,11,15,11,12)
    put('tufted_headboard','Tufted Headboard',cat,m,(0,0,10,16,16,16),'#wool',base='stick',count=2)
    m=[]
    for x,y,z,t in [(2,0,2,'soft'),(7,1,7,'cloth'),(3,3,4,'gingham')]:
        b(m,t,x,y,z,x+7,y+3,z+7);b(m,'paper',x+.8,y+3,z+.8,x+6.2,y+3.4,z+6.2)
    put('pillow_pile','Sunday Pillow Pile',cat,m,(2,0,2,14,6,14),'feather','lounge',base='#wool',top=5,price=4)
    m=[];b(m,'gingham',0,0,0,16,.45,16)
    for x in range(1,16,3):b(m,'paper',x,0,-.7,x+1.5,.35,.5);b(m,'paper',x,0,15.6,x+1.5,.35,16.7)
    put('gingham_rug','Gingham Rug',cat,m,(0,0,0,16,.5,16),'string',base='#wool',price=3,count=4)
    m=[]
    for h,w in [(0,4),(.7,5),(1.4,6)]:
        b(m,'soft',8-w,h,8-w,8+w,h+.7,8+w)
    b(m,'quilt',2,2,2,14,3.1,14)
    for x in (1,13):b(m,'cloth',x,2,2,x+2,5,14)
    b(m,'cloth',2,2,12,14,5.5,15);b(m,'piping',2,1,1.6,14,2.7,2.2)
    heart(m,8,2,1.2,s=.6)
    put('pet_bed','Cloud Pet Bed',cat,m,(1,0,1,15,3,15),'rabbit_hide',base='#wool',price=5,tip='Sleepy companions look for their own little nest.')
    m=[];b(m,'panel',2,0,3,14,1,13);b(m,'soft',2.7,1,3.5,13.3,2,12.5)
    for x in (3,11.7):b(m,'cloth',x,1.9,3.5,x+1.3,4,12.5)
    for z in (3.5,11.2):b(m,'cloth',4.3,1.9,z,11.7,4,z+1.3)
    heart(m,8,2.4,3,'paper',.65)
    filled=m[:];b(filled,'coffee',4.2,2,4.7,11.8,3.45,11.3)
    for x,z in [(5,5),(8,7),(9,9),(5,8),(9,5)]:b(filled,'latte',x,3.4,z,x+1.5,4.25,z+1.6)
    put('pet_bowl','Heart Pet Bowl',cat,m,(2,0,3,14,4,13),'bone',kind='bowl',base='clay_ball',price=3,on=filled,tip='Fill with a carrot, berry, apple, fish or pet treat. Pets visit on their own.')
    m=[];b(m,'quilt',1,0,1,15,2,15);b(m,'cord',6,2,6,10,13,10);b(m,'soft',2,13,2,14,15,14)
    b(m,'brass',11,7,3,11.5,13,3.5);b(m,'cloth',10,5,2,12.5,7.5,4.5)
    put('scratch_post','Kitty Scratcher',cat,m,[(1,0,1,15,2,15),(5,2,5,11,15,11)],'string',price=4)
    for id,name,mat,t in [('yarn_mouse','Yarn Mouse','light_gray_dye','quilt'),('squeaky_ball','Squeaky Ball','slime_ball','cloth')]:
        m=[];b(m,t,5,0,5,11,5,11);b(m,'soft',5.5,5,5.5,10.5,5.55,10.5)
        if id=='yarn_mouse':
            for x in (5,9):
                b(m,'pink',x,4,6,x+2,6.5,7);b(m,'ink',x+.55,2.7,4.6,x+1.35,3.5,5)
            b(m,'rose',7.4,1.5,4,8.6,2.5,5);b(m,'pink',7,1,11,8,1.7,15)
        else:
            b(m,'piping',4.8,2,4.8,11.2,3.15,11.2);heart(m,8,2.7,4.3,'paper',.77)
        put(id,name,cat,m,(5,0,4,11,6,11),mat,kind='toy',base='#wool',price=3,tip='Squeeze to call a nearby companion over to play.')

def kitchen():
    cat='Kitchen'
    m=[];b(m,'panel',.5,0,1.5,15.5,21,15.5)
    for y,h in ((.5,13),(13.5,20.5)):
        b(m,'soft',1,y,1,15,h,1.5);b(m,'metal',12,y+1,.25,12.8,min(h-.5,y+5),1)
    b(m,'paper',4,15,.45,9,19,1);b(m,'rose',5.6,18,.15,7,19.5,.45)
    put('fridge','Sorbet Fridge',cat,m,(.5,0,1,15.5,16,15.5),'ice','storage',base='iron_ingot',price=12)
    m=[];cabinet(m,16,1,15)
    put('kitchen_counter','Butcher Block',cat,m,(0,0,.5,16,16,16),'birch_slab','surface',top=16)
    m=[];cabinet(m,14,1,15,rows=1)
    for x in (0,13):b(m,'milk',x,14,0,x+3,16,16)
    b(m,'milk',3,14,0,13,16,3);b(m,'milk',3,14,12,13,16,16)
    b(m,'ice',3,14,3,13,14.4,12)
    b(m,'brass',7,16,13,9,19,15);b(m,'gold',7,19,10,9,20,15)
    wet=m[:];b(wet,'pool',3,14.5,3,13,15.6,12);b(wet,'ice',7.35,15.6,10.5,8.65,19,11.5)
    put('kitchen_sink','Brass Tap Sink',cat,m,(0,0,.5,16,16,16),'bucket','tap',on=wet,tip='Turn on the tap for a steady trickle.')
    m=[];cabinet(m,16,1,15,rows=1)
    b(m,'ash',2,3,.1,14,11,.6);b(m,'black',3,4,-.1,13,10,.1);b(m,'brass',3,11,-.5,13,12,.5)
    for x in (2,5,8,11):b(m,'metal',x,12.3,0,x+1.7,13.8,1)
    for x in (1.5,9):
        for z in (2,9):b(m,'ash',x,16,z,x+5.5,16.15,z+5)
    put('baking_station','Sugar Oven',cat,m,(0,0,0,16,16,16),'furnace','bake',price=9,tip='Bake cookies, cakes and fresh pastries from your cookbook.')
    m=[];b(m,'ink',1,0,2,15,1.2,14);b(m,'panel',1,1,10,15,10,14);b(m,'cloth',1,8,2,15,12,14)
    b(m,'ash',2,9,1.4,14,11.3,2);b(m,'gold',3,7,5,13,8,8)
    for x in (3,7,11):b(m,'halo',x,9.5,1.2,x+1.7,10.5,1.4)
    for x in (5,10.5):
        b(m,'metal',x-.6,5.5,6,x+.6,7,7);mug(m,x,1.2,6)
    b(m,'coffee',4,12,5,12,14,12);b(m,'paper',3.8,14,4.8,12.2,14.6,12.2)
    put('espresso_machine','Little Espresso Bar',cat,m,(1,0,2,15,14.6,14),'cocoa_beans','brew',base='iron_ingot',price=9,tip='Choose a base, flavor, topping and cup for a custom drink.')
    m=[];b(m,'panel',1,0,1,15,1,15);b(m,'brass',4,1,4,12,2,12);b(m,'paper',6,2,6,10,4,10);b(m,'milk',2,4,2,14,5,14)
    b(m,'latte',3,5,3,13,8,13);b(m,'soft',3,8,3,13,10,13);b(m,'paper',2.7,10,2.7,13.3,11,13.3)
    for x,z in [(4,4),(10,4),(4,10),(10,10)]:b(m,'rose',x,11,z,x+2,12.5,z+2)
    put('cake_station','Icing Turntable',cat,m,(1,0,1,15,12,15),'sugar','cake',base='smooth_stone_slab',price=8,tip='Finish a cake with frosting, fruit and a message.')
    m=[];b(m,'panel',0,0,0,16,3,16);b(m,'paper',0,3,0,16,4,16)
    for x in (0,15):
        for z in (0,15):b(m,'brass',x,4,z,x+1,13,z+1)
    b(m,'soft',0,13,0,16,14,16);b(m,'piping',0,12,0,16,13,1)
    for x in range(1,16,4):b(m,'milk',x,11.75,-.1,x+2,14.1,1)
    put('display_case','Patisserie Case',cat,m,(0,0,0,16,14,16),'glass_pane','surface',top=4,price=7)
    m=[];table(m,14,'paper');b(m,'panel',3,14,4,13,16,12);b(m,'ink',4,16,9,12,20,10);b(m,'pool',5,17,8.9,11,19,9)
    b(m,'keys',4,16,5,12,16.25,8);b(m,'gold',1,14,3,3,15.5,5)
    put('cafe_register','Petal Till',cat,m,(0,0,0,16,15.5,16),'gold_ingot','cafe',price=10,tip='Open your café, plan the menu and serve local orders.')
    m=[];b(m,'oak',1,0,12,15,16,15.5);b(m,'jade',2,1,11.5,14,15,12.1)
    flower(m,8,12,10.6,'paper')
    for y,w in [(3,6),(5,8),(7,5),(9,7)]:b(m,'milk',4,y,11.2,4+w,y+.5,11.5)
    put('menu_board','Chalkboard Menu',cat,m,(1,0,11,15,16,16),'ink_sac','menu',base='stick',price=5)
    m=[];b(m,'maple',0,11,7,16,13,16);b(m,'panel',0,6,14,16,11,16)
    for x in (2,7,12):
        b(m,'gold',x,3,12,x+1,11,13)
        b(m,'metal' if x!=7 else 'oak',x-1,1,11.8,x+2,5,13.2)
    for x,t in [(2,'milk'),(6,'cloth'),(11,'pink')]:mug(m,x,13,11,t)
    put('utensil_rack','Hanging Utensils',cat,m,(0,1,7,16,16,16),'iron_nugget',base='stick',price=4)
    m=[];b(m,'oak',0,5,7,16,6.5,16);b(m,'panel',0,0,14,16,16,16)
    for x in (1,13):b(m,'brass',x,1,9,x+2,5,14)
    put('floating_shelf','Floating Shelf',cat,m,(0,0,7,16,16,16),'oak_slab','shelf',top=6.5,base='stick',price=4,count=2)
    m=[];b(m,'weave',1,0,2,15,8,14);b(m,'gingham',.8,7,1.8,15.2,8.5,14.2)
    for x in (2,13):b(m,'oak',x,8.5,7,x+1,13,9)
    b(m,'oak',2,12,7,14,13.5,9);b(m,'gold',7,6,1.4,9,9,2)
    put('picnic_basket','Willow Picnic Basket',cat,m,(1,0,2,15,9,14),'apple','picnic',base='stick',price=6,tip='Share food with friends on a blanket or enjoy a solo picnic.')
    m=[];b(m,'maple',0,0,0,16,1,16);b(m,'gingham',1,1,1,15,1.1,15)
    for x in (0,15):b(m,'gold',x,1,0,x+1,2.2,16)
    put('serving_tray','Tea Tray',cat,m,(0,0,0,16,1.5,16),'gold_nugget','surface',base='stick',top=1.1,price=3)


def living():
    cat='Living room'
    for id,name,part,arms in [('sofa_left','Left Chaise','pink_wool',[13]),('sofa_middle','Sofa Section','white_wool',[]),('sofa_right','Right Chaise','magenta_wool',[0]),('window_seat','Window Seat','light_blue_wool',[0,13])]:
        m=[];feet(m,4)
        b(m,'piping',0,3,1,16,6,16);b(m,'quilt',0,6,1,16,8.5,14)
        b(m,'cloth',0,5,12,16,14.5,16);b(m,'soft',0,13.8,12.5,16,15,15.5)
        for side in arms:b(m,'cloth',side,7,1,side+3,11,12)
        if arms:cushion(m,4 if arms==[0] else 11,8,10,'sprig')
        put(id,name,cat,m,[(0,0,1,16,8.5,16),(0,8.5,12,16,15,16)],part,'lounge',top=8.2,price=7)
    m=[]
    for (y,l,h,t) in [(0,2,2,'piping'),(2,1,3,'cloth'),(5,.5,2,'cloth'),(7,1.5,1,'soft')]:
        b(m,t,l,y,l,16-l,y+h,16-l)
    b(m,'cloth',2,7,10,14,10,15);b(m,'quilt',3,10,11,13,12,15)
    put('bean_bag','Mochi Beanbag',cat,m,(1,0,1,15,8,15),'slime_ball','lounge',base='#wool',top=7.5,price=5)
    m=[];table(m,8,'panel')
    put('coffee_table','Low Coffee Table',cat,m,(0,0,0,16,8,16),'spruce_slab','surface',top=8,price=5)
    m=[];table(m,14,'maple')
    put('dining_table','Harvest Table',cat,m,(0,0,0,16,14,16),'bowl','surface',top=14,price=6)
    m=[];feet(m,3);b(m,'oak',.5,2,1,15.5,7,15);b(m,'panel',.3,5,.8,15.7,7,15.2)
    for x in (2,11):
        b(m,'weave',x,3,.5,x+3,5.5,1)
    b(m,'gold',6,3,.4,10,4.5,1)
    b(m,'panel',1,7,14,15,17,15);b(m,'soft',2,8,13.8,14,16,14)
    b(m,'ash',2,7,2,12,7.4,12);b(m,'black',1.5,7.4,3,12.5,7.8,11)
    b(m,'rose',5,7.8,5,9,8.1,9);b(m,'gold',6.5,8.1,6.5,7.5,8.6,7.5)
    b(m,'metal',13,7,10,14,9,11);b(m,'metal',10,8.5,6,14,9,10)
    put('record_player','Vinyl Console',cat,m,[(0,0,1,16,9,15),(1,9,14,15,16,15)],'jukebox','record',price=13,tip='Insert a music disc to play it, then tap to take it out.')
    m=[];cabinet(m,7,2,14,rows=1);b(m,'brass',7,7,9,9,10,11)
    b(m,'ink',0,9,9,16,19,11);b(m,'screen',.65,9.65,8.8,15.35,18.35,9)
    b(m,'custard',14,9.15,8.7,15,9.48,9)
    put('movie_projector','Cinema Console',cat,m,[(0,0,1,16,7,15),(0,7,8,16,17,12)],'redstone','movie',price=12,tip='Host a movie night. Choose a story and invite nearby friends.')
    m=[];b(m,'brick',0,0,4,16,15,16);b(m,'paper',-.2,14,2,16.2,16,16);b(m,'ash',2,1,3.5,14,12,4)
    for x in (3,7,10):b(m,'bark',x,2,1.5,x+3,4,4)
    b(m,'maple',2,0,.5,14,1.5,4)
    fire=m[:]
    for x,h in [(3,7),(6,10),(9,6),(11,9)]:
        b(fire,'coral',x,3.5,2.1,x+2.5,h,3.45)
        b(fire,'gold',x+.4,3,1.8,x+1.9,h-1,2.2)
    put('fireplace','Hearthside Mantel',cat,m,(0,0,2,16,16,16),'campfire','light',base='bricks',price=10,on=fire,lit=14,tip='A glowing fire without the risk of burning your house.')
    m=[];cabinet(m,7,1,15,rows=1);b(m,'panel',0,7,1,16,8,15);b(m,'brass',0,15,1,16,16,15)
    b(m,'pool',1,8,13,15,15,15)
    for x in (0,15):
        for z in (1,14):b(m,'mist',x,8,z,x+1,15,z+1)
    for x,h in [(1,11),(3,10),(11,12),(13,10)]:b(m,'jadeite',x,8,10,x+1,h,12)
    b(m,'sand',1,8,2,15,8.45,14)
    put('aquarium','Lagoon Aquarium',cat,m,(0,0,1,16,16,15),'glass','tank',top=10,price=10,lit=6,tip='Show up to four fish. Tap with an empty hand to take one home.')
    m=[];b(m,'panel',1,0,1,15,4,15);b(m,'gold',1,3,1,15,4,15);b(m,'quilt',2,4,2,14,4.5,14)
    b(m,'panel',1,4,14,15,14,15);b(m,'mist',2,5,13.7,14,13,14)
    b(m,'gold',7.5,4,7.5,8.5,9,8.5);flower(m,8,10,6,'pink',1.6)
    put('music_box','Spinning Peony',cat,m,[(1,0,1,15,5,15),(1,4,13,15,14,15)],'note_block','music',base='gold_nugget',price=7,tip='Wind up a tune from your music collection.')
    m=[];b(m,'maple',.5,0,2,15.5,2,14)
    for x in (.5,14):b(m,'panel',x,2,2,x+1.5,16,14)
    b(m,'panel',1,8,2,15,9.5,14);b(m,'soft',0,15,1.5,16,16,14.5)
    for y in (2,9.5):
        for x,t,h in [(2,'sage',4),(4,'rose',5),(7,'custard',4.5),(8,'plum',5.4),(10,'cloth',3.5),(12,'blue',4)]:
            b(m,t,x,y,4,x+1.4,y+h,13);b(m,'gold',x,y+1,3.9,x+1.4,y+1.4,4)
    put('bookcase','Pocket Library',cat,m,(0,0,2,16,16,14),'book','storage',price=7)
    m=[];b(m,'brass',0,14.5,13,16,15.5,14)
    for x in (0,2.7,5.4,8.1,10.8,13.5):
        z=11 if (round(x/2.7)%2==0) else 12
        b(m,'sprig',x,0,z,x+2.7,15,z+1.5);b(m,'panel',x,1,z-.15,x+2.7,2,z)
    openm=[];b(openm,'brass',0,14.5,13,16,15.5,14)
    for x in (0,12.5):
        b(openm,'sprig',x,0,11,x+3.5,15,13.5);b(openm,'cloth',x,6,10.8,x+3.5,7.5,13.7)
        b(openm,'gold',x+1.3,6,10.4,x+2.3,7.5,10.85)
    put('linen_drapes','Meadow Drapes',cat,m,(0,0,11,16,16,15),'paper','drape',base='#wool',price=4,count=2,on=openm,flags='thin')
    out(openm,'pastel_curtain_open')
    # Preserve the original curtain state/model names when the curtains are closed.
    v={}
    for c in colors:
        for i,f in enumerate(('north','east','south','west')):
            for tag,stem in [('false','pastel_curtain_'+c),('true','atelier/pastel_curtain_open'+('' if c=='sakura' else '_'+c))]:
                v[f'color={c},facing={f},open={tag}']=dict(model='pastelpetal:block/'+stem,y=i*90)
    write(A/'blockstates/pastel_curtain.json',dict(variants=v))

def vanity():
    cat='Vanity'
    m=[];table(m,12,'soft',1)
    b(m,'panel',2,12,13,14,24,15);b(m,'mist',3,13,12.8,13,23,13)
    for x in (2,13):
        for y in (13,16,19,22):b(m,'halo',x-.2,y,12.2,x+1.2,y+1.5,13)
    for x,y,t in [(3,14,'pink'),(5,15,'plum'),(12,14,'coral')]:
        b(m,t,x,12,6,x+1.6,y,7.6);b(m,'gold',x+.2,y,6.2,x+1.4,y+.75,7.4)
    put('vanity_table','Backstage Vanity',cat,m,[(0,0,1,16,12,16),(2,12,12,14,18,16)],'glass_pane','salon',base='cherry_planks',lit=8,price=9)
    m=[];b(m,'brass',2,0,4,14,1,12);b(m,'panel',2,1,9,14,22,11);b(m,'mist',3,2,8.8,13,21,9)
    b(m,'gold',4,22,9,12,23,11);flower(m,8,22,8)
    put('floor_mirror','Daisy Mirror',cat,m,[(2,0,4,14,1,12),(2,1,9,14,18,11)],'glass_pane','salon',base='gold_nugget',price=7)
    m=[];b(m,'panel',1,0,1,15,2,14);b(m,'soft',1,2,12,15,10,14)
    b(m,'mist',2,3,11.75,14,9,12)
    for i,t in enumerate(('rose','peach','sage','pink','lilac','clay','plum','piping')):
        x=2+i%4*3;z=3+i//4*4;b(m,t,x,2,z,x+2.6,2.4,z+3)
    put('makeup_kit','Rouge Compact',cat,m,(1,0,1,15,7,14),'pink_dye','salon',base='gold_nugget',price=5)
    m=[];b(m,'quilt',2,0,2,14,4,14);b(m,'panel',2,4,2,14,6,14);b(m,'brass',7,3,1.5,9,5,2)
    b(m,'soft',3,6,3,13,6.5,13);flower(m,8,4,1,'gold',.85)
    put('jewelry_box','Velvet Jewel Box',cat,m,(2,0,2,14,6,14),'amethyst_shard','storage',base='#wool',price=6)
    m=[];b(m,'gold',2,0,2,14,1,14)
    for x,z,h,t in [(3,7,6,'lilac'),(8,8,8,'cloth'),(6,3,5,'peach')]:
        b(m,t,x,1,z,x+4,h,z+4);b(m,'paper',x+.5,2,z-.2,x+3.5,h-1,z)
        b(m,'brass',x+1,h,z+1,x+3,h+1.5,z+3);b(m,'mist',x+.5,h+1.5,z+.5,x+3.5,h+3,z+3.5)
    put('perfume_tray','Perfume Atelier',cat,m,(2,0,2,14,9,14),'glass_bottle','perfume',base='gold_nugget',price=5)
    m=[];b(m,'milk',1,0,2,15,1.2,14)
    for i,t in enumerate(('pink','rose','peach','lilac','plum','cloth')):
        x=2.5+i%3*4;z=4+i//3*5;b(m,t,x,1.2,z,x+3,4,z+3);b(m,'ink',x+.65,4,z+.65,x+2.35,6,z+2.35)
    put('nail_bar','Lacquer Set',cat,m,(1,0,2,15,6,14),'red_dye','nails',base='glass_bottle',price=4)
    m=[];feet(m,7,3,3,13);b(m,'piping',2,5,2,14,7,14);b(m,'quilt',1.8,7,1.8,14.2,9,14.2)
    put('pouf','Tufted Pouf',cat,m,(2,0,2,14,9,14),'pink_carpet','seat',base='stick',top=9,price=4)

def garden():
    cat='Garden'
    m=[];b(m,'oak',1,0,6,15,2,11)
    for x in (1,13):
        b(m,'maple',x,2,7,x+2,16,9)
        b(m,'sage',x-.4,2,6.5,x+.5,15,8)
    for y in (4,9,14):b(m,'maple',1,y,8,15,y+1,9)
    for i,(x,y) in enumerate([(2,3),(5,5),(12,5),(13,9),(3,12),(6,14),(13,14)]):
        b(m,'sage',x-1,y-1,5.5,x+2,y+2,7.8);flower(m,x,y,4.8,'cloth' if i%2 else 'peach')
    put('rose_trellis','Climbing Roses',cat,m,(1,0,6,15,16,11),'rose_bush',base='stick',price=5)
    m=[]
    for x in (0,14):
        b(m,'paper',x,0,6,x+2,30,10);b(m,'sage',x,0,5,x+1,28,6)
        for y,t in [(3,'pink'),(10,'cloth'),(18,'milk'),(26,'cloth')]:flower(m,x+1,y,4.5,t,1.3)
    b(m,'maple',0,28,5,16,30,11);b(m,'sage',-.5,29,4.8,16.5,31,11.2)
    for i,t in enumerate(('milk','cloth','peach','cloth','milk')):flower(m,1.5+i*3.25,29.5,4,t,1.15)
    put('flower_arch','Bloom Arch',cat,m,[(0,0,6,2,16,10),(14,0,6,16,16,10)],'peony',base='birch_fence',price=7,tip='Place with an open block above. Walk between the flowers.')
    m=[];b(m,'oak',1,5,1,15,7,14);b(m,'quilt',1,7,2,15,8,14);b(m,'cloth',1,8,12,15,12,14)
    for x in (1,14):
        for z in (3,11):b(m,'cord',x,6,z,x+1,26,z+1)
        b(m,'sage',x-.2,18,2.8,x+1.2,25,4.2);flower(m,x+.5,19,2,'pink')
    b(m,'maple',0,25,2,16,27,13)
    put('garden_swing','Honeysuckle Swing',cat,m,(1,5,1,15,8,14),'vine','swing',base='stick',price=6,top=8)
    m=[];b(m,'clay',1,0,1,15,3,15);b(m,'panel',0,3,0,16,4,16)
    for x in (0,15):
        for z in (0,15):b(m,'mist',x,4,z,x+1,13,z+1)
    for x in (0,14):b(m,'soft',x,13,0,x+2,14,16)
    for x in (0,15):
        for i in range(4):b(m,'panel',x,13+i,i*2,x+1,14+i,(i+1)*2);b(m,'panel',x,13+i,14-i*2,x+1,14+i,16-i*2)
    b(m,'gold',0,16,7,16,17,9)
    vase(m,4,4,6);vase(m,11,4,9,'paper')
    put('greenhouse','Mini Greenhouse',cat,m,(0,0,0,16,15,16),'glass_pane','garden',base='terracotta',price=7,tip='Look up wildflowers, pressing notes and your garden collection.')
    m=[];b(m,'panel',1,0,1,15,2,15);b(m,'gold',1,1,1,15,1.6,15)
    b(m,'sage',2,2,2,14,2.86,14);b(m,'mist',2,2,13,14,13,14)
    for x in (1,14):
        for z in (1,14):b(m,'brass',x,2,z,x+1,13,z+1)
    b(m,'panel',.7,13,.7,15.3,14,15.3);b(m,'quilt',1.6,14,1.6,14.4,15,14.4)
    b(m,'brass',6.5,15,6.5,9.5,15.75,9.5)
    for x,h,c in [(3,5,'pink'),(12,6,'halo')]:
        b(m,'teal',x,2.8,9,x+.6,h,10);flower(m,x,h,9,c,.55)
    put('butterfly_house','Butterfly House',cat,m,(1,0,1,15,15,15),'glass_pane','flutter',base='honeycomb',price=8,
        tip='Use a full Butterfly Net to settle a guest. An empty hand takes the net and guest back.')
    m=[];b(m,'tile',1,0,1,15,3,15);b(m,'paper',0,3,0,16,5,16)
    b(m,'pool',1,5,1,15,5.6,15);b(m,'soft',6,5,6,10,12,10);b(m,'milk',3,10,3,13,12,13)
    b(m,'pool',3.5,12,3.5,12.5,12.45,12.5);b(m,'gold',7,12,7,9,15,9)
    water=m[:]
    for x,z in [(3,7),(7,3),(12,7),(7,12)]:b(water,'ice',x-.4,5.5,z-.4,x+1.4,12,z+1.4)
    put('fountain','Wishing Fountain',cat,m,[(0,0,0,16,5,16),(3,5,3,13,14,13)],'water_bucket','tap',base='quartz_block',price=9,on=water)
    m=[];b(m,'weave',2,0,2,14,7,14);b(m,'panel',1.5,6,1.5,14.5,8,14.5)
    vase(m,6,7,5);vase(m,10,7,10,'paper')
    put('flower_basket','Cut Flowers',cat,m,(2,0,2,14,12,14),'cornflower',base='stick',price=4)
    m=[];b(m,'brass',5,0,5,11,1,11);b(m,'soft',4,.9,4,12,6,12)
    b(m,'quilt',3.8,2.25,3.8,12.2,4.45,12.2)
    b(m,'panel',5,5.81,5,11,7.25,11);b(m,'gold',4.66,7,4.66,11.34,7.75,11.34)
    b(m,'ink',5.2,7.7,5.2,10.8,7.82,10.8)
    put('bud_vase','Ribbon Vase',cat,m,[(4,0,4,12,8,12),(5,8,5,11,12,11)],'pink_dye','vase',base='clay_ball',top=7,price=5,
        tip='Add three stems, then use paper to wrap a bouquet. Tap with an empty hand to take one stem back.')
    m=[];b(m,'panel',2,0,2,14,6,14);b(m,'brass',2,3,2,14,4,14)
    b(m,'bark',3,6,3,13,7,13)
    for x,y,z in [(5,13,5),(9,16,8),(6,14,10),(11,12,5)]:
        b(m,'jade',x,7,z,x+1,y,z+1);b(m,'sage',x-2,y-2,z-1,x+2,y+2,z+1)
        b(m,'lime',x-.5,y-1,z-2,x+1.5,y+1,z+2)
    put('monstera','Big Leaf Planter',cat,m,(2,0,2,14,14,14),'jungle_leaves',base='clay_ball',price=4)
    m=[];b(m,'oak',6,0,6,10,9,10);b(m,'maple',2,0,4,14,1,12)
    b(m,'panel',1,8,2,15,15,14);b(m,'cloth',2,15,2,14,16,14)
    b(m,'soft',2,9,1,14,15,2);b(m,'ink',4,13,.8,12,14,1)
    b(m,'gold',15,11,5,16,19,6);b(m,'rose',15,16,6,16,19,10)
    heart(m,8,11,.5,'rose',.65)
    put('mailbox','Love Letter Box',cat,m,[(5,0,5,11,8,11),(1,8,1,15,16,14)],'paper','mail',price=6,tip='Read letters and send sealed parcels. Only you can read your inbox.')
    m=[];b(m,'oak',6,0,6,10,14,10);b(m,'panel',1,12,4,15,21,6);b(m,'paper',2,13,3.5,14,20,4)
    for x,h,t in [(3,17,'rose'),(7,16,'sage'),(10,18,'lilac')]:
        b(m,t,x,14,3.1,x+2.5,h,3.55);b(m,'brass',x+.8,h-.5,2.8,x+1.5,h+.5,3.2)
    put('festival_board','Town Noticeboard',cat,m,[(6,0,6,10,12,10),(1,12,3,15,19,6)],'clock','calendar',price=7)


def lights():
    cat='Lighting'
    m=[];b(m,'bark',0,14,10,16,15,11)
    on=m[:]
    for x,h,t in [(1,11,'pink'),(5,9,'cloth'),(9,10,'peach'),(13,11,'sage')]:
        b(m,'ink',x,h+1,10,x+1,14,11);b(m,t,x-.6,h-1,9.4,x+1.6,h+1,11.6)
        b(on,'brass',x,h+1,10,x+1,14,11);b(on,t,x-.6,h-1,9.4,x+1.6,h+1,11.6);b(on,'halo',x-.1,h-.6,9.3,x+1.1,h+.5,9.4)
    put('string_lights','Party Festoon',cat,m,(0,8,9,16,15,12),'glow_berries','light',base='string',price=4,lit=13,on=on,flags='thin',count=3)
    m=[];b(m,'paper',1,0,2,15,1,14)
    on=m[:]
    for x,y,z,t in [(3,7,4,'soft'),(8,10,8,'cloth'),(9,6,3,'gingham')]:
        for obj in (m,on):
            b(obj,t,x,1,z,x+3,y,z+3);b(obj,'ink',x+1.3,y,z+1.3,x+1.7,y+1,z+1.7)
        b(on,'halo',x+1,y+.4,z+1,x+2,y+2.25,z+2)
    put('scented_candles','Candle Trio',cat,m,(1,0,2,15,9,14),'honeycomb','light',base='string',price=4,lit=11,on=on)
    m=[];b(m,'brass',6,12,6,10,16,10);b(m,'gold',4,10,4,12,12,12);b(m,'gold',4,1,4,12,3,12)
    on=m[:]
    for obj,t in [(m,'panel'),(on,'soft')]:
        b(obj,t,3,3,3,13,10,13)
        for y in (4,6,8):b(obj,'piping' if obj is m else 'halo',2.9,y,2.9,13.1,y+.4,13.1)
        b(obj,'rose',7,0,7,9,1,9)
    put('paper_lantern','Paper Lantern',cat,m,(3,1,3,13,16,13),'lantern','light',base='paper',price=5,lit=14,on=on)
    m=[];b(m,'ink',2,1,14,14,15,15);b(m,'night',2.5,1.5,13.5,13.5,14.5,14)
    on=m[:]
    for obj,t in [(m,'plum'),(on,'cloth')]:
        heart(obj,8,8,12.8,t,2)
        if obj is on:heart(obj,8,8,12.5,'paper',1.25)
        heart(obj,8,8,12.35,'night',1)
    put('neon_heart','Neon Heart',cat,m,(2,1,12,14,15,15),'glow_ink_sac','light',base='pink_dye',price=5,lit=15,on=on,flags='thin')
    m=[];b(m,'brass',7,12,7,9,16,9);b(m,'panel',2,10,2,14,12,14)
    for x,h,z in [(3,3,7),(6,1,11),(8,4,4),(11,2,8)]:
        b(m,'oak',x,7,z,x+.5,10,z+.5);b(m,'gold',x-.5,h,z-.5,x+1,7,z+1)
    b(m,'pink',7.5,.4,7,9,2,9);b(m,'cord',8,2,8,8.4,10,8.4)
    put('wind_chimes','Glass Wind Chimes',cat,m,(2,1,2,14,16,14),'amethyst_shard','chime',base='string',price=4,flags='thin',tip='Tap to play a note. A breeze or rainfall can make them sing.')
    m=[];lamp(m,8,0,8,'starry')
    on=[];lamp(on,8,0,8,'halo')
    put('wish_lamp','Starry Night Light',cat,m,(5,0,5,11,8,11),'torch','light',base='paper',price=4,lit=10,on=on)

def office():
    cat='Studio'
    m=[];table(m,12,'soft',1)
    b(m,'panel',1,10,.5,7,12,1);b(m,'brass',3,10.5,.25,5,11.5,.5)
    b(m,'paper',2,12,3,10,12.3,10)
    for y in (4,6,8):b(m,'plum',3,12.3,y,8,12.4,y+.35)
    b(m,'gold',11,12,4,11.5,12.5,11);vase(m,12,12,12)
    put('writing_desk','Correspondence Desk',cat,m,(0,0,1,16,12,16),'feather','mail',price=7)
    m=[];table(m,12,'panel')
    b(m,'ink',2,12,11,10,12.6,14);b(m,'ink',5,12,12,7,15,13)
    b(m,'ink',.2,14,11,12,21,12);b(m,'screen',.7,14.45,10.8,11.5,20.55,11)
    b(m,'black',12.5,12,6,15.8,20,14);b(m,'mist',12.9,12.5,5.8,15.4,19.5,6)
    for y in (13,16):b(m,'piping',13.2,y,5.6,15.2,y+2,5.8)
    b(m,'keys',1,12,3,10,12.5,7);b(m,'soft',11,12,1,15,12.2,5);b(m,'milk',12,12.2,2,14,13.1,4)
    off=[]
    for element in m:
        off.append(json.loads(json.dumps(element).replace('#screen','#black').replace('#piping','#ash')))
    put('gaming_desk','Sunset Gaming Desk',cat,off,[(0,0,0,16,12,16),(0,12,10,16,18,14)],'redstone_lamp','light',lit=7,on=m,price=10)
    m=[];b(m,'panel',2,0,4,14,1,13);b(m,'metal',7,1,7,9,6,9);b(m,'black',0,5,6,16,15,8)
    b(m,'screen',.5,5.5,5.8,15.5,14.5,6)
    off=m[:-1];b(off,'night',.5,5.5,5.8,15.5,14.5,6)
    put('monitor','Dusk Monitor',cat,off,(0,0,4,16,15,13),'redstone','light',base='glass_pane',lit=5,on=m,price=5)
    m=[];b(m,'soft',1,0,4,15,1,12);b(m,'keys',2,1,5,14,1.5,11)
    put('keyboard','Candy Keycaps',cat,m,(1,0,4,15,1.5,12),'redstone','chime',base='stone_button',price=4,tip='Tap for a tiny musical key click.')
    m=[];b(m,'ink',1,0,2,15,1,14);b(m,'screen',2,1,3,12,1.1,13)
    for z,t in [(3,'cloth'),(5,'gold'),(7,'rose')]:b(m,t,12.5,1,z,14,1.3,z+1.6)
    b(m,'milk',4,1.1,4,5,1.7,12)
    put('drawing_tablet','Pocket Sketchpad',cat,m,(1,0,2,15,1.5,14),'ink_sac','album',base='glass',price=5)
    m=[];b(m,'oak',1,0,2,15,2,14);b(m,'paper',2,2,3,14,4,13);b(m,'panel',1,4,2,15,5.5,14)
    for x in (1.5,12.5):
        for z in (2.5,11.5):b(m,'brass',x,5.5,z,x+2,6.5,z+2)
    flower(m,8,4,.9,'rose')
    put('flower_press','Botanical Press',cat,m,(1,0,2,15,6,14),'poppy','garden',base='oak_slab',price=4)
    m=[];b(m,'panel',0,0,14,16,16,15);b(m,'paper',1,1,13.75,15,15,14)
    put('photo_frame','Gallery Frame',cat,m,(0,0,13,16,16,15),'item_frame','frame',base='stick',price=4,top=8,flags='thin')
    m=[];b(m,'cord',0,12,14,16,13,15)
    for x in (1,9):
        b(m,'paper',x,5,13.5,x+6,12,14);b(m,'brass',x+2.4,11.5,13,x+3.6,14,14)
    put('photo_string','Clipped Memories',cat,m,(0,5,13,16,14,15),'item_frame','string',base='string',price=5,top=9,flags='thin')
    m=[];b(m,'panel',0,0,13.5,16,16,15);b(m,'paper',1,1,13,15,15,13.5)
    for x in (3,7,11):
        for y in (3,6,9):b(m,'piping' if y==6 else 'cloth',x,y,12.8,x+2,y+1.5,13)
    b(m,'brass',2,12,12.75,14,14,13)
    put('wall_calendar','Petal Calendar',cat,m,(0,0,13,16,16,15),'clock','calendar',base='paper',price=4,flags='thin')
    m=[];b(m,'panel',.25,0,3,15.75,1,13)
    for x in (1,14):b(m,'brass',x,1,4,x+1,15,5)
    b(m,'maple',0,14,3,16,16,13);b(m,'paper',0,5,3,16,6,13)
    put('collectors_shelf','Curiosity Shelf',cat,m,(0,0,3,16,16,13),'amethyst_shard','shelf',base='stick',top=6,price=5)
    m=[]
    for x in (1,13):b(m,'maple',x,0,3,x+2,14,13)
    b(m,'panel',0,12,1,16,14,15);b(m,'paper',1,14,2,15,14.2,14)
    for x in range(2,13,3):b(m,'ocean',x,14.2,3,x+.45,14.3,13)
    for z in (3,8,12):b(m,'ocean',2,14.2,z,12,14.3,z+.5)
    put('design_table','Drafting Table',cat,m,(0,0,1,16,14,15),'map','catalog',price=6)

def bath():
    cat='Bathroom'
    m=[];feet(m,3,1,1,15,'gold')
    b(m,'panel',.3,2,.3,15.7,4,15.7)
    for x in (0,14):b(m,'soft',x,3,.25,x+2,9,15.75);b(m,'milk',x,8.5,0,x+2,10,16)
    for z in (0,14):b(m,'soft',2,3,z,14,9,z+2);b(m,'milk',2,8.5,z,14,10,z+2)
    b(m,'brass',6,10,14,10,11,16);b(m,'gold',7,11,12,9,12,16);b(m,'pool',2,4,2,14,7,14)
    for x,z in [(3,8),(4,11),(10,12),(11,4),(6,3)]:b(m,'milk',x,7,z,x+2,7.85,z+2)
    put('bubble_bath','Bubble Tub',cat,m,[(0,0,0,16,5,16),(0,5,0,2,10,16),(14,5,0,16,10,16),(2,5,0,14,10,2),(2,5,14,14,10,16)],'water_bucket','bath',base='white_terracotta',price=8,top=5)
    m=[];b(m,'panel',4,0,5,12,11,13);b(m,'paper',1,10,2,15,14,16)
    b(m,'mist',3,14,4,13,14.2,13);b(m,'brass',7,14,14,9,17,16);b(m,'gold',7,17,11,9,18,16)
    water=m[:];b(water,'pool',3,14.25,4,13,14.5,13);b(water,'ice',7.45,14.5,11.5,8.55,17,12.5)
    put('washbasin','Porcelain Basin',cat,m,[(4,0,5,12,10,13),(1,10,2,15,14,16)],'bucket','tap',base='white_terracotta',price=6,on=water)
    m=[];b(m,'brass',0,13,11,16,14,12)
    for x in (1,13):b(m,'gold',x,12.5,11,x+2,14.5,16)
    b(m,'cloth',3,2,10,13,14.5,12.5);b(m,'soft',3,3,9.9,13,4,10)
    heart(m,8,9,9.5,'paper',.8)
    put('towel_rail','Hanging Towel',cat,m,(0,2,10,16,15,16),'white_carpet',base='stick',price=4,flags='thin')
    m=[]
    for i,t in enumerate(('soft','paper','cloth')):b(m,t,2+i*.3,i*2.5,3,14-i*.3,i*2.5+2.4,13)
    b(m,'piping',6.75,0,2.8,9.25,7.55,13.2)
    put('towels','Spa Towels',cat,m,(2,0,3,14,7,13),'white_carpet',base='string',price=3)
    m=[];b(m,'weave',1,0,1,15,13,15);b(m,'gingham',.5,12,.5,15.5,14,15.5);b(m,'maple',2,14,2,14,15,14)
    b(m,'brass',6,15,7,10,16,9)
    put('hamper','Laundry Hamper',cat,m,(1,0,1,15,15,15),'bamboo','storage',base='stick',price=5)
    m=[];b(m,'paper',2,0,2,14,1,14)
    for x,y,z,t in [(3,7,8,'cloth'),(8,5,3,'pool'),(9,8,9,'rose')]:
        b(m,t,x,1,z,x+3,y,z+3);b(m,'gold',x+1,y,z+1,x+2,y+1,z+2);b(m,'milk',x,y+1,z+1,x+2.5,y+1.5,z+2)
    put('bath_oils','Rose Bath Oils',cat,m,(2,0,2,14,8,14),'pink_petals','perfume',base='glass_bottle',price=4)
    for id,name,t,ingredient in [('meadow_paper','Wildflower Paper','sprig','azure_bluet'),('gingham_paper','Gingham Paper','gingham','pink_dye'),('star_paper','Midnight Paper','starry','glow_berries'),('ceramic_tile','Glazed Tiles','tile','clay_ball'),('wainscot','Painted Paneling','panel','stick')]:
        m=[];b(m,t,0,0,15,16,16,16)
        if id=='wainscot':
            for y in (0,12,15):b(m,'soft',0,y,14.5,16,y+1,15)
            for x in (1,14):b(m,'piping',x,2,14.9,x+1,11,15)
        put(id,name,'Wall coverings',m,(0,0,14.5,16,16,16),ingredient,base='paper',price=3,count=8,flags='thin',tip='Place flush against a wall. Use the wand to match your room.')
def basin():
    # A scalloped porcelain basin. The player's own reflection hovers above the water.
    m=[]
    def roundel(t,y,w,h,cut):
        i=(16-w)/2
        b(m,t,i+cut,y,i,16-i-cut,y+h,i+cut)
        b(m,t,i,y,i+cut,16-i,y+h,16-i-cut)
        b(m,t,i+cut,y,16-i-cut,16-i-cut,y+h,16-i)
    roundel('piping',0,12,1.4,2)
    roundel('pearl',1.4,11,1.2,2)
    roundel('brass',2.6,8,.59,1)
    roundel('starry',3.19,7,3.31,1)
    for x in (5,10):
        for z in (5,10):b(m,'paper',x-.45,3.14,z-.45,x+1.45,6.48,z+1.45)
    roundel('gold',6.5,9,.72,2)
    roundel('piping',7.22,12,1.28,2)
    roundel('soft',8.5,14,1,2)
    roundel('pool',9.5,13,.59,2)
    # Glazed edges and four gold clasps
    for z in (.5,14):
        b(m,'pearl',3,9,z,13,10.86,z+1.5)
        b(m,'gold',4,10.86,z+.2,12,11.1,z+1.24)
        flower(m,8,9.9,z-.44 if z<2 else z+1.07,'cloth',.79)
    for x in (.5,14):
        b(m,'pearl',x,9,3,x+1.5,10.86,13)
        b(m,'gold',x+.2,10.86,4,x+1.24,11.1,12)
    for x in (1.5,12.5):
        for z in (1.5,12.5):
            b(m,'cloth',x,9,z,x+2,11.4,z+2)
            b(m,'custard',x+.32,11.4,z+.32,x+1.68,11.86,z+1.68)
    for x,z in ((4,4),(10,10)):
        b(m,'jade',x-.4,10.09,z,x+2.4,10.29,z+1.83)
        b(m,'sage',x+.3,10.22,z-.2,x+1.7,10.32,z+2.33)
        b(m,'cloth',x,10.29,z+.27,x+2,10.77,z+1.67)
        b(m,'paper',x+.45,10.77,z+.35,x+1.5,11.25,z+1.42)
    put('wishing_pool','Wishing Pool','Garden',m,[(2,0,2,14,3,14),(4,3,4,12,7,12),(.5,7,.5,15.5,11.75,15.5)],
        'amethyst_shard','wishes',base='glass',price=8,lit=12,
        tip='Visit the Petalborn pool or send up four wish lanterns. Leave three blocks clear above the water.')

def generate():
    bedrooms();kitchen();living();vanity();garden();lights();office();bath();basin()
    write(ROOT/'pastelpetal/workshop.json',entries,True)
    write(A/'lang/en_us.json',lang,True)
    for kind in ('block','item'):write(ROOT/f'data/minecraft/tags/{kind}/beds.json',dict(values=beds))
    print('Workshop:',len(entries),'pieces in',len({e['category'] for e in entries}),'collections')
if __name__=='__main__':generate()
