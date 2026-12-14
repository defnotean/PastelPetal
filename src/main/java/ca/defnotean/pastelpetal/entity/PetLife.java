package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.journal.Desk;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A companion's daily rhythm. No hunger timers or penalties for being away. */
public final class PetLife {
    public static final int NORMAL=0, NAP=1, PLAY=2, PETTED=3, STRETCH=4, PERCH=5, SCRATCH=6, SNIFF=7, TWIG=8;
    public static final List<String> ACCESSORIES=List.of("Natural","Rose collar","Mint collar","Moon collar","Satin bow",
        "Sky bow","Lavender cape","Honey jacket","Berry scarf","Raincoat");
    public enum Trait {
        SHY("Shy","Likes quiet corners away from crowds."),
        CLINGY("Clingy","Loves staying near you and greeting you."),
        MISCHIEF("Mischievous","Often starts games with other pets."),
        SLEEPY("Sleepy","Even a sunny afternoon is nap time."),
        SCOUT("Adventurous","Explores farther and brings extra gifts.");
        public final String title, hint;
        Trait(String title,String hint) { this.title=title; this.hint=hint; }
    }
    public static final List<String> COATS=List.of("Classic","Freckled","Striped","Heart patch","Moonlit","Stardust");
    private final AbstractPastelPetEntity pet;
    private int poseTime, attention;
    private long lastTreasure=-1, lastFetch=-1;
    private int fetchTime, lastSeen;
    private boolean fetching;
    private long retryFetch;

