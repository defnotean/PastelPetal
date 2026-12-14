package ca.defnotean.pastelpetal.client.fashion;

import ca.defnotean.pastelpetal.fashion.Look;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;

/** Cut each garment into pieces attached to the animated vanilla skeleton.
 * Adjacent boxes with one material share a submission, even in multiplayer. */
final class Tailor {
    enum Joint { HEAD, BODY, LEFT, RIGHT, FOOT_L, FOOT_R }
    record Fabric(Joint joint, int color, int sway) {}
    record Piece(Fabric fabric, ModelPart part) {}
    private final Map<Fabric,CubeListBuilder> parts=new LinkedHashMap<>();
    static final int CREAM=0xfffff2d4, GOLD=0xffffc759, PINK=0xffed748a, SAGE=0xff59956a;
    private final Look look;
    private final boolean slim;
    private final int base, trim, accent, hair, shade, shine;
    private Joint joint=Joint.HEAD;
    private int sway;
    private Tailor(Look l, boolean slim) {
        this.look=l; this.slim=slim;
        base=l.rgb(BASE); trim=l.rgb(TRIM); accent=l.rgb(ACCENT);
        hair=l.rgb(HAIR_TINT); shade=tint(hair,.71f); shine=tint(hair,1.16f);
    }
    private static int tint(int color,float f) {
        int out=0xff000000;
        for(int shift=0;shift<24;shift+=8)
            out |= Math.min(255,(int)(((color>>>shift)&255)*f))<<shift;
        return out;
    }
    static List<Piece> make(String code,boolean slim) {
        var t=new Tailor(Look.read(code),slim);
        t.cutHair(); t.hat(); t.face(); t.clothes(); t.back();
        for (int s:new int[]{-1,1}) { t.sleeve(s); t.foot(s); }
        List<Piece> result=new ArrayList<>();
        t.parts.forEach((f,cubes)-> {
            MeshDefinition mesh=new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("fabric",cubes,PartPose.ZERO);
            result.add(new Piece(f, LayerDefinition.create(mesh,64,64).bakeRoot()));
        });
        return List.copyOf(result);
    }
    private void cuboid(int color,float x,float y,float z,float w,float h,float d) {
        parts.computeIfAbsent(new Fabric(joint,color,sway),k->CubeListBuilder.create())
            .texOffs(0,0).addBox(x,y,z,w,h,d);
    }
    private void band(int c,float y,float w,float h,float d) { cuboid(c,-w/2,y,-d/2,w,h,d); }
    private void jewel(int c,float x,float y,float z,float w) { cuboid(c,x-w/2,y-w/2,z-w/2,w,w,w); }
    private void flower(int c,float x,float y,float z,float w) {
        cuboid(c,x-w/2,y-w/5,z,w,w*.4f,w*.24f);
        cuboid(c,x-w/5,y-w/2,z-.01f,w*.4f,w,w*.24f);
        jewel(GOLD,x,y,z-.06f,w*.29f);
    }
    private void bow(int c,float x,float y,float z,float size) {
        float a=size/5;
        cuboid(c,x-2.4f*a,y-1.15f*a,z,1.9f*a,2.3f*a,a);
        cuboid(c,x+.5f*a,y-1.15f*a,z,1.9f*a,2.3f*a,a);
        cuboid(tint(c,.77f),x-1.3f*a,y-.67f*a,z-.05f*a,2.6f*a,1.34f*a,a);
        jewel(trim,x,y,z+.3f*a,1.3f*a);
        for (int s:new int[]{-1,1}) cuboid(c,x+s*1.22f*a-.39f*a,y+.45f*a,z+.2f*a,.78f*a,1.46f*a,.52f*a);
    }
    private void cutHair() {
        int v=look.get(HAIR);
        if (v==0) return;
        band(hair,-8.64f,9.16f,1.48f,9.18f);
        cuboid(shade,-4.58f,-7.28f,3.1f,9.16f,v==6?5:8,1.56f);
        // Fringe and temple locks keep the eyes clear.
        for(int i=0;i<9;i++) {
            float length=(float)(.8+.62*Math.cos(i*.91+v)+((i==0||i==8)?1.35:0));
            cuboid(i%4==0?shine:hair,i-4.51f,-7.48f,-4.65f-i*.006f,1.02f,length+.51f,.54f);
        }
        for (int s:new int[]{-1,1}) {
            float x=s<0?-4.63f:3.93f;
            cuboid(hair,x,-7.53f,-3.9f,.7f,v==6?3.8f:6.2f,7.82f);
            cuboid(shine,x+s*.05f,-6.45f,-3.84f,.72f,.62f,4);
            if (v!=6) cuboid(hair,x-.16f,-6.25f,-4.3f,1,6.9f,1.1f);
            if (v==2) {
                jewel(hair,s*4,-8,1.3f,3.8f); jewel(shine,s*4,-9.8f,1.25f,2.75f);
                jewel(accent,s*4.9f,-7.8f,-.8f,.85f);
            }
            if (v==4) {
                sway=s;
                for(int k=0;k<7;k++) {
                    int color=k==6 ? accent : k%2==0 ? hair:shine;
                    jewel(color,s*(4.45f+.28f*(k%2)),-2+k*1.25f,3.75f,1.8f-k*.09f);
                }
                sway=0;
            }
            if (v==1) cuboid(hair,x,-2,-2.6f,.8f,3.4f,6.5f);
            if (v==5) {
                sway=s;
                for(int k=0;k<4;k++) cuboid(k%2==0?shine:hair,s*2.2f-2.18f,k*2.25f,3.33f+k*.23f,4.4f,2.55f,1.65f);
                sway=0;
            }
        }
        if (v==3) {
            jewel(trim,0,-7,5,2.2f);
            sway=2;
            for (int k=0;k<6;k++) cuboid(k%2==1?hair:shine,-1.6f+k*.11f,-8+k*2.08f,5.1f+k*.28f,3.2f-k*.22f,2.28f,2);
            sway=0;
        }
    }
    private void hat() {
        int v=look.get(HAT);
        if(v==0)return;
        switch(v) {
            case 1 -> bow(accent,0,-9.1f,-2.9f,6.6f);
            case 2 -> {
                band(SAGE,-8.03f,9.54f,.55f,9.62f);
                for(int k=-2;k<=2;k++) flower(k%2==0?CREAM:accent,k*1.84f,-7.98f,-5.16f,1.77f);
                for(int s:new int[]{-1,1}) for(int k=-1;k<=1;k++)jewel(k==0?CREAM:base,s*4.84f,-7.8f,k*2.7f,1.02f);
            }
            case 3,10 -> {
                int c=v==3?trim:GOLD;
                band(c,-8.25f,9.58f,.49f,9.58f);
                for (int k=-2;k<=2;k++) {
                    float high=1.8f-.5f*Math.abs(k);
                    cuboid(c,k*1.85f-.46f,-8.2f-high,-4.88f,.92f,high,.72f);
                    jewel(k==0?accent:CREAM,k*1.85f,-8.3f-high,-4.57f,.82f);
                }
                if (v==3) { jewel(GOLD,0,-7.5f,-5.1f,.94f); jewel(GOLD,.68f,-7,-5,.69f); }
                else {
                    for(int i=-1;i<=1;i++) {
                        float x=i*4.2f,y=-11.07f+Math.abs(i);
                        flower(GOLD,x,y,-4.91f,i==0?3.41f:2.14f);
                        jewel(i==0?accent:CREAM,x,y,-5.42f,.94f);
                    }
                }
            }
            case 4 -> {
                for(int s:new int[]{-1,1}) {
                    jewel(base,s*3.95f,-8.8f,0,2.93f);
                    jewel(trim,s*3.95f,-8.69f,-1.49f,1.67f);
                }
            }
            case 5 -> {
                for(int s:new int[]{-1,1})for(int k=-1;k<=1;k++)
                    cuboid(trim,s*3.51f+k*.5f,-6.9f+Math.abs(k)*.44f,-5,.53f,2.1f-Math.abs(k)*.44f,.3f);
            }
            case 6 -> {
                for(int s:new int[]{-1,1}) {
                    sway=s*3;
                    bow(trim,s*3.83f,-6.9f,-5.13f,2.81f);
                    cuboid(accent,s*3.83f-.2f,-7.9f,-5.28f,.43f,2,.4f);
                    sway=0;
                }
            }
            case 7 -> {
                band(accent,-8.3f,9.61f,1.22f,9.61f);
                cuboid(base,-4.52f,-9.89f,-5.1f,10.34f,1.72f,10.18f);
                cuboid(base,-3.6f,-10.42f,-4,8.26f,.61f,8);
                jewel(trim,.92f,-10.7f,0,1.1f);
                flower(trim,3.05f,-8.16f,-5.28f,1.72f);
            }
            case 8 -> {
                for (int s:new int[]{-1,1}) {
                    bow(accent,s*4,-7.8f,-4.7f,2.94f);
                    sway=s; jewel(0xffcc243c,s*4.9f,-5.73f,-4.48f,1); sway=0;
                }
            }
            case 9 -> {
                band(trim,-8.52f,9.9f,1.6f,9.96f);band(base,-10.3f,9.39f,1.8f,9.39f);
                band(base,-11.32f,7.86f,1.14f,7.8f);jewel(CREAM,0,-11.91f,0,2.26f);
            }
            default -> festivalHat(v);
        }
    }
    private void berry(float x,float y,float z,float s){
        cuboid(0xffd8364b,x-s*1.5f,y-s,z,3*s,1.8f*s,.93f*s);
        jewel(0xffd8364b,x,y+.87f*s,z+.46f*s,1.58f*s);
        cuboid(SAGE,x-s,y-s*1.51f,z-.19f*s,2*s,s*.66f,s*.76f);
        for(int i=-1;i<=1;i++)jewel(CREAM,x+i*.78f*s,y+(i==0?.51f:-.16f)*s,z-.04f*s,s*.32f);
    }
    private void heart(int c,float x,float y,float z,float s) {
        cuboid(c,x-2*s,y-.7f*s,z,4*s,1.33f*s,.85f*s);
        cuboid(c,x-1.34f*s,y+.53f*s,z+.06f*s,2.68f*s,.86f*s,.66f*s);
        jewel(c,x,y+1.58f*s,z+.4f*s,.96f*s);
        for(int i:new int[]{-1,1})jewel(c,x+i*.92f*s,y-.87f*s,z+.57f*s,1.37f*s);
        jewel(CREAM,x-.82f*s,y-.79f*s,z-.19f*s,.53f*s);
    }
    private void crescent(float x,float y,float z,float s) {
        for(int k=-3;k<=3;k++){
            float step=Math.abs(k);
            jewel(GOLD,x+s*(step*step*.16f-.54f),y+k*.74f*s,z,(1.29f-.14f*step)*s);
        }
        jewel(CREAM,x+1.59f*s,y-.4f*s,z,.72f*s);
    }
    private void festivalHat(int v) {
        switch(v){
            case 11 -> {
                for(int i=0;i<3;i++) {
                    int c=i==0?trim:i==1?CREAM:PINK;
                    flower(c,3.19f+i*.76f,-8.09f+(i==1?-.87f:.41f),-4.88f-i*.19f,2.67f-i*.25f);
                }
                for(int k=0;k<2;k++){
                    sway=1;
                    float x=4.77f+k*.67f;
                    cuboid(GOLD,x,-7.7f,-4.43f,.2f,4.4f-k*1.2f,.21f);
                    for(int t=0;t<3-k;t++)jewel(t%2==0?base:accent,x+.1f,-5.71f+t*1.26f,-4.36f,.83f);
                    sway=0;
                }
            }
            case 12 -> {
                band(trim,-9.04f,9.86f,1.78f,9.87f);band(accent,-8.1f,10.04f,.48f,10.04f);
                band(trim,-10.92f,10.75f,2.43f,10.48f);
                band(trim,-11.76f,8.17f,1.11f,8.14f);
                for(int k=-1;k<=1;k++)jewel(trim,k*3.29f,-10.21f,-3.65f,3.51f);
                berry(2.8f,-8.81f,-6.1f,.89f);
            }
            case 13 -> {
                int wheat=0xffe5b067;
                band(wheat,-8.01f,15.41f,.72f,14.65f);
                band(CREAM,-8.21f,14.29f,.46f,13.49f);
                band(wheat,-10.26f,9.79f,2.22f,9.41f);
                band(wheat,-10.9f,8.2f,1.16f,8.11f);
                band(accent,-9.21f,9.98f,1.06f,9.62f);
                flower(trim,-4.26f,-8.83f,-5.29f,2.61f);
            }
            case 14 -> {
                band(trim,-8.05f,15.71f,.58f,14.63f);band(base,-8.29f,15.23f,.69f,14.18f);
                for(int i=0;i<4;i++){
                    float size=9.71f-i*2.07f;
                    cuboid(base,-size/2+i*i*.34f,-10.07f-i*1.48f,-size*.46f,size,2.32f,size*.94f);
                }
                band(trim,-9.41f,9.91f,1.26f,9.64f);
                crescent(-2.11f,-9.37f,-5.31f,.75f);
                sway=1;jewel(GOLD,5.51f,-13.09f,0,1.12f);sway=0;
            }
            case 15 -> {
                band(0xff914836,-8.21f,9.8f,.79f,9.83f);
                int[] leaf={0xffbc532f,0xffdd7222,GOLD,accent};
                for(int i=-3;i<=3;i++){
                    int color=leaf[(i+3)%4];
                    jewel(color,i*1.4f,-7.71f,-5.01f,1.29f);
                    jewel(color,i*1.4f+.43f,-8.78f,-4.83f,.93f);
                    if((i&1)==0)jewel(CREAM,i*1.4f+.73f,-7.62f,-5.54f,.66f);
                }
                for(int side:new int[]{-1,1})for(int i=0;i<4;i++)jewel(leaf[i],side*4.92f,-8.04f,i*2.22f-2.58f,1.38f);
            }
            case 16 -> {
                for(int s:new int[]{-1,1}) {
                    for(int i=0;i<3;i++){
                        float run=2.97f-i*.56f;
                        cuboid(trim,s<0?-4.53f-run:4.53f,-9.84f+i*.91f,-3.53f,run,1.13f,.92f);
                        jewel(trim,s*(4.53f+run),-9.64f+i*.95f,-3.07f,.93f);
                    }
                    heart(base,s*4.22f,-8.17f,-4.93f,.72f);
                }
            }
            case 17 -> {
                band(GOLD,-7.97f,9.73f,.46f,9.73f);
                for(int k=-3;k<=3;k++){
                    jewel(trim,k*1.34f,-8.12f-Math.abs(k)*.41f,-4.83f,.84f);
                    if(k!=0)jewel(CREAM,k*1.26f,-7.59f+Math.abs(k)*.19f,-5,.56f);
                }
                crescent(-.52f,-9.07f,-5.22f,1.16f);
            }
            case 18 -> {
                for(int s:new int[]{-1,1}) {
                    jewel(hair,3.92f*s,-8.89f,.8f,2.61f);
                    jewel(shine,4.31f*s,-10.27f,.79f,1.74f);
                    jewel(hair,4.66f*s,-11.43f,.82f,.96f);
                    jewel(trim,4.01f*s,-9.17f,-.54f,1.37f);
                    jewel(trim,4.26f*s,-10.12f,-.14f,.77f);
                }
            }
        }
    }

