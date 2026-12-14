package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.gameplay.CozyProfile;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** One server-thread session per reader. The only accepted click is a listed action from the last sent page. */
public final class Desk {
    @FunctionalInterface public interface Page { void draw(Desk d); }
    /** A waiting page is valid only while its own outgoing invitation is still active. */
    public record Waiting(Page content,java.util.function.BooleanSupplier pending,Page expired) implements Page {
        @Override public void draw(Desk d){content.draw(d);}
    }
    private static final Map<UUID, Desk> OPEN = new HashMap<>();
    private static final Map<UUID, Throttle> RATE = new HashMap<>();
    private static int serial;
    private static final int EXPIRY = 20 * 300;

    private static final class Throttle {
        int tick, used;
        boolean allow(int now) {
            if (now - tick >= 20 || now < tick) { tick = now; used = 0; }
            return ++used <= 16;
        }
    }

    private final ServerPlayer reader;
    private record Bookmark(Page page,int row,String prompt,String draft) {}
    private final Deque<Bookmark> stack = new ArrayDeque<>();
    private Bookmark restore;
    private int choice=-1;
    private final List<Runnable> actions = new ArrayList<>();
    private Page current;
    private Spread view;
    private int last;
    private int audition=-1;
    private String input = "", notice = "";
    private boolean done, samePage;

    private Desk(ServerPlayer reader, Page first) {
        this.reader = reader;
        current = first;
        last = server().getTickCount();
    }