    PetLife(AbstractPastelPetEntity pet) { this.pet=pet; }
    public static Trait trait(UUID id) { return Trait.values()[Math.floorMod(id.hashCode(),5)]; }
    public static int coat(UUID id) {
        int value=Math.floorMod(id.getMostSignificantBits() ^ (id.getLeastSignificantBits()>>>11), 100);
        return value < 40 ? 0 : value < 65 ? 1 : value < 84 ? 2 : value < 96 ? 3 : value < 99 ? 4 : 5;
    }
    public Trait trait() { return trait(pet.getUUID()); }
    public int coat() { return coat(pet.getUUID()); }
    void save(ValueOutput out) {
        out.putLong("LastPetTreasure",lastTreasure);
        out.putLong("LastPetFetch",lastFetch);
    }
    void load(ValueInput in) {
        lastTreasure=in.getLongOr("LastPetTreasure",-1);
        lastFetch=in.getLongOr("LastPetFetch",-1);
    }
    void pose(int kind,int ticks) {
        pet.activity(kind);
        poseTime=ticks;
    }
    void pauseForCarry(){
        fetching=false;
        attention=0;
        pose(NORMAL,0);
    }
    /** A brief chance to take a picture, choose an accessory or give a nickname. */
    void listen(int ticks){
        if(fetching || pet.isOrderedToSit() || pet.isPassenger() || pet.activity()==NAP || PetCarry.isHeld(pet))return;
        attention=Math.max(ticks,attention);
        pet.getNavigation().stop();
    }
    private ServerPlayer listeningTo(){
        if(attention<=0 || fetching || pet.isOrderedToSit() || pet.isPassenger() || pet.isLeashed()
                || pet.isInWater() || pet.isInLava() || pet.isOnFire() || pet.isFreezing() || pet.hurtTime>0
                || pet.activity()==NAP || PetCarry.isHeld(pet))return null;
        if(!(pet.getOwner() instanceof ServerPlayer p) || !p.isAlive() || p.isSleeping() || p.isSpectator()
                || p.level()!=pet.level() || pet.distanceToSqr(p)>=36)return null;
        return p;
    }
    static final class Listen extends Goal {
        private final AbstractPastelPetEntity pet;
        Listen(AbstractPastelPetEntity pet){
            this.pet=pet;
            setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
        }
        @Override public boolean canUse(){return pet.life.listeningTo()!=null;}
        @Override public void start(){pet.getNavigation().stop();}
        @Override public void tick(){
            var owner=pet.life.listeningTo();
            if(owner!=null)pet.getLookControl().setLookAt(owner,28f,28f);
        }
    }
    private void hearts(int count) {
        if(pet.level() instanceof ServerLevel level)
            WorldEffects.particles(level, ParticleTypes.HEART,pet.getX(),pet.getY()+pet.getBbHeight(),pet.getZ(),count,.22,.08,.22,.01);
    }
    void tick() {
        if(fetching && (!canMoveForFetch() || pet.tickCount-fetchTime>=200)){
            if(pet.tickCount-fetchTime>=200 && pet.getOwner() instanceof ServerPlayer owner)
                owner.sendOverlayMessage(Component.literal("The path is blocked. Try fetch again in a clearing."));
            endFetch();
        }
        if(attention>0){
            if(listeningTo()==null)attention=0;
            else attention--;
        }
        if (poseTime>0 && --poseTime==0) {
            if(pet.activity()==NAP) pose(STRETCH,36);
            else pet.activity(NORMAL);
        }
        if(pet.activity()==NAP && pet.tickCount%60==0)
            WorldEffects.particles(((ServerLevel)pet.level()), ParticleTypes.CLOUD,pet.getX(),pet.getY()+.47,pet.getZ(),1,.04,.025,.04,.006);
        if (pet.tickCount%20!=1) return;
        if (!(pet.getOwner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.level()!=pet.level()) return;
        if (pet.tickCount%100==1) PetJournal.track(pet,owner,false);
        if(pet.distanceToSqr(owner)<24) {
            if(lastSeen==0 || pet.tickCount-lastSeen>=1200) {
                hearts(trait()==Trait.CLINGY?5:2);
                if(!fetching && !pet.isOrderedToSit() && !pet.isPassenger()) {
                    pose(PLAY,22);
                    pet.getLookControl().setLookAt(owner);
                    if(pet.onGround())pet.getJumpControl().jump();
                }
                long now=pet.level().getGameTime();
                if(lastTreasure<0) lastTreasure=now;
                var card=PetJournal.track(pet,owner,false);
                if (card!=null && (now-card.lastGreeting)>12000) {
                    owner.sendOverlayMessage(Component.literal(pet.getName().getString()+" is happy to see you!"));
                    card.lastGreeting=now;
                    ca.defnotean.pastelpetal.gameplay.CozyProfileManager.markDirty();
                }
            }
            lastSeen=pet.tickCount;
            long now=pet.level().getGameTime();
            if (pet.getBondLevel()>=2 && now-lastTreasure>=(trait()==Trait.SCOUT ? 18000 : 30000)
                    && pet.onGround() && pet.activity()==NORMAL) {
                lastTreasure=now;
                present(owner,true);
            }
        }
    }
    private void present(ServerPlayer owner,boolean surprise) {
        var item= surprise ? switch (pet.getRandom().nextInt(6)) {
            case 0 -> Items.AMETHYST_SHARD;
            case 1 -> Items.PINK_PETALS;
            case 2 -> Items.HONEYCOMB;
            case 3 -> Items.FEATHER;
            case 4 -> Items.GLOW_BERRIES;
            default -> ca.defnotean.pastelpetal.item.ModItems.STAR_COOKIE;
        } : Items.STICK;
        var stack=new ItemStack(item);
        String reward=Labels.item(stack);
        Desk.give(owner,stack);
        owner.sendSystemMessage(Component.literal("♡ "+pet.getName().getString()+" brought you "+reward+"!").withColor(0xffb7d5));
        hearts(4);
        if (surprise) PetJournal.memory(pet,owner,"Found "+reward+" for me");
    }

    public void fetch(ServerPlayer owner) {
        if (!(pet instanceof CorgiPupEntity) || !pet.isOwnedBy(owner) || owner.isSpectator()
                || !owner.isAlive() || !pet.isAlive() || pet.isPassenger() || PetCarry.isHeld(pet)) return;
        long now=pet.level().getGameTime();
        if (fetching || now<retryFetch || (lastFetch>=0 && now-lastFetch<600)) {
            owner.sendOverlayMessage(Component.literal("Give your pup a moment to catch its breath."));
            return;
        }
        if (pet.isLeashed() || pet.isInWater() || pet.isInLava() || pet.isOnFire()
                || owner.level()!=pet.level() || pet.distanceToSqr(owner)>36 || !pet.hasLineOfSight(owner)) {
            owner.sendOverlayMessage(Component.literal("Stand near your pup on dry land and take off the lead to play."));
            return;
        }
        pet.setOrderedToSit(false);
        pet.setInSittingPose(false);
        attention=0;
        fetching=true;
        fetchTime=pet.tickCount;
        retryFetch=now+20;
        pose(PLAY,40);
    }

    /** Give the throw its own movement goal. A new pup may have no path until its feet touch down. */
    static final class Fetch extends Goal {
        private final AbstractPastelPetEntity pet;
        private Vec3 retrieveAt;
        private int pickup, delivery, repath;
        Fetch(AbstractPastelPetEntity pet) {
            this.pet=pet;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }
        @Override public boolean canUse() {
            return pet.life.fetching && pet.life.canMoveForFetch();
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() {
            retrieveAt=null;
            pickup=delivery=repath=-1;
            pet.getNavigation().stop();
        }
        // Try the direction the player is facing first. Work inward and to either side
        // on a small lawn. A blocked attempt never spends the successful game's cooldown.
        private Vec3 sendOut(ServerPlayer owner) {
            var nav=pet.getNavigation();
            int paths=0;
            for(int turn:new int[]{0,1,-1,2,-2,3,-3,4}){
                double yaw=Math.toRadians(owner.getYRot()+45*turn);
                for(int length=5;length>=3;length--){
                    int dx=(int)Math.round(-Math.sin(yaw)*length), dz=(int)Math.round(Math.cos(yaw)*length);
                    for(int dy:new int[]{0,1,-1}){
                        var feet=owner.blockPosition().offset(dx,dy,dz);
                        Vec3 point=Vec3.atBottomCenterOf(feet);
                        if (pet.distanceToSqr(point)<6.25 || point.distanceToSqr(owner.position())<6.25
                                || !SafeLanding.canStand(owner.level(),feet)) continue;
                        var path=nav.createPath(feet,0);
                        if (path!=null && path.canReach() && nav.moveTo(path,1.04)) return point;
                        if (++paths>=5) return null;
                    }
                }
            }
            return null;
        }
        private void markSpot(ServerPlayer owner){
            WorldEffects.particles(owner.level(),ParticleTypes.CHERRY_LEAVES,retrieveAt.x,retrieveAt.y+.7,
                retrieveAt.z,4,.15,.04,.15,.02);
        }
        @Override public void tick() {
            // Mob AI can tick an every-tick goal once more before checking its continuation.
            if (!canUse()) return;
            if (!(pet.getOwner() instanceof ServerPlayer owner)) return;
            var life=pet.life;
            int now=pet.tickCount;
            if (retrieveAt==null) {
                if (!pet.onGround()) return;
                retrieveAt=sendOut(owner);
                if (retrieveAt==null) {
                    life.endFetch();
                    owner.sendOverlayMessage(Component.literal("Try facing an open patch of grass or a clear path."));
                    return;
                }
                owner.sendOverlayMessage(Component.literal("Fetch, "+Labels.pet(pet)+"!"));
                markSpot(owner);
                repath=now+12;
            }
            if (pickup<0) {
                pet.getLookControl().setLookAt(retrieveAt.x,retrieveAt.y+.2,retrieveAt.z);
                if (pet.distanceToSqr(retrieveAt)<1 && SafeLanding.canStand(owner.level(),BlockPos.containing(retrieveAt))) {
                    pickup=now;
                    pet.getNavigation().stop();
                    life.pose(SNIFF,10);
                    markSpot(owner);
                } else if (now>=repath && pet.getNavigation().isDone()) {
                    repath=now+16;
                    pet.getNavigation().moveTo(retrieveAt.x,retrieveAt.y,retrieveAt.z,1.04);
                }
                return;
            }
            if (now-pickup<10) return;
            if (pet.activity()!=TWIG) life.pose(TWIG,220);
            pet.getLookControl().setLookAt(owner,30,30);
            if (pet.distanceToSqr(owner)>3.24 || !pet.hasLineOfSight(owner)) {
                delivery=-1;
                if (now>=repath) {
                    repath=now+8;
                    pet.getNavigation().moveTo(owner,1.08);
                }
                return;
            }
            pet.getNavigation().stop();
            if (delivery<0) delivery=now;
            if (now-delivery<18) return;
            life.endFetch();
            life.lastFetch=pet.level().getGameTime();
            life.pose(PLAY,30);
            life.present(owner,pet.getRandom().nextInt(5)==0);
            PetJournal.milestone(pet,owner,"fetches","games of fetch");
            pet.addBondExp(owner,3);
        }
        @Override public void stop(){
            pet.getNavigation().stop();
            if(pet.life.fetching)pet.life.endFetch();
        }
    }

    private boolean canMoveForFetch(){
        return pet.isAlive() && !pet.isOrderedToSit() && !pet.isPassenger() && !PetCarry.isHeld(pet)
            && !pet.isLeashed() && !pet.isInWater() && !pet.isInLava() && !pet.isOnFire()
            && pet.getOwner() instanceof ServerPlayer p && p.level()==pet.level() && p.isAlive()
            && !p.isSpectator() && !p.isSleeping() && pet.distanceToSqr(p)<144;
    }
    private void endFetch(){
        fetching=false;
        pose(NORMAL,0);
    }

    private static String id(Block b) {
        var key=BuiltInRegistries.BLOCK.getKey(b);
        return "pastelpetal".equals(key.getNamespace()) ? key.getPath() : "";
    }

    /** Only scans nearby loaded blocks on a staggered timer. Follow, float and stay take priority. */
    static final class Routine extends Goal {
        private final AbstractPastelPetEntity pet;
        private int next, finish, action;
        private Vec3 target;
        private AbstractPastelPetEntity friend;
        private BlockPos furniture;
        private boolean arrived;
        Routine(AbstractPastelPetEntity pet) {
            this.pet=pet;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }
        @Override public boolean canUse() {
            if (!pet.isTame() || pet.isOrderedToSit() || pet.isPassenger() || pet.isInWater() || pet.isLeashed()) return false;
            var life=pet.life;
            if(!(pet.getOwner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.level()!=pet.level()) return false;
            if(life.fetching || pet.tickCount<next) return false;
            next=pet.tickCount+100+pet.getRandom().nextInt(100);
            friend=null;
            furniture=null;
            target=null;
            arrived=false;
            finish=pet.tickCount+200;
            if (life.poseTime>0 || pet.distanceToSqr(owner)>100) return false;
            if (owner.isSleeping() && owner.getSleepingPos().isPresent()) {
                var spot=ca.defnotean.pastelpetal.item.SafeLanding.find(owner.level(),owner.getSleepingPos().get(),false);
                if(spot!=null){ target=spot; action=NAP; return true; }
            }
            if (life.trait()==Trait.CLINGY && pet.distanceToSqr(owner)>6) {
                target=owner.position();action=PETTED;return true;
            }
            boolean sleepy=pet.level().isDarkOutside() || life.trait()==Trait.SLEEPY;
            if (findPlace(sleepy)) return true;
            if (sleepy && pet.onGround() && pet.getRandom().nextInt(3)!=0) {
                target=pet.position();action=NAP;return true;
            }
            if (life.trait()==Trait.SHY) {
                var guest=pet.level().getNearestPlayer(pet,4);
                if(guest!=null && guest!=owner) {
                    target=owner.position(); action=PERCH;return true;
                }
            } else if(life.trait()==Trait.MISCHIEF || pet.getRandom().nextInt(4)==0) {
                for(var other:pet.level().getEntitiesOfClass(AbstractPastelPetEntity.class,pet.getBoundingBox().inflate(5))) {
                    if(other!=pet && other.isTame() && !other.isPassenger() && !PetCarry.isHeld(other) && !other.isOrderedToSit()
                        && other.activity()==NORMAL && pet.hasLineOfSight(other)) {
                        friend=other; target=other.position();action=PLAY;return true;
                    }
                }
            }
            if(life.trait()==Trait.SCOUT) {
                target=net.minecraft.world.entity.ai.util.LandRandomPos.getPos(pet,7,2);
                action=PLAY;return target!=null;
            }
            return false;
        }
        private boolean findPlace(boolean sleepy) {
            var level=pet.level();
            boolean cat=pet instanceof SakuraKittyEntity;
            int best=0;
            BlockPos origin=pet.blockPosition();
            for (var pos : BlockPos.betweenClosed(origin.offset(-4,-2,-4),origin.offset(4,2,4))) {
                if(!level.isLoaded(pos))continue;
                var state=level.getBlockState(pos);
                if(state.isAir())continue;
                String id=id(state.getBlock());
                int choice=0, score=0;
                if(id.equals("pet_bed") && sleepy) {choice=NAP;score=10;}
                else if(id.equals("pet_bowl") && state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) {
                    choice=PETTED;score=pet.getHealth()<pet.getMaxHealth()?15:5;
                }
                else if(id.equals("scratch_post") && cat) {choice=SCRATCH;score=6;}
                else if(id.equals("yarn_mouse") || id.equals("squeaky_ball")){choice=PLAY;score=4;}
                else if(cat && (id.equals("writing_desk") || id.equals("gaming_desk") || id.equals("window_seat")
                        || state.is(Blocks.GLASS_PANE) || state.is(Blocks.GLASS))) {
                    choice=PERCH;score=4;
                }
                if (score<=best) continue;
                Vec3 to=Vec3.atBottomCenterOf(pos.above());
                if (choice==PLAY || choice==SCRATCH || choice==PETTED || state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) {
                    to=ca.defnotean.pastelpetal.item.SafeLanding.find((ServerLevel)level,pos,false);
                } else if (!level.getBlockState(pos.above()).isAir()) continue;
                if(to==null)continue;
                best=score; action=choice; target=to; furniture=pos.immutable();
            }
            return best>0;
        }
        @Override public boolean canContinueToUse() {
            return !pet.life.fetching && pet.isAlive() && !pet.isOrderedToSit() && !pet.isPassenger() && !pet.isInWater()
                && pet.tickCount<finish && (!arrived || pet.activity()==action)
                && pet.getOwner() instanceof ServerPlayer owner && pet.distanceToSqr(owner)<144;
        }
        @Override public void start() {
            if(target!=null) pet.getNavigation().moveTo(target.x,target.y,target.z,1.05);
        }
        @Override public void tick() {
            if(!(pet.getOwner() instanceof ServerPlayer owner))return;
            if(arrived) {
                if(action==NAP && owner.isSleeping() && pet.distanceToSqr(owner)>9)finish=0;
                if(action==SCRATCH && pet.tickCount%12<2) pet.getJumpControl().jump();
                return;
            }
            if(pet.distanceToSqr(target)>(friend==null ? 1.35:3.0)) return;
            pet.getNavigation().stop();
            arrived=true;
            int duration=action==NAP ? 380 : action==PERCH ? 170 : 55;
            finish=pet.tickCount+duration;
            pet.life.pose(action,duration);
            if (friend!=null && friend.distanceToSqr(pet)<6 && friend.isAlive()) {
                friend.life.pose(PLAY,50);
                friend.getJumpControl().jump();
                pet.life.hearts(2);
            }
            if(action==PLAY)pet.getJumpControl().jump();
            if(furniture!=null && action==PETTED) {
                var state=pet.level().getBlockState(furniture);
                if(id(state.getBlock()).equals("pet_bowl") && state.getValue(BlockStateProperties.OPEN)) {
                    pet.level().setBlock(furniture,state.setValue(BlockStateProperties.OPEN,false),Block.UPDATE_ALL);
                    pet.heal(5f);
                    pet.life.hearts(4);
                    WorldEffects.creature(pet, SoundEvents.GENERIC_EAT.value(),.6f,1.26f);
                }
            }
        }
        @Override public void stop() {
            pet.getNavigation().stop();
            if (arrived && pet.activity()==action) pet.life.pose(action==NAP ? STRETCH : NORMAL,22);
            arrived=false;
        }
    }
}
