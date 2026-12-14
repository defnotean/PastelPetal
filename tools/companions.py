"""Original 4:1 UV artwork and expression frames, based on companion model dimensions."""
from pathlib import Path
from PIL import Image,ImageDraw
import re,random,math
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/pastelpetal/textures/entity'
JAVA=ROOT/'src/client/java/ca/defnotean/pastelpetal/client'
(OUT/'expressions').mkdir(exist_ok=True)
shades={
 'sakura':('fa94b4','ce597c','ffe4e1'),
 'lavender':('c3a1e7','8555ba','eee5ff'),
 'mint':('89debe','3d9983','e5fff0'),
 'peach':('f8ad79','d5694d','ffe5c7'),
 'buttercream':('ffda7c','d48439','fff5c6'),
 'sky':('89c7f0','467ebc','e4f6ff')
}
species=['corgi_pup','mochi_moose','pastel_bunny','peach_fox','sakura_kitty','star_fairy']
ink='382039'
cream='fff2dc'
gold='ffbb44'
nose='64313e'
pink='ef7882'
def rgb(s):return tuple(bytes.fromhex(s))
def mix(a,b,p):
    return bytes(round(x*(1-p)+y*p) for x,y in zip(rgb(a),rgb(b))).hex()
def rect(x,y,w,h,c):
    if w>0 and h>0:d.rectangle((x,y,x+w-1,y+h-1),'#'+c)
def px(x,y,c):d.point((x,y),'#'+c)
def cut(x,y,w,h,c):
    rect(x+1,y,w-2,h,c);rect(x,y+1,w,h-2,c)
def tuft(x,y,c):
    rect(x-1,y,3,1,c);rect(x,y-1,1,3,c)
def parts(name):
    f=JAVA/(''.join(s.capitalize() for s in name.split('_'))+'Model.java')
    pattern=r'addOrReplaceChild\(\s*"(\w+)".*?texOffs\(([^)]+)\)\.addBox\(([^)]+)\),\s*PartPose\.'
    result={}
    for part,uv,b in re.findall(pattern,f.read_text(encoding='utf8'),re.S):
        u,v=map(int,uv.split(','))
        w,h,z=map(int,b.split(',')[-3:])
        assert u+2*w+2*z<=64 and v+h+z<=32,(name,part)
        result[part]=(4*u,4*v,4*w,4*h,4*z)
    return result
def eye(x,y,side,small=False):
    radius=1 if small else 2
    # Lit pupils, soft brown lower rims and a catchlight.
    if expression==1:
        rect(x-2,y+1,5,2,ink);rect(x-2,y,1,1,ink);rect(x+2,y,1,1,ink)
    elif expression==2:
        rect(x-2,y,5,2,ink);rect(x-2,y+1,1,2,ink);rect(x+2,y+1,1,2,ink)
        rect(x-1,y-1,3,1,ink)
    else:
        cut(x-radius,y-2,2*radius+1,6,ink)
        rect(x-radius+1,y+2,2*radius-1,1,'874350')
        px(x+radius-1,y+1,'b8685f')
        rect(x-radius,y-2,2,2,'fffdf4')
        px(x+radius-1,y+2,'ffbd8f')
        if cat or fairy:rect(x+2*side-1,y-2,3,1,ink)
        if fox:rect(x+2*side-1,y-2,3,1,nose)
    if not moose:
        cut(x+side-2,y+4,5,3,mix(pink,fleece,.25))
        rect(x+side-1,y+4,2,1,'ffb0a5')
