package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.journal.Desk;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

/** Offers stay server-side and bind the sender, recipient, action and expiry to one choice. */
public final class Invitations {
    private Invitations() {}
    @FunctionalInterface public interface Consent {
        /** Return null on success, otherwise a short explanation for both players. */
        String accept(ServerPlayer sender,ServerPlayer recipient);
    }
    public record Offer(UUID from,UUID to,String activity,String details,int until,Consent consent) {}
    private static final Map<UUID,Offer> SENT=new LinkedHashMap<>();
    private static final Map<UUID,Integer> COOLDOWN=new HashMap<>();
    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { SENT.clear(); COOLDOWN.clear(); });
        ServerPlayConnectionEvents.DISCONNECT.register((h,s) -> clear(h.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if(s.getTickCount()%40!=0)return;
            SENT.values().removeIf(o -> o.until-s.getTickCount()<=0);
            COOLDOWN.values().removeIf(t -> t-s.getTickCount()<=0);
        });
    }
    private static void clear(UUID id) {
        SENT.remove(id);SENT.values().removeIf(r -> r.to.equals(id));COOLDOWN.remove(id);
    }
    public static void cancelBetween(ServerPlayer p,String other) {
        String id=p.getStringUUID();
        SENT.values().removeIf(o -> (o.from.toString().equals(id) && o.to.toString().equals(other))
            || (o.to.toString().equals(id) && o.from.toString().equals(other)));
    }
    public static Offer outgoing(ServerPlayer p){return SENT.get(p.getUUID());}
    public static int waitTicks(ServerPlayer sender) {
        int now=sender.level().getServer().getTickCount();
        return Math.max(0,COOLDOWN.getOrDefault(sender.getUUID(),now)-now);
    }
    public static int waiting(ServerPlayer p) {
        return incoming(p).size()+ca.defnotean.pastelpetal.item.VisitRequests.pending(p);
    }
    static void privacyChanged(ServerPlayer p) {
        SENT.values().removeIf(o->o.to.equals(p.getUUID()) && !Social.invitable(p.level().getServer().getPlayerList().getPlayer(o.from),p));
    }
    public static List<Offer> incoming(ServerPlayer p) {
        int now=p.level().getServer().getTickCount();
        return SENT.values().stream().filter(o -> o.to.equals(p.getUUID()) && o.until-now>0).toList();
    }
    public static String send(ServerPlayer sender,ServerPlayer recipient,String title,String explanation,Consent accept) {
        if(!Social.invitable(sender,recipient))return "Unable to invite this player";
        int now=sender.level().getServer().getTickCount();
        var key=sender.getUUID();
        var old=SENT.get(key);
        if(old!=null && old.until-now>0)return "You already have an invitation out";
        int wait=waitTicks(sender);
        if(wait>0)return "Invite again in "+Math.ceilDiv(wait,20)+"s";
        if(incoming(recipient).size()>=8)return "Their invitations are full";
        var offer=new Offer(key,recipient.getUUID(),title,explanation,now+1200,accept);
        SENT.put(key,offer);
        COOLDOWN.put(key,now+60);
        if(!Social.book(recipient).quiet)
            Social.journalTip(recipient,sender.getPlainTextName()+" · "+title+"? Open ","Friends → Invitations");
        return null;
    }
    public static String reply(ServerPlayer player,Offer offer,boolean yes) {
        if(offer==null || !offer.to.equals(player.getUUID()) || SENT.get(offer.from)!=offer)return "This invitation has ended";
        SENT.remove(offer.from);
        var server=player.level().getServer();
        int now=server.getTickCount();
        var from=server.getPlayerList().getPlayer(offer.from);
        if(from==null || offer.until-now<=0 || !Social.invitable(from,player))return "This invitation has ended";
        if(!yes) {
            COOLDOWN.put(offer.from,now+400);
            Social.notify(from,"Invitation declined");
            return "Declined";
        }
        String problem=offer.consent.accept(from,player);
        if(problem!=null)Social.notify(from,problem);
        else if(!Gestures.busy(from) && !ca.defnotean.pastelpetal.season.FestivalGames.playing(from))Social.notify(from,player.getPlainTextName()+" accepted");
        return problem;
    }
    /** Bind the waiting screen to this exact offer, even if the sender later invites the same person. */
    public static Desk.Waiting watch(Desk desk,Desk.Page page,Desk.Page after){
        var offer=outgoing(desk.player());
        return new Desk.Waiting(page,()->offer!=null && SENT.get(offer.from)==offer && offer.until>desk.server().getTickCount(),d->{
            d.say("This invitation has ended");
            d.replace(after);
            after.draw(d);
        });
    }
    static void ask(Desk d,UUID target,String title,String detail,Consent consent) {
        var other=d.server().getPlayerList().getPlayer(target);
        if(other==null){d.say("That player is offline");return;}
        String issue=send(d.player(),other,title,detail,consent);
        d.say(issue==null?"Invitation sent":issue);
    }
    public static void list(Desk d) {
        List<Offer> pending=incoming(d.player());
        var out=outgoing(d.player());
        d.page("Invitations","friends","One minute to reply","Review each invitation before accepting. You can always decline or sneak to end a gesture.", "Requests");
        if(out!=null)d.button("note","Cancel sent invite",out.activity,() -> {
            if(SENT.remove(out.from,out))d.say("Canceled");
        });
        for(var offer:pending) {
            var sender=d.server().getPlayerList().getPlayer(offer.from);
            if(sender==null)continue;
            String name=sender.getPlainTextName();
            d.link("gift",name,offer.activity,a -> {
                a.page(offer.activity,"friends","From "+name,offer.details,"Your choice");
                a.button("star","Accept","Agree to this invitation only",() -> {
                    boolean playing=ca.defnotean.pastelpetal.season.FestivalGames.playing(a.player());
                    String issue=reply(a.player(),offer,true);
                    if(issue!=null){a.back();a.say(issue);}
                    else if(!playing && ca.defnotean.pastelpetal.season.FestivalTable.resume(a))return;
                    else if(Gestures.busy(a.player()) || ca.defnotean.pastelpetal.season.FestivalGames.playing(a.player()))a.close();
                    else {a.back();a.say("Accepted");}
                });
                a.button("home","Decline","No thanks",()->{ a.say(reply(a.player(),offer,false));a.back(); });
            });
        }
        int visits=ca.defnotean.pastelpetal.item.VisitRequests.entries(d);
        if(out==null && pending.isEmpty() && visits==0)d.note("flower","All caught up","No invitations waiting");
        d.button("note","Refresh","Check for invitations",() -> {});
    }
}
