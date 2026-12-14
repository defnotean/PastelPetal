"""Original square framing mats for the pocket camera, saved at map resolution."""
from craft_art import *
import math
n=128
cream='#fff5dc'
white='#fffcf2'
berry='#d9556c'
gold='#ffcf56'
def box(x,y,w,h,c):draw.rectangle((x,y,x+w-1,y+h-1),fill=c)
def circle(x,y,r,c):draw.ellipse((x-r,y-r,x+r,y+r),fill=c)
def ring(i,c,w=1):draw.rectangle((i,i,n-i-1,n-i-1),outline=c,width=w)
def star(x,y,c):
    box(x,y-2,1,5,c);box(x-1,y-1,3,3,c);box(x-2,y,5,1,c)
def petal(x,y,c,core):
    box(x-1,y-3,3,7,c);box(x-3,y-1,7,3,c);box(x-1,y-1,3,3,core)
def heart(x,y,c):
    box(x-3,y-1,7,2,c);box(x-2,y+1,5,1,c);box(x-1,y+2,3,1,c)
    box(x-2,y-2,2,1,c);box(x+1,y-2,2,1,c);box(x,y+3,1,1,c)
def paw(x,y,c):
    circle(x,y+2,2,c);box(x-3,y+2,7,2,c)
    for i,j in [(-4,0),(-2,-3),(2,-3),(4,0)]:circle(x+i,y+j,1,c)
def tea(x,y):
    box(x+2,y-2,5,4,'#86505a');box(x+2,y-1,4,2,cream)
    box(x-4,y-2,9,5,'#477d86');box(x-3,y+2,7,2,'#246274')
    box(x-3,y-2,7,1,'#824333');box(x-4,y-3,9,1,white);box(x-5,y+4,11,1,'#ca8260')
    box(x-1,y,3,2,white);box(x,y+2,1,1,white)
    box(x-1,y-5,3,1,'#d4906c');box(x+1,y-6,2,1,'#d4906c')
def lantern(x,y):
    box(x-2,y-6,5,2,'#692d48');box(x-4,y-4,9,9,'#ed5557')
    box(x-5,y-3,11,7,'#ed5557');box(x-2,y-4,5,9,'#ff9d4d')
    box(x-2,y+5,5,2,'#692d48');box(x,y+7,1,3,gold);star(x,y,gold)
def sprig(x,y):
    box(x,y,1,6,'#63825f')
    for i in range(3):
        c=['#8956a1','#a96cc4','#de9deb'][i]
        box(x-3+i,y+2*i,7-i*2,2,c)
        box(x-i+1,y+2*i,1,2,'#f4c7eb')
    box(x+1,y-1,4,2,'#6eb68f');box(x-2,y-2,3,2,'#5c987f')
