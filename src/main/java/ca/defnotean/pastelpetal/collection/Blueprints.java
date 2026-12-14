package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.studio.Workshop.Piece;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Only a registered design ID travels on a blueprint. Never take ingredients or outputs from item data. */
public final class Blueprints {
    private Blueprints(){}
    public static Item SHEET;
    private static final List<Item> PAPER=List.of(Items.PAPER,Items.INK_SAC);
    public static void register(){
        Workshop.station("catalog",Blueprints::table);
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("blueprint"));
        SHEET=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(16)) {
            @Override public InteractionResult use(Level level,Player who,InteractionHand hand) {
                if(who instanceof ServerPlayer p) {
                    Piece piece=read(p.getItemInHand(hand));
                    if(piece==null)Desk.open(p,Blueprints::open);
                    else Desk.open(p,d->borrow(d,piece,hand));
                }
                return InteractionResult.SUCCESS;
            }
        });
    }
    public static ItemStack sheet(Piece piece) {
        var out=new ItemStack(SHEET);
        var data=new CompoundTag();
        data.putString("Design",piece.id());
        out.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        out.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(piece.id()),List.of()));
        out.set(DataComponents.ITEM_NAME,Component.literal(piece.name()+" Blueprint").withColor(0x96eafe));
        out.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Use to study this design").withColor(0xffd69b),
            Component.literal("Keep it to share with friends"))));
        return out;
    }
    public static Piece read(ItemStack stack) {
        if(!stack.is(SHEET)||!stack.has(DataComponents.CUSTOM_DATA))return null;
        return Workshop.get(stack.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("Design",""));
    }
    static boolean known(Diary diary,Piece piece){return diary.discoveries.contains("plan:"+piece.id());}
    static boolean familiar(Diary diary,Piece piece){return known(diary,piece)||diary.discoveries.contains("built:"+piece.id());}
    static boolean learn(ServerPlayer p,Piece piece) {
        var diary=Social.diary(p);
        if(!diary.collect("plan:"+piece.id()))return false;
        int total=diary.increment("plans");
        if(total==1 || total%10==0)diary.remember("Sketched "+piece.name()+" in my design book.");
        if(total==12)CozyProfileManager.unlockTitle(p,"drafts");
        return true;
    }
    private static boolean valid(ServerPlayer p,Site site) {
        return site!=null && site.piece()==Workshop.get("design_table") && site.available(p);
    }
    static boolean draw(ServerPlayer p,Piece piece,Site site) {
        if(!valid(p,site) || !familiar(Social.diary(p),piece) || !Supplies.take(p,PAPER))return false;
        learn(p,piece);
        Desk.give(p,sheet(piece));
        return true;
    }
    private static void borrow(Desk d,Piece piece,InteractionHand hand) {
        d.page(piece.name(),"plans/"+piece.id(),piece.category(),"Study this blueprint to save it. Pass the original on to a friend.","On paper");
        if(!known(d.diary(),piece))d.button("note","Learn the design","Save to my sketchbook",()->{
            if(read(d.player().getItemInHand(hand))!=piece){d.say("Hold this blueprint");return;}
            d.say(learn(d.player(),piece)?"Added to sketchbook":"Already learned");
        });
        else d.note("star","In my sketchbook","Build at a Drafting Table");
        d.link(icon(piece.item()),"Design details","How to use it",b->Catalogue.detail(b,piece));
        d.link("gift","Send to a friend","Mail a plan in your main hand",Mail::open);
        tableLink(d);
    }
    private static void tableLink(Desk d) {
        var table=Workshop.get("design_table");
        d.link(icon(table.item()),table.name(),"How to build or order one",b->Catalogue.detail(b,table));
    }
    public static void open(Desk d){table(d,null);}
    private static void table(Desk d,Site site) {
        var book=d.diary();
        boolean at=valid(d.player(),site);
        d.page(at?"Drafting Table":"Blueprints","plans/design_table",book.count("plans")+" / "+Workshop.all().size()+" saved",
            "Place a piece to unlock its sketch. Draw a paper copy at the table or study a friend's plans.","Sketchbook");
        d.link(icon(SHEET),"Ready to draw","My placed designs",b->list(b,site,0,null));
        d.link("star","Saved plans",book.count("plans")+" in my book",b->list(b,site,1,null));
        d.link("house","Interiors","Browse the full catalog",Catalogue::rooms);
        if(!at)tableLink(d);
        var rooms=new LinkedHashSet<String>();
        for(var piece:Workshop.all())rooms.add(piece.category());
        for(var name:rooms){
            var parts=Workshop.all().stream().filter(i->i.category().equals(name)).toList();
            int n=(int)parts.stream().filter(i->known(book,i)).count();
            CollectionBook.progress(d,icon(parts.getFirst().item()),name,n,parts.size(),b->list(b,site,2,name));
        }
    }
    private static void list(Desk d,Site site,int mode,String room) {
        String title=mode==0?"Ready to draw":mode==1?"Saved plans":room;
        d.page(title,"plans/reading_lamp","Sketchbook","Learn twelve plans to unlock a title. Your original designs stay in your book.","Choose a plan");
        int n=0;
        for(var piece:Workshop.all()) {
            boolean saved=known(d.diary(),piece),ready=familiar(d.diary(),piece);
            if(mode==0 && !ready || mode==1 && !saved || mode==2 && !room.equals(piece.category()))continue;
            n++;
            d.link(icon(piece.item()),piece.name(),saved?"★ Learned":ready?"Ready for ink":"Place or study",b->show(b,site,piece));
        }
        if(n==0)d.link("house","Start with a room","Find your first design",Catalogue::rooms);
    }
    private static void show(Desk d,Site site,Piece piece) {
        boolean active=valid(d.player(),site),saved=known(d.diary(),piece),ready=familiar(d.diary(),piece);
        d.page(piece.name(),"plans/"+piece.id(),piece.category(),saved?"A saved plan lets you build with materials from your bag at the Drafting Table.":
            ready?"Draw a copy at a Drafting Table. Keep the sheet or send it to a friend.":"Place this design or study a copy of the blueprint.","Design studio");
        if(active && ready)d.button(icon(SHEET),saved?"Copy blueprint":"Draw blueprint","1 paper and 1 ink sac",()->{
            if(site.check(d))d.say(draw(d.player(),piece,site)?"Blueprint drawn":"Bring paper and ink");
        });
        if(active && saved)d.link("quests","Craft from bag","Preview materials",b->assemble(b,site,piece));
        d.link(icon(piece.item()),"Design details","Crafting plan and price",b->Catalogue.detail(b,piece));
        if(!active)tableLink(d);
    }
    private static void assemble(Desk d,Site site,Piece piece) {
        List<Item> needed=inputs(d.player(),piece);
        String name=piece.name();
        d.page("Craft from bag",icon(piece.item()),name,"Check the materials first. You'll receive "+piece.count()+" each time.","At the table");
        if(needed!=null)d.button("star","Make "+piece.count(),"Use the materials below",()->{
            if(site.check(d))d.say(build(d.player(),site,piece,needed)?"Made "+name:"Check supplies and recipe");
        });
        else d.note("lock","Missing materials","Check the crafting plan");
        if(needed!=null)Supplies.list(d,needed);
        d.link("quests","Crafting plan","See the recipe",b->Catalogue.plan(b,piece));
    }

    static List<Item> inputs(ServerPlayer p,Piece piece) {
        var plan=CraftGuide.Plan.get(p.level().getServer(),piece.id());
        if(plan==null || !plan.shaped() || plan.width()!=piece.pattern().getFirst().length()
                || plan.height()!=piece.pattern().size())return null;
        return plan.ingredients(p);
    }
    static boolean build(ServerPlayer p,Site site,Piece piece,List<Item> expected) {
        if(!valid(p,site) || !known(Social.diary(p),piece) || expected==null)return false;
        var required=inputs(p,piece);
        if(!expected.equals(required))return false;
        var key=ResourceKey.create(Registries.RECIPE,Workshop.id(piece.id()));
        if(p.level().getGameRules().get(GameRules.LIMITED_CRAFTING) && !p.getRecipeBook().contains(key))return false;
        var holder=p.level().getServer().getRecipeManager().byKey(key).orElse(null);
        if(holder==null || !(holder.value() instanceof ShapedRecipe recipe))return false;
        var grid=CraftingInput.of(piece.pattern().getFirst().length(),piece.pattern().size(),
            required.stream().map(item->item==Items.AIR?ItemStack.EMPTY:new ItemStack(item)).toList());
        if(!recipe.matches(grid,p.level()))return false;
        var output=recipe.assemble(grid);
        if(!output.is(piece.item()) || output.getCount()!=piece.count() || !Supplies.take(p,required))return false;
        Desk.give(p,output);
        return true;
    }
}
