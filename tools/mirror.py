"""The mezzanine above the dress shop. Original game GUI pixel art."""
from journal_art import canvas,rect,box,star,oval,poly,line,dot,bloom,store
import random,math
r=random.Random(32)
canvas(224,140)
cream='fff2ce'
rose='c65174'
ink='733b5c'
gold='ffcd79'
rect(0,0,224,140,'8f5272')
for i in range(0,225,8):
    rect(i,0,5,106,'a15c75')
    for j in range(11,100,14):bloom(i+2,j,'d67c86','bb6379')
rect(0,104,224,8,'6c3b51')
rect(0,105,224,2,'bf7676')
rect(0,112,224,28,'c68073')
for i,y in enumerate([112,117,123,130,138]):
    rect(0,y,224,1,'974e64')
    rect(0,y+1,224,1,'df9276')
    for x in range(-20+i*3,224,41):rect(x,y,1,5+i,'a35261')
    for _ in range(16):rect(r.randint(0,223),y+r.randint(2,4),r.randint(2,13),1,r.choice(['d48a74','bc796a']))
# Recessed arch and gilded cornice
for i,c in enumerate([ink,'f6bc75',cream,'b97365',ink,'ffd49e','d9968e','fbe6cf']):
    oval(47+i,-12+i,130-2*i,65,c);rect(47+i,20,130-2*i,93-i,c)
for x in range(56,171,9):rect(x,0,3,106,'ffecd6')
for x in range(62,169,20):
    for y in range(7,99,18):bloom(x,y,'f6dbbd','efd1b7')
rect(55,103,114,3,'eccab1')
rect(55,106,114,2,'ffeed1')
for i in [0,1,3,4,6,8]:
    oval(36+i,102+i,152-2*i,36-2*i,['8e495c','efa476','',cream,'cc616f','','f69d88','','d46d80'][i])
oval(79,116,66,11,'aa5168')
for x in [65,153]:
    for i in range(4):bloom(x+i*2,119+i*2,'ffe1ad',gold)
for n in [0,1]:
    def px(x,w):return x if n==0 else 224-x-w
    def R(x,y,w,h,c):rect(px(x,w),y,w,h,c)
    def O(x,y,w,h,c):oval(px(x,w),y,w,h,c)
    def Q(x,y,w,h,c):box(px(x,w),y,w,h,c)
    def B(x,y,c):bloom(px(x,1),y,c,gold)
    def S(x,y,c):star(px(x,1),y,c)
    # Oak shelves
    Q(0,21,45,94,ink);R(0,22,44,89,'b97169');R(0,25,41,85,'7a4053')
    for x in range(0,41,5):R(x,25,4,84,'834660')
    for y in [22,46,84,105]:
        R(0,y,44,1,'6a3651');R(0,y+1,44,2,'e59278');R(0,y+1,44,1,'ffbe89');R(0,y+3,44,1,'66334d')
    for i,x in enumerate([3,15,27]):
        c=['cb7e9a','7786b6','cc9875','809386'][(i+n)%4]
        Q(x,36-i*2,12,10+i*2,c);R(x,37-i*2,12,2,cream);R(x+5,36-i*2,2,10+i*2,cream)
        O(x+2,33-i*2,4,4,gold);O(x+6,33-i*2,4,4,gold)
    R(0,53,40,2,gold)
    for i,x in enumerate([3,14,25]):
        c=['9fbabe','a68ec4','e27982','83aea4'][(i+n)%4]
        Q(x+4,52,4,5,'e89d77');R(x+5,54,2,5,'d68868')
        Q(x+2,58,9,3,cream)
        Q(x,60,13,5,c);R(x+2,61,9,11,c)
        Q(x,70,13,9,c);R(x+1,77,11,2,cream);R(x+2,66,9,2,cream)
        B(x+6,62,cream);R(x+1,72,2,5,'ffffff44');R(x+9,71,2,6,'34113033')
    R(1,88,39,16,'bb736e')
    for x in [2,22]:
        Q(x,89,17,14,'d78571');R(x+1,89,15,1,'ffb87d');Q(x+7,94,4,4,'824153');Q(x+7,93,4,4,gold)
    # Velvet curtain panels tied at waist height
    for y in range(118):
        w=14+round(9*math.pow(abs(y-59)/59,1.8))
        x=51-w//2
        R(x-2,y,w+4,1,ink);R(x-1,y,w+2,1,'b43f67')
        R(x+1,y,w-2,1,'dd5978');R(x+2,y,w//4,1,'f77686');R(x+w//2,y,3,1,'ff9190');R(x+w-3,y,2,1,'c3486c')
    R(42,60,18,5,'9a4a59');R(42,60,18,3,gold);R(43,60,16,1,cream)
    R(55,64,1,12,'f1b665');Q(54,73,3,5,gold);R(53,77,5,2,gold)
    for i,(x,y) in enumerate([(66,19),(75,12),(83,4)]):
        R(x,0,1,y,'d59775');O(x-2,y-1,5,5,gold);S(x,y+1,cream)
    for x,y in [(70,42),(73,86),(63,74),(86,31)]:S(x,y,'fffef0')
    for i in range(3):
        x=i*19-8
        O(x,-19,37,37,ink);O(x,-20,37,37,gold);O(x,-21,37,37,'d65273')
        O(x,-23,37,37,'f17282');B(x+17,10,cream)
    for x in range(5,51,10):Q(x,16,2,4,gold)
    # Floor flowers and small daisies
    for i in range(7):
        x=14+r.randint(-10,10);y=r.randint(90,107)
        line([(px(15,1),109),(px(x,1),y)],'50846a',2)
        O(x-3,y+3,6,3,'9ec071')
        O(x-3,y-3,6,6,r.choice(['e2506c','eca68d','fa7f8a']));B(x,y,cream)
    Q(5,107,19,14,ink);Q(6,108,17,12,'df9995');Q(4,106,21,4,'f8d599')
    R(7,111,2,7,'fcc2a2');B(15,114,cream)
store('mirror')
