"""Sheet music for mailed songs."""
import json
from PIL import Image, ImageDraw
from workshop import A,write
im=Image.new('RGBA',(32,32))
d=ImageDraw.Draw(im)
b=d.rounded_rectangle
s='#623549'
b((6,2,27,28),2,'#e59d7b',s)
b((7,3,26,26),1,'#ffefc5')
b((9,4,25,24),1,'#fff9e6')
for y in range(8,18,2):d.line((10,y,24,y),'#dc9f93')
for x,y in [(12,16),(21,13)]:
    d.ellipse((x-2,y-2,x+2,y+1),s)
    d.line((x+1,y,x+1,y-8),s,2)
d.line((13,8,22,5),s,3)
b((3,23,27,29),3,'#e88b71',s)
b((4,24,23,26),1,'#fff3ca')
d.rectangle((11,21,18,29),fill='#e25072',outline=s)
d.line((13,22,13,28),'#ffb5ad')
d.ellipse((13,23,16,26),'#ffdf70',s)
im.save(A/'textures/item/sheet_music.png')
write(A/'models/item/sheet_music.json',dict(parent='minecraft:item/generated',textures=dict(layer0='pastelpetal:item/sheet_music')))
write(A/'items/sheet_music.json',dict(model=dict(type='minecraft:model',model='pastelpetal:item/sheet_music')))
lang=json.loads((A/'lang/en_us.json').read_text(encoding='utf8'))
lang['item.pastelpetal.sheet_music']='Sheet Music'
write(A/'lang/en_us.json',lang,True)