def face(w,h):
    m=w//2
    if fairy:
        rect(0,0,w,h,cream)
        rect(0,0,w,4,coat)
        for i in range(0,w,4):cut(i,2,4,2+rng.randrange(3),coat)
        for x in [0,w-2]:rect(x,0,2,h-2,coat)
        tuft(3,4,gold);tuft(16,3,gold);px(16,3,cream)
    elif bunny or cat:
        rect(0,0,w,h,fleece)
        for t in range(w):
            height=round(1.91+2.43*math.sin(t*.31)+max(0,6-min(t,w-t)))
            rect(t,0,1,height,coat)
        if cat:
            for t in range(w):rect(t,0,1,max(0,4-abs(t-m)//4),coat)
            for k in [-1,0,1]:rect(m-1+k*4,0,2,6-abs(k)*2,mark)
        else:
            for x in [0,w-2]:rect(x,6,2,8,mix(fleece,coat,.46))
    elif moose:
        rect(0,0,w,h,coat)
        for x in [1,w-6]:cut(x,3,5,2,fleece)
        for x in [0,w-3]:cut(x,12,3,4,pink)
        cut(m-3,1,6,5,mix(cream,coat,.3))
    else:
        rect(0,0,w,h,coat)
        for x in range(w):
            y=round(h*.68-3.4*math.cos(x*math.tau/(w-1)))
            if dog:y=min(y,1+abs(x-m)*4)
            if fox:y=round(h*.54-3.29*math.cos(x*math.tau/(w-1)))
            rect(x,y,1,h-y,fleece)
        for x in [3,w-7]:cut(x,4,4,2,fleece)
        if dog:rect(m-1,0,3,h-1,cream)
    y=9 if cat or bunny or fox else 8 if moose else 10 if fairy else 11
    for s in [-1,1]:eye(m+(s*(9 if moose or dog else 5 if fairy else 6 if cat or bunny else 7))-(1 if s<0 else 0),y,s,small=fairy or moose)
    if cat or bunny or fairy:
        if fairy:
            rect(m-2,y+4,4,1,ink);rect(m-1,y+5,2,1,pink)
        else:
            rect(m-2,y+2,4,2,nose);rect(m-1,y+3,2,2,nose)
            rect(m-1,y+2,2,1,pink)
            for s in [-1,1]:
                rect(m-3 if s<0 else m,y+5,3,1,nose)
                px(m-4 if s<0 else m+3,y+4,nose)
            if expression==2:
                cut(m-2,y+6,4,3,'a24258');rect(m-1,y+7,2,2,pink)
            if cat:
                for x in (0,w-3):
                    rect(x,y+3,3,1,mark);rect(x,y+6,3,1,mark)
def decorate(part,side,w,h):
    if part=='head' and side=='front':face(w,h)
    if part=='head' and side in ('back','left','right'):
        if cat:
            for k in (3,10,17):cut(k,2,2,5,mark)
        if fox or dog:rect(0,h-5,w,5,fleece)
        if fairy:
            for k in range(0,w,4):
                rect(k,h-5,4,5,'00000000')
                rect(k,h-5,4,rng.randrange(2,6),coat)
            rect(1,6,w-2,2,mix(cream,coat,.48))
    if part=='body':
        if fairy:
            if side=='front':
                for y in range(4,h-3,4):tuft(w//2,y,gold)
                for x in range(0,w,4):rect(x,h-3,2,2,cream)
            rect(0,h-2,w,2,cream)
        elif side in ('left','right','front','back'):
            rect(0,h-4,w,4,fleece)
            if cat:
                for k in range(2,w-3,8):cut(k,0,3,6+rng.randrange(3),mix(mark,coat,.42))
            if moose:
                for i in range(w//7):
                    cut(i*7+1,4+(i%2)*5,4,3,fleece)
            if fox or dog:
                for i in range(0,w,6):rect(i,h-4-rng.randint(1,3),4,4,fleece)
    if part in ('snout','muzzle') and side=='front':
        m=w//2
        if moose:
            for s in [-1,1]:
                cut(m+s*6-2,4,4,5,nose);rect(m+s*6-1,5,2,1,'b75e55')
                rect(m+s*7-2,10,4,2,pink)
            rect(m-3,11,6,1,nose);px(m-4,10,nose);px(m+3,10,nose)
        else:
            cut(m-3,0,6,4,ink);rect(m-1,2,2,3,ink);rect(m-2,1,2,1,'b5726a')
            rect(m-4,4,8,1,nose);px(m-5,3,nose);px(m+4,3,nose)
            if (dog and expression==0) or expression==2:
                rect(m-2,5,4,2,pink);rect(m-1,7,2,1,pink);px(m-1,5,nose)
    if 'leg' in part:
        if side in ('front','back','left','right'):
            rect(0,h-5,w,5,fleece if not moose else nose)
            if side=='front' and not moose:
                for x in [w//2-2,w//2+1]:rect(x,h-3,1,3,mix(mark,fleece,.6))
            if moose:rect(0,h-5,w,1,'4c2c37')
        if side=='bottom':cut(2,2,w-4,h-4,pink if not moose else nose)
    if part.startswith('ear_') and 'tip' not in part and side=='front':
        pad=2 if w>5 else 1
        cut(pad,2,w-2*pad,h-3,'f38589')
        rect(pad+1,3,w-2*pad-2,h-6,'ffb09c')
        if fox:rect(0,0,w,2,nose)
    if 'wing' in part:
        rect(0,0,w,h,'00000000')
        if side in ('front','back'):
            for x in range(w):
                outer=part=='wing_left'
                if side=='back':outer=not outer
                a=(x if outer else w-x-1)/w
                for y in range(h):
                    b=y/h
                    inside=((a-.47)/.49)**2+((b-.35+.28*(a-.5))/.29)**2
                    lower=((a-.35)/.36)**2+((b-.76-.13*(a-.5))/.23)**2
                    t=min(inside,lower)
                    if t<1:
                        c=mark if t>.74 else cream if t>.52 else (fleece if b<.61 else coat)
                        if .19<a<.27 and b<.60:c=gold
                        px(x,y,c)
            tuft(16 if outer else 7,9,gold)
    if part in ('ribbon','scarf','bandana','collar','scarf_tail'):
        rect(0,0,w,1,cream);rect(0,h-2,w,2,mark)
        if side=='front':
            for x in range(3,w,7):tuft(x,h//2,cream)
    if part=='bell' and side=='front':
        rect(1,1,w-2,2,'ffea95');cut(2,4,4,3,'7c4430');rect(3,6,2,2,nose)
    if 'antler' in part:
        rect(0,0,w,2,'ffe0a2')
        for i in range(1,w,4):rect(i,h-4,2,4,'ad5b48')
    if part=='tail' and side in ('front','back','left','right') and cat:
        for x in range(3,w,9):rect(x,0,3,h,mark)
    if 'halo' in part:rect(w//2-2,h//2-1,4,2,cream)

for kind in species:
    info=parts(kind)
    dog,moose,bunny,fox,cat,fairy=[kind==k for k in species]
    for palette,(base,edge,light) in shades.items():
        coat,mark,fleece=base,edge,mix(cream,light,.6)
        if dog:coat=mix(base,'c77732',.46);mark=mix(edge,'9e482c',.46)
        if moose:coat=mix(base,'985447',.69);mark=mix(edge,'854135',.7);fleece=mix(fleece,'eea368',.53)
        if fox:coat=mix(base,'f77d47',.42);mark=mix(edge,'b44634',.38)
        for expression in range(3):
            image=Image.new('RGBA',(256,128))
            rng=random.Random(kind+palette)
            for part,(u,v,w,h,z) in info.items():
                color=coat
                if 'leg' in part and (cat or bunny):color=mix(fleece,coat,.29)
                if part in ('snout','muzzle','chest_ruff','tail_tip') or bunny and part=='tail':color=fleece
                if part in ('scarf','scarf_tail','ribbon','collar','bandana'):color=edge
                if 'tip' in part and 'ear' in part:color=nose
                if 'antler' in part:color='d4905e'
                if part in ('bell','halo'):color=gold
                if part=='tuft':color=mix(coat,'71413b',.53)
                if part=='body' and fairy:color=mark
                if part.startswith('arm_'):color=cream
                for side,x,y,sw,sh in [('top',z,0,w,z),('bottom',z+w,0,w,z),('left',0,z,z,h),
                    ('front',z,z,w,h),('right',z+w,z,z,h),('back',2*z+w,z,w,h)]:
                    faceart=Image.new('RGBA',(sw,sh))
                    d=ImageDraw.Draw(faceart)
                    rect(0,0,sw,sh,color)
                    rect(0,sh-2,sw,2,mix(color,'814154',.13))
                    rect(0,0,sw,2,mix(color,'ffffff',.16))
                    for _ in range(sw*sh//20):
                        rect(rng.randint(0,sw-1),rng.randint(0,sh-1),rng.randint(1,3),2,
                            mix(color,rng.choice(['ffffff','673545']),.08))
                    decorate(part,side,sw,sh)
                    image.paste(faceart,(u+x,v+y))
            filename=kind+'_'+palette+['','_sleep','_happy'][expression]+'.png'
            image.save((OUT if expression==0 else OUT/'expressions')/filename,optimize=True)
print('Six companions, six coat palettes, three expressions each.')
