package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.journal.Desk;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PetJournal {
    public static class Card {
        public String name="", type="", world="";
        public int x,y,z,exp,accessory;
        public long lastGreeting;
        public boolean remembered,pinned;
        public List<String> memories=new ArrayList<>();
        public boolean valid(String key) {
            if(key==null || name==null || type==null || world==null || memories==null || memories.contains(null)
                    || accessory<0 || accessory>=PetLife.ACCESSORIES.size())return false;
            try{return UUID.fromString(key).toString().equals(key);}catch(IllegalArgumentException invalid){return false;}
        }
    }

    private record Search(UUID pet,int ends) {}
    private static final Map<UUID,Search> SEARCHES=new HashMap<>();
    private static final Map<UUID,Integer> LAST_CALL=new HashMap<>();
    private static final TicketType FIND = Registry.register(BuiltInRegistries.TICKET_TYPE,
        Identifier.fromNamespaceAndPath("pastelpetal","pet_search"),new TicketType(120,TicketType.FLAG_LOADING|TicketType.FLAG_SIMULATION));

    private PetJournal() {}

    public static void register() {
        PetCarry.register();
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)-> {
            ServerPlayer p=handler.getPlayer();
            SEARCHES.remove(p.getUUID());
            LAST_CALL.remove(p.getUUID());
            PetCarry.release(p);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {SEARCHES.clear();LAST_CALL.clear();});
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if(SEARCHES.isEmpty() || server.getTickCount()%5!=0) return;
            var it=SEARCHES.entrySet().iterator();
            while(it.hasNext()) {
                var e=it.next();
                ServerPlayer owner=server.getPlayerList().getPlayer(e.getKey());
                if(owner==null || !owner.isAlive() || owner.isSpectator()){it.remove();continue;}
                var pet=resolve(owner,e.getValue().pet);
                if(pet!=null) {
                    owner.sendSystemMessage(Component.literal(move(pet,owner)));
                    it.remove();
                } else if(server.getTickCount()>=e.getValue().ends) {
                    owner.sendSystemMessage(Component.literal("No pawprints at the last known spot. Try again closer to home."));
                    it.remove();
                }
            }
        });
    }

    public static Card track(AbstractPastelPetEntity pet,ServerPlayer owner,boolean death) {
        if(!pet.isOwnedBy(owner)) return null;
        var cards=CozyProfileManager.get(owner).diary.pets;
        String id=pet.getStringUUID();
        var c=cards.computeIfAbsent(id,k->new Card());
        var pos=pet.blockPosition();
        String world=pet.level().dimension().identifier().toString();
        String name=Desk.clean(Labels.pet(pet),64);
        if(name.isEmpty())name=pet.getType().getDescription().getString();
        if(!c.name.equals(name) || !c.world.equals(world) || death!=c.remembered || c.exp!=pet.getBondExp()
            || c.accessory!=pet.accessory() || (c.x>>4)!=(pos.getX()>>4) || (c.z>>4)!=(pos.getZ()>>4)
            || Math.abs(c.y-pos.getY())>10) CozyProfileManager.markDirty();
        c.name=name;
        c.type=BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath();
        c.world=world; c.x=pos.getX(); c.y=pos.getY(); c.z=pos.getZ();
        c.exp=pet.getBondExp(); c.accessory=pet.accessory(); c.remembered=death;
        if(!death)CozyProfileManager.get(owner).diary.collect("pet:"+c.type);
        return c;
    }
    public static void memory(AbstractPastelPetEntity pet,ServerPlayer p,String line) {
        var card=track(pet,p,false);
        if(card==null)return;
        card.memories.addFirst(line);
        while(card.memories.size()>12)card.memories.removeLast();
        var diary=CozyProfileManager.get(p).diary;
        diary.remember(card.name+" • "+line);
    }
    static void milestone(AbstractPastelPetEntity pet,ServerPlayer p,String key,String label) {
        ca.defnotean.pastelpetal.social.Adventures.progress(p,"pet");
        if(key.equals("cuddles"))CozyProfileManager.get(p).diary.collect("pet:cuddled");
        int n=CozyProfileManager.get(p).diary.increment(key+":"+pet.getStringUUID());
        if(n==1 || n==5 || n==25 || n%100==0){
            String first=switch(key){case "fetches"->"game of fetch";case "tricks"->"trick";default->"cuddle";};
            memory(pet,p,n==1?"Our first "+first:n+" "+label);
        }
    }
    public static AbstractPastelPetEntity resolve(ServerPlayer p,UUID id) {
        if (p.level().getEntityInAnyDimension(id) instanceof AbstractPastelPetEntity pet && pet.isAlive()
            && pet.isTame() && pet.getOwnerReference()!=null && p.getUUID().equals(pet.getOwnerReference().getUUID())) return pet;
        return null;
    }
    public static void open(Desk d) {
        list(d,"",0);
    }
    private static void list(Desk d,String filter,int start) {
        var owner=d.player();
        for(var pet: owner.level().getEntitiesOfClass(AbstractPastelPetEntity.class,owner.getBoundingBox().inflate(16)))
            if(pet.isOwnedBy(owner) && pet.isAlive())track(pet,owner,false);
        var pets=d.diary().pets;
        var cards=pets.entrySet().stream().filter(e->filter.isEmpty() ||
            (e.getValue().name+" "+Desk.human(e.getValue().type)).toLowerCase(Locale.ROOT).contains(filter))
            .sorted(Comparator.comparingInt(e->e.getValue().pinned?0:e.getValue().remembered?2:1)).toList();
        int end=Math.min(start+40,cards.size());
        d.page("Companions","pets",pets.isEmpty() ? "Adoption guide":filter.isEmpty()?pets.size()+" in my journal":cards.size()+" matches",
            cards.size()>40?"Showing "+(1+start)+" to "+end+". Pin your favorites to bring them to the front.":
            "Tame a friend with a strawberry, star cookie or boba. Sneak and pet them with an empty hand.","My pets");
        if(pets.size()>8) {
            d.field("Name or species",36,filter);
            d.submitOnEnter();
            d.button("pets","Find a pet","Search your journal",()->{
                String query=d.input().toLowerCase(Locale.ROOT);
                d.replace(b->list(b,query,0));
            });
            if(!filter.isEmpty())d.button("home","All companions","Clear search",()->d.replace(PetJournal::open));
        }
        d.link("note","Care guide","Food, play and rest", b -> {
            b.page("Pet care","pets","No daily chores","Pet beds and bowls are optional. Pets stay happy while you are away.","Ideas");
            b.note("flower","Bedtime","Place a bed beside yours");
            b.note("coffee","Bowls","Fill one with a treat");
            b.note("friends","Play fetch","Show your corgi a stick");
            b.note("wardrobe","Dress up","Use a pet's journal entry");
            b.note("star","Sparkle tricks","Tap a pet with the wand");
            b.note("pets","Stay or follow","Tap with an empty hand");
        });
        if(start>0)d.button("note","Earlier companions","Previous group",()->d.replace(b->list(b,filter,Math.max(0,start-40))));
        for(var entry:cards.subList(Math.min(start,end),end)) {
            var card=entry.getValue();
            UUID id=UUID.fromString(entry.getKey());
            d.link("item:pastelpetal:"+card.type+"_spawn_egg",card.name,
                (card.pinned?"★  ":"")+(card.remembered?"In loving memory":PetLife.trait(id).title+" • Bond "+AbstractPastelPetEntity.getBondLevelForExp(card.exp)),
                b->details(b,id));
        }
        if(end<cards.size())d.button("note","More companions","Next group",()->d.replace(b->list(b,filter,end)));
        if(pets.isEmpty()) d.link("gift","Starter basket","Find your first companion",ca.defnotean.pastelpetal.journal.Journal::profile);
    }

    private static void details(Desk d,UUID id) {
        var owner=d.player();
        var pet=resolve(owner,id);
        if(pet!=null)track(pet,owner,false);
        Card c=d.diary().pets.get(id.toString());
        var personality=PetLife.trait(id);
        d.page(c.name,pet!=null && pet.level()==owner.level()?"pet":"pets",personality.title+" • "+PetLife.COATS.get(PetLife.coat(id)),
            personality.hint,c.remembered?"Memories":"Together");
        if(pet!=null)d.preview(Integer.toString(pet.getId()));
        d.row("friends","Bond level "+AbstractPastelPetEntity.getBondLevelForExp(c.exp),
            c.exp>=250?"Best friends":c.exp+" / 250 XP",Math.min(100,c.exp*100/250),null);
        if(!c.remembered) {
            d.button("house","Call home",c.world.replace("minecraft:","")+" "+c.x+", "+c.z, () -> d.say(call(owner,id)));
            if(pet!=null && pet.level()==owner.level() && pet.distanceToSqr(owner)<36) {
                if(owner.hasLineOfSight(pet))pet.life.listen(400);
                d.link("wardrobe","Dress up",PetLife.ACCESSORIES.get(c.accessory),b->closet(b,id));
                if(PetCarry.isHeld(pet)) d.button("pets","Put down","Use clear ground",()->putDown(pet,owner));
                else if(!(pet instanceof MochiMooseEntity)) d.button("pets","Carry","Hold in your arms",()->{
                    if(carry(pet,owner))d.close(); else d.say("Come closer with free arms");
                });
                d.link("profile","Name your pet","Give a new nickname",b->{
                    if(nearby(owner,id))resolve(owner,id).life.listen(400);
                    b.page(c.name,"pets","A special name","Choose a nickname for this companion.","Nickname");
                    b.field("Name",24,"");
                    b.button("note","Save name","Applies to this pet",()-> {
                        if(b.input().isEmpty() || !nearby(owner,id)){b.say("Enter a name near your pet");return;}
                        var current=resolve(owner,id);
                        current.setCustomName(Component.literal(b.input()));
                        memory(current,owner,"A new nickname");
                        b.back();
                    });
                });
                if(pet instanceof CorgiPupEntity) d.button("star","Fetch!","Go find a stick",()->{
                    if(nearby(owner,id)){resolve(owner,id).life.fetch(owner);d.close();}
                });
            } else {
                d.note("pets","Come closer","Call home to dress or name me");
            }
        }
        d.button("star",c.pinned?"Unpin companion":"Pin companion",c.pinned?"Return to the usual order":"Show first in your journal",()->{
            c.pinned=!c.pinned;d.changed();d.say(c.pinned?"Pinned to the front":"Unpinned");
        });
        d.link("camera","Our milestones",c.memories.size()==1?"1 memory":c.memories.size()+" memories",b->{
            b.page(c.name,"camera","Growing up",c.name+" • "+Desk.human(c.type),"Our story");
            for(var s:c.memories)b.note("star",s,"Together");
            if(c.memories.isEmpty())b.note("note","A new page","Try a cuddle");
        });
    }
    private static boolean nearby(ServerPlayer owner,UUID id) {
        var pet=resolve(owner,id);
        return pet!=null && pet.level()==owner.level() && pet.distanceToSqr(owner)<36 && owner.hasLineOfSight(pet);
    }
    private static void closet(Desk d,UUID id) {
        var pet=resolve(d.player(),id);
        if(pet!=null && pet.level()!=d.player().level())pet=null;
        if(pet!=null && nearby(d.player(),id))pet.life.listen(400);
        d.page("Pet closet",pet==null?"pets":"pet","Dress up","Stand beside your pet to change an accessory.","Accessories");
        if(pet!=null)d.preview(""+pet.getId());
        for(int i=0;i<PetLife.ACCESSORIES.size();i++){
            int index=i;
            d.button("wardrobe",PetLife.ACCESSORIES.get(i),pet!=null && pet.accessory()==index?"Wearing":"Try on",()->{
                if(!nearby(d.player(),id)){ d.say("Stand beside your pet");return; }
                var current=resolve(d.player(),id);
                current.accessory(index);
                if(index!=0)d.diary().collect("pet:styled");
                track(current,d.player(),false);
            });
        }
    }
    public static boolean carry(AbstractPastelPetEntity pet,ServerPlayer p) {
        if(PetCarry.held(p)!=-1 || p.isInWater() || !p.isAlive() || p.isSpectator() || pet.isRemoved()
            || resolve(p,pet.getUUID())!=pet || !nearby(p,pet.getUUID()) || p.isPassenger() || p.isVehicle()
            || pet.isPassenger() || pet.isLeashed() || pet.isVehicle() || ca.defnotean.pastelpetal.social.Gestures.busy(p)
            || pet instanceof MochiMooseEntity || p.isSleeping() || p.isFallFlying())return false;
        pet.life.pauseForCarry();
        pet.setOrderedToSit(false);
        pet.setInSittingPose(false);
        pet.getNavigation().stop();
        PetCarry.hold(p,pet);
        return true;
    }
    public static void putDown(AbstractPastelPetEntity pet,ServerPlayer p) {
        if(!PetCarry.isHeld(pet) || !pet.isOwnedBy(p) || !pet.isAlive() || pet.level()!=p.level()) return;
        Vec3 pos=SafeLanding.find(p.level(),p.blockPosition(),false);
        if(pos==null) {
            if(!p.isShiftKeyDown() || p.tickCount%20==0)p.sendOverlayMessage(Component.literal("Find a clear space to put your pet down."));
            return;
        }
        PetCarry.release(p);
        pet.teleportTo(pos.x,pos.y,pos.z);
        pet.fallDistance=0;
    }

    private static String move(AbstractPastelPetEntity pet,ServerPlayer p) {
        if(!p.isAlive() || p.isSpectator() || pet.isPassenger() || pet.isLeashed() || pet.isVehicle() || PetCarry.isHeld(pet))return "Your pet is busy";
        var spot=SafeLanding.find(p.level(),p.blockPosition(),false);
        if(spot==null)return "Find a safe open space";
        if(!pet.teleportTo(p.level(),spot.x,spot.y,spot.z,Set.of(),p.getYRot(),0,true))return "Travel is blocked";
        var arrived=resolve(p,pet.getUUID());
        if(arrived!=null){
            arrived.setOrderedToSit(false);
            arrived.setInSittingPose(false);
            arrived.fallDistance=0;
            arrived.life.listen(180);
            track(arrived,p,false);
        }
        return "Welcome home!";
    }
    public static String call(ServerPlayer owner,UUID id) {
        var card=CozyProfileManager.get(owner).diary.pets.get(id.toString());
        if(card==null || card.remembered)return "Unknown companion";
        var server=owner.level().getServer();
        int now=server.getTickCount();
        if(now-LAST_CALL.getOrDefault(owner.getUUID(),now-200)<200)return "Wait 10 seconds between calls";
        LAST_CALL.put(owner.getUUID(),now);
        var pet=resolve(owner,id);
        if(pet!=null)return move(pet,owner);
        var location=Identifier.tryParse(card.world);
        if(location==null)return "Unknown dimension";
        ResourceKey<Level> key=ResourceKey.create(Registries.DIMENSION,location);
        var old=server.getLevel(key);
        if(old==null)return "World unavailable";
        // Only request the server-recorded last chunk. Never create a second pet.
        old.getChunkSource().addTicketWithRadius(FIND,new ChunkPos(card.x>>4,card.z>>4),1);
        SEARCHES.put(owner.getUUID(),new Search(id,now+100));
        return "Looking for pawprints...";
    }
}
