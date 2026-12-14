package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.fashion.*;
import ca.defnotean.pastelpetal.petalborn.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.*;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;

/** Right wrist, leaving the left free for the regular wardrobe bracelet. */
public final class FriendshipBand {
    private FriendshipBand(){}
    private static final Shape[][][] CACHE=new Shape[16][2][3];
    public static void draw(PoseStack pose,SubmitNodeCollector out,int light,int edge,ModelPart arm,Player p,PlayerModelType model){
        Origin friend=Spirit.band(Spirit.of(p));
        if(friend==null || arm.x>0 || p.isInvisible() || p.isSpectator())return;
        int slim=model==PlayerModelType.SLIM?1:0;
        int width=switch(Look.read(Salon.worn(p)).get(Look.Slot.TOP)){
            case 10,13->2;
            case 0,2,5,6,11,12,14,15,17->0;
            default->1;
        };
        var sizes=CACHE[friend.ordinal()][slim];
        if(sizes[width]==null){
            float x=slim>0?-.5f:-1,y=slim>0?7.32f:7.82f;
            float w=5.06f+.91f*width;
            int style=Traits.preset(friend,false);
            int main=Traits.color(style,0),rim=Traits.color(style,-1),shine=Traits.color(style,1);
            var beads=new Sculpt();
            beads.box(rim,x,y,0,w-slim,1.23f,w);
            beads.box(main,x,y,0,w-slim+.1f,.71f,w+.1f);
            for(int sign=-1;sign<=1;sign+=2){
                for(int k=-2;k<=2;k++){
                    beads.bead(k%2==0?shine:main,x+.76f*k,y+.17f*(k%2),sign*w*.51f,.62f);
                }
                beads.glow(true).star(shine,x,y,w*.57f*sign,1.77f).glow(false);
            }
            beads.bead(GOLD,x-(w-slim)*.5f,y,0,1.21f).bead(shine,x-(w-slim)*.5f-.54f,y,0,.72f);
            sizes[width]=beads.bake();
        }
        pose.pushPose();arm.translateAndRotate(pose);
        sizes[width].draw(pose,out,light,edge);
        pose.popPose();
    }
}
