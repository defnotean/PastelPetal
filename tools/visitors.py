"""Pixel costumes of the seven wandering woodland visitors."""
from pathlib import Path
from PIL import Image,ImageDraw
from workshop import A
def paint(i,fur,shade,snout,shirt,collar,lining):
    im=Image.new('RGB',(64,64),'#'+fur)
    g=ImageDraw.Draw(im)
    def box(x,y,x2,y2,color): g.rectangle((x,y,x2,y2),'#'+color)
    # Head. UV 0,0 / 12 x 10 x 10
    box(0,17,43,19,shade);box(7,19,26,19,snout)
    for x in [1,5,12,20,28,35,40]: box(x,12+(x%4),x,13+(x%4),shade)
    box(10,10,21,19,fur)
    if i in (2,6):
        box(10,10,21,11,shade);box(10,12,14,12,shade);box(17,12,21,12,shade)
        box(10,12,11,15,shade);box(20,12,21,15,shade)
    if i in (1,5):
        box(10,16,21,19,snout);box(11,15,14,16,snout);box(17,15,20,16,snout)
    box(14,16,17,18,snout);box(13,17,18,19,snout)
    for x in (12,18):
        box(x,14,x+1,16,'392539');box(x+1,14,x+1,14,'fff8ef')
        box(x-1,17,x,17,'ee8e9a')
    box(19,17,20,17,'ee8e9a')
    box(15,16,16,16,'794252');box(15,18,16,18,'ba736d')
    if i==4:
        box(10,13,21,17,fur);box(12,16,19,16,'596440');box(11,15,11,15,'596440');box(20,15,20,15,'596440')
        box(10,17,11,17,'f3878d');box(20,17,21,17,'f3878d')
    # Apron, cuffs, stockings, boots
    box(0,21,27,34,shirt);box(0,26,27,27,collar);box(0,33,27,34,collar)
    box(7,28,12,33,lining);box(8,30,11,32,'fff0d3');box(9,28,10,28,'ffb567');box(9,31,10,31,collar)
    box(30,22,43,29,shade);box(30,26,43,27,lining);box(30,28,43,29,'744048');box(34,28,35,28,'efb568')
    box(48,21,59,29,shirt);box(48,27,59,27,lining);box(48,28,59,29,fur)
    # Ear inners, ear tip and ribbon UVs
    box(0,38,9,47,fur);box(3,41,3,46,'ee8ea3')
    box(14,38,25,44,shade);box(16,41,19,42,'ef98a3')
    if i==4:
        box(14,38,25,44,fur);box(17,40,18,42,'30253a');box(18,40,18,40,'fff7ea')
    box(28,38,39,44,shirt);box(41,38,50,44,collar)
    box(0,49,29,61,collar);box(0,54,29,55,'f4bc62');box(32,49,55,62,shirt)
    box(53,38,63,46,snout);box(52,48,63,55,'ffbd62')
    im.save(A/f'textures/entity/visitor_{i}.png')
for i,swatches in enumerate([
    ('fff0de','edd3b9','fffaf0','ef99b1','bd526e','ffe3d3'),
    ('e48a4f','bd543c','fff2cb','5eab96','366568','d3e7c3'),
    ('fcddb4','715266','fff2dc','a18be3','624469','e4d8ff'),
    ('b67a52','8d5541','ebc38f','99b05f','5f7249','fff6ce'),
    ('a6d673','87ae54','e8ef9e','efb359','a85949','fff6ce'),
    ('dda57b','a26451','fff0ce','6bbadc','446b91','d3eff1'),
    ('ffc986','a55142','ffe1bb','d58460','66436f','fff4cb'),
]):paint(i,*swatches)
