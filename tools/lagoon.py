"""Tinted glass and moving bubbles for a filled aquarium."""
from craft_art import *
frames=24
art=Image.new('RGBA',(64*6,32*4))
for i in range(frames):
    f=Image.new('RGBA',(64,32))
    g=ImageDraw.Draw(f)
    for y in range(32):g.line((0,y,63,y),(86,214-y,231,19+y))
    for x in [8,12,51,56]:
        for j in range(8):
            y=23-j if x<24 else 31-j
            g.line((x+j,y,x+j+1,y),(247,255,252,55))
    for x,y,s in [(4,1,2),(47,8,1),(43,1,1),(7,14,1),(61,20,1),(19,7,1),(55,17,2)]:
        yy=33-(i*3//2+y*2)%36
        g.ellipse((x-s,yy-s,x+s,yy+s),outline=(221,255,255,133))
        g.point((x-1,yy-s),(255,255,255,191))
    g.line((0,0,63,0),(219,255,255,155))
    for x in [3,5,28,45,47,59]:g.point((x,1),(245,255,255,120))
    g.line((0,31,63,31),(34,124,150,77))
    art.paste(f,(i%6*64,i//6*32))
save(art,A/'textures/gui/lagoon.png')
