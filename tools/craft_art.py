"""Small, deterministic exporters for the new collectible items. No game assets are sampled."""
from pathlib import Path
from PIL import Image,ImageDraw
import random,json
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
A=ROOT/'assets/pastelpetal'
D=ROOT/'data/pastelpetal'
P='pastelpetal:'
ART=A/'textures/gui/journal'
def write(path,obj,pretty=False):
    path.parent.mkdir(parents=True,exist_ok=True)
    data=(json.dumps(obj,ensure_ascii=False,indent=2 if pretty else None,
                     separators=None if pretty else (',',':'))+'\n').encode('utf-8')
    if not path.exists() or path.read_bytes()!=data:path.write_bytes(data)
def save(im,path):
    path.parent.mkdir(parents=True,exist_ok=True)
    im.save(path)
def names(labels):
    path=A/'lang/en_us.json'
    table=json.loads(path.read_text(encoding='utf8'))
    table.update(labels);write(path,table,True)
def drops(id):
    write(D/'loot_table/blocks'/(id+'.json'),dict(type='minecraft:block',pools=[dict(
        condition=dict(type='minecraft:survives_explosion'),rolls=1,
        entries=[dict(type='minecraft:item',name=P+id)])],random_sequence=P+'blocks/'+id))
def recipe(id,pattern,key,n=1):
    write(D/'recipe'/(id+'.json'),dict(type='minecraft:crafting_shaped',pattern=pattern,
        key={k:v if ':' in v else 'minecraft:'+v for k,v in key.items()},result=dict(id=P+id,count=n)))
def item(id,model=None):
    write(A/'items'/(id+'.json'),dict(model=dict(type='minecraft:model',model=P+(model or 'item/'+id))))
def flat(id,im,label):
    names({'item.pastelpetal.'+id:label})
    save(im,A/'textures/item'/(id+'.png'))
    item(id)
    write(A/'models/item'/(id+'.json'),dict(parent='minecraft:item/generated',textures=dict(layer0=P+'item/'+id)))
def shade(s,inc):
    return tuple(min(255,max(0,c+inc)) for c in bytes.fromhex(s))
def cube(model,t,x,y,z,X,Y,Z,full=(),**side):
    assert x<X and y<Y and z<Z and -16<=min(x,y,z) and max(X,Y,Z)<=32
    faces={}
    for f in ('north','south','east','west','down','up'):
        tex=side.get(f,t)
        if tex is None:continue
        w,h=(X-x,Z-z) if f in ('up','down') else (Z-z if f in ('east','west') else X-x,Y-y)
        if f in full:w=h=16
        faces[f]=dict(texture='#'+tex,uv=[0,0,max(1,min(16,w)),max(1,min(16,h))])
    model.append({'from':[x,y,z],'to':[X,Y,Z],'faces':faces})
def model(id,m,tx,particle,gui):
    used={v['texture'][1:] for e in m for v in e['faces'].values()}
    assert used<=tx.keys(),used-tx.keys()
    write(A/'models/block'/(id+'.json'),dict(parent='minecraft:block/block',
        textures=dict(particle='#'+particle,**{k:tx[k] for k in sorted(used|{particle})}),elements=m,display=dict(gui=gui)))
