package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.social.Social;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** One short-lived invitation per visitor. The bracelet stores no permissions. */
public final class VisitRequests {
    private record Request(UUID host, int expires, boolean accepted) {}
    private static final Map<UUID, Request> requests = new HashMap<>();
    private static final Map<UUID, Integer> cooldowns = new HashMap<>();
    private static final int LIFETIME = 1200;
    private static final int INBOX_LIMIT=10;

    private VisitRequests() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {requests.clear();cooldowns.clear();});
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clear(handler.getPlayer().getUUID()));
    }

    static void clear(UUID id) {
        requests.remove(id);
        cooldowns.remove(id);
        requests.values().removeIf(r -> r.host.equals(id));
    }

    static boolean matches(UUID visitor, UUID host, int tick, boolean accepted) {
        Request r = requests.get(visitor);
        return r != null && r.host.equals(host) && r.accepted == accepted && r.expires - tick > 0;
    }

    static boolean request(UUID visitor, UUID host, int tick) {
        Request old = requests.get(visitor);
        if (visitor.equals(host) || (old != null && old.expires - tick > 0)) return false;
        requests.put(visitor, new Request(host, tick + LIFETIME, false));
        return true;
    }

    static boolean respond(UUID visitor, UUID host, int tick, boolean accept) {
        if (!matches(visitor, host, tick, false) && (accept || !matches(visitor, host, tick, true))) return false;
        if (accept) requests.put(visitor, new Request(host, tick + LIFETIME, true));
        else requests.remove(visitor);
        return true;
    }

    public static int reply(ServerPlayer host, ServerPlayer visitor, boolean accept) {
        if(accept && !ca.defnotean.pastelpetal.social.Social.permitsVisit(visitor,host))return 0;
        if (!respond(visitor.getUUID(), host.getUUID(), host.level().getServer().getTickCount(), accept)) {
            host.sendSystemMessage(Component.literal("No matching visit request. It may have expired."));
            return 0;
        }
        if(!accept)cooldowns.put(visitor.getUUID(),host.level().getServer().getTickCount()+400);
        host.sendSystemMessage(Component.literal(accept
            ? "♡ One visit approved. Cancel with /cozy decline " + visitor.getPlainTextName()
            : "Visit canceled."));
        if(!Social.book(visitor).quiet)visitor.sendSystemMessage(Component.literal(host.getPlainTextName() + (accept
            ? " approved one visit. Use your bracelet again within 60 seconds."
            : " canceled the visit.")));
        return 1;
    }

    public static void privacyChanged(ServerPlayer host) {
        requests.entrySet().removeIf(e->e.getValue().host.equals(host.getUUID()) &&
            !Social.permitsVisit(host.level().getServer().getPlayerList().getPlayer(e.getKey()),host));
    }
    private static int count(ServerPlayer host,boolean all) {
        int now=host.level().getServer().getTickCount();
        return (int)requests.values().stream().filter(r->r.host.equals(host.getUUID()) && r.expires-now>0
            && (all || !r.accepted)).count();
    }
    public static int pending(ServerPlayer host){return count(host,false);}

    static boolean approved(ServerPlayer visitor, ServerPlayer host) {
        if(!ca.defnotean.pastelpetal.social.Social.permitsVisit(visitor,host)) {
            visitor.sendOverlayMessage(Component.literal("This player is not taking visits."));
            return false;
        }
        UUID from = visitor.getUUID(), to = host.getUUID();
        int tick = host.level().getServer().getTickCount();
        if (matches(from, to, tick, true)) return true;
        if(cooldowns.getOrDefault(from,tick)-tick>0) {
            visitor.sendOverlayMessage(Component.literal("Wait a little before another visit request."));
            return false;
        }
        if(count(host,true)>=INBOX_LIMIT) {
            visitor.sendOverlayMessage(Component.literal("Their visit list is full. Please try later."));
            return false;
        }
        if (request(from, to, tick)) {
            cooldowns.put(from,tick+100);
            String name = visitor.getPlainTextName();
            if(!Social.book(host).quiet)host.sendSystemMessage(Component.literal("♡ " + name
                + " would like to visit. Reply in Friends → Invitations within one minute.").withColor(0xFFB7D5));
            visitor.sendSystemMessage(Component.literal("Visit requested. Wait for approval, then use the bracelet again."));
        } else {
            visitor.sendOverlayMessage(Component.literal("You already have a visit pending. Requests expire after 60 seconds."));
        }
        return false;
    }

    public static void cancel(ServerPlayer p,String other) {
        requests.entrySet().removeIf(e -> (e.getKey().equals(p.getUUID()) && e.getValue().host.toString().equals(other))
            || (e.getKey().toString().equals(other) && e.getValue().host.equals(p.getUUID())));
    }
    public static int entries(ca.defnotean.pastelpetal.journal.Desk d) {
        int n=0;
        UUID host=d.player().getUUID();
        int tick=d.server().getTickCount();
        var sent=requests.get(host);
        if(sent!=null && sent.expires-tick>0) {
            n++;
            var target=d.server().getPlayerList().getPlayer(sent.host);
            String name=target==null?"":target.getPlainTextName();
            d.button("house","Withdraw my visit",name+(sent.accepted?"  ·  Approved":"  ·  Pending"),()->{
                if(requests.remove(host,sent))d.say("Visit canceled");
            });
        }
        for(var entry:requests.entrySet()) {
            var request=entry.getValue();
            if(!request.host.equals(host) || request.expires-tick<=0)continue;
            var from=d.server().getPlayerList().getPlayer(entry.getKey());
            if(from==null)continue;
            n++;
            d.link("house",from.getPlainTextName(),request.accepted?"One visit approved":"Visit request",page -> {
                page.page("Visit","house",from.getPlainTextName(),"Let this visitor teleport to safe ground near you once, within one minute.", "Your choice");
                if(!request.accepted)page.button("star","Approve","One visit",()-> {
                    if(requests.get(from.getUUID())==request)reply(page.player(),from,true);
                    page.back();
                });
                page.button("home","Cancel visit","Remove this invitation",()-> {
                    if(requests.get(from.getUUID())==request)reply(page.player(),from,false);
                    page.back();
                });
            });
        }
        return n;
    }
    static void consume(UUID visitor) {
        requests.remove(visitor);
    }
}
