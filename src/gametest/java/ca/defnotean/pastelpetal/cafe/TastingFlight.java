package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Blend.*;
import ca.defnotean.pastelpetal.cafe.HalfAndHalf.Glass;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.tests.Players;
import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** An opt-in three-process exercise. Only tools/tasting_flight.py registers these tests. */
public final class TastingFlight {
    private static void fixture() throws Exception {
        var root=Path.of("").toRealPath();
        var paths=FabricLoader.getInstance().getModContainer("pastelpetal").orElseThrow().getOrigin().getPaths();
        require(root.getFileName().toString().startsWith("server-flight-") &&
            root.getParent().getFileName().toString().equals("pack-tests") &&
            Files.isRegularFile(root.resolve("isolated")),"Expected a disposable flight test");
        require(paths.size()==1 && Files.isSameFile(paths.getFirst(),Path.of(System.getProperty("petal.archive"))),
            "Expected the staged PastelPetal JAR");
        require(List.of("first","restore","reopen").contains(phase()),"Expected a known flight phase");
    }
    private static String phase(){return System.getProperty("flight.phase");}
    private static List<ItemStack> bag(ServerPlayer p){return p.getInventory().getNonEquipmentItems();}
    private static List<ItemStack> copy(ServerPlayer p){return bag(p).stream().map(ItemStack::copy).toList();}
    private static boolean intact(List<ItemStack> before,ServerPlayer p){
        var now=bag(p);
        for(int i=0;i<before.size();i++)if(!ItemStack.matches(before.get(i),now.get(i)))return false;
        return true;
    }
    private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    // A complete journal, both old types of recipes, a private name for every slot, a full
    // tasting book and all physical cups. Make a change between the two cold reloads.
    @GameTest public void carryOver(GameTestHelper h) throws Exception {
        fixture();
        var id=UUID.fromString(System.getProperty("flight.identity"));
        var p=Players.survival(h,new GameProfile(id,"TeaForTwo"));
        var profile=CozyProfileManager.get(p);
        var diary=profile.diary;
        var cards=new EnumMap<Pair,Design>(Pair.class);
        var originals=new ArrayList<Design>();
        var variants=new ArrayList<Design>();
        var labels=new LinkedHashMap<String,String>();
        for(var pair:Pair.values()){
            int i=pair.ordinal();
            var house=pair.recipe();
            var signature=new Blend(pair.house.second(),pair.house.first(),i%3+1,Finish.values()[i%3])
                .design(pair.base,pair.topping,pair.cup);
            cards.put(pair,signature);
            originals.add(house);
            variants.add(signature);
        }
        var saved=new ArrayList<>(variants);
        saved.addAll(originals);
        saved.add(new Design(true));
        saved.add(new Design(false));
        var last=new Blend(Flavor.TWILIGHT,Flavor.MATCHA,1,Finish.SHAKE).design("soda","pearls","picnic");
        require(!saved.contains(last),"New variation is already on the shelf");
        if(phase().equals("reopen")){saved.removeFirst();saved.add(last);}
        int number=phase().equals("reopen")?2:1;
        for(var r:saved)labels.put(r.code(),"For the balcony "+number++);
        if(phase().equals("reopen"))labels.put(originals.getFirst().code(),"Spring milk");
        require(labels.size()==32,"Distinct book of 32");
        if(phase().equals("first")){
            p.getInventory().clearContent();
            for(var r:saved)require(RecipeSwap.save(diary,r,labels.get(r.code())),"Save favorite");
            require(!RecipeSwap.save(diary,last,"Spill"),"No 33rd favorite");
            for(int i=0;i<15;i++){
                var r=variants.get(i);
                require(TastingBook.record(p,r) && !TastingBook.record(p,originals.get(i)),"Only one first glass");
                p.getInventory().setItem(i,r.create("").copyWithCount(i+1));
                p.getInventory().setItem(15+i,originals.get(i).create(""));
            }
            for(int i=0;i<6;i++)require(TastingBook.bonus(p,i,TastingBook.USUALS.get(i).recipe())==5,"Regular "+i);
        }
        require(diary.recipes.equals(new ArrayList<>(labels.keySet())) && diary.recipeNames.equals(labels),
            "Recipe order, private labels and capacity in "+phase());
        require(TastingBook.cards(diary).equals(cards) && TastingBook.regulars(diary)==6,"Cards and six replies");
        require(profile.unlockedTitles.containsAll(List.of("house_barista","blend_artist")),"Both titles");
        for(int i=0;i<6;i++)require(TastingBook.bonus(p,i,TastingBook.USUALS.get(i).recipe())==0,"No duplicate bonus");
        for(int i=0;i<15;i++){
            var r=variants.get(i);
            require(ItemStack.matches(p.getInventory().getItem(i),r.create("").copyWithCount(i+1)) &&
                ItemStack.matches(p.getInventory().getItem(i+15),originals.get(i).create("")),"All glass components "+i);
            require(!TastingBook.record(p,originals.get(i)),"A remake cannot replace a first glass");
        }
        if(phase().equals("restore")){
            RecipeSwap.forget(diary,variants.getFirst());
            require(RecipeSwap.save(diary,last,"For the balcony 33"),"Refill last slot");
            require(RecipeSwap.save(diary,originals.getFirst(),"Spring milk"),"Edit with 32 favorites");
            require(TastingBook.cards(diary).equals(cards),"Removing a favorite keeps first glass");
        }
        Players.disconnect(p);
        System.out.println("Tasting flight verified staged JAR and completed "+phase()+" with 30 different stacks, 32 favorites, 15 cards and 6 notes");
        h.succeed();
    }

