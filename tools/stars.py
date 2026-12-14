"""Eight original miniature star charts with matching in-world tracings."""
from pathlib import Path
from PIL import Image,ImageDraw
import random
a=Path(__file__).resolve().parents[1]/'src/main/resources/assets/pastelpetal/textures/gui/journal/stars'
a.mkdir(exist_ok=True,parents=True)
charts=[
 [[(13,38),(30,54),(63,54),(82,37),(13,38)],[(45,36),(45,6),(21,32),(45,32)],[(50,15),(68,32),(50,32),(50,15)]],
 [[(23,31),(31,23),(29,7),(38,12),(43,23),(48,22),(54,6),(62,6),(60,17),(57,24),(68,34),(64,46),(47,54),(31,48),(23,31)],[(34,35),(42,39),(52,35)]],
 [[(15,26),(65,26),(60,46),(51,52),(30,52),(20,46),(15,26)],[(65,27),(78,27),(80,38),(62,44)],[(11,57),(73,57)],[(35,20),(30,12),(35,6)],[(48,20),(43,13),(49,7)]],
 [[(40,17),(47,5),(55,14),(55,18),(67,14),(71,26),(59,30),(64,41),(53,41),(46,34),(39,40),(29,38),(33,29),(22,24),(28,15),(40,17)],[(47,35),(48,58),(61,49),(48,51),(37,46)]],
 [[(11,14),(33,30),(47,7),(62,28),(84,14),(70,50),(24,50),(11,14)],[(22,43),(73,43)],[(47,23),(53,30),(47,37),(41,30),(47,23)]],
 [[(13,15),(83,15),(81,51),(11,51),(13,15),(48,36),(83,15)],[(11,51),(37,32)],[(81,51),(57,32)]],
 [[(48,55),(30,42),(17,27),(17,16),(27,9),(38,10),(47,20),(57,10),(69,9),(78,17),(78,28),(65,42),(48,55)]],
 [[(62,6),(81,23),(53,43),(36,17),(62,6),(53,43)],[(36,17),(81,23)],[(54,43),(43,52),(29,48),(21,56),(13,51)]]
]
for i,paths in enumerate(charts):
    mask=Image.new('RGBA',(96,64));d=ImageDraw.Draw(mask)
    for path in paths:d.line(path,'#9baff5b5')
    for path in paths:
        for j,(x,y) in enumerate(path):
            if j%3==0:
                d.ellipse((x-3,y-3,x+3,y+3),'#ffd78148')
                d.line((x-2,y,x+2,y),'#ffdf99')
                d.line((x,y-3,x,y+3),'#ffdf99')
            d.rectangle((x-1,y-1,x+1,y+1),'#fdfffa')
    mask.save(a/('sky_'+str(i)+'.png'))
    background=Image.new('RGBA',mask.size);d=ImageDraw.Draw(background)
    for y in range(64):d.line((0,y,95,y),(38+y,31+y//2,78+y))
    r=random.Random(i)
    for _ in range(115):
        d.point((r.randrange(96),r.randrange(64)),r.choice(['#8f80bd','#fff4eb','#775a92']))
    background.alpha_composite(mask)
    background.save(a/(str(i)+'.png'))