    private void festivalCoat(int v,int dark){
        if(v==10){
            for(int i=0;i<6;i++){
                cuboid(trim,-3.31f+i*.84f,i*.95f,-2.79f,1.33f,1.14f,.49f);
                cuboid(accent,2.08f-i*.84f,i*.95f,-2.91f,1.28f,1.21f,.46f);
            }
            band(trim,5.52f,9.43f,3.54f,5.39f);
            band(accent,6.91f,9.59f,.63f,5.6f);
            band(base,10,9.56f,6.79f,5.51f);band(trim,16.73f,9.64f,1.04f,5.64f);
            cuboid(dark,-2.5f,9.03f,-2.89f,.61f,7.76f,.31f);
            for(int i=0;i<3;i++)flower(accent,3.94f-i*1.85f,11.71f+i*1.9f,-3.04f,1.43f);
            bow(accent,0,7.3f,3.01f,6.2f);
        }
        if(v==11 || v==17){
            int bib=v==11?trim:dark;
            for(int side:new int[]{-1,1}) {
                cuboid(bib,side*2.52f-.54f,-.44f,-2.7f,1.08f,4.79f,.33f);
                jewel(GOLD,side*2.52f,3.32f,-2.91f,.68f);
            }
            cuboid(bib,-3.05f,3.13f,-2.78f,6.1f,6.21f,.36f);
            band(bib,7.75f,9.25f,4.36f,5.3f);
            if(v==11) {
                band(accent,7.23f,9.39f,1.22f,5.68f);
                berry(0,5.18f,-3.08f,.88f);
                band(base,11.01f,10.32f,4.16f,5.73f);
                band(trim,15.08f,10.41f,1.16f,5.8f);
                cuboid(trim,-3.6f,8.37f,-3.03f,7.2f,5.81f,.73f);
                for(int k=-2;k<=2;k++)jewel(trim,k*1.44f,14,-2.71f,1.39f);
                cuboid(accent,-2.19f,10.3f,-3.26f,4.38f,2.28f,.41f);
                cuboid(base,-2.21f,10.16f,-3.36f,4.42f,.59f,.47f);
                bow(trim,0,7.92f,2.83f,6.17f);
            } else {
                cuboid(trim,-1.86f,4.39f,-3.06f,3.72f,2.69f,.51f);
                jewel(accent,1.18f,4.43f,-3.42f,1.48f);
                jewel(accent,-1.18f,4.43f,-3.42f,1.48f);
                for(int side:new int[]{-1,1})jewel(0xff422633,side*.83f,5.42f,-3.36f,.54f);
                jewel(PINK,0,6.11f,-3.38f,.67f);
            }
        }
        if(v==12){
            band(trim,1.05f,9.33f,2.46f,5.46f);
            band(accent,2.71f,9.43f,.47f,5.59f);
            bow(accent,0,3.46f,-3.36f,4.08f);
            for(int i=0;i<2;i++)band(trim,6.41f+i*1.43f,9.18f,.62f,5.21f);
            band(accent,9.19f,9.43f,3.09f,5.41f);
            for(int side:new int[]{-1,1})jewel(GOLD,side*2.43f,10.29f,-2.81f,.7f);
        }
        if(v==13 || v==14){
            int c=v==13?trim:dark;
            band(c,-.61f,10.65f,2.61f,6.18f);
            band(c,1.91f,11.26f,1.59f,6.47f);
            band(accent,3.42f,11.54f,.68f,6.69f);
            band(dark,7.69f,9.4f,1.44f,5.39f);
            band(base,11.54f,10.16f,4.35f,5.86f);
            band(trim,15.78f,10.39f,1.09f,6.1f);
            if(v==13){
                crescent(-.21f,2.23f,-3.79f,.73f);
                cuboid(trim,-1.42f,4.27f,-2.73f,2.84f,9.76f,.37f);
                for(int i=0;i<3;i++)jewel(GOLD,0,4.86f+i*1.1f,-2.89f,.54f);
                jewel(GOLD,0,8.41f,-2.86f,1.43f);
                jewel(base,0,8.41f,-3.35f,.83f);
                if(look.get(BACK)==0)cape(trim,accent,17);
            }else{
                for(int i=-2;i<=2;i++){
                    cuboid(trim,i*1.86f-.35f,1.12f,-3.32f,.7f,2.21f,.36f);
                    jewel(trim,i*1.86f,4.29f,-3.1f,.72f);
                    cuboid(dark,i*1.86f-.26f,11.54f,-3.15f,.52f,4.26f,.53f);
                }
                band(accent,12.73f,10.32f,.74f,6.29f);
                flower(accent,-2.17f,1.76f,-3.77f,2.29f);
            }
        }
        if(v==15 || v==16) {
            band(trim,.18f,9.35f,1.41f,5.17f);
            band(accent,7.39f,9.41f,1.56f,5.38f);
            int count=v==16?4:2;
            for(int k=0;k<count;k++){
                float width=9.7f+k*1.46f,depth=5.71f+k*.89f;
                float y=8.92f+k*3.52f;
                band(k%2==0?base:dark,y,width,3.06f,depth);
                band(trim,y+2.95f,width+.15f,.69f,depth+.22f);
                for(int i=-2;i<=2;i++){
                    float x=i*(width-1.91f)/4f;
                    if(v==16){
                        jewel(k%2==0?CREAM:accent,x,y+(i%2==0?.81f:2.04f),-depth/2-.13f,k==3?.81f:.64f);
                    }else jewel(trim,x,y+3.4f,-depth/2,1.49f);
                }
            }
            if(v==15){
                for(int s:new int[]{-1,1})for(int i=0;i<3;i++)jewel(trim,s*(3.34f-i*.88f),1.54f+i*.76f,-2.62f,1.21f);
                heart(accent,0,3.84f,-3.12f,1.03f);
                bow(trim,0,7.91f,-3.26f,4.27f);
                for(int side:new int[]{-1,1})heart(accent,side*2.15f,10.44f,-3.21f,.61f);
            }else{
                for(int k=-3;k<=3;k++){
                    cuboid(trim,k*1.07f-.26f,1.66f,-2.69f,.52f,5.88f,.38f);
                    jewel(GOLD,k*1.07f,7.61f,-2.87f,.72f);
                }
                bow(accent,0,7.79f,2.94f,6.71f);
            }
        }
    }
    private void cape(int color,int border,float length) {
        sway=4;
        cuboid(color,-5.23f,1.12f,3.01f,10.46f,length,1.17f);
        cuboid(border,-5.26f,length+1.03f,3,10.52f,1.19f,1.29f);
        for(int s:new int[]{-1,1})cuboid(border,s*4.67f-.41f,1.33f,3.94f,.82f,length,.37f);
        sway=0;
    }
    private void back(){
        joint=Joint.BODY;
        int v=look.get(BACK);
        if(v==1 || v==6){
            int leather=v==1?base:0xff93513b;
            for(int s:new int[]{-1,1}){
                cuboid(leather,s*3.38f-.48f,-.35f,-2.91f,.96f,8.74f,.54f);
                cuboid(leather,s*3.38f-.47f,-.53f,-2.9f,.94f,.82f,6.72f);
                jewel(GOLD,s*3.38f,6.42f,-2.96f,.91f);
            }
            cuboid(leather,-3.84f,3.1f,2.29f,7.68f,8.48f,3.37f);
            cuboid(trim,-3.27f,7.48f,5.39f,6.54f,3.51f,1.61f);
            cuboid(accent,-3.42f,7.12f,5.52f,6.84f,1.26f,1.71f);
            jewel(GOLD,0,8.32f,7.21f,1.04f);
            cuboid(leather,-2,1.93f,3.78f,4,.69f,.77f);
            for(int s:new int[]{-1,1})jewel(leather,s*1.64f,2.71f,4.13f,1.02f);
            if(v==6) {
                cuboid(CREAM,-4.31f,1.98f,4.66f,8.62f,1.73f,1.67f);
                for(int s:new int[]{-1,1})cuboid(leather,s*2.39f-.46f,1.91f,4.51f,.92f,2.09f,1.94f);
                for(int i=0;i<3;i++){
                    cuboid(i==0?PINK:i==1?GOLD:SAGE,-2.52f+i*.82f,4.05f+i*.45f,5.81f,.72f,3.22f,.64f);
                    jewel(CREAM,-2.16f+i*.82f,3.99f+i*.45f,6.13f,.54f);
                }
            }else{
                jewel(0xff422633,1.72f,5.66f,5.81f,.64f);jewel(0xff422633,-1.72f,5.66f,5.81f,.64f);
                jewel(PINK,0,6.43f,5.84f,.82f);
                for(int s:new int[]{-1,1})jewel(leather,s*2.92f,2.84f,4.54f,2.07f);
            }
        }
        if(v==2)cape(base,trim,12.73f);
        if(v==3){
            jewel(GOLD,0,5.8f,3.72f,1.81f);
            for(int s:new int[]{-1,1}) {
                sway=5*s;
                // Both wings hinge on the spine. The bright spots follow the wing as it opens.
                int ink=0xff493354;
                for(int i=0;i<6;i++){
                    float x=s*(1.21f+i*1.86f),top=3.16f-i*1.74f+(i==5?1.45f:0),bottom=6.38f-i*.32f;
                    int fill=i<2?base:i<4?accent:trim;
                    cuboid(ink,x-1.01f,top,3.18f,2.02f,bottom-top,.66f);
                    if(i<5)cuboid(fill,x-.94f,top+1.01f,3.09f,1.88f,bottom-top-1.59f,.86f);
                    if(i>2)jewel(CREAM,x,top+1.34f,3.46f,.98f);
                }
                for(int i=0;i<4;i++){
                    float x=s*(1.28f+i*2.04f),top=6.24f-.31f*i,h=4.13f+i*1.64f-(i==3?2.57f:0);
                    cuboid(ink,x-1.09f,top,3.19f,2.18f,h,.63f);
                    cuboid(i<2?base:accent,x-.79f,top+.61f,3.11f,1.58f,h-1.68f,.84f);
                    if(i==2)jewel(CREAM,x,top+h-2.51f,3.57f,1.48f);
                }
                sway=0;
            }
        }
        if(v==4){
            sway=6;
            jewel(shade,0,10.37f,4.23f,3.93f);
            jewel(hair,0,9.31f,6.82f,4.19f);
            jewel(hair,0,7.23f,8.29f,5.73f);
            jewel(shine,0,4.29f,8.76f,5.88f);
            jewel(hair,0,1.86f,8.33f,5.12f);
            jewel(trim,0,.66f,6.82f,3.92f);
            jewel(trim,0,1.79f,5.31f,2.63f);
            sway=0;
        }
        if(v==5) {
            sway=4;
            for(int s:new int[]{-1,1}) {
                for(int i=0;i<4;i++){
                    int length=10+i*2;
                    float x=s*(i*1.37f+.78f);
                    cuboid(i%2==0?trim:accent,x-.49f,.41f,4.97f+i*.09f,.98f,length,.41f);
                    for(int k=0;k<3;k++)jewel(k%2==1?SAGE:GOLD,x,length-k*4,5.24f+i*.09f,.68f);
                    flower(i%2==0?base:CREAM,x,length,5.51f,2.15f);
                }
            }
            bow(base,0,.53f,5.3f,7.01f);
            sway=0;
        }
        if(v==7) {
            band(accent,-.63f,10.19f,1.94f,5.85f);
            for(int side:new int[]{-1,1}){
                sway=side*7;
                float x=side*3.38f;
                int len=side==1?16:12;
                cuboid(accent,x-1.49f,.38f,4.41f,2.98f,len,.7f);
                for(int i=0;i<3;i++)cuboid(trim,x-1.51f,len-i*1.16f,4.36f,3.02f,.38f,.87f);
                for(int i=0;i<3;i++)jewel(GOLD,x+i-1,len+.92f,4.8f,.74f);
                jewel(trim,x-.37f,len-5.1f,4.95f,1.31f);
                cuboid(trim,x-.22f,len-7.72f,5,.42f,2.57f,.41f);
                sway=0;
            }
        }
    }

