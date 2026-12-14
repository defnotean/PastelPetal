package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.studio.Catalogue;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Read the server's active recipes. Every card is an inventory snapshot, never a crafting request. */
public final class CraftGuide {
    private CraftGuide() {}
    private static final int BUNDLE=48;
    private static final String[] SECTIONS={"Interiors","Plushies","Clothes","Treats","Flower dyes","Tools & decor"};

    record Material(String label,List<Item> choices) {
        static Material from(Ingredient in) {
            var options=in.display().resolveForStacks(net.minecraft.util.context.ContextMap.EMPTY).stream()
                .filter(stack -> !stack.isEmpty() && in.test(stack)).map(ItemStack::getItem).distinct().toList();
            String label=options.isEmpty()?"Unavailable":name(options.getFirst());
            if(options.size()>1 && in.display() instanceof SlotDisplay.TagSlotDisplay tag)
                label=tag.tag().unwrapKey().map(t->"Any "+human(t.location().getPath()).toLowerCase(Locale.ROOT)).orElse("Alternatives");
            else if(options.size()>1)label="Any of "+options.size();
            return new Material(label,options);
        }
    }
    public record Plan(int width,int height,boolean shaped,ItemStack output,List<Optional<Ingredient>> parts) {
        public static Plan from(Recipe<?> recipe) {
            if(recipe instanceof ShapedRecipe s && s.getWidth()<=3 && s.getHeight()<=3)
                return new Plan(s.getWidth(),s.getHeight(),true,s.assemble(CraftingInput.EMPTY),s.getIngredients());
            if(recipe instanceof ShapelessRecipe r) {
                var parts=r.placementInfo().ingredients().stream().map(Optional::of).toList();
                if(!parts.isEmpty() && parts.size()<=9)
                    return new Plan(Math.min(3,parts.size()),Math.ceilDiv(parts.size(),3),false,r.assemble(CraftingInput.EMPTY),parts);
            }
            return null;
        }
        public static Plan get(MinecraftServer s,String path) {
            var key=ResourceKey.create(Registries.RECIPE,Workshop.id(path));
            return s.getRecipeManager().byKey(key).map(h->from(h.value())).orElse(null);
        }
        public List<Item> ingredients(ServerPlayer p) {
            var check=inspect(p);
            return check.ready()?check.items():null;
        }
        Check inspect(ServerPlayer p) {
            Map<Ingredient,Material> lookup=new HashMap<>();
            var cells=parts.stream().map(t->t.map(i->lookup.computeIfAbsent(i,Material::from)).orElse(null)).toList();
            return reserve(cells,p);
        }
    }

    record Check(boolean ready,List<Item> items,List<Material> cells) {}
    // Each ingredient may use one bag item. Try a different combination if a later
    // slot needs a color already assigned to "any wool", even with custom tags.
    static Check reserve(List<Material> cells,ServerPlayer p) {
        int size=cells.size();
        var bag=new LinkedHashMap<Item,Integer>();
        if(!p.isCreative())for(var stack:p.getInventory().getNonEquipmentItems())
            if(Supplies.plain(stack,stack.getItem()))bag.merge(stack.getItem(),stack.getCount(),Integer::sum);
        var sample=new ArrayList<Item>();
        bag.forEach((item,n)->sample.addAll(Collections.nCopies(Math.min(n,size),item)));
        var result=new ArrayList<>(Collections.nCopies(size,Items.AIR));
        int[] allocated=new int[sample.size()];
        Arrays.fill(allocated,-1);
        boolean complete=true;
        for(int i=0;i<size;i++) {
            Material material=cells.get(i);
            if(material==null)continue;
            if(p.isCreative() && !material.choices().isEmpty())result.set(i,material.choices().getFirst());
            else if(!assign(cells,i,sample,allocated,new boolean[allocated.length]))complete=false;
        }
        for(int i=0;i<allocated.length;i++)if(allocated[i]!=-1)result.set(allocated[i],sample.get(i));
        return new Check(complete,List.copyOf(result),cells);
    }
    private static boolean assign(List<Material> cells,int slot,List<Item> bag,int[] allocated,boolean[] seen) {
        for(int i=0;i<allocated.length;i++) {
            if(seen[i] || !cells.get(slot).choices().contains(bag.get(i)))continue;
            seen[i]=true;
            if(allocated[i]<0 || assign(cells,allocated[i],bag,allocated,seen)) {
                allocated[i]=slot;
                return true;
            }
        }
        return false;
    }

