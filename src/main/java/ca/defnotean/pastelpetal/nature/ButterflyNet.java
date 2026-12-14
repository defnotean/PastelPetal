package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import static ca.defnotean.pastelpetal.journal.Desk.*;

public final class ButterflyNet extends Item {
    public static ButterflyNet NET;
    private ButterflyNet(Properties settings){super(settings);}
    static void register(){
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("butterfly_net"));
        NET=Registry.register(BuiltInRegistries.ITEM,key,new ButterflyNet(new Item.Properties().setId(key).stacksTo(1)));
    }
    public static FieldKind guest(ItemStack net){
        if(!net.is(NET) || !net.has(DataComponents.CUSTOM_DATA))return null;
        var kind=FieldKind.from(net.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("Flutter",""));
        return kind!=null && kind.winged()?kind:null;
    }
    public static void fill(ItemStack net,FieldKind kind) {
        CustomData.update(DataComponents.CUSTOM_DATA,net,tag->tag.putString("Flutter",kind.id()));
        net.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(kind.title).withColor(0xffc1c9),
            Component.literal("Use to release, or place in a Butterfly House").withColor(0xccecee))));
    }
    static boolean catchOne(ServerPlayer p,Flutter insect,ItemStack net) {
        if(!net.is(NET) || guest(net)!=null || !insect.isAlive() || !Outings.canVisit(p) || !p.isWithinEntityInteractionRange(insect,0)
            || p.level()!=insect.level() || !p.hasLineOfSight(insect))return false;
        fill(net,insect.kind());
        insect.discard();
        p.getInventory().setChanged();
        return true;
    }
    static boolean release(ServerPlayer p,ItemStack net,FieldKind kind) {
        if(!Outings.canVisit(p) || guest(net)!=kind || kind==null || !Outings.space(p))return false;
        var pos=Outings.opening(p);
        if(pos==null || Outings.spawn(p.level(),pos,kind)==null)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,net,tag->tag.remove("Flutter"));
        net.remove(DataComponents.LORE);
        p.getInventory().setChanged();
        var diary=Social.diary(p);
        ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"release",1);
        if(diary.collect("release:"+kind.id())) {
            int n=diary.increment("released");
            if(n==1)diary.remember("Opened my net and watched a "+kind.title+" fly home.");
            if(n==FieldKind.WINGS.size())ca.defnotean.pastelpetal.gameplay.CozyProfileManager.unlockTitle(p,"wings");
        }
        return true;
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p) {
            var k=guest(p.getItemInHand(hand));
            if(k==null)Desk.open(p,FieldGuide::bugs);
            else Desk.open(p,d->{
                d.page(k.title,k.art(),"Inside your net","Open your net outside, or use the full net on a Butterfly House to settle this visitor.","A gentle catch");
                d.button("flower","Release nearby","Open space in Overworld",()->{
                    if(release(p,p.getItemInHand(hand),k)){
                        d.close();Social.notify(p,"Off you go, "+k.title+"!");
                    } else d.say("Hold the net in a clear space");
                });
                d.link("note","Field notes",k.where,b->FieldGuide.entry(b,k));
                var house=Workshop.get("butterfly_house");
                d.link(icon(house.item()),house.name(),"Order or craft",b->Catalogue.detail(b,house));
            });
        }
        return InteractionResult.SUCCESS;
    }
}