    static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            OPEN.remove(id);
            RATE.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { OPEN.clear(); RATE.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if(!OPEN.isEmpty() && server.getTickCount()%20==0)for(var d:List.copyOf(OPEN.values())){
                if(d.current instanceof Waiting page && !page.pending.getAsBoolean())d.answer(page,page.expired);
            }
            if (server.getTickCount() % 200 == 0) {
                OPEN.values().removeIf(d -> server.getTickCount() - d.last > EXPIRY || d.reader.isRemoved());
            }
        });
    }

    public static void open(ServerPlayer p, Page page) {
        Desk prior=OPEN.get(p.getUUID());
        int replyTo=prior!=null && prior.reader==p && prior.choice>=0 ? prior.view.id : 0;
        open(p,page,replyTo);
    }

    private static void open(ServerPlayer p, Page page, int replyTo) {
        if (!p.isAlive() || p.isSpectator() || p.isRemoved()) return;
        if (!ServerPlayNetworking.canSend(p, JournalPackets.Pages.TYPE)) {
            p.sendSystemMessage(Component.literal("The Cozy Journal needs the matching PastelPetal client."));
            return;
        }
        Desk d = new Desk(p, page);
        OPEN.put(p.getUUID(), d);
        d.send(replyTo);
    }

    static void dismiss(ServerPlayer p) { OPEN.remove(p.getUUID()); }

    static void select(ServerPlayer p, JournalPackets.Pick packet) {
        int now = p.level().getServer().getTickCount();
        if (!p.isAlive() || p.isSpectator() || p.isRemoved()) return;
        Desk d = OPEN.get(p.getUUID());
        if (packet.action() == Spread.CLOSE) {
            if (d != null && d.reader==p && packet.spread()!=0
                    && (d.view.id==packet.spread() || d.view.replyTo==packet.spread())) dismiss(p);
            return;
        }
        if (!RATE.computeIfAbsent(p.getUUID(), id -> new Throttle()).allow(now)) return;
        if (p.containerMenu != p.inventoryMenu) return;
        if(packet.action()==Spread.MIXING_ACTIVE){
            if(d!=null && d.reader==p && d.view.id==packet.spread() && d.view.mixer!=null && now-d.last<=EXPIRY)
                d.last=now;
            return;
        }
        if (packet.action() == Spread.HOME && packet.spread() == 0) {
            open(p, Journal::contents);
            return;
        }
        if (d == null || d.reader != p || now - d.last > EXPIRY) {
            if(packet.spread()!=0)open(p, Journal::contents, packet.spread());
            return;
        }
        if (packet.spread() != d.view.id) return;
        d.last = now;
        d.apply(packet.action(), packet.text());
        if (!d.done && OPEN.get(p.getUUID()) == d) d.send();
    }

    private void apply(int which, String text) {
        samePage = true;
        input = clean(text, view.limit);
        choice=which;
        switch (which) {
            case Spread.HOME -> home();
            case Spread.BACK -> back();
            case Spread.REFRESH -> {}
            case Spread.ORIGINS -> { if(view.home)go(ca.defnotean.pastelpetal.petalborn.OriginBook::open); }
            case Spread.TRIPS -> { if(view.home)go(DayTrips::open); }
            case Spread.FIND -> { if(!view.finder)go(Finder::open); }
            default -> {
                if (which >= 0 && which < actions.size() && actions.get(which) != null) actions.get(which).run();
            }
        }
        input = "";
        choice=-1;
    }

    public static String clean(String s, int limit) {
        if (limit <= 0 || s == null) return "";
        StringBuilder result = new StringBuilder();
        s.codePoints().filter(c -> c != 167 && !Character.isISOControl(c)
            && Character.getType(c) != Character.FORMAT && Character.getType(c) != Character.SURROGATE)
            .limit(limit).forEach(result::appendCodePoint);
        return result.toString().strip();
    }

    private void send() { send(view.id); }

    private void send(int replyTo) {
        view = new Spread();
        view.replyTo=replyTo;
        if(serial==-1)serial=0;
        view.id = ++serial;
        actions.clear();
        if(current instanceof Waiting wait && !wait.pending.getAsBoolean())replace(wait.expired);
        current.draw(this);
        if (done) return;
        if(restore!=null && current==restore.page()) {
            view.bookmark=restore.row();
            if(!view.prompt.isEmpty() && view.prompt.equals(restore.prompt()))view.initial=clean(restore.draft(),view.limit);
        }
        restore=null;
        Diary diary = diary();
        view.notice = notice;
        view.audition=audition;
        audition=-1;
        notice = "";
        view.stay = samePage;
        view.petals = profile().petals;
        view.theme = diary.theme;
        view.simple = diary.simple;
        view.contrast = diary.contrast;
        view.silent = diary.silent;
        if(view.frame<0)view.frame=diary.social.frame;
        String data = encode(view);
        ServerPlayNetworking.send(reader, new JournalPackets.Pages(data));
    }

    // Long customized names can repeat on each stamp, trade or album entry.
    // Clip only journal labels. Never mutate the original letter or stack.
    static String fit(String value,int limit) {
        if(value==null)return "";
        if(value.length()<=limit)return value;
        int end=limit-1;
        if(Character.isHighSurrogate(value.charAt(end-1)))--end;
        return value.substring(0,end)+"…";
    }
    static String encode(Spread view) {
        String data=Spread.JSON.toJson(view);
        if(data.length()<=32000)return data;
        for(int cap:new int[]{64,32,16}) {
            view.entries.replaceAll(e->new Spread.Entry(e.icon(),fit(e.label(),cap),fit(e.hint(),cap),e.meter(),e.enabled()));
            data=Spread.JSON.toJson(view);
            if(data.length()<=32000)return data;
        }
        throw new IllegalArgumentException("Unsupported journal content");
    }

    public ServerPlayer player() { return reader; }
    public MinecraftServer server() { return reader.level().getServer(); }
    public CozyProfile profile() { return CozyProfileManager.get(reader); }
    public Diary diary() { return profile().diary; }
    public String input() { return input; }
    public void changed() { CozyProfileManager.markDirty(); }
    public void say(String line) { notice = fit(line,256); }
    public void go(Page next) {
        if (stack.size() >= 16) stack.removeLast();
        stack.push(new Bookmark(current,choice,view.prompt,input));
        replace(next);
    }
    public void replace(Page next) { current = next; samePage = false; }
    /** A response to an invitation may update its waiting page. Never reopen a closed book. */
    public void answer(Page waiting,Page reply) {
        if (!done && (current==waiting || current instanceof Waiting w && w.content==waiting)
                && OPEN.get(reader.getUUID())==this && reader.isAlive()
                && !reader.isRemoved() && reader.containerMenu==reader.inventoryMenu) {
            replace(reply);
            send();
        }
    }
    public void back() {
        if(stack.isEmpty())home();
        else {
            restore=stack.pop();
            replace(restore.page());
        }
    }
    public void home() { root(Journal::contents); }
    public void root(Page page) { stack.clear();restore=null;replace(page); }
    public void giftShortcuts(){view.gifts=actions.size();}
    public void close() {
        done = true;
        dismiss(reader);
        ServerPlayNetworking.send(reader, new JournalPackets.Pages(""));
    }

    public void page(String title, String art, String sub, String body, String heading) {
        view.title = fit(title,128);
        view.art = art;
        view.sub = fit(sub,256);
        view.body = fit(body,1536);
        view.heading = fit(heading,64);
    }
    public void cover() { view.home = true; }
    public void mixer(String code,Map<String,Integer> stock,boolean equipped,int guest,int cards,Runnable review){
        view.mixer=new Spread.Mixer(code,stock,equipped,reader.isCreative(),guest,cards,actions.size());
        view.limit=81;
        button("coffee","Review","See the ingredients",review);
    }
    public int table(Spread.Table table) {
        view.table=table;
        return view.id;
    }
    /** Timed tile changes keep the same action list. Never push a table into another open page. */
    public boolean updateTable(int id,Spread.Table next){
        if(done || reader.isRemoved() || OPEN.get(reader.getUUID())!=this || view.id!=id || view.table==null
                || reader.containerMenu!=reader.inventoryMenu || !reader.isAlive())return false;
        if(view.table.equals(next))return true;
        view.table=next;
        var patch=new Spread();
        patch.replyTo=patch.id=id;
        patch.table=next;
        ServerPlayNetworking.send(reader,new JournalPackets.Pages(encode(patch)));
        return true;
    }
    void finder() { view.finder = true; }
    public void alerts(int count) { view.alerts=count; }
    public void camera() {
        view.camera=actions.size();
        button("camera","Open camera","Private camera and album",()->{});
    }
    void controls(){
        view.controls=actions.size();
        button("settings","Change shortcuts","Open Key Binds",()->{});
    }
    public void quilt() {
        view.quilt=actions.size();
        button("camera","Frame a copy","Pattern only, no names",()->{});
    }
    public void sketch() {
        view.sketch=actions.size();
        button("note","Start drawing","Open a private canvas",()->{});
    }
    public void scrapbook() {
        view.scrapbook=actions.size();
        button("note","My scrapbook","Private pages on this device",()->{});
    }
    public void preview(String data) { view.preview = data; }
    public void reflection(long style) { view.reflection=style; }
    public void grid(List<Spread.Cell> cells,String output) { view.grid=cells; view.preview=output; }
    public void frame(int style) { view.frame=style; }
    public void listen(int key) { audition=key; }
    public void field(String prompt, int length, String initial) {
        view.prompt = prompt;
        view.limit = Math.clamp(length, 1, 180);
        view.initial = initial;
    }
    public void row(String icon, String label, String hint, int meter, Runnable onPress) {
        if (actions.size() >= 120) return;
        view.entries.add(new Spread.Entry(icon,fit(label,128),fit(hint,256),Math.clamp(meter,-1,100),onPress!=null));
        actions.add(onPress);
    }
    public void submitOnEnter(){ view.submit=actions.size(); }
    public void button(String icon, String label, String hint, Runnable action) { row(icon, label, hint, -1, action); }
    public void note(String icon, String label, String hint) { button(icon, label, hint, null); }
    public void link(String icon, String label, String hint, Page page) { button(icon, label, hint, () -> go(page)); }
    public void confirm(String icon, String title, String message, String label, Runnable action) {
        confirm(icon,title,message,label,action,null);
    }
    public void confirm(String icon,String title,String message,String label,Runnable action,Page extra) {
        go(d -> {
            d.page(title, icon, "One more step", message, "Confirm");
            d.button(icon, label, message, () -> { d.back(); action.run(); });
            if(extra!=null)extra.draw(d);
            d.button("home", "Go back", "Leave everything as it is", d::back);
        });
    }
    public boolean order(ItemLike item,int count,int petals) {
        var delivery=new ItemStack(item.asItem(),count);
        if(!Supplies.fits(reader,delivery)) {
            say("Make room in your inventory");
            return false;
        }
        if (petals < 0 || !CozyProfileManager.spendPetals(reader, petals)) {
            say("Need " + petals + " Petals");
            return false;
        }
        give(reader,delivery);
        return true;
    }
    public static String icon(ItemLike item) {
        return "item:" + BuiltInRegistries.ITEM.getKey(item.asItem());
    }
    public static String human(String id) {
        StringBuilder b = new StringBuilder();
        for (String word : id.split("[_ ]")) if (!word.isEmpty()) {
            if (!b.isEmpty()) b.append(" ");
            b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return b.toString();
    }
    public static void give(ServerPlayer p, ItemStack stack) {
        Supplies.deliver(p,stack);
    }
    public void give(ItemLike item, int n) { give(reader, new ItemStack(item.asItem(), n)); }
}
