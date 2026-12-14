"""Dynamic journal illustration. Save one background and five transparent layers."""
from craft_art import *
import math
ink='663e52';wood='b97560';wood2='d48a66';cream='fff1cb'; light='ffe09e'
def start():
    global im,g
    im=Image.new('RGBA',(144,74))
    g=ImageDraw.Draw(im)
def keep(name):
    save(im,ART/'nook'/f'{name}.png')
def b(x,y,w,h,c):
    if w>0 and h>0:g.rectangle((x,y,x+w-1,y+h-1),'#'+c)
def o(x,y,w,h,c):
    g.ellipse((x,y,x+w-1,y+h-1),'#'+c)
def r(x,y,w,h,c):
    b(x+1,y,w-2,h,c);b(x,y+1,w,h-2,c)
def cross(x,y,radius,c):
    b(x-radius,y,2*radius+1,1,c);b(x,y-radius,1,2*radius+1,c)
def flower(x,y,c):
    b(x-1,y-3,3,7,c);b(x-3,y-1,7,3,c);b(x-1,y-1,3,3,'ffcf61');b(x,y-1,1,1,cream)
def plank(x,y,w):
    b(x,y,w,4,ink);b(x,y,w,2,wood2);b(x,y,w,1,light)
def leg(x,y,h):
    b(x,y,4,h,ink);b(x,y,2,h-1,wood);b(x,y+h-3,2,1,light)
def cloud(x,y):
    r(x,y,18,3,'ffefd3');r(x+4,y-3,8,5,'ffefd3')
def sparkle(x,y):
    cross(x,y,2,'ffb948');cross(x,y,1,'fff7da')
def drape(x,flip):
    for j in range(40):
        w=4+round(7*abs(j-23)/24)
        e=x-w if flip else x
        b(e,j,w,1,'af4d68');b(e+1,j,w-2,1,'e47d82')
        b(e+2,j,1,1,'ffc18e')
        if w>6:b(e+w-4,j,1,1,'c85b73')
        if j in (23,24,36):b(e,j,w,1,'ffcd70')