    private void cheeks() {
        int style=look.get(CHEEKS);
        if(style==0)return;
        int ink=look.rgb(PIGMENT);
        // Leave the center of the face and the eye line clear. Sit just outside the hat layer.
        for(int s:new int[]{-1,1}) {
            float cx=2.52f*s,cy=-1.87f,z=-4.58f;
            switch(style) {
                case 1 -> {
                    cuboid(ink,cx-.85f,cy-.19f,z,1.7f,.42f,.08f);
                    cuboid(ink,cx-.55f,cy-.33f,z-.01f,1.1f,.71f,.08f);
                    cuboid(tint(ink,1.11f),cx-.35f,cy-.29f,z-.025f,.47f,.21f,.07f);
                }
                case 2 -> {
                    for(int k=0;k<5;k++){
                        float x=cx+s*(k*.4f-1.12f),y=cy+(k%2==0?-.18f:.17f);
                        cuboid(k%2==0?ink:tint(ink,.81f),x-.13f,y-.13f,z,.26f,.26f,.06f);
                    }
                }
                case 3 -> {
                    cuboid(ink,cx-.61f,cy-.18f,z,1.22f,.32f,.07f);
                    for(int k:new int[]{-1,1})cuboid(ink,cx+k*.32f-.18f,cy-.45f,z,.36f,.27f,.07f);
                    cuboid(ink,cx-.4f,cy+.14f,z,.8f,.21f,.07f);
                    cuboid(ink,cx-.15f,cy+.35f,z,.3f,.19f,.07f);
                }
                case 4 -> flower(ink,cx,cy,z-.012f,1.25f);
                case 5 -> {
                    cuboid(ink,cx-.67f,cy-.14f,z,1.34f,.27f,.09f);
                    cuboid(ink,cx-.14f,cy-.61f,z-.01f,.28f,1.22f,.08f);
                    cuboid(GOLD,cx+s*.68f-.14f,cy+.27f,z,.28f,.28f,.08f);
                    cuboid(CREAM,cx-s*.74f-.11f,cy-.43f,z,.22f,.22f,.08f);
                }
                case 6 -> {
                    for(int k=-1;k<=1;k++) {
                        cuboid(ink,cx-.43f,cy+k*.35f,z,.86f,.16f,.07f);
                        cuboid(ink,cx+s*.79f-.36f,cy+k*.51f,z,.72f,.16f,.07f);
                    }
                }
            }
        }
    }
    private void face() {
        cheeks();
        int frames=look.get(FACE), earrings=look.get(EARS);
        if(frames>0) {
            int color=frames==1?0xff643950:frames==4?GOLD:accent;
            cuboid(color,-.7f,-3.85f,-4.99f,1.4f,.45f,.4f);
            for (int s:new int[]{-1,1}) {
                float x=s*2.18f;
                if(frames==3) {
                    cuboid(accent,x-1.6f,-4.37f,-4.99f,3.2f,1.72f,.32f);
                    jewel(accent,x,-2.51f,-4.88f,1.21f);
                    for(int k:new int[]{-1,1}) jewel(accent,x+k*.86f,-4.44f,-4.85f,.87f);
                    jewel(CREAM,x-.64f,-4.07f,-5.18f,.56f);
                } else {
                    float inset=frames==1?.35f:0;
                    for(int t:new int[]{-1,1}) {
                        cuboid(color,x-1.52f+inset,-3.69f+t*1.18f,-5.06f,3.04f-2*inset,.36f,.42f);
                        cuboid(color,x+t*1.53f-.18f,-4.82f+inset,-5.05f,.36f,2.62f-2*inset,.43f);
                    }
                    if (frames==2) jewel(color,x+s*1.56f,-5.03f,-4.93f,.91f);
                    jewel(CREAM,x-s*.97f,-4.15f,-5.1f,.33f);
                }
                cuboid(color,s*4.14f-.53f,-4.1f,-4.92f,1,.44f,4.92f);
            }
        }
        if(earrings>0) for(int s:new int[]{-1,1}) {
            sway=s;
            float x=4.96f*s;
            cuboid(GOLD,x-.19f,-2.54f,-2.16f,.38f,1.8f,.41f);
            if(earrings==5){
                for(int i=0;i<3;i++){
                    float length=2.78f-i*.51f;
                    cuboid(i==1?trim:accent,s<0?x-length:x,-4.59f+i*1.19f,-.81f+i*.27f,length,1.31f,.55f);
                    jewel(CREAM,x+s*length,-4.58f+i*1.28f,-.6f+i*.27f,.74f);
                }
                jewel(GOLD,x,-2.19f,-1.31f,1.08f);jewel(accent,x,-.49f,-2.08f,1.33f);
            } else if(earrings==2) {
                cuboid(GOLD,x-.19f,-2.54f,-.54f,.38f,1.8f,.41f);
                cuboid(GOLD,x-.19f,-.86f,-2.1f,.38f,.4f,1.94f);
            } else if(earrings==3)flower(GOLD,x,-.52f,-2.21f,1.6f);
            else jewel(earrings==4?0xffce2b47:CREAM,x,-.52f,-2.15f,.97f);
            sway=0;
        }
    }

