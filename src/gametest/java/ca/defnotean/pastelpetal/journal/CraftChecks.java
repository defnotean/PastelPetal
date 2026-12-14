package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.tests.Players;
import ca.defnotean.pastelpetal.PastelPetalMod;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import java.util.*;

public class CraftChecks {
    @GameTest public void journalSearch(GameTestHelper h) {
        var server=h.getLevel().getServer();
        h.assertTrue(Finder.find(server," café ").stream().map(Finder.Result::title).toList().equals(
                Finder.find(server,"CAFE").stream().map(Finder.Result::title).toList()),"Accents and case");
        var match=Finder.find(server,"bunny backpack");
        h.assertTrue(match.size()==1 && match.getFirst().title().equals("Bunny Plushie Backpack"),"One combined match");
        h.assertTrue(Finder.find(server,"bunnies").stream().anyMatch(r->r.title().equals("Pets")),"Common plurals");
        h.assertTrue(Finder.find(server,"PIGGYBACK").stream().anyMatch(r->r.title().equals("Friends")),"Activity aliases");
        h.assertTrue(Finder.find(server,"   !!!  ").isEmpty() && Finder.find(server,"nosuchpet999").isEmpty(),"Unknown queries");
        h.assertTrue(Finder.find(server,"a").size()>40,"Broad queries with several pages");
        h.assertTrue(Finder.find(server,"garden_swing").getFirst().title().equals("Honeysuckle Swing"),"Technical recipe path");
        var recipes=Finder.find(server,"recipe");
        for(var entry:CraftGuide.entries(server))h.assertTrue(recipes.stream().anyMatch(r->r.title().equals(entry.label())),
            "Recipe missing from directory "+entry.label());
        h.succeed();
    }

    @GameTest public void materialDiscoveries(GameTestHelper h) {
        var p=Players.survival(h);
        var list=p.level().getServer().getRecipeManager().getRecipes().stream()
            .filter(r->r.id().identifier().getNamespace().equals(PastelPetalMod.MOD_ID)).toList();
        var materials=new LinkedHashSet<Item>();
        for(var holder:list) {
            var plan=CraftGuide.Plan.from(holder.value());
            for(var part:plan.parts())if(part.isPresent())materials.add(part.get().display()
                .resolveForFirstStack(net.minecraft.util.context.ContextMap.EMPTY).getItem());
        }
        for(var item:materials) {
            var stack=new ItemStack(item);
            p.getInventory().setItem(0,stack);
            net.minecraft.advancements.triggers.CriteriaTriggers.INVENTORY_CHANGED.trigger(p,p.getInventory(),stack);
        }
        var unknown=list.stream().filter(r->!p.getRecipeBook().contains(r.id())).map(r->r.id().identifier().getPath()).toList();
        h.assertTrue(list.size()==145 && unknown.isEmpty(),"Recipe discoveries missing "+unknown);
        h.assertTrue(Labels.item(new ItemStack(ca.defnotean.pastelpetal.item.ModItems.BOBA_TEA)).equals("Strawberry Boba Tea"),
            "English label when no game client language is available");
        h.succeed();
    }

    private record Pattern(String id,int width,int height,boolean shaped,List<Set<Item>> choices,int occupied) {
        static Pattern of(RecipeHolder<?> holder) {
            var plan=CraftGuide.Plan.from(holder.value());
            if(plan==null)return null;
            var cells=new ArrayList<Set<Item>>();
            int count=0;
            for(var part:plan.parts()) {
                var options=new HashSet<Item>();
                if(part.isPresent()) {
                    part.get().display().resolveForStacks(net.minecraft.util.context.ContextMap.EMPTY)
                        .forEach(stack->options.add(stack.getItem()));
                    count++;
                }
                cells.add(options);
            }
            return new Pattern(holder.id().identifier().toString(),plan.width(),plan.height(),plan.shaped(),cells,count);
        }
        boolean matches(Pattern other) {
            if(other.occupied!=occupied)return false;
            if(shaped && other.shaped) {
                if(width!=other.width || height!=other.height)return false;
                boolean normal=true,mirror=true;
                for(int i=0;i<choices.size();i++) {
                    var a=choices.get(i);
                    var b=other.choices.get(i);
                    var c=other.choices.get(i/width*width+width-1-i%width);
                    normal &= (a.isEmpty() && b.isEmpty()) || !Collections.disjoint(a,b);
                    mirror &= (a.isEmpty() && c.isEmpty()) || !Collections.disjoint(a,c);
                }
                return normal||mirror;
            }
            return pair(other,0,0,new BitSet());
        }
        boolean pair(Pattern b,int index,int used,BitSet failed) {
            while(index<choices.size() && choices.get(index).isEmpty())index++;
            if(index==choices.size())return true;
            if(failed.get(used))return false;
            for(int k=0;k<b.choices.size();k++)if((used&(1<<k))==0
                && !Collections.disjoint(choices.get(index),b.choices.get(k)) && pair(b,index+1,used|(1<<k),failed))return true;
            failed.set(used);
            return false;
        }
    }

