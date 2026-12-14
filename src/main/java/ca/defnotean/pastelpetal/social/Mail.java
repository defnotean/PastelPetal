package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.io.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** An inbox belongs to its reader in this world, never to a block that another player could break. */
public final class Mail {
    private Mail() {}
    public static final class Letter {
        public String author,name,text,parcel,stamp;
        public long day;
        public boolean read;
        public Letter(){}
        Letter(ServerPlayer p,String text,String parcel,String stamp) {
            this.author=p.getStringUUID();this.name=p.getPlainTextName();
            this.text=text;this.parcel=parcel;this.stamp=stamp;day=Social.day(p);
        }
        public boolean valid() {
            return author!=null && name!=null && text!=null && parcel!=null && stamp!=null
                && text.length()<=360 && parcel.length()<=MAX_CHARS && (STAMPS.contains(stamp) || CardBook.validStamp(stamp));
        }
    }
    private static final List<String> STAMPS=List.of("note","flower","star","coffee","friends","pets","camera","gift","theme1","theme4","theme5","theme7");
    private static final int MAX_CHARS=24576,MAX_MAIL=48;
    private static final Map<UUID,Integer> COOLDOWN=new HashMap<>();
    public static void register() {
        Workshop.station("mail",(d,site) -> open(d));
        ServerLifecycleEvents.SERVER_STOPPED.register(s->COOLDOWN.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->COOLDOWN.remove(h.getPlayer().getUUID()));
        ServerPlayConnectionEvents.JOIN.register((h,sender,s) -> {
            var p=h.getPlayer();
            if(!Social.book(p).quiet && unread(Social.diary(p))>0)Social.journalTip(p,"Mail is waiting in ","Friends → Mailbox");
        });
    }
    public static int unread(Diary b){return (int)b.letters.stream().filter(l->!l.read).count();}
    private static boolean permitted(CozyProfile from,CozyProfile to,boolean gift) {
        if(from==null || to==null || from==to || from.diary.social.muted.contains(to.uuid))return false;
        var preferences=to.diary.social;
        return preferences.allows(preferences.letters,from.uuid)
            && (!gift || preferences.allows(preferences.gifts,from.uuid));
    }
    private static String serialize(ServerPlayer p,ItemStack stack) {
        try {
            var ops=p.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            var tag=ItemStack.CODEC.encodeStart(ops,stack.copyWithCount(1)).getOrThrow();
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            NbtIo.writeAnyTag(tag,new DataOutputStream(bytes));
            if(bytes.size()>MAX_CHARS*3/4)return null;
            String data=Base64.getEncoder().encodeToString(bytes.toByteArray());
            var original=decode(p,data);
            return ItemStack.isSameItemSameComponents(original,stack)?data:null;
        } catch(RuntimeException | IOException invalid) {return null;}
    }
    private static ItemStack decode(ServerPlayer p,String encoded) {
        if(encoded==null || encoded.isBlank() || encoded.length()>MAX_CHARS)return ItemStack.EMPTY;
        try {
            var data=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)));
            var tag=NbtIo.readAnyTag(data,NbtAccounter.create(512*1024L));
            var ops=p.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack item=ItemStack.CODEC.parse(ops,tag).getOrThrow();
            return item.getCount()==1?item:ItemStack.EMPTY;
        } catch(RuntimeException | IOException invalid) {return ItemStack.EMPTY;}
    }
    /** The selected item is rechecked immediately before sealing. No client supplied items or arbitrary encodings. */
    static String post(ServerPlayer p,String recipient,String text,ItemStack sample,String stamp) {
        CozyProfile sender=CozyProfileManager.get(p),to=CozyProfileManager.existing(recipient);
        boolean gift=!sample.isEmpty();
        if(!permitted(sender,to,gift) || !p.isAlive() || p.isSpectator())return "Check the recipient's permissions";
        if((!STAMPS.contains(stamp) && !CardBook.mayStamp(sender.diary,stamp)) || text.length()>360 || (text.isBlank()&&!gift))return "Write a note or add a gift";
        var server=p.level().getServer();
        if(!Social.mutual(sender,to) && server.getPlayerList().getPlayer(UUID.fromString(recipient))==null)
            return "Only friends can receive offline mail";
        var letters=to.diary.letters;
        if(letters.size()>=MAX_MAIL || letters.stream().filter(l->l.author.equals(sender.uuid)&&!l.read).count()>=6)
            return "Their mailbox is full";
        int now=server.getTickCount();
        if(COOLDOWN.getOrDefault(p.getUUID(),now)-now>0)return "Wait a moment before sending again";
        var held=p.getMainHandItem();
        if(gift && (!ItemStack.isSameItemSameComponents(held,sample) || held.isEmpty()))return "The gift moved";
        String data=gift?serialize(p,held):"";
        if(data==null)return "That item cannot be mailed safely";
        var envelope=new Letter(p,text,data,stamp);
        letters.addFirst(envelope);
        if(gift)held.shrink(1);
        CozyProfileManager.markDirty();
        if(!CozyProfileManager.saveDirty()) {
            letters.remove(envelope);
            if(gift)held.grow(1);
            CozyProfileManager.markDirty();
            return "No delivery. World save not available";
        }
        COOLDOWN.put(p.getUUID(),now+100);
        if(gift)p.getInventory().setChanged();
        sender.diary.increment("letters_sent");
        if(gift)ca.defnotean.pastelpetal.gameplay.CozyQuestManager.sharing(p);
        var receiver=server.getPlayerList().getPlayer(UUID.fromString(recipient));
        if(receiver!=null) {
            if(!to.diary.social.quiet)Social.journalTip(receiver,"Mail from "+sender.name+"  ·  ","Friends → Mailbox");
            Social.activity(p,receiver,"mail");
        }else FriendshipQuilt.record(sender,to,"mail",Social.day(p));
        return null;
    }
    static String claim(ServerPlayer reader,Letter letter) {
        var profile=CozyProfileManager.get(reader);
        if(!reader.isAlive()||reader.isSpectator() || !profile.diary.letters.contains(letter) || letter.parcel.isEmpty())
            return "No parcel waiting";
        if(reader.getInventory().getFreeSlot()<0)return "Keep a free inventory slot";
        var contents=decode(reader,letter.parcel);
        if(contents.isEmpty())return "Cannot open this parcel. It has been kept";
        String encoded=letter.parcel;
        letter.parcel="";
        CozyProfileManager.markDirty();
        if(!CozyProfileManager.saveDirty()) {
            letter.parcel=encoded;CozyProfileManager.markDirty();return "Try again when saving is available";
        }
        reader.getInventory().setItem(reader.getInventory().getFreeSlot(),contents);
        reader.getInventory().setChanged();
        profile.diary.increment("parcels");
        var sender=CozyProfileManager.existing(letter.author);
        if(sender!=null)sender.totalGiftsGiven++;
        profile.totalGiftsReceived++;
        return null;
    }
    public static void open(Desk d) {
        var mail=d.diary().letters;
        d.page("Mailbox","note",unread(d.diary())+" unread  ·  "+mail.size()+" / "+MAX_MAIL,
            "Only you can open your mail. A sealed parcel waits here until you make space for it.", "Letters");
        d.link("gift","Write a letter","Send a note or a parcel",Mail::recipients);
        d.link("lock","Mail preferences","Choose who can send",Friends::privacy);
        for(Letter l:mail) {
            boolean muted=d.diary().social.muted.contains(l.author);
            String hint=(l.read?"":"New  ·  ")+(l.parcel.isBlank()?"Letter":"Parcel")+"  ·  Day "+(l.day%32+1);
            d.button(l.stamp,muted?"Blocked sender":l.name,hint,()->{
                if(!d.diary().letters.contains(l))return;
                l.read=true;d.changed();d.go(a->read(a,l));
            });
        }
    }
    private static void read(Desk d,Letter l) {
        if(!d.diary().letters.contains(l)){Friends.unavailable(d);return;}
        boolean muted=d.diary().social.muted.contains(l.author);
        String body=muted?"Message hidden. Unblock the sender to read it.":l.text;
        d.page(muted?"Letter":l.name,l.stamp,"Delivered on day "+(1+l.day%32),body.isBlank()?"A little something for you.":body,"Mail");
        if(!l.parcel.isEmpty()) {
            var item=decode(d.player(),l.parcel);
            String name=item.isEmpty()?"Sealed parcel":Labels.item(item);
            d.button("gift","Open gift",name,()->{
                String issue=claim(d.player(),l);
                d.say(issue==null?"Delivered to your bag":issue);
            });
        }
        if(!muted && permitted(d.profile(),CozyProfileManager.existing(l.author),false))
            d.link("note","Reply","Write back to "+l.name,a->compose(a,l.author));
        if(!muted) d.link("friends","Sender","Profile and privacy",a -> Friends.card(a,l.author));
        if(l.parcel.isEmpty()) d.button("home","Discard letter","Permanently remove",() -> d.confirm("note","Discard?",
            "Remove this letter from your mailbox?","Discard",()->{
                if(l.parcel.isEmpty())d.diary().letters.remove(l);
                d.changed();d.back();
            }));
        else d.note("lock","Kept for you","Open the gift before discarding");
    }
    private static void recipients(Desk d) {
        d.page("Write a letter","note","Choose a recipient","Your friends can receive mail while offline. Other players can opt in while online.","Address book");
        Set<String> ids=new LinkedHashSet<>(d.diary().social.friends.keySet());
        for(var player:d.server().getPlayerList().getPlayers())ids.add(player.getStringUUID());
        int n=0;
        for(String id:ids) {
            var to=CozyProfileManager.existing(id);
            if(!permitted(d.profile(),to,false))continue;
            if(++n>96)break;
            d.link("friends",to.name,Social.mutual(d.profile(),to)?"Friend":"Online",a -> compose(a,id));
        }
        if(n==0)d.link("flower","Find a friend","No one available for mail yet",Friends::open);
    }
    public static void compose(Desk d,String recipient) {
        var receiver=CozyProfileManager.existing(recipient);
        if(!permitted(d.profile(),receiver,false)){Friends.unavailable(d);return;}
        d.page("Dear "+receiver.name,"note","Compose","Write a private note. To include a gift, keep it in your main hand. One item will be sent.", "Post office");
        d.field("Your letter",180,"");
        d.button("note","Letter only","Choose a stamp",()->{
            String words=d.input();
            if(words.isBlank()){d.say("Write a little note");return;}
            d.go(a->stamps(a,recipient,words,ItemStack.EMPTY));
        });
        var held=d.player().getMainHandItem();
        if(held.isEmpty() || !permitted(d.profile(),receiver,true))d.note("gift","Send a parcel","Hold a gift and check permission");
        else {
            ItemStack sample=held.copyWithCount(1);
            d.button("gift","Add one gift",Labels.item(sample),()->{
                String words=d.input();
                d.go(a->stamps(a,recipient,words,sample));
            });
        }
    }
    private static void stamps(Desk d,String to,String words,ItemStack sample) {
        var target=CozyProfileManager.existing(to);
        if(target==null){Friends.unavailable(d);return;}
        d.page("Seal & send","note","For "+target.name,words.isEmpty()?"One wrapped parcel":words,"Choose a stamp");
        String detail=sample.isEmpty()?"Letter":Labels.item(sample);
        for(int i=0;i<STAMPS.size();i++){
            String stamp=STAMPS.get(i);
            String name=new String[]{"Envelope","Bloom","Stardust","Coffee","Heart","Paw","Postcard","Bow","Garden","Ocean","Lilac","Cherry"}[i];
            seal(d,stamp,name,detail,target.name,to,words,sample);
        }
        for(var c:CardBook.cards())if(c.owned(d.diary()))seal(d,c.sticker(),c.title(),detail,target.name,to,words,sample);
    }
    private static void seal(Desk d,String stamp,String name,String detail,String friend,String to,String words,ItemStack sample) {
        d.button(stamp,name,detail,()->d.confirm(stamp,"Send to "+friend+"?",sample.isEmpty()?"Send this private letter?":
            "Send this letter and one "+detail+"? This removes the item from your hand.","Send",()->{
            String problem=post(d.player(),to,words,sample,stamp);
            if(problem==null){d.back();d.back();d.say("Mail sent");}
            else d.say(problem);
        }));
    }

}
