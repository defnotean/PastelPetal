package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Shared, opt-in play on clear ground or in the journal. Both use the same rules and rewards. */
public final class FestivalGames {
    private FestivalGames(){}
    private static final Map<UUID,Round> ACTIVE=new HashMap<>();
    private static final Set<Round> GAMES=new LinkedHashSet<>();
    public static void register() {
        PlayPiece.register();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(!GAMES.isEmpty())for(var round:List.copyOf(GAMES))round.tick();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h,server)->cancel(h.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{
            for(var round:List.copyOf(GAMES))round.end();
            ACTIVE.clear();GAMES.clear();
        });
    }
    public static boolean playing(ServerPlayer who){return ACTIVE.containsKey(who.getUUID());}
    static Round current(ServerPlayer who){return ACTIVE.get(who.getUUID());}
    public static void cancel(ServerPlayer p) {
        var game=current(p);
        if(game!=null)game.cancel("Festival game ended  ·  Come back any time");
    }
    private static boolean ready(ServerPlayer p,boolean table) {
        return p!=null && p.isAlive() && !p.isSleeping() && !p.isRemoved()
            && (!p.isPassenger() || table && p.getVehicle() instanceof ca.defnotean.pastelpetal.entity.SeatEntity seat && !seat.mobile())
            && !p.isSpectator() && !p.isSwimming() && !Gestures.busy(p);
    }
    static boolean clear(ServerLevel level,BlockPos spot) {
        if(!level.isLoaded(spot) || !level.getWorldBorder().isWithinBounds(spot)
            || !level.getWorldBorder().isWithinBounds(spot.below()) || level.isOutsideBuildHeight(spot.above()))return false;
        var floor=level.getBlockState(spot.below());
        var air=level.getBlockState(spot);
        return floor.isFaceSturdy(level,spot.below(),Direction.UP) && floor.getFluidState().isEmpty()
            && !floor.is(Blocks.CACTUS) && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CAMPFIRE)
            && !floor.is(Blocks.SOUL_CAMPFIRE) && (air.isAir() || air.is(Blocks.SHORT_GRASS)
            || air.is(Blocks.SNOW) || air.is(Blocks.PINK_PETALS)) && level.isEmptyBlock(spot.above());
    }
    static List<BlockPos> layout(ServerPlayer p) {
        ServerLevel world=p.level();
        var origin=p.blockPosition();
        Direction forward=p.getDirection();
        for(int rot=0;rot<4;rot++,forward=forward.getClockWise()) {
            for(int gap:new int[]{2,1}) {
                var points=new ArrayList<BlockPos>(6);
                for(int i=0;i<6;i++) {
                    var spot=origin.relative(forward,gap*(2-i/3)).relative(forward.getClockWise(),(i%3-1)*gap);
                    if(!clear(world,spot))break;
                    points.add(spot);
                }
                if(points.size()==6)return points;
            }
        }
        return List.of();
    }
    public static String start(Festival festival,ServerPlayer host,ServerPlayer guest) {
        return start(festival,host,guest,false);
    }
    static String start(Festival festival,ServerPlayer host,ServerPlayer guest,boolean table) {
        if(!ready(host,table)||playing(host))return table?"Finish your other activity first":"Stand up and finish other activities";
        if(guest!=null && (!ready(guest,table) || playing(guest) || !Social.near(host,guest,6) || !Social.invitable(host,guest)))
            return table?"Meet within six blocks first":"Meet on foot within six blocks";
        var spots=table?List.<BlockPos>of():layout(host);
        if(!table && spots.isEmpty())return "Find a flat, clear space ahead";
        var round=new Round(festival,host,guest,table);
        for(int i=0;i<spots.size();i++) {
            var part=PlayPiece.TYPE.create(host.level(),EntitySpawnReason.TRIGGERED);
            if(part==null){round.end();return "No room to start";}
            part.index=i;part.round=round;
            part.setPos(Vec3.atBottomCenterOf(spots.get(i)));
            part.setFace(round.board.tile(i));
            round.pieces.add(part);
            if(!host.level().addFreshEntity(part)){round.end();return "Could not set up here";}
        }
        GAMES.add(round);
        for(var p:round.people) {
            ACTIVE.put(p.getUUID(),round);
            if(!table)Social.journalTip(p,"Use tiles  ·  Sneak and tap for hints  ·  ","Calendar to leave");
            else if(guest!=null)Social.journalTip(p,"Game ready  ·  ","Calendar to play");
        }
        return null;
    }
    public static final class Round {
        final List<ServerPlayer> people;
        final List<PlayPiece> pieces=new ArrayList<>(6);
        final Board board;
        final FestivalTable table;
        private final Vec3 origin;
        private final ServerLevel world;
        private int nextInput,progressTick,notice=46,step;
        private boolean team;
        boolean closed;
        Round(Festival game,ServerPlayer host,ServerPlayer guest,boolean paper) {
            people=guest==null?List.of(host):List.of(host,guest);
            world=host.level();
            origin=host.position();
            board=new Board(game,new Random(world.getRandom().nextLong()));
            table=paper?new FestivalTable(this):null;
        }
        boolean includes(ServerPlayer p){return !closed && people.contains(p);}
        private boolean valid() {
            for(var p:people)if(!ready(p,table!=null) || p.level()!=world || p.position().distanceToSqr(origin)>16*16 ||
                p.isDeadOrDying())return false;
            return people.size()<2 || Social.invitable(people.getFirst(),people.getLast());
        }
        void tick() {
            if(closed)return;
            int tone=board.tick();
            if(!valid() || board.age()-progressTick>6000) {
                cancel("Festival ended  ·  Play again any time");
                return;
            }
            if(board.age()%10==0) {
                for(var part:pieces)if(part.isRemoved() || !clear(world,part.blockPosition())) {
                    cancel("Game cleared  ·  Find open ground to play");
                    return;
                }
            }
            if(tone>=0)note(tone,board.pitch(tone));
            if(table==null && board.game==Festival.BALL && nextInput<=board.age()) {
                PlayPiece target=pieces.get(board.solution());
                for(var p:people)if(p.position().distanceToSqr(target.position())<.42 && p.onGround() && !p.isShiftKeyDown()) {
                    tap(p,target,false);break;
                }
            }
            if(!closed && board.age()>=notice)prompt();
            if(!closed && (board.age()%3==0||tone>=0))sync();
        }
        private void sync(){
            if(table!=null)table.sync();
            for(var part:pieces)part.setFace(board.tile(part.index));
        }
        void hint() {
            if(closed)return;
            int mark=board.hint();
            if(mark<0)return;
            if(table!=null)table.message("Star on tile "+(mark+1),40);
            sync();
            tell("Look for the star border  ·  "+board.prompt(),47);
        }
        private void prompt(){tell(board.prompt(),38);}
        private void tell(String line,int duration) {
            notice=board.age()+duration;
            if(table==null)people.forEach(p->Social.notify(p,line));
        }
        private void note(int index,int pitch) {
            for(var p:people) {
                var part=table==null?pieces.get(index):null;
                Vec3 source=part==null?p.position():part.position();
                var diary=Social.diary(p);
                float volume=Comfort.Option.MUSIC.strength(diary.comfort);
                if(volume>0)p.connection.send(new ClientboundSoundPacket(PetalSounds.get("ivory"),SoundSource.RECORDS,
                    source.x,source.y+.4,source.z,volume,(float)Math.pow(2,pitch/12.0),world.getRandom().nextLong()));
                if(part!=null && !diary.simple && Comfort.Option.DRIFT.strength(diary.comfort)>0)
                    world.sendParticles(p,ParticleTypes.NOTE,false,false,part.getX(),part.getY()+1.12,part.getZ(),0,pitch/24.0,0,0,1);
            }
        }
        void tap(ServerPlayer p,PlayPiece part,boolean sneak) {
            if(table!=null || closed || board.age()<nextInput || !includes(p) || part.round!=this || part.isRemoved() || !valid()
                || !p.isWithinEntityInteractionRange(part,0) || !p.hasLineOfSight(part) || !clear(world,part.blockPosition()))return;
            if(sneak){hint();return;}
            play(p,part.index);
        }
        void onPaper(ServerPlayer p,int index){
            if(table==null || current(p)!=this || !includes(p) || !valid() || p.containerMenu!=p.inventoryMenu
                || index<0 || index>6 || board.age()<nextInput)return;
            if(index==6)hint();else play(p,index);
        }
        private void play(ServerPlayer p,int index) {
            Board.Result result=board.press(index);
            if(result==Board.Result.WAIT)return;
            progressTick=board.age();
            nextInput=board.age()+(board.game==Festival.BALL?7:3);
            if(table!=null)table.feedback(p,index,result);
            if(result!=Board.Result.WIN || table==null)sync();
            if(result==Board.Result.MISS){
                tell(switch(board.game) {
                    case BLOSSOM -> "Not a pair  ·  Remember the flowers";
                    case LIGHTS -> "Listen again";
                    case WINTER -> "Try again  ·  "+board.prompt();
                    case BERRY -> "Still ripening  ·  Pick a red or golden berry";
                    default -> board.prompt();
                },28);
                return;
            }
            step|=1<<people.indexOf(p);
            if(board.game==Festival.BALL) {
                Gestures.solo(p,board.progress()%2==0?"twirl":"cheer",17);
                note(index,board.pitch(board.progress()%6));
            } else {
                note(index,board.pitch(index));
            }
            if(result==Board.Result.WIN) {
                team=step==3;
                award();
                end();
            } else prompt();
        }
        private void award() {
            var game=board.game;
            if(team)Social.activity(people.getFirst(),people.getLast(),"festival");
            for(var p:people) {
                var diary=Social.diary(p);
                boolean first=diary.collect(game.stamp());
                int petals=first?12:0;
                long today=Social.day(p);
                if(Festival.at(today)==game && today/32>=diary.lastFestivalCycle[game.ordinal()]) {
                    diary.lastFestivalCycle[game.ordinal()]=today/32+1;
                    petals+=6;
                }
                diary.increment("festival_games");
                ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"festival",1);
                if(board.hints()==0 && board.mistakes()==0)diary.collect("perfect:"+game.ordinal());
                if(first) {
                    diary.increment("festivals");
                    diary.remember("Finished "+game.game+(team?" with "+people.get(people.getFirst()==p?1:0).getPlainTextName():"")+".");
                }
                if(petals>0)CozyProfileManager.addPetals(p,petals,"");
                if(table!=null)table.prize(p,petals,first);
                if(!diary.simple && Comfort.Option.DRIFT.strength(diary.comfort)>0)
                    world.sendParticles(p,ParticleTypes.CHERRY_LEAVES,false,false,p.getX(),p.getY()+2,p.getZ(),16,1.4,.5,1.4,.03);
                if(!diary.simple)Gestures.solo(p,board.game==Festival.BALL?"twirl":"cheer",42);
                String prize=first?"  ·  Outfit and recipe unlocked":"";
                Social.notify(p,game.title+prize+(petals>0?"  ·  +"+petals+" Petals":"  ·  Complete!"));
            }
        }
        void cancel(String reason) {
            if(!closed) {
                if(table!=null)table.message(reason,100);
                for(var p:people)if(!p.isRemoved())Social.notify(p,reason);
                end();
            }
        }
        void end() {
            if(closed)return;
            closed=true;
            if(table!=null)table.finish();
            GAMES.remove(this);
            for(var p:people)ACTIVE.remove(p.getUUID(),this);
            for(var piece:pieces)if(!piece.isRemoved())piece.discard();
        }
    }
}
