package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.petalborn.Spirit.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import com.mojang.math.Axis;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;
import static ca.defnotean.pastelpetal.client.petalborn.Charms.*;
import static ca.defnotean.pastelpetal.client.petalborn.Charms.STAR;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;
import static java.lang.Math.*;

/** Client-only scenes. Snapshot the nearby cast on extraction and release all world references on exit. */
final class Apparitions {
    private static final List<Identifier> SIGNS=java.util.stream.IntStream.range(0,8)
        .mapToObj(i->ca.defnotean.pastelpetal.studio.Workshop.id("textures/gui/journal/stars/sky_"+i+".png")).toList();
    private static final int LIMIT=80;
    private record Cue(Glow glow,long start){}
    private record Companion(int kind,Vec3 point,float yaw,float time,boolean own){}
    private record Scenes(List<Cue> cues,List<Companion> nearby,long now,boolean quiet,float strength){}
    private static final RenderStateDataKey<Scenes> FRAME=RenderStateDataKey.create();
    private static final List<Cue> ACTIVE=new ArrayList<>();
    private static ClientLevel world;
    private static void enter(ClientLevel level){
        if(level!=world){
            world=level;
            ACTIVE.clear();
        }
    }
    private static void record(ClientLevel level,Glow g){
        if(level==null || g.ticks()<1 || g.ticks()>1200 || !Double.isFinite(g.start().lengthSqr())
                || !Double.isFinite(g.end().lengthSqr()))return;
        enter(level);
        Scene kind=g.scene();
        if(kind==Scene.LILY){
            ACTIVE.removeIf(c->c.glow.scene()==Scene.LILY && c.glow.start().distanceToSqr(g.start())<.009);
            if(g.variant()==4)return;
        }else if(kind==Scene.SPORES && g.ticks()==1){
            ACTIVE.removeIf(c->c.glow.scene()==Scene.SPORES);
        }else if(kind==Scene.ECHO || kind==Scene.ARCH || kind==Scene.SKIP || kind==Scene.LIGHTS || kind==Scene.FOXFIRE){
            ACTIVE.removeIf(c->c.glow.actor()==g.actor() && (c.glow.scene()==kind ||
                    kind==Scene.ECHO && c.glow.scene()==Scene.FOXFIRE && c.glow.variant()==1));
        }
        if(g.ticks()==1)return;
        if(ACTIVE.size()>=LIMIT)ACTIVE.removeFirst();
        ACTIVE.add(new Cue(g,world.getGameTime()));
    }
    private static boolean gone(ClientLevel level,Cue cue,long now){
        var g=cue.glow;
        if(now<cue.start || now>=cue.start+g.ticks())return true;
        Origin expected=switch(g.scene()){
            case SPORES -> Origin.SPRITE;
            case ECHO -> Origin.KITSUNE;
            case SKIP -> Origin.OTTER;
            case LIGHTS -> Origin.MOTH;
            case ARCH -> Origin.STAG;
            case FOXFIRE -> g.variant()==1?Origin.KITSUNE:null;
            default -> null;
        };
        if(expected==null)return false;
        return !(level.getEntity(g.actor()) instanceof Player p) || origin(of(p))!=expected ||
            expected==Origin.KITSUNE && !has(of(p),FOX);
    }
    static void register(){
        ClientPlayNetworking.registerGlobalReceiver(Glow.TYPE,(g,ctx)->record(ctx.client().level,g));
        ClientPlayConnectionEvents.DISCONNECT.register((conn,mc)->enter(null));
        LevelExtractionEvents.END_EXTRACTION.register(ctx->{
            ClientLevel level=ctx.level();
            enter(level);
            long now=level.getGameTime();
            if(!ACTIVE.isEmpty())ACTIVE.removeIf(c->gone(level,c,now));
            var camera=ctx.levelState().cameraRenderState;
            var mc=Minecraft.getInstance();
            if(camera.pos==null || mc.player==null)return;
            boolean quiet=Settings.preferences.simple();
            float amount=Settings.volume(Comfort.Option.CELEBRATIONS);
            List<Companion> near=new ArrayList<>();
            float t=ctx.levelState().worldPartialTicks;
            for(var p:level.players()){
                if(near.size()>=20 || p.isInvisibleTo(mc.player) || p.isSpectator()
                        || p.distanceToSqr(camera.pos)>32*32)continue;
                long bits=of(p);
                if(!has(bits,BUDDY))continue;
                var o=origin(bits);
                if(o!=Origin.HONEY && o!=Origin.DREAM)continue;
                near.add(new Companion(o==Origin.HONEY?BEE:butterfly(bits),p.getPosition(t),
                    p.getViewYRot(t),p.tickCount+t,mc.player==p && camera.isFirstPerson));
            }
            if(ACTIVE.isEmpty() && near.isEmpty())return;
            var frame=new Scenes(List.copyOf(ACTIVE),List.copyOf(near),now,quiet,amount);
            ((FabricRenderState)ctx.levelState()).setData(FRAME,frame);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var state=ctx.levelState();
            var frame=((FabricRenderState)state).getData(FRAME);
            if(frame==null || !state.cameraRenderState.initialized)return;
            var show=new Apparitions(ctx,frame);
            for(var c:frame.nearby)show.companion(c);
            for(var cue:frame.cues){
                show.draw(cue.glow,frame.now-cue.start+state.worldPartialTicks);
            }
        });
    }
    private final PoseStack pose;
    private final SubmitNodeCollector out;
    private final CameraRenderState camera;
    private final boolean quiet;
    private final float strength;
    private final float clock;
    private double relX,relY,relZ;
    private Apparitions(LevelSubmitContext ctx,Scenes frame){
        pose=ctx.poseStack();out=ctx.submitNodeCollector();
        camera=ctx.levelState().cameraRenderState;
        quiet=frame.quiet;strength=frame.strength;
        clock=quiet?0:frame.now%24000+ctx.levelState().worldPartialTicks;
    }
    private void at(Vec3 pos){
        pose.pushPose();
        relX=pos.x-camera.pos.x;relY=pos.y-camera.pos.y;relZ=pos.z-camera.pos.z;
        pose.translate(relX,relY,relZ);
    }
    private float nearFade(double x,double y,double z){
        x+=relX;y+=relY;z+=relZ;
        return clamp((float)((x*x+y*y+z*z-.26)*1.6),0f,1f);
    }
    private void drop(Shape piece,double x,double y,double z,float scale,float yaw){
        scale*=nearFade(x,y,z);
        if(scale<=.025f)return;
        pose.pushPose();
        pose.translate(x,y,z);
        pose.rotate(Axis.YP,yaw);
        size(pose,scale);
        piece.draw(pose,out,LIT,0);
        pose.popPose();
    }
    private void sparkle(Shape piece,double x,double y,double z,float scale){
        scale*=nearFade(x,y,z);
        if(scale<=.025f)return;
        pose.pushPose();
        pose.translate(x,y,z);
        pose.rotate(camera.orientation);
        size(pose,scale);
        piece.draw(pose,out,LIT,0);
        pose.popPose();
    }
    private void companion(Companion c){
        float t=quiet?0:c.time;
        double a=toRadians(c.yaw)+(c.own?-.51:.86)+.14*sine(t*.051);
        double r=c.own?1.72:1.02;
        Vec3 point=c.point.add(-sin(a)*r,1.29+.157*sine(t*.127),cos(a)*r);
        at(point);
        fly(pose,out,c.kind,t,(float)-a+(c.own?0:1.42f),c.own?.74f:1.11f,quiet);
        pose.popPose();
    }

