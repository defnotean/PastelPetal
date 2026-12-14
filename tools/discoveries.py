"""Make all non-workshop plans discoverable in Minecraft's own crafting book."""
from craft_art import *
workshop={e['id'] for e in json.loads((ROOT/'pastelpetal/workshop.json').read_text(encoding='utf8'))}
hints={'bloom_box':'small_flowers','butterfly_net':'string','boba_tea':'strawberry',
    'cafe_table':'pink_carpet','cat_plushie':'purple_wool','cat_ears':'pink_wool',
    'fairy_lights':'glowstone_dust','fairy_wings':'feather','firefly_jar':'glow_berries',
    'flower_crown':'allium','heart_sunglasses':'pink_stained_glass_pane','matcha_latte':'green_dye',
    'macaron_box':'sugar','pastel_curtain':'pink_wool','pocket_camera':'glass_pane',
    'moose_backpack':'brown_wool','sparkle_charm':'glowstone_dust','strawberry_cake':'strawberry',
    'vanity_mirror':'glass_pane','waystone_charm':'ender_pearl'}
count=0
for f in sorted((D/'recipe').glob('*.json')):
    id=f.stem
    if id in workshop: continue
    recipe=json.loads(f.read_text(encoding='utf8'))
    parts=list(recipe.get('key',{}).values()) or recipe['ingredients']
    target=hints.get(id)
    if target: clue=next(s for s in parts if s.split(':')[-1]==target)
    elif id.endswith('_plushie'): clue=next(s for s in parts if s.endswith('_wool'))
    else:clue=parts[0]
    write(D/'advancement/recipes/journal'/(id+'.json'),dict(
        parent='minecraft:recipes/root',
        criteria=dict(material=dict(conditions=dict(items=[dict(items=clue)]),trigger='minecraft:inventory_changed'),
                      learned=dict(conditions=dict(recipes=P+id),trigger='minecraft:recipe_unlocked')),
        requirements=[['material','learned']],rewards=dict(recipes=[P+id])))
    count+=1
print('Added',count,'material discoveries for the native crafting book')