    private void clothes() {
        joint=Joint.BODY;
        int v=look.get(TOP);
        int shadow=tint(base,.78f);
        if(v!=0) {
            boolean dress=v==2 || v==5 || v==8;
            float length=v==3 || v==7 ? 14.4f : 12.1f;
            band(base,-.4f,8.96f,length,4.86f);
            band(trim,-.54f,9.11f,1.19f,5.06f);
            band(trim,length-1.63f,9.19f,1.4f,5.08f);
            if(dress) {
                band(accent,7.6f,9.21f,1.47f,5.17f);
                band(base,9,9.73f,3.56f,5.52f);
                band(base,12.48f,10.5f,2.81f,6.12f);
                band(trim,15.18f,10.63f,1.06f,6.26f);
                for(int k=-2;k<=2;k++) {
                    cuboid(shadow,k*1.87f-.31f,9.24f,-2.88f,.62f,3.32f,.32f);
                    cuboid(shadow,k*1.99f-.36f,12.49f,-3.13f,.72f,2.68f,.38f);
                }
                if(v==5) {
                    for(int k=-1;k<=1;k++)flower(trim,k*3.46f,13.94f,-3.28f,1.72f);
                    cuboid(trim,-2.36f,2,-2.61f,4.72f,5.75f,.23f);
                }
                if(v==8) {
                    for(int k=0;k<4;k++) {
                        cuboid(accent,-1.31f,2+k*1.3f,-2.61f,2.62f,.42f,.23f);
                        jewel(GOLD,0,2.11f+k*1.3f,-2.74f,.48f);
                    }
                }
                bow(v==2?accent:trim,0,v==2?3.3f:8.08f,-3.17f,3.56f);
            }
            if(v==3 || v==9) {
                cuboid(shadow,-4.78f,-1,1.5f,9.56f,4.21f,2.65f);
                cuboid(trim,-4.73f,.2f,4,9.46f,.79f,.38f);
                for (int s:new int[]{-1,1}) {
                    cuboid(trim,s*1.4f-.2f,.2f,-2.76f,.4f,4.96f,.48f);
                    jewel(accent,s*1.4f,5.24f,-2.54f,.62f);
                }
                if(v==3) {
                    cuboid(shadow,-2.8f,8.07f,-2.65f,5.6f,3.45f,.34f);
                    cuboid(base,-2.54f,8.5f,-2.89f,5.08f,2.7f,.35f);
                } else {
                    sway=4;
                    cuboid(base,-5.23f,1.2f,3,10.46f,12,1.2f);
                    cuboid(trim,-5.25f,13.1f,3,10.5f,1.2f,1.3f);
                    sway=0;
                }
            }
            if(v==4 || v==6 || v==7) {
                cuboid(trim,-.61f,.1f,-2.59f,1.22f,length-1.58f,.29f);
                for(int k=2;k<11;k+=2)jewel(v==7 ? GOLD : accent,0,k,-2.68f,.53f);
                if(v==6) bow(accent,0,1.8f,-3.46f,4.4f);
                for(int s:new int[]{-1,1}) {
                    if(v==4) for (int i=0;i<3;i++)flower(trim,s*2.5f,2.34f+i*3.1f,-2.61f,1.15f);
                    if(v==7)cuboid(accent,s*2.5f-1.23f,9,-2.76f,2.46f,2.86f,.4f);
                }
            }
            if(v>=10)festivalCoat(v,shadow);
            if (v==1) {
                for(int k=0;k<5;k++) {
                    float x=(k-2)*1.53f;
                    jewel(trim,x,4.4f+(k%2==0?0:1),-2.58f,1.03f);
                    jewel(accent,x,6.46f+(k%2==0?0:1),-2.57f,.7f);
                }
                for (int k=-3;k<4;k++) cuboid(shadow,k-.18f,10.81f,-2.63f,.36f,.91f,.25f);
            }
        }
        int n=look.get(NECK);
        if(n>0) {
            float z=v==0?-2.39f:-2.95f;
            for(int i=-4;i<=4;i++) jewel(n==1?CREAM:n==2?0xff321e34:GOLD,i*.52f,
                n==2?.9f:1.82f-Math.abs(i)*.25f,z,n==1?.61f:.52f);
            if(n==3)jewel(accent,0,2.38f,z-.31f,1.07f);
            if(n==4)flower(GOLD,0,2.4f,z-.38f,1.69f);
            if(n==5) {
                jewel(GOLD,0,2.28f,z-.13f,.88f);
                jewel(trim,0,3.36f,z-.36f,1.66f);
                jewel(accent,0,3.64f,z-.57f,1.61f);
                jewel(CREAM,-.49f,3.12f,z-1.19f,.48f);
            }
            if (n==2)jewel(GOLD,0,1.13f,z-.18f,.73f);
        }
    }

