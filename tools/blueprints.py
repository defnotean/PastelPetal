"""Isometric sketches and inventory illustrations from the furniture models."""
from craft_art import *
pale='#feffec';cyan='#92f3f1';coral='#ffad9f'
im=Image.new('RGBA',(16,16))
g=ImageDraw.Draw(im)
for i,c in enumerate(['#352b56','#55ccea','#5081bf']):
    g.rectangle((1+i,2+i,14-i,13-i),c)
g.rectangle((1,1,4,13),'#352b56');g.rectangle((2,2,3,12),pale)
g.line((6,6,9,4,12,6,12,9,9,11,6,9,6,6),cyan)
g.line((6,6,9,8,12,6),pale);g.line((9,8,9,11),pale)
g.rectangle((12,10,14,12),'#ef9ca8')

inks={
    'Bedroom':('674370','bf67a5','ffb1cd'),
    'Kitchen':('844764','c5696c','ffb577'),
    'Living room':('394f8d','526ebb','9ee5ff'),
    'Vanity':('633675','9864b9','ffb3f4'),
    'Garden':('245f61','429478','c7f099'),
    'Lighting':('754366','c97c65','ffed6a'),
    'Studio':('324581','5d6cd2','d0bcff'),
    'Bathroom':('2e5a7c','499abb','98ffed'),
    'Wall coverings':('61447a','91578a','ffccbc')
}
cases=[]
def sketch(row):
    id=row['id']
    model=json.loads((A/'items'/(id+'.json')).read_text())['model']
    while 'fallback' in model:
        model=model['fallback']
    item=model['model'].split(':')[1]
    block=json.loads((A/'models'/(item+'.json')).read_text())
    while 'elements' not in block:
        block=json.loads((A/'models'/(block['parent'].split(':')[1]+'.json')).read_text())
    parts=block['elements']
    image=Image.new('RGB',(144,74),'#24407a')
    d=ImageDraw.Draw(image)
    for x in range(0,144,6):d.line((x,0,x,73),'#2c4c88')
    for y in range(0,74,6):d.line((0,y,143,y),'#2c4c88')
    d.rectangle((2,2,141,71),outline='#749eda')
    for x in (6,136):
        for y in (6,67):
            d.line((x-2,y,x+2,y),pale);d.line((x,y-2,x,y+2),pale)
    def projection(x,y,z):return (.85*x+.54*z,.3*x-.42*z-.86*y)
    def corners(box):
        x,y,z=box['from'];X,Y,Z=box['to']
        return [projection(a,b,c) for a in (x,X) for b in (y,Y) for c in (z,Z)]
    allpoints=[pt for box in parts for pt in corners(box)]
    lx=min(x for x,y in allpoints);hx=max(x for x,y in allpoints)
    ly=min(y for x,y in allpoints);hy=max(y for x,y in allpoints)
    s=min(83/(hx-lx),52/(hy-ly))
    def pt(x,y):return (round((x-(hx+lx)/2)*s+72),round((y-(hy+ly)/2)*s+37))
    for x,y in [pt(lx,ly),pt(lx,hy),pt(hx,ly),pt(hx,hy)]:
        d.line((x,7,x,67),'#4470af')
        d.line((11,y,132,y),'#4470af')
    def sortkey(b):
        x,y,z=b['from'];X,Y,Z=b['to'];return (x+X)*.6+(y+Y)*.8-(z+Z)
    for box in sorted(parts,key=sortkey):
        ps=[pt(*p) for p in corners(box)]
        for idx,fill,edge in [((4,5,7,6),'#244580','#7cd4ec'),((0,2,6,4),'#3666a3',cyan),((2,3,7,6),'#5d98cb',pale)]:
            poly=[ps[i] for i in idx]
            d.polygon(poly,fill=fill,outline=edge)
    # Dimension rulers, filled approval stamp.
    d.line((14,12,14,61),pale)
    for y in range(12,62,4):d.line((14,y,17 if (y-12)%16==0 else 15,y),pale)
    d.line((105,62,129,62),pale)
    for x in range(105,130,4):d.line((x,62,x,59 if (x-105)%12==0 else 61),pale)
    d.polygon([(113,16),(116,13),(120,16),(123,13),(126,16),(126,19),(120,25),(113,19)],fill=coral,outline=pale)
    d.line((116,16,116,17),pale)
    save(image,ART/'plans'/(id+'.png'))

    # A curled edge, room-specific ink and a sketch big enough to read in a hotbar.
    mini=Image.new('RGBA',(32,32))
    g=ImageDraw.Draw(mini)
    dark,mid,light={'star_bed':('3a3c78','9961e1','fff5af'),
                    'cloud_bed':('384f8b','699ce7','83eeff')}.get(id,inks[row['category']])
    edge='#302641'
    g.rectangle((2,2,31,29),edge)
    g.rectangle((4,4,29,27),'#'+light)
    g.rectangle((5,5,28,26),'#'+dark)
    for x in range(9,29,5):g.line((x,5,x,26),shade(dark,13))
    for y in range(6,27,5):g.line((5,y,28,y),shade(dark,13))
    g.rectangle((0,0,7,31),edge)
    g.rectangle((2,2,5,29),'#f9d4bc')
    g.rectangle((2,3,3,27),pale)
    g.rectangle((2,6,5,7),'#'+mid)
    g.rectangle((2,24,5,25),'#'+mid)
    s=min(19/(hx-lx),18/(hy-ly))
    def icon(x,y):
        return round((x-(hx+lx)/2)*s+18),round((y-(hy+ly)/2)*s+15)
    for box in sorted(parts,key=sortkey):
        ps=[icon(*p) for p in corners(box)]
        for face,color in (((4,5,7,6),'#'+mid),((0,2,6,4),'#'+light),((2,3,7,6),pale)):
            poly=[ps[i] for i in face]
            span=min(max(axis)-min(axis) for axis in zip(*poly))
            g.polygon(poly,fill=color,outline=shade(dark,14) if len(set(poly))==4 and span>=3 else None)
    if id=='star_bed':
        g.line((21,8,21,12),'#fff175')
        g.line((19,10,23,10),'#fff175')
        g.point((21,10),pale)
    if row['category']=='Wall coverings':
        # Show the swatch itself. Several wall plans share the same geometry.
        key={'meadow_paper':'sprig','gingham_paper':'gingham','star_paper':'starry',
             'ceramic_tile':'tile','wainscot':'panel'}[id]
        path=A/'textures'/(block['textures'][key].split(':')[1]+'.png')
        swatch=Image.open(path).convert('RGBA').resize((14,14),Image.Resampling.NEAREST)
        g.rectangle((10,7,25,22),pale)
        mini.alpha_composite(swatch,(11,8))
    g.polygon([(24,25),(27,22),(31,22),(31,26),(28,29),(24,29)],edge)
    g.rectangle((26,24,29,27),'#'+light)
    g.rectangle((26,24,27,25),pale)
    path='item/plans/'+id
    save(mini,A/('textures/'+path+'.png'))
    write(A/('models/'+path+'.json'),dict(parent='minecraft:item/generated',textures=dict(layer0=P+path)))
    cases.append({'when':id,'model':dict(type='minecraft:model',model=P+path)})
catalog=json.loads((ROOT/'pastelpetal/workshop.json').read_text(encoding='utf8'))
for row in catalog:sketch(row)
flat('blueprint',im,'Keepsake Blueprint')
write(A/'items/blueprint.json',dict(model=dict(type='minecraft:select',property='minecraft:custom_model_data',
    index=0,cases=cases,fallback=dict(type='minecraft:model',model=P+'item/blueprint'))))
print('Sketched',len(catalog),'blueprints')
