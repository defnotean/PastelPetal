"""Small portraits for the six real regulars, in the same colors as their coats."""
from PIL import Image,ImageDraw
from pathlib import Path
out=Path(__file__).resolve().parents[1]/"src/main/resources/assets/pastelpetal/textures/gui/journal/guests"
SWATCHES=(
    ('fff0de','edd3b9','fffaf0','ef99b1','bd526e','ffe3d3','b5debe','71af94'),
    ('e48a4f','bd543c','fff2cb','5eab96','366568','d3e7c3','ffda9c','dc925c'),
    ('fcddb4','715266','fff2dc','a18be3','624469','e4d8ff','fdc6ac','e28975'),
    ('b67a52','8d5541','ebc38f','99b05f','5f7249','fff6ce','cdf0b0','77b26f'),
    ('a6d673','87ae54','e8ef9e','efb359','a85949','fff6ce','97d3e8','5097ae'),
    ('dda57b','a26451','fff0ce','6bbadc','446b91','d3eff1','a39ad1','61568c'),
)

def draw(i,swatches):
    fur,shade,muzzle,coat,collar,lining,sky,hills=swatches
    ink='4c2a38'
    light='fffbdf'
    pink='ed8192'
    im=Image.new('RGBA',(48,48))
    g=ImageDraw.Draw(im)
    def box(x,y,r,b,c):
        g.rectangle((x,y,r,b),fill='#'+c)
    def pad(x,y,r,b,c,cut=1):
        if min(r-x,b-y)<2*cut:
            box(x,y,r,b,c)
            return
        box(x+cut,y,r-cut,b,c);box(x,y+cut,r,b-cut,c)
        for j in range(1,cut):
            box(x+cut-j,y+j,r-cut+j,b-j,c)
    def chip(x,y,r,b,c,cut=1):
        pad(x-1,y-1,r+1,b+1,ink,cut+1);pad(x,y,r,b,c,cut)
    def star(x,y,c):
        box(x-1,y,x+1,y,c);box(x,y-1,x,y+1,c)
    pad(0,0,47,47,ink,4)
    pad(1,1,46,46,light,4)
    pad(3,3,44,44,collar,3)
    pad(4,4,43,43,sky,3)
    pad(5,22,42,43,hills,3)
    for k in range(2):
        for x in range(6,42,2):
            y=21+((x+3*i+5*k)//4)%3
            box(x,y,x+1,y+4,hills)
    for x,y in [(7,10),(37,13),(9,19),(40,7),(6,28),(40,26),(10,37),(37,39)]:
        star(x,y,light)
    for x in (5,42):
        for y in range(8,40,5):box(x,y,x,y,light)
    for y in (5,42):
        for x in range(8,40,5):box(x,y,x,y,light)
    # Woven collar and sleeves
    chip(11,34,36,42,coat,4)
    pad(16,34,31,42,collar,3)
    box(17,36,30,38,lining)
    box(22,38,25,42,lining)
    box(23,39,24,40,'c18945')
    for s in (0,1):
        x=10+20*s
        if i==0:
            x=15+12*s
            chip(x,5,x+5,20,fur,2)
            pad(x+2,8,x+3,17,pink)
        if i in (1,2):
            x=11+17*s
            chip(x,10,x+8,20,shade,2)
            box(x+2,12,x+6,17,fur)
            box(x+3,14,x+5,17,pink)
            box(x+2,9,x+4,10,ink)
        if i==3:
            chip(x,12,x+7,19,fur,2)
            pad(x+2,13,x+5,17,shade)
        if i==5:
            x=13+18*s
            chip(x,5,x+2,17,'92513e')
            chip(x-(3 if not s else 0),9,x+(5 if s else 2),11,'92513e')
            pad(x,9,x+2,12,'92513e')
            chip(x-4,16,x+6,21,fur,2)
            box(x-2,18,x+4,19,pink)
    chip(10,15,37,35,shade,5)
    pad(10,15,37,33,fur,5)
    if i==2:
        box(14,16,20,19,shade);box(27,16,33,19,shade)
        box(12,18,15,21,shade);box(32,18,35,21,shade)
        box(20,15,27,16,shade)
        box(22,16,25,19,shade)
    if i==3:
        chip(14,10,33,15,coat,2)
        box(17,9,30,11,coat)
        box(24,7,26,8,ink)
        box(14,14,32,15,collar)
        box(10,16,28,17,ink)
        box(11,15,27,16,collar)
    if i in (1,5):
        pad(12,27,35,33,muzzle,3)
        for x in (12,32):
            box(x,25,x+3,28,muzzle)
    if i in (0,2,5):
        y=16 if i!=5 else 18
        x=29
        for side in (-1,1):
            chip(x+side*4-2,y-2,x+side*4+2,y+2,coat)
            box(x+side*3,y,x+side*3,y,collar)
        chip(x-1,y-1,x+1,y+1,'fbc160')
    if i==4:
        pad(12,28,35,34,muzzle,3)
        for x in (15,32):
            chip(x-4,12,x+4,21,fur,3)
            pad(x-3,14,x+3,20,light,2)
            pad(x-1,15,x+1,19,ink)
            box(x,15,x+1,16,'ffffff')
        box(19,28,28,28,ink);box(17,26,18,27,ink);box(29,26,30,27,ink)
        box(22,29,25,30,pink)
        box(21,23,21,24,shade);box(26,23,26,24,shade)
    else:
        for x in (16,29):
            pad(x,23,x+2,27,'372335')
            box(x+1,23,x+2,24,light)
            box(x+1,27,x+1,27,'84534d')
        pad(19,28,28,34,muzzle,2)
        pad(22,28,25,30,ink)
        box(23,28,24,28,'98585b')
        box(23,32,24,32,'bb7166')
        if i==2:
            for y in (30,32):
                box(9,y,14,y,ink);box(33,y,38,y,ink)
        if i==5:
            for x,y in ((21,19),(26,19),(23,21)):box(x,y,x+1,y+1,muzzle)
    for x in (12,31):pad(x,28 if i!=4 else 24,x+4,30 if i!=4 else 26,pink)
    # Tea and the two paws
    pad(27,37,34,42,light,1);box(30,39,32,40,coat)
    chip(16,37,30,42,light)
    box(17,37,29,38,'ac6041')
    box(22,40,24,41,coat)
    for x in (13,30):chip(x,38,x+4,42,fur,1)
    im.save(out/f'{i}.png')
if __name__=='__main__':
    out.mkdir(parents=True,exist_ok=True)
    for i,v in enumerate(SWATCHES):draw(i,v)