for k in range(14):
    im=Image.new('RGBA',(n,n));draw=ImageDraw.Draw(im)
    if k==1:
        ring(0,'#fff6e8',5);box(0,116,128,12,'#fff6e8')
    elif k==2:
        ring(0,'#f46589',6)
        for x in range(0,128,8):
            for y in (0,122):box(x,y,4,6,'#fff0da')
            for y in (0,122):box(y,x,6,4,'#fff0da')
    elif k==3:
        ring(0,'#58926c',5)
        for x in range(3,128,12):
            for y in (2,125):
                for a,b in ((x,y),(y,x)):petal(a,b,cream,'#eb938d')
    elif k==4:
        ring(0,'#332240',6);ring(1,'#725386')
        for x in range(3,128,12):
            for y in (3,124):
                for a,b in ((x,y),(y,x)):star(a,b,gold)
        for x in (7,120):
            for y in (7,120):
                circle(x,y,6,'#332240');circle(x,y,4,cream);circle(x+2,y-2,3,'#332240')
    elif k==5:
        ring(0,'#49afc1',6);ring(1,'#a4e9dd')
        for x in range(7,128,10):
            for y in (4,123):
                for a,b in ((x,y),(y,x)):circle(a,b,2,cream);box(a,b,1,1,'#f2ba84')
        for x in (6,121):
            for y in (7,119):
                for i in range(-2,3):
                    h=10-2*abs(i);box(x+i*2,y-h+6,2,h,'#f7837e' if i%2==0 else '#ffb185')
                box(x-2,y+5,6,2,cream)
    elif k==6:
        ring(0,'#804460',8);ring(1,'#f8a27f',6)
        for j,x in enumerate(range(1,127,7)):
            for y in (1,120):
                for a,b in ((x,y),(y,x)):
                    box(a,b,7,7,['#d55370','#8cc7b0','#f48d83','#b794c8'][j%4])
                    if j%2==0:star(a+3,b+3,cream)
        for x in range(3,123,4):
            for y in (6,121):box(x,y,2,1,cream);box(y,x,1,2,cream)
    elif k==7:
        ring(0,'#80404a',6);ring(1,'#dd9b78',4);ring(2,'#ffd8aa',3)
        for x in range(8,128,22):
            for y in (5,122):
                for a,b in ((x,y),(y,x)):
                    circle(a,b,6,cream);paw(a,b,'#9d5648')
    elif k==8:
        ring(0,'#ae6457',7);ring(1,'#49727c',4);ring(2,'#99d2be',2);ring(5,cream)
        for x in range(4,128,8):
            for y in (5,122):
                for a,b in ((x,y),(y,x)):
                    circle(a,b,3,cream);circle(a,b,1,'#b7755c')
        for x in (10,117):
            for y in (10,117):
                circle(x,y,9,cream);tea(x,y)
    elif k==9:
        ring(0,'#714877',6);ring(1,'#bb8ebb',4);ring(4,'#755e8a')
        for x in range(5,128,9):
            for i in range(2 if x%2==0 else 1):sprig(x,3+i*6)
            if x%2==0:petal(x,123,'#e8cdef','#a958a0')
        for y in range(16,123,9):
            for x in [3,124]:box(x-1,y,3,3,'#efc2ff')
    elif k==10:
        ring(0,'#426754',6);ring(2,'#9bc76e',4)
        for i,x in enumerate(range(5,128,10)):
            c=[white,gold,'#f998a0'][i%3]
            for y in (4,123):
                for a,b in ((x,y),(y,x)):petal(a,b,c,'#d37157')
        for x in (10,117):
            for y in (10,117):
                for s in [-1,1]:
                    circle(x+s*3,y-2,3,'#8e4c8a');circle(x+s*3,y-2,2,'#ee96dd')
                    circle(x+s*2,y+2,2,'#873d7a');circle(x+s*2,y+2,1,'#ffcb74')
                box(x,y-3,1,8,'#512238')
    elif k==11:
        ring(0,'#351c49',6);ring(1,'#b04253',2);ring(4,gold)
        for x in range(16,127,24):lantern(x,7)
        for x in range(13,127,10):
            for y in (3,124):star(y,x,gold)
            star(x,124,gold)
    elif k==12:
        ring(0,'#20182a',7)
        for x in range(3,128,10):
            for y in (2,123):box(x,y,6,3,'#eac699');box(y,x,3,6,'#eac699')
        box(6,118,116,6,'#20182a')
        for x in (22,32,42,86,96,106):star(x,121,gold)
        heart(64,120,berry)
    elif k==13:
        ring(0,'#1d5167',8)
        for j,x in enumerate(range(1,127,9)):
            for y in (1,121):
                for a,b in ((x,y),(y,x)):
                    c=['#41aaad','#64d2c6','#6c9acc','#d5de94'][j%4]
                    box(a,b,8,6,c);draw.line((a,b,a+6,b+5),'#bdf6de')
        for x in (7,120):
            for y in (7,120):circle(x,y,6,'#1d5167');circle(x,y,4,'#77d5be');star(x,y,cream)
    save(im,ART/'frames'/f'{k}.png')
    # Illustrated tickets double as the small selectable frame previews.
    mat=Image.new('RGBA',(n,n),['#9ed4f3','#fcdbae','#a7ceea','#ffe5c3','#655a96','#83d4d7',
        '#ffddbb','#ffcfbd','#c6eddf','#c7aae4','#afdfeb','#595289','#78638e','#8bdded'][k])
    motif=Image.open(ART/'stickers'/(str([41,20,1,37,33,35,34,28,40,38,8,4,36,35][k])+'.png')).convert('RGBA')
    pale=ImageDraw.Draw(mat)
    pale.ellipse((83,13,107,37),fill=cream)
    for x,y in [(16,26),(55,19),(77,36),(107,60),(95,74),(32,39)]:
        pale.rectangle((x-2,y,x+2,y),fill=white);pale.rectangle((x,y-2,x,y+2),fill=white)
    for i,c in enumerate(['#e2f3e5','#f5ecd6','#ffe4a7']):
        pale.ellipse((-19+i*31,81-i*4,91+i*39,181),fill=c)
    mat.alpha_composite(motif.resize((76,76),Image.Resampling.NEAREST),(26,25))
    mat.alpha_composite(im)
    save(mat,ART/'frames'/f'preview_{k}.png' if k<6 else ART/'trips'/f'{k-6}.png')