    private void draw(Glow g,float age){
        Vec3 at=g.start();
        int v=g.variant(),index=v&15;
        float t=clamp(age/g.ticks(),0f,1f),f=quiet?0:age;
        if(at.distanceToSqr(camera.pos)>56*56)return;
        boolean useful=switch(g.scene()){
            case LILY,SPORES,LIGHTS,ARCH,SKIP,GEM,ECHO,SUN,RAIN,SNOW,CLOUD -> true;
            default -> false;
        };
        if(!useful && strength==0)return;
        float fade=quiet?1:clamp(min(age/4,(g.ticks()-age)/7),.03f,1);
        at(at);
        switch(g.scene()){
            case LILY -> lily(v,at);
            case SIGN -> sign(v,t,fade);
            case NOTE -> song(g.end(),index,t,f,fade);
            case ARCH -> arch(g.end(),fade);
            case ECHO -> echoes(v,g.end(),f,fade);
            case RAIN,SUN,SNOW,CLOUD -> weather(g.scene(),f,fade);
            case SKIP -> {
                Vec3 offset=g.end().scale(age);
                double y=offset.y-.039*age*(age-1)*.5;
                drop(PEBBLE,offset.x,y,offset.z,1,f*.58f);
            }
            case RIPPLE -> ring(v==6?9:2,quiet?.55f:t,v==5?.53f:v==0?1.8f:1.1f,fade);
            case STARFALL -> wish(g,f,t,fade);
            case LIGHTS,GEM -> trail(g,f,fade);
            case SPORES -> {
                drop(MUSHROOM[v&1],0,.021,0,v==1?1.2f:.87f,f*.025f);
                if(v==1){
                    sparkle(STAR,0,.59+.085*sine(f*.21),0,1.36f);
                    for(int i=0;i<4;i++){
                        double a=i*PI/2+f*.112;
                        drop(SPORE,.21*cos(a),.35+.12*sine(a*2+f*.082),.21*sin(a),.56f,0);
                    }
                }
            }
            case DREAM -> {
                int n=quiet?1:strength<.9?2:4;
                for(int i=0;i<n;i++){
                    double a=f*.082+i*2*PI/n;
                    pose.pushPose();
                    pose.translate(.65*cos(a),.43+.23*sin(a*2),.61*sin(a));
                    fly(pose,out,(i+v*2)%6,f+i*7,(float)-a,.77f*fade,quiet);
                    pose.popPose();
                }
            }
            default -> halo(g.scene(),index,f,t,fade);
        }
        pose.popPose();
    }
    private void ring(int color,float t,float radius,float fade){
        int n=quiet?6:strength<.9?10:15;
        for(int k=0;k<n;k++){
            double a=k*2*PI/n;
            double r=(.16+t)*radius;
            drop(DOTS[color],cos(a)*r,.084,sin(a)*r,fade*(1.19f-.45f*t),(float)a);
        }
    }

