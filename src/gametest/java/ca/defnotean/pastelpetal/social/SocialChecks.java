package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.Comfort.Option;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class SocialChecks {
    private record Effects(int particles,float volume,String message) {
        static Effects drain(io.netty.channel.embedded.EmbeddedChannel channel) {
            channel.runPendingTasks();channel.flushOutbound();
            int count=0;float volume=0;
            var chat=new StringBuilder();
            Object packet;
            while((packet=channel.readOutbound())!=null) {
                if(packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket line)
                    chat.append(line.content().getString()).append('\n');
                if(packet instanceof net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket fx)count+=fx.count();
                if(packet instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket sound)volume+=sound.getVolume();
                io.netty.util.ReferenceCountUtil.release(packet);
            }
            return new Effects(count,volume,chat.toString());
        }
        boolean silent(){return particles==0 && volume==0 && message.isEmpty();}
    }

    @GameTest(maxTicks=120) public void worldEffectPreferences(GameTestHelper h) {
        var a=new java.util.concurrent.atomic.AtomicReference<io.netty.channel.embedded.EmbeddedChannel>();
        var b=new java.util.concurrent.atomic.AtomicReference<io.netty.channel.embedded.EmbeddedChannel>();
        var fern=Players.survival(h,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Mallow"),a::set);
        var moss=Players.survival(h,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Thistle"),b::set);
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var here=Vec3.atBottomCenterOf(pos);
        fern.setPos(here.add(-1,0,0));moss.setPos(here.add(1,0,0));
        var muted=Social.diary(fern);
        var full=Social.diary(moss);
        for(var opt:new Option[]{Option.HOME,Option.NATURE,Option.DRIFT,Option.CELEBRATIONS}){
            opt.next(muted);opt.next(muted);opt.next(full);
        }
        Effects.drain(a.get());Effects.drain(b.get());
        var toy=ca.defnotean.pastelpetal.block.ModBlocks.BUNNY_PLUSHIE.defaultBlockState();
        toy.useWithoutItem(fern.level(),fern,new net.minecraft.world.phys.BlockHitResult(
            Vec3.atCenterOf(pos),net.minecraft.core.Direction.WEST,pos,false));
        var quiet=Effects.drain(a.get());
        h.assertTrue(quiet.particles==0 && quiet.volume==0,"Muted listener received optional effects "+quiet);
        h.assertTrue(muted.count("toys")==1,"Muting effects prevented the collection stamp");
        var bright=Effects.drain(b.get());
        h.assertTrue(bright.particles==5 && bright.volume>.6f,"Nearby listener missed the toy "+bright);
        Option.HOME.next(muted);Option.DRIFT.next(muted);
        full.simple=true;
        WorldEffects.particles(fern.level(),net.minecraft.core.particles.ParticleTypes.HEART,
            here.x,here.y+1,here.z,10,.1,.1,.1,.02);
        WorldEffects.home(fern.level(),pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME,
            net.minecraft.sounds.SoundSource.BLOCKS,1f,1f);
        var half=Effects.drain(a.get());var still=Effects.drain(b.get());
        h.assertTrue(half.particles==5 && half.volume==.5f && still.particles==0 && still.volume==1f,
            "Individual intensity and reduced motion "+half+" / "+still);
        WorldEffects.creature(fern,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,.6f,1f);
        h.assertTrue(Effects.drain(a.get()).silent() && Effects.drain(b.get()).volume==.6f,"Independent pet sounds");
        moss.setPos(here.add(49,0,0));
        full.simple=false;
        WorldEffects.particles(fern.level(),net.minecraft.core.particles.ParticleTypes.HEART,here.x,here.y,here.z,2,.1,.1,.1,.02);
        WorldEffects.home(fern.level(),pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME,
            net.minecraft.sounds.SoundSource.BLOCKS,1f,1f);
        h.assertTrue(Effects.drain(b.get()).silent(),"Distant listener received a local effect");
        Players.disconnect(fern);Players.disconnect(moss);
        h.succeed();
    }

    @GameTest(maxTicks=120) public void quietCelebrations(GameTestHelper h) {
        var feed=new java.util.concurrent.atomic.AtomicReference<io.netty.channel.embedded.EmbeddedChannel>();
        var me=Players.survival(h,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Clover"),feed::set);
        var other=Players.survival(h);
        var channel=feed.get();
        me.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,1,2))));
        other.setPos(me.position().add(1,0,0));
        var diary=Social.diary(me);
        var actor=Social.diary(other);
        var rewards=ca.defnotean.pastelpetal.journal.Comfort.Option.CELEBRATIONS;
        var particles=ca.defnotean.pastelpetal.journal.Comfort.Option.DRIFT;
        Effects.drain(channel);
        BestieSocialSystem.triggerEmote(other,"wave");
        var soft=Effects.drain(channel);
        h.assertTrue(soft.particles==9 && soft.volume>0 && soft.message.contains("waves"),"Soft emote "+soft);
        BestieSocialSystem.triggerEmote(other,"wave");
        h.assertTrue(Effects.drain(channel).silent(),"A rapid repeat should stay local");
        actor.nextEmote=0;
        rewards.next(diary);particles.next(diary);
        BestieSocialSystem.triggerEmote(other,"wave");
        var full=Effects.drain(channel);
        h.assertTrue(full.particles==18 && full.volume==2*soft.volume,"Full effects "+full);
        actor.nextEmote=0;diary.simple=true;
        BestieSocialSystem.triggerEmote(other,"cheer");
        var reduced=Effects.drain(channel);
        h.assertTrue(reduced.particles==0 && reduced.volume>0 && reduced.message.contains("cheers"),"Reduced motion");
        actor.nextEmote=0;diary.simple=false;rewards.next(diary);
        BestieSocialSystem.triggerEmote(other,"wave");
        h.assertTrue(Effects.drain(channel).silent(),"No extra effects when muted");
        actor.nextEmote=0;rewards.next(diary);
        diary.social.emotes=FriendBook.FRIENDS;
        BestieSocialSystem.triggerEmote(other,"wave");
        h.assertTrue(Effects.drain(channel).silent(),"Friends only excludes strangers");
        actor.nextEmote=0;diary.social.emotes=FriendBook.EVERYONE;
        diary.social.muted.add(other.getStringUUID());
        BestieSocialSystem.triggerEmote(other,"heart");
        h.assertTrue(Effects.drain(channel).silent(),"Blocked players cannot send emote effects");
        diary.social.muted.clear();
        CozyProfileManager.get(other).pityCounter=9;
        h.assertTrue(CozyGachaSystem.startPull(other) && Effects.drain(channel).silent(),"Capsule effects are personal");
        h.runAfterDelay(55,()->{
            var result=Effects.drain(channel);
            h.assertTrue(CozyProfileManager.get(other).gachaPulls==1 && CozyProfileManager.get(other).pityCounter==0
                && !result.message.contains("Collector Edition"),"No public capsule result");
            Players.disconnect(me);Players.disconnect(other);
            h.succeed();
        });
    }
    private static String chat(io.netty.channel.embedded.EmbeddedChannel channel) {
        channel.runPendingTasks();
        channel.flushOutbound();
        var lines=new StringBuilder();
        Object packet;
        while((packet=channel.readOutbound())!=null) {
            if(packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket line)
                lines.append(line.content().getString()).append('\n');
            io.netty.util.ReferenceCountUtil.release(packet);
        }
        return lines.toString();
    }

    @GameTest public void profilePrivacyAndFriends(GameTestHelper h) {
        var feed=new java.util.concurrent.atomic.AtomicReference<io.netty.channel.embedded.EmbeddedChannel>();
        var me=Players.survival(h,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Cinnamon"),feed::set);
        var other=Players.survival(h);
        var stranger=Players.survival(h);
        var profile=CozyProfileManager.get(other);
        profile.favoriteBestie="HiddenStory";
        profile.petals=34607;
        Social.book(other).frame=1;
        var channel=feed.get();
        chat(channel);
        BestieSocialSystem.sendProfile(me,other);
        String visible=chat(channel);
        h.assertTrue(visible.contains(other.getPlainTextName()) && visible.contains(Friends.frame(1)) &&
             !visible.contains("34607") && !visible.contains("HiddenStory") && !visible.contains("Gacha") &&
             !visible.contains("Gifts"),"Only public card details reach another player. Got "+visible);
        Social.book(other).profiles=FriendBook.FRIENDS;
        BestieSocialSystem.sendProfile(me,other);
        String hidden=chat(channel);
        h.assertTrue(hidden.contains("private") && !hidden.contains(Friends.frame(1)),"Friends-only card. Got "+hidden);
        h.assertTrue(Social.befriend(me,other)==null,"New bond");
        chat(channel);
        BestieSocialSystem.sendBesties(me);
        String friends=chat(channel);
        h.assertTrue(friends.contains(other.getPlainTextName()) && !friends.contains(stranger.getPlainTextName()),
            "Only mutual friends are listed. Got "+friends);
        Social.book(other).muted.add(me.getStringUUID());
        BestieSocialSystem.sendBesties(me);
        BestieSocialSystem.sendProfile(me,other);
        String muted=chat(channel);
        h.assertTrue(muted.contains("private") && !muted.contains(other.getPlainTextName()),"Muting respected. Got "+muted);
        Social.book(me).profiles=FriendBook.NOBODY;
        BestieSocialSystem.sendProfile(me,me);
        String own=chat(channel);
        h.assertTrue(own.contains("Gacha") && own.contains("Petals"),"Owner still sees personal details");
        for(var p:java.util.List.of(me,other,stranger))Players.disconnect(p);
        h.succeed();
    }

    @SuppressWarnings("unchecked")
    @GameTest public void privateOfflineMail(GameTestHelper h) throws Exception {
        var p=Players.survival(h);
        var recipient=Players.survival(h);
        var server=p.level().getServer();
        var id=recipient.getStringUUID();
        var identity=recipient.getGameProfile();
        var box=new ItemStack(ca.defnotean.pastelpetal.item.ModItems.BUNNY_BACKPACK);
        var container=net.minecraft.core.component.DataComponents.CONTAINER;
        box.set(container,net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.DIAMOND,4))));
        p.getInventory().setSelectedItem(box.copy());
        h.assertTrue(Mail.post(p,id,"Hello",box,"flower")!=null,"Friends-only inbox");
        h.assertTrue(Social.befriend(p,recipient)==null,"Ready for offline mail");
        server.getPlayerList().remove(recipient);
        h.assertTrue(server.getPlayerList().getPlayer(recipient.getUUID())==null,"Offline");
        h.assertTrue(Mail.post(p,id,"For you",new ItemStack(Items.DIAMOND),"flower")!=null,"No stale attachments");
        h.assertTrue(Mail.post(p,id,"For you",box,"stickers/8")!=null,"Locked stamp");
        Social.diary(p).collect("wild:rose");
        h.assertTrue(Mail.post(p,id,"For you",box,"stickers/8")==null,"Send offline parcel");
        h.assertTrue(p.getMainHandItem().isEmpty(),"Takes the original");
        var path=server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("pastelpetal_profiles.json");
        var validate=CozyProfileManager.class.getDeclaredMethod("validate",String.class);
        validate.setAccessible(true);
        var loaded=(java.util.Map<String,CozyProfile>)validate.invoke(null,java.nio.file.Files.readString(path));
        var returning=Players.survival(h,identity);
        var diary=Social.diary(returning);
        diary.letters=loaded.get(id).diary.letters;
        var letter=diary.letters.getFirst();
        h.assertTrue(letter.text.equals("For you")&&!letter.parcel.isEmpty()&&letter.stamp.equals("stickers/8"),"Letter, stamp and attachment persisted");
        h.assertTrue(Mail.claim(p,letter)!=null,"No access from another account");
        var inv=returning.getInventory();
        for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.STONE,64));
        h.assertTrue(Mail.claim(returning,letter)!=null && !letter.parcel.isEmpty(),"Full bag preserves gift");
        inv.setItem(5,ItemStack.EMPTY);
        h.assertTrue(Mail.claim(returning,letter)==null,"Receipt");
        h.assertTrue(ItemStack.matches(inv.getItem(5),box),"Nested contents preserved");
        h.assertTrue(Mail.claim(returning,letter)!=null,"No duplicate claims");
        var restored=(java.util.Map<String,CozyProfile>)validate.invoke(null,java.nio.file.Files.readString(path));
        h.assertTrue(restored.get(id).diary.letters.getFirst().parcel.isEmpty(),"Claim persisted");
        h.succeed();
    }
    private static void setup(GameTestHelper h,ServerPlayer a,ServerPlayer b) {
        for(int i=0;i<=6;i++)for(int j=0;j<=6;j++)h.setBlock(i,0,j,Blocks.OAK_PLANKS);
        var origin=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,3)));
        a.setPos(origin);b.setPos(origin.add(1.1,0,0));
        a.setYRot(0);a.setOnGround(true);b.setOnGround(true);
    }
    @GameTest public void privacy(GameTestHelper h) {
        var a=Players.survival(h);
        var b=Players.survival(h);
        setup(h,a,b);
        var prefs=Social.book(b);
        prefs.invitations=FriendBook.NOBODY;
        h.assertTrue(Invitations.send(a,b,"Friend","",Social::befriend)!=null,"Can't invite without permission");
        prefs.invitations=FriendBook.EVERYONE;
        h.assertTrue(Invitations.send(a,b,"Friend","",Social::befriend)==null,"Invite");
        var request=Invitations.outgoing(a);
        h.assertTrue(!Social.mutual(a,b) && request!=null,"No automatic friendship");
        h.assertTrue(Invitations.reply(a,request,true)!=null && Invitations.outgoing(a)==request,"Cannot accept for someone else");
        h.assertTrue(Invitations.reply(b,request,true)==null && Social.mutual(a,b),"Accept");
        h.assertTrue(Invitations.reply(b,request,true)!=null,"Offer cannot be replayed");
        prefs.visits=prefs.gifts=prefs.profiles=FriendBook.NOBODY;
        h.assertTrue(!Social.permitsVisit(a,b) && !Social.visible(a,b),"Visits and profile hidden");
        a.getInventory().setSelectedItem(new ItemStack(Items.APPLE,3));
        h.assertFalse(BestieSocialSystem.sendGift(a,b),"Gift opt-out");
        h.assertTrue(a.getMainHandItem().getCount()==3,"Nothing removed");
        prefs.gifts=FriendBook.FRIENDS;
        h.assertTrue(BestieSocialSystem.sendGift(a,b),"Friends-only gift");
        Social.activity(a,b,"hug");Social.activity(b,a,"hug");Social.activity(a,b,"dance");
        var bond=prefs.friends.get(a.getStringUUID());
        h.assertTrue(bond.points==15 && Social.diary(b).discoveries.contains("frame:1"),"Progress mirrored, no double rewards");
        h.assertTrue(Adventures.start(a,b,Adventures.Task.BAKERY)==null,"Shared adventure");
        for(int i=0;i<3;i++)Adventures.progress(a,"cook");
        h.assertTrue(Adventures.current(bond)!=null,"Both contribute");
        Adventures.progress(b,"cook");Adventures.progress(b,"cook");
        h.assertTrue(Adventures.current(bond)==null && Social.diary(a).count("coquests")==1 && Social.diary(b).count("coquests")==1,"Complete together");
        prefs.birthday=(int)(Social.day(b)%32);
        h.assertTrue(Social.celebrate(a,b)==null && Social.celebrate(a,b)!=null,"Party once per day");
        Social.remove(a,b.getStringUUID());
        h.assertTrue(!Social.mutual(a,b) && !Social.permitsGift(a,b),"Remove and withdraw access");
        h.succeed();
    }
    @GameTest public void consentAndRide(GameTestHelper h) {
        var a=Players.survival(h);var b=Players.survival(h);
        setup(h,a,b);
        var response=Invitations.send(a,b,"Hug","",(x,y)->Gestures.begin(x,y,Gestures.Pair.HUG));
        h.assertTrue(response==null && !Gestures.busy(a),"No pose before consent");
        Invitations.reply(b,Invitations.outgoing(a),false);
        h.assertFalse(Gestures.busy(a),"Decline");
        for(var action:Gestures.Pair.values()) {
            String failure=Gestures.begin(a,b,action);
            h.assertTrue(failure==null,"Start "+action+" "+failure);
            h.assertTrue(Gestures.pose(a).partner()==b.getId() && Gestures.pose(b).partner()==a.getId(),"Synchronized pair");
            if(action==Gestures.Pair.RIDE)break;
            Gestures.stop(b);
            h.assertTrue(!Gestures.busy(a) && !Gestures.busy(b),"Either can stop");
        }
        h.assertTrue(b.isPassenger(),"On carrier");
        h.runAfterDelay(3,() -> {
            h.assertTrue(b.isPassenger(),"Ride is stable");
            a.setShiftKeyDown(true);
            h.runAfterDelay(2,() -> {
                h.assertTrue(!Gestures.busy(a) && !b.isPassenger(),"Sneak ends ride");
                a.setShiftKeyDown(false);setup(h,a,b);
                h.setBlock(3,3,3,Blocks.STONE);
                h.assertTrue(Gestures.begin(a,b,Gestures.Pair.RIDE)!=null,"Check head clearance");
                h.setBlock(3,3,3,Blocks.AIR);
                h.assertTrue(Gestures.begin(a,b,Gestures.Pair.RIDE)==null,"Start again");
                h.setBlock(3,3,3,Blocks.STONE);
                h.runAfterDelay(2,()->{
                    h.assertFalse(b.isPassenger(),"Stop before low ceiling");
                    h.setBlock(3,3,3,Blocks.AIR);
                    setup(h,a,b);
                    h.assertTrue(Gestures.begin(a,b,Gestures.Pair.RIDE)==null,"Restart safely");
                    ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(a.connection,h.getLevel().getServer());
                    h.assertTrue(!b.isPassenger()&&!Gestures.busy(b),"Disconnect clears both players");
                    h.succeed();
                });
            });
        });
    }
}