    private void sleeve(int s) {
        joint=s<0 ? Joint.RIGHT : Joint.LEFT;
        float x=s*(slim?.5f:1), w=slim?3:4, y=slim?-.5f:0;
        int v=look.get(TOP);
        if(v!=0) {
            boolean shortSleeve=v==2 || v==5 || v==6 || v==11 || v==12 || v==15 || v==16 || v==17;
            float puff=v==3?1.42f:shortSleeve?1.48f:1.08f, h=shortSleeve?4.26f:9.7f;
            cuboid(base,x-(w+puff)/2,y-2.45f,-2-puff/2,w+puff,h,4+puff);
            cuboid(trim,x-(w+puff+.1f)/2,y-2.52f+h,-2.05f-puff/2,w+puff+.1f,1.18f,4+puff+.1f);
            if(v==1 || v==4 || v==9) cuboid(accent,x-w/2-.6f,y+5.22f,-2.61f,w+1.2f,.79f,5.22f);
            if(v==5 || v==2)flower(trim,x,y-.67f,-2.98f,1.98f);
            if(v==10 || v==13){
                cuboid(base,x-(w+2.37f)/2,y+2.68f,-2.86f,w+2.37f,4.61f,6.19f);
                cuboid(trim,x-(w+2.55f)/2,y+7.06f,-2.91f,w+2.55f,1.14f,6.28f);
                if(v==10)flower(accent,x,y+4.61f,-3.11f,1.72f);
                else jewel(GOLD,x,y+4.93f,-3.07f,.97f);
            }
            if(v==15)heart(accent,x,y-.58f,-3.18f,.68f);
            if(v==16){
                cuboid(trim,x-(w+.96f)/2,y+4.59f,-2.56f,w+.96f,4.38f,5.12f);
                jewel(GOLD,x,y+5.01f,-2.68f,.91f);
            }
        }
        int wrist=look.get(WRIST);
        if (wrist>0 && s==1) {
            float span=v==10 || v==13?6.91f:(v==0 || v==5 || v==2 || v==6)?5.02f:5.93f;
            cuboid(wrist==4?GOLD:accent,x-(w+span-4)/2,y+7.12f,-span/2,w+span-4,.72f,span);
            for(int k=-2;k<=2;k++)jewel(k%2==0?trim:accent,x+k*.81f,y+7.52f,-span/2,.83f);
            jewel(wrist==2?PINK:wrist==3?CREAM:GOLD,x+w/2+.6f,y+7.72f,0,1.21f);
        }
        int nails=look.get(NAILS);
        if(nails>0) {
            for(int k=0;k<4;k++) {
                float nx=x+(k-1.5f)*(w-.38f)/4;
                int polish=(nails==3 && k%2==0)?trim:look.rgb(POLISH);
                cuboid(polish,nx-.27f,y+9.32f,-2.38f,.55f,.83f,.47f);
                cuboid(polish,nx-.27f,y+10.07f,-2.34f,.55f,.27f,.98f);
                if (nails==2 || nails==4 && k==2)
                    cuboid(nails==4?GOLD:CREAM,nx-.27f,y+9.98f,-2.44f,.55f,.24f,.29f);
                cuboid(polish,x+s*(w/2+.3f)-.12f,y+9.39f,(k-1.5f)*.9f-.3f,.25f,.86f,.6f);
            }
        }
    }
    private void foot(int s) {
        joint=s<0 ? Joint.FOOT_R : Joint.FOOT_L;
        int v=look.get(SHOES);
        if(look.get(TOP)==12){
            band(accent,.12f,4.68f,3.87f,4.91f);band(trim,3.76f,4.83f,.72f,5.01f);
            cuboid(tint(accent,.78f),-s*1.85f-.23f,.51f,-2.54f,.46f,3.29f,.22f);
        }
        if(look.get(TOP)==17){
            band(tint(base,.78f),.12f,4.69f,8.57f,4.96f);band(base,8.59f,4.89f,1.56f,5.12f);
            cuboid(s==1?trim:accent,-1.43f,s==1?4.93f:3.04f,-2.63f,2.86f,2.34f,.52f);
            for(int i=0;i<3;i++)jewel(CREAM,i-1,s==1?5.17f:3.26f,-2.73f,.37f);
        }
        if (look.get(TOP)==4) {
            band(base,.33f,4.64f,9.6f,4.66f);
            band(trim,8.2f,4.81f,1.38f,4.81f);
            cuboid(tint(base,.84f),-s*1.86f-.2f,.46f,-2.43f,.4f,7.76f,.32f);
        }
        if(v==0)return;
        int c=v==1 ? accent:base;
        cuboid(v==4?GOLD:trim,-2.42f,11.36f,-2.91f,4.84f,.93f,5.34f);
        cuboid(c,-2.4f,9.96f,-2.83f,4.8f,1.55f,5.23f);
        // A welt and a darker inner edge keep matching shoes distinct when the legs meet.
        float seam=-s*1.84f-.22f;
        cuboid(tint(c,.67f),seam,9.87f,-2.91f,.44f,1.68f,.24f);
        cuboid(tint(v==4?GOLD:trim,.66f),seam,11.47f,-2.96f,.44f,.83f,.22f);
        cuboid(tint(c,1.22f),s*.32f-1.32f,10.15f,-2.89f,2.64f,.33f,.18f);
        if(v==2) {
            band(base,5.42f,4.85f,4.63f,4.92f);
            band(trim,4.91f,5.14f,1.38f,5.18f);
            cuboid(tint(base,.69f),seam,6.17f,-2.56f,.44f,3.79f,.24f);
            cuboid(tint(trim,.76f),seam,4.93f,-2.68f,.44f,1.37f,.23f);
            bow(accent,0,6.37f,-2.91f,2.8f);
        } else if(v==3) {
            for(int i:new int[]{-1,1}) {
                cuboid(trim,i*1.26f-.43f,8.45f,-2.87f,.87f,1.83f,.55f);
                jewel(0xff422633,i*1.26f,10.45f,-2.91f,.49f);
            }
            jewel(PINK,0,10.88f,-2.91f,.5f);
        } else {
            band(v==1?c:trim,9,4.92f,1.06f,4.93f);
            cuboid(tint(v==1?c:trim,.71f),seam,9.04f,-2.54f,.44f,1.03f,.22f);
            if(v==1) {
                cuboid(tint(trim,.84f),-1.65f,9.27f,-2.59f,3.31f,.43f,.29f);
                jewel(GOLD,s*1.2f,9.49f,-2.6f,.66f);
            }
            if(v==4)flower(trim,0,10.57f,-3.02f,1.8f);
            if(v==5) for(int i=0;i<2;i++) cuboid(trim,-1.3f,10+i*.64f,-2.97f,2.6f,.3f,.21f);
        }
    }
}