    @GameTest public void layoutOverlaps(GameTestHelper h) {
        var patterns=h.getLevel().getServer().getRecipeManager().getRecipes().stream()
            .map(Pattern::of).filter(Objects::nonNull).toList();
        var conflicts=new TreeSet<String>();
        for(Pattern a:patterns)if(a.id.startsWith("pastelpetal:"))
            for(Pattern b:patterns)if(a!=b && a.matches(b))conflicts.add(a.id+" / "+b.id);
        h.assertTrue(conflicts.isEmpty(),"Layouts overlap "+conflicts);
        h.succeed();
    }

    @GameTest public void cookbook(GameTestHelper h) {
        var p=Players.survival(h);
        var level=h.getLevel();
        var server=level.getServer();
        var recipes=server.getRecipeManager();
        p.setGameMode(GameType.CREATIVE);
        int count=0;
        var collisions=new ArrayList<String>();
        for(var holder:recipes.getRecipes()) {
            var id=holder.id().identifier();
            if(!id.getNamespace().equals(PastelPetalMod.MOD_ID))continue;
            count++;
            var plan=CraftGuide.Plan.get(server,id.getPath());
            h.assertTrue(plan!=null,"No plan for "+id);
            var result=plan.ingredients(p);
            h.assertTrue(result!=null,"No ingredients for "+id);
            var slots=new ArrayList<>(result.stream().map(item->item==Items.AIR?ItemStack.EMPTY:new ItemStack(item)).toList());
            while(slots.size()<plan.width()*plan.height())slots.add(ItemStack.EMPTY);
            var input=CraftingInput.of(plan.width(),plan.height(),slots);
            var match=recipes.getRecipeFor(RecipeType.CRAFTING,input,level).orElse(null);
            h.assertTrue(match!=null,"No matching recipe for "+id);
            if(!match.id().equals(holder.id()))collisions.add(id.getPath()+" matches "+match.id().identifier());
            else h.assertTrue(ItemStack.matches(match.value().assemble(input),plan.output()),"Wrong output for "+id);
        }
        h.assertTrue(collisions.isEmpty(),String.join(", ",collisions));
        h.assertTrue(count==145 && CraftGuide.entries(server).size()==count,"All recipes listed");
        h.succeed();
    }

    @GameTest public void colors(GameTestHelper h) {
        var p=Players.survival(h);
        var bag=p.getInventory();
        bag.clearContent();
        bag.setItem(0,new ItemStack(Items.OAK_PLANKS));
        bag.setItem(1,new ItemStack(Items.BIRCH_PLANKS));
        var any=new CraftGuide.Material("Two planks",List.of(Items.OAK_PLANKS,Items.BIRCH_PLANKS));
        var oak=new CraftGuide.Material("Oak",List.of(Items.OAK_PLANKS));
        var ok=CraftGuide.reserve(List.of(any,oak),p);
        h.assertTrue(ok.ready()&&ok.items().equals(List.of(Items.BIRCH_PLANKS,Items.OAK_PLANKS)),"Keep oak for exact slot");
        h.assertFalse(CraftGuide.reserve(List.of(any,oak,any),p).ready(),"Do not count wood twice");
        var window=CraftGuide.Plan.get(p.level().getServer(),"bloom_box");
        bag.clearContent();
        bag.setItem(0,new ItemStack(Items.OAK_PLANKS,2));
        bag.setItem(1,new ItemStack(Items.DIRT));
        bag.setItem(2,new ItemStack(Items.POPPY));
        h.assertTrue(window.ingredients(p)==null,"One plank short");
        bag.setItem(3,new ItemStack(Items.SPRUCE_PLANKS));
        h.assertTrue(window.ingredients(p)!=null && bag.getItem(0).getCount()==2,"No payment on preview");
        h.succeed();
    }
}