    record Entry(String path,Item result,String label,int section) {}
    private static String name(Item item) {
        String id=path(item);
        var furniture=Workshop.get(id);
        if(furniture!=null)return furniture.name();
        String label=Labels.item(item.getDefaultInstance());
        if(label.startsWith("item.")||label.startsWith("block."))return human(BuiltInRegistries.ITEM.getKey(item).getPath());
        return label;
    }
    private static String path(Item item) {
        var key=BuiltInRegistries.ITEM.getKey(item);
        return key.getNamespace().equals(PastelPetalMod.MOD_ID)?key.getPath():"";
    }
    private static int section(String id) {
        if(Workshop.get(id)!=null)return 0;
        if(id.endsWith("_plushie"))return 1;
        if(id.endsWith("_dye"))return 4;
        if(id.endsWith("_backpack")||id.endsWith("_ears"))return 2;
        return switch(id) {
            case "ribbon_bow","pastel_beret","heart_sunglasses","star_halo","fairy_wings","flower_crown","sakura_parasol" -> 2;
            case "boba_tea","macaron_box","matcha_latte","star_cookie","strawberry","strawberry_cake" -> 3;
            default -> 5;
        };
    }
    static List<Entry> entries(MinecraftServer server) {
        var entries=new ArrayList<Entry>();
        for(var holder:server.getRecipeManager().getRecipes()) {
            var id=holder.id().identifier();
            if(!id.getNamespace().equals(PastelPetalMod.MOD_ID))continue;
            Plan plan=Plan.from(holder.value());
            if(plan==null || plan.output().isEmpty())continue;
            var item=plan.output().getItem();
            entries.add(new Entry(id.getPath(),item,name(item),section(id.getPath())));
        }
        entries.sort(Comparator.comparing(Entry::label,String.CASE_INSENSITIVE_ORDER));
        return entries;
    }
    public static boolean has(Desk d,Item item) {
        String id=path(item);
        if(id.isEmpty())return false;
        Plan recipe=Plan.get(d.server(),id);
        return recipe!=null && recipe.output().is(item);
    }
    private static boolean unlocked(Desk d,String path) {
        return !d.player().level().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.LIMITED_CRAFTING)
            || d.player().getRecipeBook().contains(ResourceKey.create(Registries.RECIPE,Workshop.id(path)));
    }
    public static void link(Desk d) {
        d.link(icon(Items.CRAFTING_TABLE),"Crafting guide","Search and check supplies",CraftGuide::open);
    }
    public static void open(Desk d) {
        var entries=entries(d.server());
        d.page("Crafting guide",icon(Items.CRAFTING_TABLE),entries.size()+" recipes","Find a design by name or browse the shelves. Counts use plain items in your bag.","Browse");
        d.field("Find a recipe",36,"");
        d.submitOnEnter();
        d.button("quests","Search","Type a name above",()->{
            String needle=d.input().toLowerCase(Locale.ROOT);
            if(needle.isBlank()){d.say("Enter part of a name");return;}
            d.go(b->list(b,needle,-1,0));
        });
        d.link("bag","Ready to craft","Check my bag",b->list(b,"",-2,0));
        for(int i=0;i<SECTIONS.length;i++) {
            int section=i;
            var group=entries.stream().filter(e->e.section()==section).toList();
            if(!group.isEmpty())d.link(icon(group.getFirst().result()),SECTIONS[i],group.size()+" recipes",b->list(b,"",section,0));
        }
    }
    private static void list(Desk d,String needle,int section,int start) {
        var matches=entries(d.server()).stream().filter(e->switch(section){
            case -2 -> {
                var p=Plan.get(d.server(),e.path());
                yield p!=null && unlocked(d,e.path()) && p.ingredients(d.player())!=null;
            }
            case -1 -> e.label().toLowerCase(Locale.ROOT).contains(needle) || e.path().replace('_',' ').contains(needle);
            default -> e.section()==section;
        }).toList();
        String title=section==-2?"Ready to craft":section==-1?"Search results":SECTIONS[section];
        int end=Math.min(matches.size(),start+BUNDLE);
        d.page(title,icon(Items.CRAFTING_TABLE),matches.isEmpty()?"No matches":(start+1)+" to "+end+" of "+matches.size(),
            section==-2?"Plain ingredients only. Keep named pieces and decorated items safe.":section==-1?"Results for “"+needle+"”":"Choose a recipe to see the layout.","Recipes");
        for(int i=start;i<end;i++) {
            Entry e=matches.get(i);
            var design=Workshop.get(e.path());
            String hint=design==null?SECTIONS[e.section()]:design.category();
            d.link(icon(e.result()),e.label(),hint,b->plan(b,e.path()));
        }
        if(end<matches.size())d.link("note","More recipes","Browse the next set",b->list(b,needle,section,end));
        if(matches.isEmpty()||start>=matches.size())d.button("home","Browse all","Back to the index",()->d.replace(CraftGuide::open));
    }

    public static void plan(Desk d,Item item){plan(d,path(item));}
    public static void plan(Desk d,String id) {
        var recipe=id.isEmpty()?null:Plan.get(d.server(),id);
        if(recipe==null || recipe.output().isEmpty()) {
            d.page("Crafting plan","lock","Unavailable","This recipe is missing from the current world.","Recipes");
            link(d);
            return;
        }
        var output=recipe.output();
        var check=recipe.inspect(d.player());
        boolean creative=d.player().isCreative();
        String note=recipe.shaped()?"As shown":"Any order";
        boolean learned=unlocked(d,id);
        d.page("Crafting plan","grid",name(output.getItem()),note+"  ·  Makes "+output.getCount(),
            learned && check.ready()?"Supplied":"Materials");
        if(!learned)d.note("lock","Discovery required","Gather ingredients to learn this recipe");
        var slots=new ArrayList<>(Collections.nCopies(9,new Spread.Cell("",false)));
        var counts=new LinkedHashMap<Material,int[]>();
        var preferred=new HashMap<Material,Item>();
        for(int i=0;i<check.cells().size();i++)if(check.items().get(i)!=Items.AIR)
            preferred.putIfAbsent(check.cells().get(i),check.items().get(i));
        for(int i=0;i<check.cells().size();i++) {
            Material part=check.cells().get(i);
            if(part==null)continue;
            Item choice=check.items().get(i);
            boolean missing=choice==Items.AIR;
            if(missing)choice=preferred.getOrDefault(part,example(part));
            int[] count=counts.computeIfAbsent(part,key->new int[2]);
            count[0]++;
            if(!missing)count[1]++;
            slots.set((i/recipe.width())*3+i%recipe.width(),new Spread.Cell(icon(choice),missing));
        }
        d.grid(slots,icon(output.getItem()));
        counts.forEach((part,amount)->{
            int need=amount[0],n=amount[1];
            Item item=preferred.getOrDefault(part,example(part));
            String status=creative?need+" needed  ·  Creative":n+" / "+need+(n<need?"  ·  Need "+(need-n):"  ·  Ready");
            if(part.choices().size()>1)d.link(icon(item),part.label(),status,b->options(b,part));
            else if(has(d,item))d.link(icon(item),part.label(),status,b->plan(b,item));
            else d.note(icon(item),part.label(),status);
        });
        d.button("bag","Check again","Count plain items in my bag",()->d.say("Supplies updated"));
        ca.defnotean.pastelpetal.gameplay.CozyGachaSystem.stock().stream()
            .filter(item->item.item()==output.getItem()).findFirst()
            .ifPresent(item->Journal.offer(d,item,"At the boutique",false));
        var piece=Workshop.get(id);
        if(piece!=null)d.link(icon(piece.item()),"Design details",piece.name(),b->Catalogue.detail(b,piece));
    }
    private static Item example(Material part) {
        return part.choices().isEmpty()?Items.BARRIER:part.choices().getFirst();
    }
    private static void options(Desk d,Material part) {
        d.page("Alternatives",icon(example(part)),part.label(),"Mix and match any of these. The number beside each one is in your bag.","Materials");
        var sorted=part.choices().stream().sorted(Comparator.comparingInt((Item it)->Supplies.count(d.player(),it)).reversed());
        for(Item item:sorted.limit(120).toList()) {
            int count=Supplies.count(d.player(),item);
            String qty=count+" in bag";
            if(has(d,item))d.link(icon(item),name(item),qty,b->plan(b,item));
            else d.note(icon(item),name(item),qty);
        }
    }
}
