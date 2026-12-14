"""Four flacons with eight flower essences, little labels and atomizers."""
from craft_art import *
liquids=['ec7892','ffbb49','4dd2c9','ff7f4c','dcb9e8','82c7f7','ce4068','9474ee']
ink='#552f50';dark='#774369';gold='#f6b055';cream='#fff5c8';mint='#ddffef'
def bottle(i,n):
    im=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(im);liq=liquids[i]
    def rect(coords,c):d.rectangle(coords,c)
    def shape(p,c,b=ink):d.polygon(p,c,b)
    # neck
    rect((11,5,20,16),ink);rect((12,6,19,13),mint)
    rect((13,6,14,10),cream)
    # glass profiles
    if n==0:poly=[(10,10),(21,10),(27,16),(27,23),(22,29),(9,29),(4,23),(4,16)]
    if n==1:poly=[(9,11),(22,11),(24,14),(24,27),(22,30),(9,30),(7,27),(7,14)]
    if n==2:poly=[(9,9),(15,11),(22,9),(28,14),(28,21),(18,29),(13,29),(3,21),(3,14)]
    if n==3:poly=[(9,10),(22,10),(28,18),(23,29),(8,29),(3,18)]
    shape(poly,mint)
    bounds=im.getbbox()
    for y in range(14,30):
        for x in range(4,29):
            if im.getpixel((x,y))[:3]==(221,255,239) and im.getpixel((x,y+1))[:3]==(221,255,239):
                im.putpixel((x,y),shade(liq,53 if y==14 else -25 if y>24 else 10 if x<10 else 0)+(255,))
    for j in [0,1]:
        rect((9+j,7+j,22-j,11-j),gold if j else ink)
    if n==0:
        rect((10,1,21,7),ink);rect((11,2,20,5),gold);rect((12,3,18,4),cream)
    elif n==1:
        shape([(11,0),(16,4),(21,0),(24,3),(22,6),(11,6),(8,3)],'#7fe1ae')
        rect((14,4,17,6),gold)
    elif n==2:
        shape([(10,2),(13,0),(16,2),(19,0),(22,2),(16,7)],'#fd869e')
    else:
        shape([(11,3),(14,0),(18,0),(21,3),(18,7),(14,7)],'#94c7ff')
        rect((14,2,16,3),mint)
    rect((12,8,14,9),cream)
    rect((9,15,10,18),'#fffefc');rect((9,19,9,20),mint)
    shape([(11,20),(15,16),(20,19),(20,23),(16,26),(11,23)],cream,dark)
    rect((14,19,17,22),'#'+liq);rect((15,20,16,21),gold)
    d.point((21,14),cream)
    if n==3:
        d.line((20,9,26,8,28,10),dark,2);d.ellipse((25,8,31,13),'#ef99af',ink)
    else:
        d.line((19,9,24,6,25,9,20,9,23,12),dark,2);d.line((20,9,24,7,24,9,20,9,23,12),'#'+liq)
    return im
cases=[]
for f in range(8):
    for n in range(4):
        name=str(4*f+n)
        path='item/fragrance/'+name
        im=bottle(f,n)
        save(im,ART/'fragrance'/(name+'.png'))
        save(im,A/('textures/'+path+'.png'))
        write(A/('models/'+path+'.json'),dict(parent='minecraft:item/generated',textures=dict(layer0=P+path)))
        cases.append({'when':name,'model':dict(type='minecraft:model',model=P+path)})
write(A/'items/perfume.json',dict(model=dict(type='minecraft:select',property='minecraft:custom_model_data',index=0,cases=cases,fallback=cases[0]['model'])))
names({'item.pastelpetal.perfume':'Flower Perfume'})
print('Mixed 32 scents')