    private void sign(int number,float t,float fade){
        if(number<0 || number>=SIGNS.size())return;
        float progress=quiet?1:Math.min(1,t*2.48f);
        float alpha=(.85f+.15f*strength)*fade;
        float x=-2.31f+progress*4.62f;
        pose.pushPose();
        pose.rotate(camera.orientation);
        out.submitCustomGeometry(pose,RenderTypes.entityTranslucentEmissive(SIGNS.get(number)),(matrix,buf)->{
            point(matrix,buf,-2.31f,1.54f,0,0,alpha);
            point(matrix,buf,-2.31f,-1.54f,0,1,alpha);
            point(matrix,buf,x,-1.54f,progress,1,alpha);
            point(matrix,buf,x,1.54f,progress,0,alpha);
        });
        if(progress<1)drop(STAR,x,.54*sin(7*progress),.03,1.65f*fade,0);
        pose.popPose();
    }

    private static void point(PoseStack.Pose pose,VertexConsumer buf,float x,float y,float u,float v,float alpha){
        buf.addVertex(pose,x,y,0).setColor(255,255,255,(int)(255*alpha)).setUv(u,v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(pose,0,0,1);
    }

    private void song(Vec3 ray,int tint,float t,float f,float fade){
        Vec3 side=new Vec3(ray.z,0,-ray.x).normalize();
        if(side.lengthSqr()<.5)side=new Vec3(1,0,0);
        Vec3 vertical=ray.cross(side).normalize();
        int notes=quiet?3:strength<.9?5:8;
        for(int k=0;k<notes;k++){
            float u=quiet?(k+.5f)/notes:(t+k/(float)notes)%1;
            double a=f*.056+k*2*PI/notes;
            Vec3 point=ray.scale(1.78+u*2.5).add(side.scale(cos(a)*(.8+.56*u)))
                .add(vertical.scale(sin(a)*.42+.94*u-.61));
            sparkle(k%3==1?SPARKS[tint]:NOTE,point.x,point.y,point.z,
                fade*(.39f+.51f*sine(PI*u)));
        }
    }

    private void halo(Scene scene,int index,float f,float t,float fade){
        int n=quiet?3:strength<.9f?7:13;
        double turn=f*.095;
        Shape symbol=switch(scene){
            case CHARM,DUET -> HEART;
            case FOXFIRE -> FIRE;
            case POLLEN -> SPORE;
            default -> SPARKS[index];
        };
        for(int i=0;i<n;i++){
            double a=turn+i*2*PI/n;
            double rr=scene==Scene.AWAKEN?.78+.17*sin(a*2):.4+.22*sin(a+f*.04);
            double u=quiet?.5:((t+i/(float)n)%1);
            double h=switch(scene){
                case AWAKEN -> .17+1.99*u;
                case FOXFIRE -> .35+.21*sin(a*2);
                case CHARM,POLLEN -> .12+.82*u;
                default -> .19+1.34*u;
            };
            if(scene==Scene.FOXFIRE)drop(symbol,cos(a)*rr,h,sin(a)*rr,.71f*fade,(float)a);
            else sparkle(i%3==1?STAR:symbol,cos(a)*rr,h,sin(a)*rr,
                    fade*(.47f+.45f*sine(PI*u)));
        }
        if(scene==Scene.AWAKEN || scene==Scene.DUET)ring(index,quiet?.7f:t,.89f,fade);
    }
    private void wish(Glow g,float f,float t,float fade){
        Vec3 path=g.end().subtract(g.start());
        Vec3 cross=new Vec3(path.z,0,-path.x).normalize();
        int strand=switch(g.variant()){case 0->10;case 1->0;default->8;};
        int count=quiet?7:strength<.9f?16:25;
        for(int i=1;i<=count;i++){
            double u=i/(double)count;
            double at=quiet?1-u:t-.36*u;
            if(at<0)continue;
            Vec3 dot=path.scale(at).add(cross.scale(.135*sin(u*13)*u));
            double rise=.79*sin(at*PI)+.071*u*sin(u*16+f*.08);
            float radius=fade*(1.83f-(float)u*1.5f);
            if(i%5==0)sparkle(SPARKS[strand],dot.x,dot.y+rise,dot.z,radius*.72f);
            else drop(i%2==0?DOTS[strand]:SPORE,dot.x,dot.y+rise,dot.z,radius,f*.073f);
        }
        double at=quiet?1:t;
        Vec3 p=path.scale(at).add(0,.79*sin(at*PI),0);
        sparkle(STAR,p.x,p.y,p.z,2.61f*fade);
        if(!quiet)for(int k=-1;k<=1;k+=2)
            sparkle(SPARKS[strand],p.x+cross.x*.28*k,p.y+.18*k,p.z+cross.z*.28*k,.82f*fade);
    }
    private void trail(Glow g,float f,float fade){
        Vec3 delta=g.end().subtract(g.start());
        boolean gem=g.scene()==Scene.GEM;
        int n=quiet?5:strength<.9f?10:16;
        for(int i=0;i<n;i++){
            double param=quiet?(i+1d)/n:(i/(double)n+f*(gem?.022:.014))%1;
            Vec3 p=delta.scale(param);
            double rise=.086*sin(5*param+f*.16);
            float s=.74f;
            drop(DOTS[gem?9:13],p.x,p.y+rise,p.z,.92f*fade*s,f*.18f);
        }
        Vec3 endpoint=delta;
        if(gem)drop(GEMS[g.variant()&3],endpoint.x,endpoint.y+.18,endpoint.z,1.52f*fade,f*.192f);
        else sparkle(SPARKS[13],endpoint.x,endpoint.y,endpoint.z,1.11f*fade);
    }
    private void weather(Scene kind,float f,float fade){
        double h=(kind==Scene.CLOUD?.04:2.71)+.049*sine(f*.18);
        float s=kind==Scene.CLOUD?.84f:1.49f;
        if(kind==Scene.SUN){
            drop(SUNNY,0,h+.3,0,.94f*fade,f*.052f);
            drop(PUFF,.16,h-.12,-.14,.68f*fade,0);
        }else drop(PUFF,0,h,0,s*fade,0);
        if(kind==Scene.CLOUD || strength==0)return;
        int n=quiet?4:strength<.9f?11:19;
        for(int i=0;i<n;i++){
            double a=2*PI*i/n;
            double r=.27+((i*13)%9)*.064;
            double u=((i*.473+f*(kind==Scene.RAIN?.069:.021))%1);
            double height=h-.14-u*2.37;
            if(kind==Scene.SUN){
                height=.43+u*2.21;
                sparkle(SPARKS[8],r*cos(a),height,r*sin(a),.59f*fade);
            }else if(kind==Scene.RAIN){
                drop(RAIN,r*cos(a),height,r*sin(a),fade,(float)a);
            }else{
                sparkle(STAR,r*cos(a)+.18*sin(a+u*5),height,r*sin(a),.41f*fade);
            }
        }
    }
    private void echoes(int color,Vec3 dir,float f,float fade){
        double turn=atan2(dir.x,dir.z);
        for(int s=-1;s<2;s+=2){
            double a=s*(.98+.41*sin(f*.051))+turn;
            double r=.51+.22*(.5+.5*sin(f*.18));
            pose.pushPose();
            pose.translate(r*sin(a),.04+.06*abs(sin(f*.19)),r*cos(a));
            pose.rotate(Axis.YP,(float)(a+s*.72));
            WildShape.echo(pose,out,color,f+s*7,f*.41f,.68f*fade);
            pose.popPose();
        }
    }
    private void arch(Vec3 dir,float fade){
        double yaw=atan2(dir.x,dir.z);
        int n=quiet?15:23;
        for(int j=0;j<n;j++){
            double a=j*PI/(n-1);
            double offset=cos(a)*1.32;
            double x=offset*cos(yaw),z=-offset*sin(yaw);
            double y=.16+sin(a)*2.7;
            double swell=.09*sine(clock*.082+j*.47);
            sparkle(j%4==3?STAR:SPARKS[j<5 || j>n-6?5:15],x,y+swell,z,
                (j%4==3?1.82f:1.21f)*fade);
            if(!quiet && j%2==0)drop(DOTS[14],x*1.086,y*1.13+swell,z*1.086,1.11f*fade,clock*.091f);
        }
    }

    private void lily(int state,Vec3 at){
        boolean planted=state==5,bloom=state==3 || planted,waiting=state==1 || state==2;
        // Keep each blossom on its own beat when a dance refreshes the same pad.
        float t=clock+(float)((at.x*23+at.z*41)%83);
        double lift=.019+.012*sine(t*.086);
        if(!planted){
            drop(BASE,0,lift,0,bloom?1.03f:.85f,0);
            drop(BUD,0,lift+.06,0,bloom?1.34f:.92f,0);
        }
        if(!planted && state!=0){
            int count=bloom?9:6;
            for(int k=0;k<count;k++){
                pose.pushPose();
                pose.translate(0,lift+.133,0);
                pose.rotate(Axis.YP,k*6.2831853f/count);
                pose.rotate(Axis.XP,bloom?-.39f+.077f*sine(t*.139+k):state==2?-.78f:-1.25f);
                size(pose,bloom?1.26f:.96f);
                PETAL.draw(pose,out,LIT,0);
                pose.popPose();
            }
        }
        if(waiting){
            double y=.79+.081*sine(t*.184);
            sparkle(SPARKS[state==1?0:2],0,y,0,1.83f);
            if(!quiet)ring(state==1?0:2,.22f+.23f*abs(sine(t*.076)),.95f,1);
        }
        if(!bloom)return;
        if(strength>0){
            for(int k=0;k<(quiet?3:7);k++){
                double a=k*2.4+t*.052;
                sparkle(k%3==0?STAR:SPARKS[2],.43*cos(a),lift+.39+.21*sin(a*2),.43*sin(a),.55f);
            }
        }
        for(int k=0;k<(quiet?1:2);k++){
            double a=t*.077+k*PI;
            pose.pushPose();
            pose.translate(.51*cos(a),.69+.23*sin(2*a+.7*k),.38*sin(a));
            fly(pose,out,k,t+3*k,(float)-a,.84f,quiet);
            pose.popPose();
        }
    }
}
