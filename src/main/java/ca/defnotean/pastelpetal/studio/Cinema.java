package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class Cinema {
    public record Short(String name,String blurb,String track,List<String> captions) {}
    public static final List<Short> FILMS=List.of(
        new Short("The Last Ferry","A paper boat. A fallen star. One last trip home.","tidal_pool",List.of(
            "The last boat left at moonrise.","Then a star missed its stop.",
            "“Hop aboard,” said Pip.","Pip lifted the star up to the wind.",
            "A little higher. Higher still.","That night, the stars drew Pip.")),
        new Short("Cake on the Run","A very small cake with a very important errand.","apple_lane",List.of(
            "Just one last cupcake to box.","“Wait! Where are you going?”",
            "Over the plates. Past the jam.","A little mouse was turning one.",
            "The best cherry in the bakery…","…for the smallest guest.")),
        new Short("Post for Spring","The winter mail has one letter left to deliver.","lavender_sky",List.of(
            "Winter had stayed a little too long.","Fern had one last letter.",
            "“Dear Spring, we miss you.”","The old postbox rustled.",
            "A reply! In pink and green.","“I missed you too.”"))
    );
    public static final int DURATION=480;
    private static final Map<Site,Showing> PLAYS=new HashMap<>();
    private Cinema() {}
    static final class Showing {
        final Site site;
        final FurnitureEntity screen;
        final int film;
        final long start;
        final Map<UUID,Long> viewers=new LinkedHashMap<>();
        final Map<UUID,Long> lastEmote=new HashMap<>();
        Showing(Site site,FurnitureEntity screen,int film,long tick) {
            this.site=site;this.screen=screen;this.film=film;start=tick+40;
        }
        long elapsed(){return screen.getLevel().getGameTime()-start;}
        void add(ServerPlayer p) {
            // Participate in at most one screening at a time.
            leave(p.getUUID());
            viewers.put(p.getUUID(),Math.max(0,elapsed()));
        }
        boolean here(ServerPlayer p) {
            return p!=null && !p.isRemoved() && p.level()==screen.getLevel() && site.available(p)
                && p.level().getBlockEntity(site.pos())==screen;
        }
    }
    public static void register() {
        Workshop.station("movie",Cinema::open);
        ServerLifecycleEvents.SERVER_STOPPING.register(s->PLAYS.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->leave(h.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(s->{
            if(s.getTickCount()%10==0)tick(s);
        });
    }
    private static void leave(UUID who) {
        for(var show:PLAYS.values()) {
            show.viewers.remove(who);
            show.lastEmote.remove(who);
        }
    }
    static void tick(MinecraftServer server) {
        Iterator<Showing> it=PLAYS.values().iterator();
        while(it.hasNext()) {
            var show=it.next();
            var screen=show.screen;
            if(screen.isRemoved() || screen.getLevel()==null || !screen.getLevel().isLoaded(show.site.pos())
                    || screen.getLevel().getBlockEntity(show.site.pos())!=screen || screen.started()!=show.start) {
                it.remove();continue;
            }
            show.viewers.keySet().removeIf(id->!show.here(server.getPlayerList().getPlayer(id)));
            if(show.elapsed()>=DURATION) {
                finish(server,show);
                it.remove();
            }
        }
    }
    static void finish(MinecraftServer server,Showing show) {
        var group=new ArrayList<ServerPlayer>();
        for(var e:show.viewers.entrySet()) {
            var p=server.getPlayerList().getPlayer(e.getKey());
            if(!show.here(p) || e.getValue()>DURATION/2)continue;
            var diary=Social.diary(p);
            boolean first=diary.collect("film:"+show.film);
            if(first) {
                diary.remember("Saw “"+FILMS.get(show.film).name+"” at the cinema.");
                diary.collect("tune:"+show.film);
                diary.increment("premieres");
                if(!diary.social.quiet)Social.notify(p,"New music box tune  ·  "+Desk.human(FILMS.get(show.film).track));
            }
            for(var other:group)Social.activity(p,other,"movie");
            group.add(p);
        }
    }
    static Showing start(Site site,int choice,ServerPlayer p,ServerPlayer guest) {
        if(!site.piece().kind().equals("movie") || choice<0 || choice>=FILMS.size()
            || !site.available(p) || !p.mayBuild() || (guest!=null && (!site.available(guest) || !Social.invitable(p,guest)))
            || !(p.level().getBlockEntity(site.pos()) instanceof FurnitureEntity console))return null;
        Showing old=PLAYS.get(site);
        if(old!=null && old.screen==console && old.elapsed()<DURATION)return null;
        if(old!=null && old.screen==console)finish(p.level().getServer(),old);
        var showing=new Showing(site,console,choice,p.level().getGameTime());
        PLAYS.put(site,showing);
        showing.add(p);
        if(guest!=null)showing.add(guest);
        console.play(choice,showing.start);
        return showing;
    }
    private static boolean available(Showing show,ServerPlayer p) {
        return show!=null && PLAYS.get(show.site)==show && show.here(p) && show.elapsed()<DURATION;
    }
    public static void open(Desk d,Site site) {
        var show=PLAYS.get(site);
        String film=available(show,d.player())?FILMS.get(show.film).name:"Pick a short";
        d.page("Movie night",Desk.icon(site.piece().item()),film,
            "Stay near the screen until the credits to collect the score for your music box.","At the cinema");
        if(available(show,d.player()))d.button("star","Join the show",film,()->{
            if(!available(show,d.player())){d.say("The show has ended");return;}
            show.add(d.player());
            d.go(a->watch(a,show));
        });
        for(int i=0;i<FILMS.size();i++) {
            int id=i;
            var shortFilm=FILMS.get(i);
            d.link(d.diary().discoveries.contains("film:"+id)?"star":"camera",shortFilm.name,
                "24 seconds  ·  "+Desk.human(shortFilm.track),a->lobby(a,site,id));
        }
    }
    private static void lobby(Desk d,Site site,int id) {
        var film=FILMS.get(id);
        d.page(film.name,"still",Desk.human(film.track),film.blurb,"Movie night");
        d.preview(Integer.toString(id));
        d.button("camera","Press play","Others can join at the screen",()->{
            if(!site.check(d))return;
            var show=start(site,id,d.player(),null);
            if(show==null){d.say("Check permissions or wait for credits");return;}
            d.go(a->watch(a,show));
        });
        d.link("friends","Invite someone","Starts when they accept",a->{
            a.page(film.name,"still","Within six blocks","Choose someone by the console. You can both watch in your journal or in the room.","Invitations");
            a.preview(Integer.toString(id));
            boolean empty=true;
            for(var guest:a.player().level().players()) {
                if(!site.available(guest) || !Social.invitable(a.player(),guest))continue;
                empty=false;
                UUID key=guest.getUUID();
                a.button("friends",guest.getPlainTextName(),"Ask to watch together",()->invite(a,site,id,key));
            }
            if(empty)a.note("flower","No guests nearby","Meet up at the console");
            a.button("note","Refresh","Look for other players",()->{});
        });
        d.link("note","Music box","How to play this song",a->Catalogue.detail(a,Workshop.get("music_box")));
    }
    private static void invite(Desk d,Site site,int id,UUID guest) {
        var to=d.server().getPlayerList().getPlayer(guest);
        if(to==null || !site.available(to) || !site.available(d.player())){d.say("Meet by the console");return;}
        String film=FILMS.get(id).name;
        Desk.Page waiting=w->{
            w.page(film,"still","Tickets for two","Stay here to watch when they accept, or close the book to watch in the room.","Invitation");
            w.preview(Integer.toString(id));
            w.link("friends","Invitations","Check or cancel",Invitations::list);
            w.button("house","Watch in the room","Close journal",w::close);
        };
        String result=Invitations.send(d.player(),to,"Movie night","Watch “"+film+"” together? Stay by the console for 24 seconds.",(host,friend)->{
            var show=start(site,id,host,friend);
            if(show==null)return "Meet by an idle console";
            Desk.open(friend,a->watch(a,show));
            d.answer(waiting,a->watch(a,show));
            return null;
        });
        if(result!=null)d.say(result);else d.replace(Invitations.watch(d,waiting,a->open(a,site)));
    }
    private static void watch(Desk d,Showing show) {
        var film=FILMS.get(show.film);
        if(!available(show,d.player())) {
            d.page(film.name,"still","End credits","Find the soundtrack in your music box after a full screening.","Movie night");
            d.preview(Integer.toString(show.film));
            if(show.here(d.player()))d.link("camera","More films","Choose another short",a->open(a,show.site));
            return;
        }
        d.page(film.name,"movie","", "", "Movie night");
        d.preview(show.film+"/"+show.start);
        d.button("camera","Bigger picture","Watch with subtitles",()->{});
        d.button("house","Watch in the room","Close journal",d::close);
        d.button("friends","Send hearts","Cheer by the console",()->{
            if(!available(show,d.player()))return;
            UUID who=d.player().getUUID();
            long time=show.elapsed();
            if(show.viewers.containsKey(who) && time-show.lastEmote.getOrDefault(who,-200L)>=40) {
                show.lastEmote.put(who,time);
                var at=show.site.pos();
                WorldEffects.particles(d.player().level(), ParticleTypes.HEART,at.getX()+.5,at.getY()+1.31,at.getZ()+.5,4,.32,.15,.3,0);
                d.say("Hearts for the cast!");
            }
        });
        d.link("note","Programme","Choose a film after the credits",a->open(a,show.site));
    }
}