    private static Invitations.Offer ask(ServerPlayer a,ServerPlayer b,Finish style){
        var first=Glass.held(a);var second=Glass.held(b);
        require(first!=null && second!=null,"Real held drinks");
        require(Invitations.send(a,b,"Mix together","Share",(one,two)->
            HalfAndHalf.exchange(one,two,first,second,style))==null,"Invite");
        return Objects.requireNonNull(Invitations.outgoing(a));
    }

    @GameTest public void closeCalls(GameTestHelper h) throws Exception {
        fixture();
        var a=Players.survival(h);
        var b=Players.survival(h);
        var c=Players.survival(h);
        var d=Players.survival(h);
        for(var p:List.of(a,b,c,d)){p.setPos(a.position());p.getInventory().clearContent();}
        var berry=Design.parse("d/berry/milk/plain/glass");
        var matcha=Design.parse("d/matcha/tea/cream/leaf");
        var mocha=Design.parse("d/mocha/coffee/pearls/picnic");
        a.getInventory().setSelectedItem(berry.create(""));
        b.getInventory().setSelectedItem(matcha.create(""));
        c.getInventory().setSelectedItem(mocha.create(""));
        d.getInventory().setSelectedItem(mocha.create(""));
        var first=ask(a,b,Finish.LAYER);
        var second=ask(c,b,Finish.SWIRL);
        var third=ask(d,b,Finish.SHAKE);
        require(Invitations.incoming(b).size()==3,"Simultaneous invitations");
        var oldB=copy(b);
        c.getInventory().setSelectedItem(mocha.change(1,"soda").create(""));
        var oldC=copy(c);
        require(Invitations.reply(b,second,true)!=null && intact(oldC,c) && intact(oldB,b),"Sender changed only the base");
        require(Invitations.reply(b,first,true)==null,"First valid invitation accepted");
        var postB=copy(b);var postA=copy(a);var oldD=copy(d);
        require(Invitations.reply(b,third,true)!=null && Invitations.reply(b,first,true)!=null &&
            intact(oldD,d) && intact(postB,b) && intact(postA,a),"Later approvals cannot spend the same serving");
        require(TastingBook.cards(Social.diary(c)).isEmpty() && TastingBook.cards(Social.diary(d)).isEmpty() &&
            TastingBook.cards(Social.diary(b)).size()==1,"No stamps for stale requests");
        b.getInventory().setSelectedItem(matcha.create(""));
        var beforeLeave=copy(b);
        var leaving=ask(b,d,Finish.SWIRL);
        Players.disconnect(d);
        require(Invitations.outgoing(b)==null && Invitations.incoming(d).isEmpty() &&
            Invitations.reply(d,leaving,true)!=null && intact(beforeLeave,b),"Disconnect cleared consent");
        for(var p:List.of(a,b))for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        a.getInventory().setSelectedItem(berry.create("").copyWithCount(2));
        b.getInventory().setSelectedItem(matcha.create("").copyWithCount(2));
        var one=Glass.held(a);
        var two=Glass.held(b);
        var left=one.share(two,Finish.SHAKE);
        var right=two.share(one,Finish.SHAKE);
        a.getInventory().setItem(35,left.create("").copyWithCount(15));
        b.getInventory().setItem(35,right.create("").copyWithCount(16));
        var guardedA=copy(a);var guardedB=copy(b);
        require(HalfAndHalf.exchange(a,b,one,two,Finish.SHAKE)!=null &&
            intact(guardedA,a) && intact(guardedB,b),"Full stack refusal before either payment");
        b.getInventory().getItem(35).shrink(1);
        require(HalfAndHalf.exchange(a,b,one,two,Finish.SHAKE)==null &&
            ItemStack.matches(a.getInventory().getItem(35),left.create("").copyWithCount(16)) &&
            ItemStack.matches(b.getInventory().getItem(35),right.create("").copyWithCount(16)) &&
            ItemStack.matches(a.getMainHandItem(),berry.create("")) &&
            ItemStack.matches(b.getMainHandItem(),matcha.create("")),"Last stack space in each bag");
        for(var p:List.of(a,b,c))Players.disconnect(p);
        System.out.println("Tasting flight protected both players through changed drinks, competing invitations, disconnects and full stacks");
        h.succeed();
    }

