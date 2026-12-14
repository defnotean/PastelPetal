"""Shorts for the Cinema Console. Original pixel scenes at 8 fps. Generate with Python + Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw
from math import sin, cos, pi, floor, ceil
from random import Random

W,H=160,90
OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/pastelpetal/textures/gui/cinema'
OUT.mkdir(exist_ok=True,parents=True)
def rgb(c):
    return tuple(bytes.fromhex(c)) if isinstance(c,str) else c
inks={}
def ink(c):
    if c not in inks: inks[c]=rgb(c)
    return inks[c]
def mix(a,b,u):
    a,b=ink(a),ink(b)
    u=max(0,min(1,u))
    return tuple(round(x+(y-x)*u) for x,y in zip(a,b))
def step(t,start,end):
    v=min(1,max(0,(t-start)/(end-start)))
    return v*v*(3-2*v)
def tween(t,start,end,a,b):
    return a+(b-a)*step(t,start,end)
def wave(t,start,end,height):
    return sin(pi*min(1,max(0,(t-start)/(end-start))))*height
def dot(x,y,c):
    D.point((round(x),round(y)),ink(c))
def line(x,y,x2,y2,c,width=1):
    D.line((round(x),round(y),round(x2),round(y2)),fill=ink(c),width=width)
def box(x,y,x2,y2,c,o=None):
    D.rectangle((round(min(x,x2)),round(min(y,y2)),round(max(x,x2)),round(max(y,y2))),fill=ink(c),outline=ink(o) if o else None)
def oval(x,y,a,b,c,o=None):
    D.ellipse((round(x-a),round(y-b),round(x+a),round(y+b)),fill=ink(c),outline=ink(o) if o else None)
def poly(p,c,o=None):
    D.polygon([(round(x),round(y)) for x,y in p],fill=ink(c),outline=ink(o) if o else None)
def grad(y,y2,a,b):
    for i in range(y,y2+1):line(0,i,W-1,i,mix(a,b,(i-y)/(y2-y)))
def spark(x,y,s,c='fff9bf'):
    line(x-s+1,y,x+s-1,y,c)
    line(x,y-s,x,y+s,c)
    if s>2:box(x-1,y-1,x+1,y+1,'ffffee')
def heart(x,y,r=1,c='ef6685'):
    for j,row in enumerate(['0110110','1111111','1111111','0111110','0011100','0001000']):
        for i,v in enumerate(row):
            if v=='1':box(x+r*(i-3),y+r*(j-3),x+r*(i-2)-1,y+r*(j-2)-1,c)
def star(x,y,s=7,blink=False):
    points=[]
    for n in range(10):
        a=n*pi/5-pi*.5
        r=s if n%2==0 else s*.56
        points.append((x+r*cos(a),y+r*sin(a)))
    poly(points,'ffde77','de854d')
    line(x-1,y-s*.52,x,y-s*.65,'fff7c5')
    for dx in [-1,1]:
        line(x+dx*s*.24,y-1,x+dx*s*.24,y-(1 if blink else 0),'5b355b')
        dot(x+dx*s*.34,y+1,'ff9560')
    dot(x,y+1,'b26553')
def flower(x,y,c='ff92be',r=2):
    for a,b in [(-r,0),(r,0),(0,-r),(0,r)]:
        oval(x+a,y+b,max(1,r//2),max(1,r//2),c)
    box(x-r//2,y-r//2,x+r//2,y+r//2,'ffcd67')
def actor(x,y,t,kind='bun',direction=1,w=0,blink=False,look=0,arms=False,happy=False):
    # Feet on y. Ears, scarf, tail, walk cycle and expression are articulated individually.
    x,y=round(x),round(y)
    face,shade,cheek,magenta,dress,hem={
        'bun':('fff5e2','eab2b0','fe94a8','ac517d','f0789b','b4476e'),
        'cat':('e2d6f7','a399cb','ee90b2','725783','719cca','3e578a'),
        'fox':('fa9e57','db6942','ffb283','a9453b','489c91','275872')
    }[kind]
    a='412e50';d=direction
    for i in [-1,1]:
        x0=x+round(i*(3+w*2))
        box(x0-2,y-3,x0+2,y-round(max(0,i*w)*2),shade,a)
    y-=round(abs(w))
    if kind=='fox':
        v=round(2*sin(t*5))
        oval(x-9*d,y-7+v,6,4,face,a)
        oval(x-14*d,y-8+v,4,3,'fff3cc',a)
        oval(x-11*d,y-7+v,3,2,face)
    elif kind=='cat':
        v=round(2*sin(t*5))
        for wid,col in [(5,a),(3,shade)]:
            line(x-d*4,y-6,x-d*10,y-5,col,wid)
            line(x-d*10,y-5,x-d*13,y-9+v,col,wid)
            line(x-d*13,y-9+v,x-d*12,y-13+v,col,wid)
    else:oval(x-6*d,y-5,3,3,face,a)
    poly([(x-5,y-15),(x+5,y-15),(x+7,y-4),(x+5,y-2),(x-6,y-2),(x-7,y-4)],dress,a)
    line(x-5,y-4,x+5,y-4,hem)
    if kind=='cat':
        box(x-2,y-12,x+4,y-5,'fff6e2')
        line(x-3,y-6,x+5,y-6,'ffc6bf')
    elif kind=='fox':
        poly([(x-d*2,y-13),(x-d*13,y-14+round(sin(t*6)*2)),(x-d*14,y-12),(x-d*6,y-10)],'e35d61',a)
        box(x-6,y-14,x+6,y-11,'d44559',a)
    else:heart(x+1,y-8,1,'fff3b4')
    for i in [-1,1]:
        if kind=='bun':
            v=round(sin(t*4+i)*1.2)-d*round(abs(w))
            oval(x+i*5+v,y-31,3,8,face,a)
            oval(x+i*5+v,y-31,1,5,'ffb2ae')
        else:
            poly([(x+i*10,y-21),(x+i*9,y-31),(x+i*1,y-26)],face,a)
            poly([(x+i*8,y-23),(x+i*8,y-28),(x+i*4,y-25)],magenta)
    oval(x,y-20,10,8,shade,a)
    oval(x,y-21,9,6,face)
    if kind=='fox':
        for i in [-1,1]:oval(x+i*5,y-17,4,2,'ffefcd')
        oval(x+d*2,y-17,4,3,'ffefcd')
    if kind=='cat':
        for i in [-1,0,1]:line(x+i*3,y-26,x+i*3,y-24,shade)
        box(x-6,y-30,x+6,y-27,'fff7e5',a)
        for i in [-1,1,0]:oval(x+i*5,y-32-(i==0),4,3,'fff7e5',a)
        box(x-6,y-32,x+6,y-30,'fff7e5')
    if kind=='bun': flower(x-7*d,y-26,'ed628a',2)
    for i in [-1,1]:
        ex=x+i*4+look*2
        oval(ex+i,y-17,2,1,cheek)
        if blink:line(ex-1,y-19,ex+1,y-19,a)
        elif happy:
            line(ex-1,y-20,ex+1,y-20,a);dot(ex-1,y-19,a);dot(ex+1,y-19,a)
        else:
            box(ex-1,y-21,ex,y-19,a);dot(ex-1,y-21,'ffffff')
        ay=y-(14+round(sin(t*9)) if arms else 9-round(w*i*2))
        oval(x+i*(8 if arms else 6),ay,2,3,face,a)
    dot(x+look*2,y-18,magenta)
    line(x-1+look*2,y-16,x+1+look*2,y-16,a)
    if happy:dot(x+look*2,y-15,a)
    if kind=='cat':
        for i in (-1,1):
            line(x+i*8,y-18,x+i*11,y-19,a)
            line(x+i*8,y-17,x+i*11,y-17,a)
def blink(t):
    return t%3.2<.2 or (t+1.17)%7.3<.23
def ferry(t):
    rng=Random(771)
    haze=step(t,16,20)
    grad(0,58,mix('24194c','315795',haze),mix('df789b','ffa080',haze))
    for _ in range(74):
        x,y=rng.randrange(160),rng.randrange(48)
        k=sin(t*3+x*.5+y*1.5)
        if k>.82 and x%5==0:spark(x,y,2)
        else:dot(x,y,mix('a579b4','ffffc4',k*.5+.5))
    oval(24,18,12,12,'fbc493')
    oval(24,18,11,11,'fff0bd')
    oval(21,15,2,1,'ffddaa');oval(29,20,1,1,'ffddaa')
    for cx,cy in [(18,28),(117,21),(86,35)]:
        cx+=round(t*.48)
        for i in range(4):oval(cx+i*4,cy+1,7,1+i%3,'b880ad')
        line(cx-13,cy+2,cx+31,cy+2,'e593ad')
    for j in range(2):
        c=['775396','523777'][j]
        poly([(0,60)]+[(i,37+rng.randint(0,11)+j*6) for i in range(0,176,11)]+[(160,60)],c)
    for i in [4,13,26,32,55,130,141,151]:
        y=rng.randint(48,54)
        box(i-4,y,i+4,59,'503363')
        poly([(i-6,y),(i,y-6),(i+6,y)],'372452')
        box(i-2,y+2,i-1,y+4,'ffc488')
        line(i+2,y+2,i+2,y+3,'fff8c5')
    grad(58,89,'a260a4','372858')
    for _ in range(102):
        x=rng.randrange(160)
        y=rng.randrange(58,90)
        s=round(2*sin(x*.25+y+t*3))
        line(x+s,y,x+s+rng.randrange(1,8),y,mix('774988','d885aa',rng.random()))
    for k in range(16):
        x=24+round(sin(k+t*2)*5)
        line(x-k*.48,58+2*k,x+k*.48,58+2*k,'ffbc9f')
    x=round(tween(t,.1,8,-13,71)+tween(t,9,14,0,6)+tween(t,18,24,0,26))
    y=68+round(sin(t*3))
    for i in range(10):
        dx=x-21-i*3
        line(dx,y+6+i%4,dx+2,y+6+i%4,'f58da9')
    oval(x,y+7,24,3,'50316e')
    actor(x,y-1,t,'bun',look=1,blink=blink(t),arms=10.2<t<16.3,happy=t>15.2)
    # The lantern star falls, floats, jumps aboard, then returns to its constellation.
    if t<6.5:
        u=step(t,3.1,6.35)
        sx=155-51*u
        sy=round(-10+73*u)
        if 3<t<6.3:
            for k in range(9):
                spark(sx+k*2,sy-k*3,1+k%2,mix('ffced1','f18aad',k/8))
    elif t<11:
        sx=104-9*step(t,7,11);sy=63+sin(t*4)*1.3
    elif t<14:
        sx=tween(t,11,13,95,x+11);sy=63-wave(t,11,13,16)-6*step(t,11,13)
    else:
        sx=tween(t,14,18.6,88,117)+wave(t,14,18.6,11)
        sy=tween(t,14,18.6,57,24)-wave(t,14,18.6,7)
    if 6.21<t<7.4:
        q=t-6.21
        for i in range(-3,4):
            oval(104+i*q*6,64-abs(i)*sin(q*3.2)*4,1,2,'ffcce4')
    if 6.2<t<15.7:
        oval(sx,69,7,1,'f6ae8c')
        line(sx-4,72,sx+3,72,'fec583')
    if t>14:
        for k in range(11):
            a=t*.8+k*2
            r=sin(min(pi,(t-14)*.8))*15
            if r>1:spark(sx+r*cos(a),sy+r*sin(a),1+k%2)
    # Folding paper and lantern
    poly([(x-24,y-5),(x+23,y-5),(x+13,y+7),(x-14,y+7)],'f6caad','65314e')
    poly([(x-23,y-5),(x,y+1),(x-14,y+6)],'fff5d7')
    poly([(x+22,y-5),(x,y+2),(x+13,y+6)],'ef948f')
    poly([(x-12,y+6),(x+6,y-6),(x+14,y+6)],'ffe9b7','af5d7b')
    line(x-17,y-4,x-17,y-21,'513561')
    line(x-17,y-20,x-23,y-20,'513561')
    oval(x-22,y-15,3,4,'ff9364','952c54');box(x-23,y-17,x-21,y-13,'ffed98')
    if t>18:
        pts=[(117,24),(134,36),(142,30),(138,11),(130,6),(129,18),(118,6),(109,5),(112,16),(103,18),(103,28),(117,24)]
        for i,((x,y),(x2,y2)) in enumerate(zip(pts,pts[1:])):
            u=step(t,18.2+i*.32,18.6+i*.32)
            if u>0:
                line(x,y,x+(x2-x)*u,y+(y2-y)*u,'efbebc')
                spark(x,y,2,'fffec5')
        if t>22:
            heart(91,14+round(sin(t*3)),1,'ff8d9d')
    star(sx,sy,7,blink(t+.2))
    for j in range(8):
        cx=(j*55+15-t*3)%190-15
        cy=80+((j*3)%8)
        oval(cx,cy,10,2,'28545f','272348')
        line(cx-4,cy-1,cx+4,cy-1,'479493')
        if j%3==0:flower(cx,cy-2)
def muffin(x,y,t,legs=False,cherry=True):
    if legs:
        for i in (-1,1):
            u=sin(t*16)*i
            line(x+i*3,y-4,x+u*4,y-1,'742c48',2)
            oval(x+u*4+1,y,2,1,'c74c69','693048')
    poly([(x-7,y-11),(x+7,y-11),(x+5,y-3),(x-5,y-3)],'ed7088','762f4a')
    for i in range(-4,6,3):line(x+i,y-9,x+i*.8,y-5,'ffaf84')
    oval(x,y-12,8,5,'ffa774','763352')
    oval(x,y-14,7,3,'fff2ca')
    for k in (-1,0,1):oval(x+5*k,y-12,2,2,'fff2ca')
    for i,j in [(-4,-13),(4,-14),(1,-11),(-2,-15)]:dot(x+i,y+j,'e5718a')
    if cherry:
        line(x,y-17,x+3,y-22,'668842')
        oval(x,y-18,3,3,'e83057','942b51');dot(x-1,y-19,'ffc6c6')
    if legs:
        for i in [-1,1]:line(x+i*2,y-8,x+i*2,y-7,'572347')
def dash(t):
    rng=Random(135)
    shift=round(tween(t,3.9,12.1,0,214))
    grad(0,89,'ef9b84','ffd4aa')
    for j in range(0,160,7):
        line(j-shift%7,0,j-shift%7,89,'ffaa92')
    for i in range(3):
        x=i*156+5-shift
        if x<-153 or x>=160:continue
        box(x,5,x+49,52,'fff0bb','a25057')
        box(x+2,8,x+47,50,'b3cede','da7c63')
        oval(x+38,16,5,5,'fffbc4')
        for j in range(7):
            oval(x+7+6*j,42+sin(j)*3,6,8,'7ba060')
        for h in (10,18,33):line(x+2,h,x+10,h-8,'e3f2ee')
        box(x+24,7,x+26,49,'fff7d1')
        box(x+2,23,x+47,25,'fff7d1')
        for j in (0,1):
            k=x+3+43*j
            poly([(k-5,5),(k+6,5),(k+4,28),(k+6,49),(k-5,49),(k-3,28)],'e36179','a14054')
            line(k-2,28,k+4,28,'ffdea8',3)
        for j in range(8):oval(x+3+j*6,7,4,5,'ff8591','9b364d')
        box(x+56,31,x+150,35,'b36c65','743856')
        line(x+57,32,x+149,32,'ffce89')
        for j in range(5):
            k=x+67+j*17
            b=['db594d','f7bb51','f6dc9a','8cb95a','a875c7'][j]
            box(k-6,14+j,k+6,30,'ffeed1','8d4657')
            box(k-5,17+j,k+5,29,b)
            box(k-6,12+j,k+6,15+j,'cb6574','854653')
            line(k-4,17+j,k-4,26,'ffe7ba')
            box(k-3,22,k+3,26,'fff7de')
            heart(k,25,1,b)
        for j in range(6):
            k=x+60+j*16
            line(k,35,k,40,'72374d')
            oval(k,45,5,6,'a55056','6f3756')
            oval(k,44,5,5,'fff4c6','843e55')
            oval(k,44,3,3,'ffc278')
    box(0,56,160,65,'c9775f','84415a')
    box(0,60,160,89,'ffcc95','9c4a56')
    for j in range(0,161,13):
        line(j-shift%13,61,j-shift%13-22,89,'eba178')
    box(0,78,160,82,'fff3ca','a84948')
    for i in range(23):
        k=i*8-shift%8
        box(k,83,k+3,89,'ed6b78');box(k+4,83,k+7,89,'ffaf99')
        box(k,86,k+3,89,'bf4458');box(k+4,86,k+7,89,'ec6c70')
    # Mixing bowl and spoon, crumbs and paper cases
    bx=58-shift
    line(bx-4,64,bx-14,41,'843a56',3)
    oval(bx,61,14,10,'69b8ab','723c51');box(bx-14,56,bx+14,59,'ffefcc','984362')
    for j in range(14):
        x=100+j*13-shift
        oval(x,72-(j%3)*3,2,1,'cb7f49')
    for x in [139-shift,240-shift]:
        for j in range(3):
            cy=66-j*4
            oval(x,cy,12,3,'e7919b','813e54')
            oval(x,cy-1,10,2,'ffe5b2')
    cx=tween(t,2.8,5,30,52)+tween(t,5,7,0,-20)+tween(t,7,11,0,12)+tween(t,13,16,0,17)
    cy=68-wave(t,5,6,10)-wave(t,8.4,9.6,12)-wave(t,11.1,12.2,9)
    x=tween(t,3.15,4.7,82,111)+tween(t,8.2,12,0,-17)
    y=72-wave(t,2.75,3.8,19)-wave(t,4.9,5.8,12)-wave(t,8.15,9.1,14)
    if 3.2<t<12:
        for j in range(4):
            dx=x-20-((t*38+j*5)%20)
            line(dx,62+j*3,dx+4,62+j*3,'fff1ba')
    mx=344-shift
    if mx<180:
        box(mx-12,50,mx+18,67,'814155')
        oval(mx+3,50,15,13,'814155')
        oval(mx+3,50,13,11,'583348')
        box(mx-10,50,mx+16,67,'583348')
        mx-=tween(t,13,16,0,8)
        my=tween(t,13,15,68,62)
        for i in [-1,1]:
            oval(mx+i*6,my-8,4,4,'9980a0','57345b')
            oval(mx+i*6,my-8,2,2,'ff9b9c')
        oval(mx,my-4,7,6,'d4b4b4','5b3854')
        for i in [-1,1]:dot(mx+i*3-1,my-5,'452440')
        oval(mx-1,my-3,1,1,'b14457')
        if t>14:poly([(mx-4,my-10),(mx,my-20),(mx+4,my-10)],'ffc557','af4653');oval(mx,my-20,2,2,'ff86a2')
    oval(cx,68,11,2,'db7961')
    actor(cx,cy,t,'cat',1,sin(t*13.5) if 3<t<13 else 0,blink(t),1,3.3<t<11.9 or t>19,t>17.8)
    if 1.7<t<3.45:
        line(45,31,45,37,'a03250',2)
        box(44,39,45,40,'a03250')
    oval(x,73,8,1,'db7961')
    muffin(x,y,t,t>2.75,t<16)
    if t>=16:
        q=step(t,16,18)
        cx=x+(mx-6-x)*q
        cy=54+(65-54)*q-wave(t,16,18,18)
        line(cx,cy,cx+3,cy-6,'608646')
        oval(cx,cy,3,3,'f63a49','a33949');dot(cx-1,cy-1,'ffd0b5')
    if t>18:
        heart(106,40-round(sin(t*4)*2),2)
        for i in range(42):
            xx=rng.randrange(160)
            yy=rng.randint(-114,-5)+(t-18)*(29+i%8)
            line(xx,yy,xx+sin(t*6+i)*2,yy+2,rng.choice(['e74d85','944fb7','fff0ba','4ac0bb']))
def spring(t):
    rng=Random(348)
    v=step(t,12,20)
    drift=round(tween(t,0,6,0,60))
    grad(0,70,mix('556399','78d2e3',v),mix('fdcada','fff8b2',v))
    oval(76,26,13,13,mix('ffeaf4','fff5a0',v))
    for i in range(12):
        cx=((i*35-t*1.7)%196)-18
        cy=8+i*11%25
        for dx,h in [(0,3),(5,2),(-6,1)]:
            oval(cx+dx,cy,h+4,h,mix('999cc6','fff5d8',v))
    for j in range(2):
        for k in range(6):
            x=k*43-34-drift//(5-j)
            y=41+rng.randrange(-5,10)+j*10
            oval(x,y+22,33,25,mix(['a3aed2','747db1'][j],['85bfb6','8dad7a'][j],v))
    trunk=mix('493f68','7e4954',v)
    ground=mix('e1ddf9','a8d85c',v)
    shade=mix('aeadd8','749e56',v)
    box(0,59,160,90,ground)
    for i in range(26):
        x=round(rng.randrange(-20,231))-drift
        y=rng.randrange(54,62)
        oval(x,y,11,3,shade)
        h=rng.randint(10,24)
        for k in range(3):
            q=y-2-k*h//4
            poly([(x-8+k,q),(x,q-h*.63),(x+8-k,q)],mix('555b88','488369',v))
            poly([(x-6+k,q-3),(x,q-h*.63),(x+6-k,q-3)],mix('d4e2ff','6baf6c',v))
    for i in range(93):
        rng=Random(346+i)
        x=(rng.randrange(201)-drift)%175-8
        y=rng.randrange(64,90)
        line(x,y,x+rng.randrange(2,7),y,shade)
        if v>rng.random() and (x<48 or x>129 or y>76):
            line(x,y,x,y-4,'418058')
            flower(x,y-4,rng.choice(['ee6b91','fffcd7','f19261','bc7dda']),1)
    x=161-drift
    y=67
    oval(x,y,17,3,shade)
    for j in (0,1):
        a=x+j*26
        poly([(a-9,y),(a-3,40),(a-7,25),(a-5,22),(a+2,36),(a+6,5),(a+9,2),(a+4,40),(a+8,67)],trunk)
        for i in (-1,1):
            line(a+3,44,a+16*i,25,trunk,4)
            line(a+12*i,30,a+13*i,11,trunk,2)
            line(a+12*i,30,a+24*i,22,trunk,2)
            line(a+16*i,24,a+23*i,10,trunk,2)
        line(a,51,a-2,63,mix('7f6189','ab6a59',v))
    if v>0:
        rng=Random(7331)
        for i in range(85):
            dx=rng.randint(-24,47);dy=rng.randint(-1,16)
            yy=20+dy-round(dx*dx/100)-round(v*6)
            if i<ceil(v*85):
                oval(x+dx,yy,6,5,'f27b9e' if dy>=8 else 'ffb8c6')
                oval(x+dx,yy-2,5,3,'ffb3c2' if dy>=8 else 'ffdad4')
                flower(x+dx,yy-2,'ffe5d8',1)
    # A winter post box with a flag.
    px=x+16
    box(px-2,47,px+2,68,'905757',trunk)
    oval(px,46,9,8,'e85564','552944')
    box(px-9,46,px+9,54,'c84159','6e2541')
    box(px-6,44,px+6,46,'482947')
    box(px-3,49,px+3,51,'ffdf9e')
    k=step(t,9,10)
    line(px+8,49,px+18*(1-k)+8,49-16*k,'57354d',2)
    box(px+8+18*(1-k),49-16*k,px+14+18*(1-k),53-16*k,'ffbb4f','972d4b')
    if v<.7:oval(px,38,8*(1-v),2*(1-v),'fff4f7')
    x=tween(t,.2,6.7,0,83)-tween(t,10.3,13.1,0,22)
    for i in range(12):
        if i*9<x-6:oval(i*9,70+(i%2)*2,2,1,shade)
    oval(x,71,13,3,shade)
    actor(x,70-wave(t,19,20.4,10),t,'fox',1,sin(t*10) if t<6.6 or 10.45<t<13 else 0,blink(t),1,6.7<t<10.4 or t>17,t>14)
    if t<9.2:
        q=step(t,7,9)
        mx=x+8+(px-x-8)*q
        my=61-16*q-wave(t,7,9,8)
        box(mx-6,my-4,mx+6,my+4,'fff5df','906b76')
        line(mx-6,my-4,mx,my,'d68a94')
        line(mx,my,mx+6,my-4,'d68a94')
        heart(mx,my+1,1)
    if t>10:
        for i in range(13):
            u=(t-10-i*.16)/4
            if 0<u<1:
                spark(px+(i-6)*10*u,49-u*37+sin(t*4+i)*5,2)
    rng=Random(1234)
    for i in range(58):
        xx=(rng.random()*196+(t*4)+sin(t*2+i)*4)%180-10
        yy=(rng.random()*115+t*(9+i%8))%100-5
        c=mix('fffdfc','ffadd2',v)
        if i%4==0:oval(xx,yy,1,1,c)
        elif i%4==1:line(xx,yy,xx+1,yy,c)
        else:dot(xx,yy,c)
    if t>20:
        heart(79,29+2*sin(t*3),1)
        for i in range(4):
            x=(i*41+cos(t+i)*23+32)%180-10
            y=38+sin(t*3+i)*10
            w=1+abs(sin(t*12+i))*2
            for d in [-1,1]:oval(x+w*d,y,w-1,2,'ffe37b','eb8956')
            line(x,y-1,x,y+2,'8b555c')

def main():
    global D
    for i,run in enumerate([ferry,dash,spring]):
        sheet=Image.new('RGB',((W+2)*12,(H+2)*16))
        for n in range(192):
            frame=Image.new('RGB',(W,H))
            D=ImageDraw.Draw(frame)
            run(n/8)
            x,y=(n%12)*(W+2)+1,(n//12)*(H+2)+1
            sheet.paste(frame,(x,y))
            for u in [0,W-1]:sheet.paste(frame.crop((u,0,u+1,H)),(x-1 if not u else x+W,y))
            for v in [0,H-1]:sheet.paste(frame.crop((0,v,W,v+1)),(x,y-1 if not v else y+H))
        sheet.save(OUT/(str(i)+'.png'),optimize=True)
if __name__=='__main__': main()