start()
b(0,0,144,55,'f9c397')
for x in range(0,144,9):
    b(x,0,3,53,'f4b48e')
    for y in range(5,53,11):
        cross(x+5,y+(x//9%2)*6,1,'ffdfa6')
b(0,38,144,17,wood)
for x in range(0,144,9):
    b(x+1,38,7,15,'de906a');b(x+2,39,1,13,'edab7e')
plank(0,36,144);plank(0,52,144)
b(0,56,144,18,'ac5962')
for j in range(3):
    for x in range(-24*(j%2),144,42):
        y=56+6*j
        b(x,y,41,5,'dc8b62');b(x,y,41,1,'fab97b')
        b(x+6,y+3,13,1,'cf765b');b(x+32,y+2,6,1,'e69968')
o(13,59,114,14,'9d5261');o(13,57,114,14,'fff1cb')
o(16,58,108,12,'ed916c');o(19,59,102,10,'f9ca8e')
for x in range(27,120,6):cross(x,64,1,'fff1cb')
# Window looking over the orchard at sunset.
r(36,-4,72,41,ink);b(38,0,68,34,'f7ad76');b(40,0,64,32,'80b7c9')
for y,c in enumerate(['99cbcf','aad3d3','b5d8cb','dce1c2','f6dbab','ffcb92']):
    b(40,5+3*y,64,4,c)
o(79,8,12,12,'fff4c8');cloud(45,12);cloud(63,5)
for i in range(64):
    y=21+round(4*math.sin(i*.13))
    b(40+i,y,1,32-y,'61978d')
    b(40+i,26+round(3*math.cos(i*.17)),1,4,'89ae70')
for x,y in ((44,23),(53,27),(97,22),(84,29),(63,31)):
    o(x-6,y-3,13,10,'d86c7a');o(x-5,y-6,11,10,'f4968d');o(x-3,y-6,7,6,'ffc197')
for x in (38,70,102):
    b(x,0,4,35,wood);b(x,0,2,34,cream)
b(39,14,65,3,wood);b(39,14,65,2,cream)
b(37,32,70,3,wood);plank(32,34,80)
drape(32,False);drape(112,True)
# Small framed hills and a wall clock
r(9,13,16,18,ink);b(10,14,14,15,wood2);b(12,15,10,12,cream);b(13,16,8,10,'9fd6cf')
o(14,18,4,4,'ffe995');o(13,22,7,4,'61967b');b(17,21,4,5,'70af8d')
o(118,13,17,17,ink);o(119,14,15,15,wood2);o(120,15,13,13,cream)
for x,y in [(126,16),(121,21),(131,21),(126,26)]:b(x,y,1,1,wood)
b(126,17,1,5,ink);b(126,21,4,1,ink);b(126,21,1,1,'d96766')
keep("base")
start()
# Sofa and throw
o(30,54,79,8,'aa5859')
for x in (35,94):leg(x,50,10)
r(33,30,70,24,ink);r(34,31,68,21,'ba526c')
for x in (35,68):
    r(x,30,33,18,ink);r(x+1,31,31,16,'eb8090');r(x+2,31,29,2,'ffb594')
    for n in range(3):cross(x+8+n*8,38,1,'ce637a')
r(34,46,70,10,ink);r(35,46,68,8,'bc546a')
for x in (35,68):
    r(x,43,33,8,ink);r(x+1,44,31,6,'ed8790');b(x+2,44,29,2,'ffbf9d')
for x in (29,97):
    r(x,39,11,15,ink);r(x+1,40,9,12,'df646e');b(x+2,40,7,2,'ffa786');b(x+2,43,1,7,'f9917f')
for x,y,c in ((43,35,'fdf0be'),(81,34,'91c2a3')):
    r(x,y,13,12,'af5962');r(x+1,y,11,10,c);b(x+1,y+2,9,1,cream);flower(x+6,y+4,'df6e76')
keep(0)
start()
for x in range(144):
    y=round(1+6*math.sin(math.pi*(x%48)/48))
    b(x,y,1,1,ink)
    if x%9==3:
        b(x-1,y,3,4,wood)
        o(x-2,y+2,5,5,'f7853a');cross(x,y+4,2,'ffde5b');cross(x,y+4,1,'fff9d0')
for x,y in ((113,16),(29,8),(71,6),(133,6),(5,8),(53,14)):sparkle(x,y)
keep(1)
start()
# Button-eyed rabbit
o(24,63,23,4,'b86163')
r(29,53,13,12,ink);r(30,53,11,11,'f5ac87');r(32,57,7,6,cream)
for x in (26,39):
    r(x,60,6,6,ink);r(x+1,60,4,5,'ffdfae')
    r(x-1,54,6,6,ink);r(x,54,4,5,'ffdfae')
for x in (28,37):
    r(x,36,6,12,ink);r(x+1,37,4,11,cream);b(x+2,38,2,7,'fe9a8c')
r(26,44,18,11,ink);r(25,46,20,7,ink);r(26,46,18,7,'ffdfae');r(27,45,16,9,cream)
for x in (30,39):
    b(x,48,2,3,ink);b(x-1,51,3,1,'f28b86')
b(34,50,3,1,'d67470');b(35,51,1,1,ink)
for x in (31,36):r(x,54,4,4,'ee5666')
b(34,55,3,2,'ff9e77')
keep(2)
start()
# Trellis by the clock, rosemary and garden roses
for x,y in ((0,14),(136,31),(0,34),(141,9)):
    for i in range(6):
        k=x+i%2*3
        o(k,y+i*3,6,6,'537457');o(k+1,y+i*3,4,3,'83a852')
        if i==3:flower(k+1,y+i*3+2,'e96976')
for x,y in ((9,46),(126,53)):
    o(x-2,y+12,17,4,'b15e57');r(x,y,14,14,ink)
    b(x+1,y,12,12,'e97d54');b(x+3,y,2,11,'ffa870')
    plank(x-2,y,18)
    for dx,dy in ((-1,-6),(8,-5),(4,-11),(11,-10),(0,-15)):
        b(x+dx+2,y+dy,1,-dy,'457756');o(x+dx,y+dy,6,6,'457756')
        o(x+dx-1,y+dy-1,6,5,'78a35c')
    flower(x+4,y-9,'ff9280');flower(x+10,y-12,'e94e65');flower(x+1,y-5,cream)
keep(3)
start()
o(53,65,61,5,'aa5859')
for x in (58,104):leg(x,58,10)
r(51,53,63,9,ink);r(52,54,61,6,wood);r(52,52,61,5,'f8bf83');b(53,57,59,1,light)
b(75,52,18,13,cream);b(76,63,16,1,'dd7066')
for x in range(77,93,4):b(x,59,2,2,'ef9877')
# Strawberry shortcake
r(68,53,25,3,ink);r(67,53,27,2,cream)
r(71,42,19,12,'ad5258');b(72,43,17,10,'ffba64')
for y in (43,48):
    b(72,y,17,2,'ee766f');b(72,y,17,1,cream)
for x in [73,78,83]:
    r(x,39,5,6,'e34351');b(x+1,40,1,1,cream);b(x+2,42,1,1,cream);cross(x+2,39,1,'649653')
b(72,45,17,1,cream)
r(103,47,7,6,cream);b(104,48,4,3,wood)
r(96,46,10,8,ink);r(97,46,8,7,'69a899');b(97,47,8,1,cream);b(98,46,6,1,wood)
b(99,49,2,2,cream);b(100,50,2,2,cream);b(101,49,2,2,cream)
for i in range(2):
    b(97+i*4,42,1,2,cream);b(98+i*4,40,1,2,cream)
keep(4)