    private static Map<Item,Integer> contents(ServerPlayer p){
        var stock=new HashMap<Item,Integer>();
        for(var stack:bag(p))if(!stack.isEmpty())stock.merge(stack.getItem(),stack.getCount(),Integer::sum);
        return stock;
    }
    // Count empty slots or spare stack capacity independently of SimpleContainer and Supplies.
    // A keepsake is the first stack on purpose, to catch checks which ignore item components.
    // Try exact supplies, a missing item, excess ingredients, three nearly full stacks
    // (compatible, full or renamed), then ingredients split across slots.
    private static boolean trial(ServerPlayer p,Design r,int mode,int n){
        var inv=p.getInventory();
        inv.clearContent();
        var out=r.create("");
        var bill=new LinkedHashMap<Item,Integer>();
        var first=r.blend().first().choice().item();
        var second=r.blend().second().choice().item();
        for(var item:List.of(Items.GLASS_BOTTLE,first,second,r.choice(1).item(),r.choice(2).item()))
            if(item!=Items.AIR)bill.merge(item,1,Integer::sum);
        var keep=new ItemStack(first);
        keep.set(DataComponents.CUSTOM_NAME,Component.literal("From Grandma"));
        inv.setItem(0,keep.copy());
        int slot=1;
        var missing=mode==1?first:null;
        for(var entry:bill.entrySet()){
            Item item=entry.getKey();
            int limit=new ItemStack(item).getMaxStackSize();
            int count=entry.getValue()-(item==missing?1:0);
            if(mode>=2 && mode<=5)count+=(limit>1?1:0);
            while(count>0){
                int stack=mode==6?1:Math.min(count,limit);
                inv.setItem(slot++,new ItemStack(item,stack));
                count-=stack;
            }
        }
        if(mode>=3 && mode<=5){
            var inStock=out.copyWithCount(mode==4?16:15);
            if(mode==5)inStock.set(DataComponents.CUSTOM_NAME,Component.literal("Preorder"));
            inv.setItem(slot++,inStock);
            if(n%2==0)inv.setItem(slot++,new ItemStack(Items.BUCKET,15));
        }
        int gap=mode==0?4:mode==6?n%3:0;
        while(slot<36-gap)inv.setItem(slot++,new ItemStack(Items.COBBLESTONE,64));
        var before=copy(p);
        var counts=contents(p);
        var cost=new HashMap<>(bill);
        int empty=0;int glassGap=0;int bucketGap=0;int foodGap=0;
        for(int index=0;index<36;index++){
            var stack=before.get(index);
            if(stack.isEmpty()){empty++;continue;}
            if(stack.has(DataComponents.CUSTOM_NAME))continue;
            var item=stack.getItem();
            int qty=stack.getCount();
            int needed=cost.getOrDefault(item,0);
            int used=Math.min(needed,qty);
            if(used>0){qty-=used;cost.put(item,needed-used);}
            if(qty==0){empty++;continue;}
            int space=stack.getMaxStackSize()-qty;
            if(stack.is(Items.GLASS_BOTTLE))glassGap+=space;
            if(stack.is(Items.BUCKET))bucketGap+=space;
            if(ItemStack.isSameItemSameComponents(stack,out))foodGap+=space;
        }
        int jars=bill.getOrDefault(Items.HONEY_BOTTLE,0);
        int pails=bill.getOrDefault(Items.MILK_BUCKET,0);
        int required=(glassGap<jars?1:0)+(bucketGap<pails?1:0)+(foodGap<1?1:0);
        boolean enough=cost.values().stream().noneMatch(v->v>0);
        boolean expected=enough && empty>=required;
        String label=r.code()+" mode "+mode;
        require(Supplies.enough(p,r.needs())==enough && Supplies.fitsRecipe(p,r.needs(),out)==expected,
            "Wrong capacity for "+label+" free "+empty+" need "+required);
        require(intact(before,p),"Preflight modified a stack "+label);
        if(!enough){
            require(!Supplies.take(p,r.needs()) && intact(before,p),"Shortage charged "+label);
        }
        if(!expected)return false;
        int old=0;
        for(var s:before)if(ItemStack.isSameItemSameComponents(s,out))old+=s.getCount();
        require(Supplies.take(p,r.needs()),"Unexpected shortage "+label);
        Supplies.deliver(p,out.copy());
        for(var entry:bill.entrySet())counts.merge(entry.getKey(),-entry.getValue(),Integer::sum);
        counts.merge(Items.BUCKET,pails,Integer::sum);
        counts.merge(Items.GLASS_BOTTLE,jars,Integer::sum);
        counts.merge(Recipes.DRINK,1,Integer::sum);
        counts.values().removeIf(v->v==0);
        int now=0;
        for(var s:bag(p))if(ItemStack.isSameItemSameComponents(s,out))now+=s.getCount();
        require(contents(p).equals(counts) && old+1==now && ItemStack.matches(keep,inv.getItem(0)),
            "Lost an ingredient, empty, keepsake or drink "+label);
        return true;
    }

    @GameTest public void supplies(GameTestHelper h) throws Exception {
        fixture();
        var p=Players.survival(h);
        int n=0;
        int accepted=0;
        for(var a:Flavor.values())for(var b:Flavor.values())if(a!=b)
            for(var base:Recipes.DRINKS.get(1).options())for(var top:Recipes.DRINKS.get(2).options()){
                var mix=new Blend(a,b,1+n%3,Finish.values()[(n/3)%3]);
                var recipe=mix.design(base.key(),top.key(),Recipes.DRINKS.get(3).options().get(n%4).key());
                for(int mode=0;mode<7;mode++)if(trial(p,recipe,mode,n))accepted++;
                n++;
            }
        require(n==600 && accepted>=2*n && accepted<6*n,"Expected capacity refusals");
        Players.disconnect(p);
        System.out.println("Tasting flight inventory checks "+n*7+" with "+accepted+" deliveries and "+(n*7-accepted)+" refusals");
        h.succeed();
    }
}
