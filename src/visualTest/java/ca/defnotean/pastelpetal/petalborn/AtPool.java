package ca.defnotean.pastelpetal.petalborn;

import net.minecraft.server.level.ServerPlayer;

/** Package-private gameplay hooks are never made available on a player's production client. */
public final class AtPool {
    private AtPool(){}
    public static boolean aiming(ServerPlayer p,net.minecraft.core.BlockPos pos){
        return p.isShiftKeyDown() && pos.equals(Surroundings.point(p));
    }
    public static void awaken(ServerPlayer p,Origin o){Petalborn.awaken(p,o,false);}
    public static int timer(ServerPlayer p){
        var j=Petalborn.active(p);
        return Math.toIntExact((j.origin==Origin.STAG?j.archUntil:j.trailUntil)-j.now(p));
    }
    public static boolean basking(ServerPlayer p){return Petalborn.active(p).basking>0;}
    public static String status(ServerPlayer p){
        var c=Petalborn.book(p);
        var j=Petalborn.active(p);
        String info=c.current()+" leaves="+(c.path()==null?"-":c.path().leaves)+" at "+p.position()
            +" ground="+p.onGround()+" input="+p.getLastClientInput()+" target="+Surroundings.point(p);
        if(j!=null)info+=" waiting="+(j.mainAt-j.now(p))+"/"+(j.secondAt-j.now(p))+" grip="+j.climbing+" drift="+j.drifting+
            " jump="+j.flight+" soaked="+j.immersed+" look="+Spirit.of(p);
        return info;
    }
    public static int remaining(ServerPlayer p,boolean alt){
        var j=Petalborn.active(p);return Math.max(0,(int)((alt?j.secondAt:j.mainAt)-j.now(p)));
    }
    public static net.minecraft.world.phys.Vec3 mushroom(ServerPlayer p){return Petalborn.active(p).hidden;}
    public static void traits(ServerPlayer p){ca.defnotean.pastelpetal.journal.Desk.open(p,OriginBook::traits);}
    public static void wear(ServerPlayer p,Origin o,int stage,boolean show) {
        Chronicle c=Petalborn.book(p);
        c.aurora=c.butterflies=c.river=true;
        Petalborn.awaken(p,o,false);
        if(o==null)return;
        var path=c.path();
        path.leaves=(1<<(stage-1))-1;
        path.radiant=show;
        var j=Petalborn.active(p);
        j.awakenUntil=j.castUntil=0;
        Petalborn.refresh(p);
    }
    public static void dress(ServerPlayer p,int n){
        var path=Petalborn.book(p).path();
        for(var slot:Traits.Slot.values())path.traits=slot.with(path.traits,n%slot.choices.size());
        Petalborn.refresh(p);
    }
}
