package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

public final class Picnic {
    private Picnic() {}
    private record Party(int until,Set<UUID> members) {}
    private static final Map<Site,Party> GROUPS=new HashMap<>();
    public static void register() {
        Workshop.station("picnic",Picnic::spread);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> GROUPS.clear());
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if(s.getTickCount()%200==0)GROUPS.values().removeIf(g -> s.getTickCount()-g.until>=0);
        });
    }
    public static void guide(Desk d) {
        var site=Cookbook.near(d.player(),"picnic");
        if(site!=null){spread(d,site);return;}
        d.page("A picnic","flower","A quiet afternoon","Place a picnic basket beside a blanket. Bring a treat each and choose your seat. Solo picnics are welcome.", "Pack a bag");
        Cookbook.equipment(d,"picnic_basket");
        d.note(icon(ModBlocks.PICNIC_BLANKET),"Picnic blanket","Place within three blocks");
    }
    private static boolean blanket(ServerPlayer p,BlockPos b) {
        for(BlockPos pos:BlockPos.betweenClosed(b.offset(-3,-1,-3),b.offset(3,1,3)))
            if(p.level().getBlockState(pos).is(ModBlocks.PICNIC_BLANKET))return true;
        return false;
    }
    private static boolean valid(Party party,ServerPlayer p) {
        return party!=null && p.level().getServer().getTickCount()-party.until<0;
    }
    private static void spread(Desk d,Site site) {
        var party=GROUPS.get(site);
        boolean joined=valid(party,d.player()) && party.members.contains(d.player().getUUID());
        boolean cozy=site.available(d.player()) && blanket(d.player(),site.pos());
        d.page("A picnic",icon(site.piece().item()),joined?"Save me a seat":"Tea on the grass",
            joined?"Watch the clouds drift by. Friends can join at this basket for three minutes.":
            "Enjoy one of your own treats. A blanket nearby adds a little luck. Bring a friend to share the memory.", "Your basket");
        if(joined) {
            for(UUID id:party.members) {
                ServerPlayer other=d.server().getPlayerList().getPlayer(id);
                if((other==d.player() || Social.canShare(d.player(),other)) && site.available(other))d.note("friends",other.getPlainTextName(),"At the picnic");
            }
            d.button("home","Leave picnic","Keep your memory",() -> {party.members.remove(d.player().getUUID());d.back();});
            return;
        }
        d.note(icon(ModBlocks.PICNIC_BLANKET),cozy?"Blanket ready":"Add a blanket","Optional luck bonus");
        var inventory=d.player().getInventory().getNonEquipmentItems();
        boolean found=false;
        for(int i=0;i<inventory.size();i++) {
            ItemStack sample=inventory.get(i);
            if(!Recipes.treat(sample))continue;
            found=true;
            var one=sample.copyWithCount(1);int slot=i;
            d.button(Recipes.icon(one),Labels.item(one),"Eat one here",() -> {
                if(!site.check(d))return;
                if(!join(d.player(),site,slot,one))d.say("Check your picnic basket");
                else d.say("Enjoy your picnic!");
            });
        }
        if(!found)d.note("coffee","Bring a café treat","Try a star cookie");
    }
    public static boolean join(ServerPlayer p,Site site,int slot,ItemStack expected) {
        if(!site.piece().kind().equals("picnic") || !site.available(p) || slot<0 || slot>=p.getInventory().getNonEquipmentItems().size())return false;
        var held=p.getInventory().getItem(slot);
        if(!Recipes.treat(held)||!ItemStack.isSameItemSameComponents(held,expected))return false;
        var server=p.level().getServer();
        Party party=GROUPS.get(site);
        if(!valid(party,p)) {
            party=new Party(server.getTickCount()+20*180,new LinkedHashSet<>());
            GROUPS.put(site,party);
        }
        if(party.members.size()>=16 || !party.members.add(p.getUUID()))return false;
        held.consume(1,p);
        if(expected.is(Recipes.DRINK) && !p.isCreative())Desk.give(p,new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
        p.getFoodData().eat(6,.65f);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,120,0));
        if(blanket(p,site.pos()))p.addEffect(new MobEffectInstance(MobEffects.LUCK,2400,0));
        var diary=CozyProfileManager.get(p).diary;
        diary.increment("picnics");
        diary.remember("A quiet picnic with "+Labels.item(expected)+".");
        CozyQuestManager.recordProgress(p,"treat",1);
        for(UUID peer:party.members) {
            ServerPlayer friend=server.getPlayerList().getPlayer(peer);
            if(!Social.canShare(p,friend) || !site.available(friend))continue;
            var other=CozyProfileManager.get(friend).diary;
            diary.remember("Shared a picnic with "+friend.getPlainTextName()+".");
            other.remember("Shared a picnic with "+p.getPlainTextName()+".");
            other.increment("shared_picnics");
            diary.increment("shared_picnics");
            Social.activity(p,friend,"picnic");
        }
        var b=site.pos();
        WorldEffects.particles(p.level(), ParticleTypes.HEART,b.getX()+.5,b.getY()+.9,b.getZ()+.5,5,.65,.12,.65,.01);
        return true;
    }
}
