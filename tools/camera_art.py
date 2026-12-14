"""Original pocket camera sprite and crafting recipe."""
from workshop import A,D,write
from PIL import Image,ImageDraw
import json
img=Image.new("RGBA",(32,32))
g=ImageDraw.Draw(img)
def r(x,y,w,h,c,rad=0):
    g.rounded_rectangle((x,y,x+w-1,y+h-1),rad,'#'+c)
def e(x,y,w,c):
    g.ellipse((x,y,x+w-1,y+w-1),'#'+c)
ink='512f43'
rose='f487a0'
paper='ffefda'
r(5,5,7,7,ink,2);r(6,6,5,4,'ffe698')
r(15,3,12,8,ink,2);r(16,4,10,6,'dfbad7');r(18,5,6,4,ink);r(19,6,4,2,'97d4e2')
r(1,8,30,20,ink,4);r(2,9,28,17,'da577a',3);r(3,9,26,15,rose,2);r(3,11,26,4,paper)
r(4,10,6,4,ink,1);r(5,11,4,2,'ffdb68')
r(24,10,4,4,ink,2);r(25,11,2,2,'e0475f')
for x,w,c in [(9,15,ink),(10,13,paper),(11,11,'c791a7'),(12,9,ink),(13,7,'775488'),(14,5,'405b83')]:e(x,17-w//2,w,c)
r(17,14,2,3,paper);r(14,18,2,2,'72cfd1')
r(5,18,4,1,paper);r(6,17,1,3,paper)
img.save(A/'textures/item/pocket_camera.png')
write(A/'models/item/pocket_camera.json',dict(parent='minecraft:item/generated',textures={'layer0':'pastelpetal:item/pocket_camera'}))
write(A/'items/pocket_camera.json',dict(model=dict(type='minecraft:model',model='pastelpetal:item/pocket_camera')))
lang=json.loads((A/'lang/en_us.json').read_text(encoding='utf8'))
lang.update({'item.pastelpetal.pocket_camera':'Pocket Camera','key.pastelpetal.camera':'Pocket Camera'})
write(A/'lang/en_us.json',lang,True)
write(D/'recipe/pocket_camera.json',dict(type='minecraft:crafting_shaped',pattern=[' B ','IGI',' P '],
    key={'B':'minecraft:stone_button','I':'minecraft:iron_ingot','G':'minecraft:glass_pane','P':'minecraft:paper'},
    result=dict(id='pastelpetal:pocket_camera')))
