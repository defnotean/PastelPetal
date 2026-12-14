package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.magic.AuraManager;
import ca.defnotean.pastelpetal.nature.Perfumery;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.*;
import net.minecraft.world.entity.player.Player;

/** A single synchronized choice per wearer, with a client-side budget in crowded rooms. */
public final class Trails {
    private Trails(){}
    private static final DustParticleOptions[] DUST=new DustParticleOptions[8];
    public static void register(){
        for(int i=0;i<8;i++)DUST[i]=new DustParticleOptions(Perfumery.color(4*i),.68f);
        ClientTickEvents.END_CLIENT_TICK.register(Trails::tick);
    }
    private static void tick(Minecraft mc) {
        var w=mc.level;
        float amount=Settings.volume(Comfort.Option.DRIFT);
        if(w==null || mc.player==null || mc.isPaused() || Settings.preferences.simple() || amount==0)return;
        long age=w.getGameTime();
        if(age%3!=0)return;
        var people=w.players();
        int size=people.size(),budget=amount<1?7:13;
        if(size<1)return;
        int start=Math.floorMod(age/3,size);
        for(int i=0;i<size && budget>0;i++) {
            Player p=people.get((i+start)%size);
            int packed=AuraManager.visible(p);
            boolean afloat=age%(amount==1?9:18)==0 && ca.defnotean.pastelpetal.magic.CozyPlayerEffects.floating(p);
            if((packed==0 && !afloat) || p.isInvisible() || !p.isAlive() || p.isSpectator() || p.distanceToSqr(mc.player)>24*24
                || !mc.player.hasLineOfSight(p))continue;
            boolean me=mc.player==p && mc.options.getCameraType().isFirstPerson();
            double t=age*.119+p.getId();
            double dx=.45*Math.sin(t),dz=.45*Math.cos(t);
            double x=p.getX(),y=p.getY(),z=p.getZ();
            if(afloat) {
                w.addParticle(ParticleTypes.CHERRY_LEAVES,x+dx,y+(me?.33:1.1),z+dz,0,0,0);
                if(--budget==0)break;
            }
            int scent=(packed&63)-1;
            if(scent>=0 && scent<Perfumery.COUNT && (amount==1 || age%6==0)) {
                w.addParticle(DUST[scent/4],x+dx*.72,y+.16+.09*Math.sin(2*t),z+dz*.72,-dx*.035,.029,-dz*.035);
                budget--;
                if(budget>0 && age%(amount==1?12:24)==0) {
                    SimpleParticleType accent=switch(scent%4){
                        case 0 -> ParticleTypes.GLOW;
                        case 1 -> ParticleTypes.FALLING_SPORE_BLOSSOM;
                        case 2 -> ParticleTypes.CHERRY_LEAVES;
                        default -> ParticleTypes.END_ROD;
                    };
                    w.addParticle(accent,x-dx,y+.46,z-dz,0,.015,0);
                    budget--;
                }
            }
            if((packed>>>6)==0 || age%(amount==1?6:12)!=0 || budget<=0)continue;
            double h=y+(me?.46:Math.max(.3,p.getBbHeight()*.65))+.2*Math.sin(t*2);
            switch(AuraManager.getAura(p)) {
                case AuraManager.MODE_CHERRY->w.addParticle(ParticleTypes.CHERRY_LEAVES,x+dx,h,z+dz,0,0,0);
                case AuraManager.MODE_HEARTS->w.addParticle(ParticleTypes.HEART,x+dx,h,z+dz,0,.09,0);
                case AuraManager.MODE_STARS->w.addParticle(ParticleTypes.END_ROD,x+dx,h,z+dz,-.02*dx,.019,-.02*dz);
                case AuraManager.MODE_FIREFLIES->w.addParticle(ParticleTypes.FIREFLY,x+dx,h,z+dz,0,.008,0);
                case AuraManager.MODE_PASTEL_HALO->{
                    h=y+p.getBbHeight()+.35;
                    w.addParticle(ParticleTypes.END_ROD,x+dx,h,z+dz,0,0,0);
                    if(budget>1) {
                        w.addParticle(ParticleTypes.CHERRY_LEAVES,x-dx,h,z-dz,0,0,0);
                        budget--;
                    }
                    if(budget>1 && age%36==0) {
                        w.addParticle(ParticleTypes.HEART,x,h+.1,z,0,.02,0);
                        budget--;
                    }
                }
            }
            budget--;
        }
    }
}
