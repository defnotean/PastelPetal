package ca.defnotean.pastelpetal.petalborn;

import java.util.*;
import net.minecraft.core.BlockPos;

/**
 * One chronicle per world profile. Unchosen is deliberately distinct from Human.
 * Chapter flags, tints and options belong to their own origin, never a player entity.
 */
public final class Chronicle {
    public String active="";
    public Map<String,Path> paths=new LinkedHashMap<>();
    public boolean butterflies,river,aurora;
    public boolean airStepSpent;
    public int friend=-1,nectar,gem;
    public Set<String> pollen=new LinkedHashSet<>();
    public int blooms,signs;
    public int dream;
    public long sleepoverDay=-1,lilyDay=-1,duetAfter;
    /** Bit 0 shows gift keys, bit 1 shows a chapter. Both start hidden. */
    public int guidance;
    public int lanternSong=-1;
    public long lanternAfter;
    public String homeWorld="";
    public int homeX,homeY,homeZ;
    public long forageAfter,pearlAfter,honeyAfter,shellAfter,wardAfter,dreamAfter;
    public int secretCount(){return (butterflies?1:0)+(river?1:0)+(aurora?1:0);}
    public boolean unlocked(Origin o) {
        return o!=null && switch(o){
            case MOTH -> butterflies;
            case OTTER -> river;
            case STAG -> aurora;
            default -> true;
        };
    }
    public Origin current(){return Origin.find(active);}
    public Path path(){return active.isEmpty()?null:paths.get(active);}
    public Path path(Origin o){return o==null?null:paths.get(o.id);}
    public void markHome(String world,BlockPos pos){
        homeWorld=world;homeX=pos.getX();homeY=pos.getY();homeZ=pos.getZ();
    }
    public BlockPos home(){return new BlockPos(homeX,homeY,homeZ);}
    public boolean valid() {
        return active!=null && paths!=null && paths.size()<=Origin.ALL.size()
            && (active.isEmpty() || paths.containsKey(active))
            && paths.entrySet().stream().allMatch(e->unlocked(Origin.find(e.getKey())) && e.getValue()!=null && e.getValue().valid())
            && friend>=-1 && friend<4 && nectar>=0 && nectar<=3
            && gem>=0 && gem<8 && blooms>=0 && blooms<256 && signs>=0 && signs<256
            && pollen!=null && pollen.size()<=3 && pollen.stream().allMatch(k->k!=null && !k.isBlank() && k.length()<=256)
            && dream>=0 && dream<=3 && guidance>=0 && guidance<=3 && lanternSong>=-1 && lanternSong<256 && homeWorld!=null && homeWorld.length()<=256
            && Math.abs((long)homeX)<=30_000_000 && Math.abs((long)homeZ)<=30_000_000;
    }
    public static final class Path {
        public int leaves,traits,choice,band,epilogue,bookmark;
        public long nextGift,nextExtra;
        public boolean twilight,weakness,radiant;
        public int stage(){return 1+Integer.bitCount(leaves&15);}
        public boolean earned(int step){return step>=0 && step<4 && (leaves&(1<<step))!=0;}
        public int next(){return Math.min(4,Integer.numberOfTrailingZeros(~leaves));}
        /** A bookmark is one-based. Finishing that chapter goes back to the next unearned clue. */
        public int tracked(){
            return bookmark>0 && bookmark<=4 && !earned(bookmark-1)?bookmark-1:next();
        }
        public boolean earn(int step) {
            if(step<0 || step>=4 || earned(step))return false;
            leaves|=1<<step;
            if(bookmark==step+1)bookmark=0;
            return true;
        }
        boolean valid(){
            return leaves>=0 && leaves<16 && Traits.valid(traits) && choice>=0 && choice<8 && (!radiant || stage()>=3)
                && bookmark>=0 && bookmark<=4 && band>=0 && band<=Origin.ALL.size() && epilogue>=0 && epilogue<=255;
        }
    }
}
