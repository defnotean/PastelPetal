package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.petalborn.Traits;
import java.util.*;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;

/** The six dressing-room controls are independently cached so a new look never bakes a whole player. */
final class Plumage {
    enum Part { WING, EAR, ANTLERS, MARKS, TAIL, TIP, CROWN }
    private static final Map<Integer,Shape> CACHE=new LinkedHashMap<>(96,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,Shape> e){return size()>192;}
    };
    static Shape get(Part part,int type,int style,int side){
        int key=part.ordinal()|(type<<3)|(Traits.Slot.COLOR.index(style)<<6)|(side<0?1024:0);
        var found=CACHE.get(key);
        if(found!=null)return found;
        var cutter=new Plumage(side,style);
        Shape baked=cutter.cut(part,type);
        CACHE.put(key,baked);
        return baked;
    }
    private final Sculpt m=new Sculpt();
    private final int s,a,b,c,d;
    private Plumage(int sign,int style){
        s=sign;
        a=Traits.color(style,-1);
        b=Traits.color(style,0);
        c=Traits.color(style,1);
        d=blend(b,c,.49f);
    }
    private Shape cut(Part piece,int type){
        switch(piece){
            case WING -> wing(type);
            case EAR -> ear(type);
            case ANTLERS -> antlers(type);
            case MARKS -> marks(type);
            case TAIL -> tail(type,false);
            case TIP -> tail(type,true);
            case CROWN -> crown();
        }
        return m.bake();
    }
    private void row(int color,float x,float y,float width,float h){
        m.box(color,s*x,y,0,width,h,.67f);
    }
    private void vein(int color,float x,float y,float w,float h){
        for(int z:new int[]{-1,1})m.box(color,s*x,y,z*.379f,w,h,.142f);
    }
    private void wing(int which){
        switch(which){
            case 1 -> {
                for(int k=0;k<6;k++){
                    float x=1.53f+k*1.76f,y=-.56f-k*1.31f;
                    float height=2.62f+1.69f*Math.min(k,5-k);
                    row(k<2?a:k==5?d:b,x,y,1.76f,height);
                    vein(k==5?WHITE:c,x,y-.33f,1.76f,.86f);
                    if(k>0 && k<5)vein(d,x,y-height*.5f+.51f,1.76f,.83f);
                    if(k<5){
                        float h=2.51f+Math.min(k,4-k)*1.39f;
                        row(k<2?b:d,x-.36f,1.06f+k*1.43f,1.76f,h);
                        vein(c,x-.36f,1.35f+k*1.43f,1.68f,.59f);
                    }
                }
                m.glow(true).star(WHITE,s*8.33f,-5.29f,0,2.53f);
            }
            case 2 -> {
                for(int i:new int[]{-1,1})for(int k=0;k<6;k++){
                    float u=1.45f+k*2.01f-(i>0?.26f*k:0);
                    float v=i*(1.21f+k*(i>0?.97f:.77f));
                    float h=1.94f+.62f*Math.min(k,5-k);
                    row(k<1?a:k<4?d:c,u,v,i>0?1.75f:2.01f,h);
                    vein(k<3?b:WHITE,u,v-.14f,i>0?1.75f:2.01f,.56f);
                }
            }
            case 3,4 -> {
                boolean moth=which==4;
                for(int j=0;j<2;j++){
                    float height=j==0?-1:1;
                    for(int k=0;k<6;k++){
                        float x=1.23f+k*1.88f;
                        if(j==1 && k==5)break;
                        float y=height*(1.82f+k*(j==0?.81f:.78f));
                        float h=(j==1?2.61f:3.84f)+1.58f*Math.min(k,j==1?4-k:5-k);
                        row(a,x,y,1.88f,h);
                        if(k!=5)vein(j==0?b:d,x,y,1.71f,h-1.03f);
                    }
                }
                for(int delta:new int[]{-1,1}){
                    m.box(c,s*7.42f,-4.46f,.48f*delta,3.22f,3.22f,.19f);
                    m.box(moth?GOLD:a,s*7.42f,-4.4f,.61f*delta,1.71f,1.76f,.21f);
                    m.box(c,s*6.63f,4.31f,.44f*delta,1.71f,1.78f,.22f);
                    for(int k=0;k<4;k++)m.bead(c,s*(4.31f+k*1.86f),-6.24f-k*.54f,.46f*delta,.74f);
                }
                if(moth){
                    for(int k=0;k<5;k++){
                        row(k==4?c:b,8.51f-k*.56f,6.96f+1.4f*k,1.62f,1.4f);
                    }
                    m.glow(true).star(WHITE,s*5.84f,13.94f,0,2.42f);
                }
            }
            case 5 -> {
                for(int j=0;j<4;j++){
                    float x=2.2f+j*2.49f,y=1.75f-j*.98f;
                    m.box(j==1?b:d,x*s,y,0,3.1f,4.26f,2.11f);
                    m.box(c,x*s,y-1.82f,0,2.53f,2.21f,2.25f);
                    m.box(WHITE,x*s,y-3.25f,0,1.91f,1.23f,2.01f);
                }
                m.glow(true).star(GOLD,7.14f*s,4,0,2.72f);
                m.bead(c,4.1f*s,5.74f,0,1.05f);
            }
            case 6 -> {
                for(int j=0;j<5;j++){
                    int n=j==2?5:j%2==0?4:6;
                    for(int k=0;k<n;k++){
                        float x=1.59f+(1.59f-.36f*Math.abs(j-2))*k;
                        float y=(j-2)*(1.25f+k*1.07f);
                        float h=k==n-1?1.1f:1.91f;
                        row(k<2?a:k<n-1?b:c,x,y,1.55f,h);
                        if(k>0 && k<n-1)vein(d,x,y-.39f,1.52f,.7f);
                    }
                }
                m.glow(true).star(WHITE,s*8.91f,0,0,2.63f);
            }
            case 7 -> {
                for(int k=0;k<6;k++){
                    float x=1.55f+k*1.58f,y=2.15f-k*1.64f;
                    row(k>3?c:d,x,y,2.25f,6.2f);
                    row(b,x-.68f,y+3.14f,1.23f,2.16f);
                    vein(WHITE,x,y-1,1.14f,4.11f);
                }
                m.glow(true).star(GOLD,s*9.68f,-10.5f,0,3.07f).star(c,s*6.3f,4.64f,0,1.88f);
            }
        }
    }
    private void ear(int which){
        switch(which){
            case 1,2 -> {
                boolean fox=which==2;
                float tip=fox?-4.65f:-3.32f;
                m.box(a,0,-.42f,0,3.32f,2.84f,2.02f);
                m.box(b,0,-1.53f,0,3.17f,2.18f,2.06f);
                m.box(b,.23f*s,tip*.67f,0,2.12f,fox?2.66f:1.61f,1.92f);
                m.box(fox?a:b,.49f*s,tip,0,1.16f,1.54f,1.69f);
                m.box(c,0,-1.22f,-1.05f,1.96f,1.74f,.2f);
                m.box(d,.22f*s,-2.47f,-.99f,.88f,fox?1.93f:.96f,.19f);
            }
            case 3,4 -> {
                boolean round=which==4;
                m.box(b,1.26f*s,0,0,round?3.39f:4.71f,2.42f,2.16f);
                m.box(b,1.37f*s,-.28f,0,2.43f,3.41f,2.11f);
                m.box(c,1.37f*s,.12f,-1.13f,round?1.89f:2.91f,1.55f,.24f);
                if(!round)m.box(a,3.78f*s,-.53f,0,1.77f,1.66f,1.94f);
            }
            case 5,6 -> {
                for(int i=0;i<(which==6?3:1);i++)for(int j=0;j<3;j++){
                    float x=1.14f+j*.88f,y=j*(i-1.32f)*.89f;
                    m.box(j<2?b:c,x*s,y,j*.83f,1.41f,j==1?2.47f:1.79f,1.25f);
                }
                m.glow(true).bead(c,.65f*s,1.27f,-.72f,.89f);
            }
            case 7 -> {
                m.box(a,0,-2,0,.49f,4.7f,.54f);
                m.box(a,0,-4.42f,-.47f,.52f,.63f,1.28f);
                m.glow(true).bead(b,0,-4.52f,-1.27f,1.7f).bead(c,0,-4.88f,-1.78f,1.01f);
            }
        }
    }

    private void antlers(int which){
        if(which==6){
            m.box(CREAM,0,-1.09f,0,1.27f,2.51f,1.23f);
            m.box(b,0,-2.35f,0,3.82f,1.25f,3.71f);
            m.box(a,0,-3.19f,0,2.11f,.71f,2.31f);
            m.box(c,.49f*s,-2.42f,-1.91f,.68f,.72f,.23f);
            m.bead(c,-.7f*s,-3.42f,-.67f,.84f);
            return;
        }
        if(which==1){
            m.box(TEAL,0,-.53f,0,.6f,2.31f,.52f);
            m.box(MINT,.76f*s,-1.71f,0,2.31f,1.4f,1.62f);
            m.bead(c,1.47f*s,-2.43f,0,1.21f);
            return;
        }
        if(which==5){
            for(int j=0;j<6;j++){
                double angle=(j-2.5)*.57;
                float x=1.98f*(float)Math.cos(angle),y=-2.61f+2.66f*sine(angle);
                m.box(j==5?c:GOLD,s*x,y,0,1.42f,1.53f,.96f);
            }
            m.glow(true).star(c,.39f*s,-3.15f,-.41f,1.35f);
            return;
        }
        boolean ice=which==4;
        m.box(a,s*.38f,-.44f,0,1.35f,2.54f,1.37f);
        m.box(ice?b:a,s*1.61f,-1.76f,.06f,2.62f,1.3f,1.27f);
        m.box(ice?d:b,2.83f*s,-3.37f,.11f,1.21f,3.8f,1.31f);
        m.box(b,s*1.44f,-3.02f,-.21f,1.06f,2.18f,1.29f);
        m.box(ice?d:b,s*3.83f,-3.42f,0,1.63f,1.21f,1.36f);
        m.box(c,s*4.74f,-4.23f,.04f,1.01f,2.38f,1.12f);
        m.box(c,s*2.69f,-5.7f,0,.92f,1.94f,1.21f);
        m.box(c,s*1.06f,-4.26f,-.13f,.92f,.96f,1.11f);
        if(which==2){
            m.flower(ROSE,CREAM,s*3.48f,-3.81f,-.91f,.84f);
            m.box(MINT,s*.45f,-2.25f,-.41f,1.56f,1.21f,.89f);
        }else if(which==7){
            m.glow(true).star(LILAC,s*2.72f,-6.4f,0,2.67f);
            m.bead(MINT,s*4.67f,-6.93f,-.07f,.95f);
            m.bead(CREAM,s*1.03f,-5.29f,.09f,.74f);
        }
    }
    private void marks(int which){
        m.glow(true);
        switch(which){
            case 1 -> {
                for(int k=0;k<3;k++)m.bead(k==2?c:b,s*(2.01f+k*.69f),-2.59f-(k%2)*.41f,-4.54f,.32f);
            }
            case 2 -> {
                m.star(c,s*3.02f,-2.49f,-4.49f,1.62f);
                m.bead(d,1.86f*s,-2.41f,-4.53f,.38f);
            }
            case 3 -> {
                for(int k=0;k<3;k++)m.box(k==2?c:b,s*(2.5f+k*.46f),-2.59f+.46f*k,-4.52f,.92f,.32f,.22f);
            }
            case 4 -> {
                for(int j=0;j<2;j++)m.box(j==0?d:c,3.41f*s,-2.61f+j*.71f,-4.53f,2.08f,.25f,.22f);
            }
            case 5 -> {
                m.box(b,s*3.55f,-2.18f,-4.52f,.33f,1.89f,.23f);
                m.bead(c,s*3.11f,-2.16f,-4.49f,.59f);
                m.bead(MINT,s*3.8f,-3.09f,-4.51f,.51f);
            }
            case 6 -> {
                m.bead(b,s*3.61f,-2.53f,-4.42f,.64f);
                m.bead(c,s*2.98f,-2.07f,-4.45f,.57f);
                m.bead(d,s*2.42f,-2.67f,-4.45f,.51f);
            }
            case 7 -> {
                m.box(c,s*3.17f,-2.46f,-4.46f,.45f,1.41f,.24f);
                m.box(b,s*2.48f,-2.88f,-4.49f,.59f,.86f,.24f);
            }
        }
    }
    private void tail(int which,boolean tip){
        switch(which){
            case 1,6 -> m.box(tip?c:b,0,1.61f,0,1.48f,3.41f,1.48f);
            case 2,3 -> {
                float w=which==3?2.96f:3.82f;
                m.box(tip?c:b,0,1.59f,0,w,3.42f,w);
                m.box(tip?WHITE:d,0,1.56f,w*.44f,w*.7f,3.22f,w*.25f);
                if(tip)m.box(c,0,3.51f,0,w*.57f,1.35f,w*.6f);
            }
            case 4 -> {
                float w=tip?1.92f:2.89f;
                m.box(tip?a:b,0,1.67f,0,w,3.63f,w*.82f);
                m.box(d,0,1.58f,w*.38f,w*.69f,3.63f,.38f);
            }
            case 5 -> {
                if(!tip){
                    m.box(b,0,1.51f,0,3.11f,3.34f,2.41f);
                    m.box(d,0,1.72f,1.21f,2.31f,1.11f,.41f);
                    m.bead(c,0,2.21f,1.24f,.77f);
                    return;
                }
                for(int sign:new int[]{1,-1}){
                    for(int k=0;k<4;k++){
                        m.box(k==3?c:d,sign*(.79f+k*1.22f),1.31f+k*.84f,0,1.24f,k==3?1.91f:3.04f,.93f);
                        m.bead(b,sign*(.84f+k*1.21f),1.61f+k*.81f,.42f,.72f);
                    }
                }
            }
            case 7 -> {
                m.box(b,0,1.47f,0,1.68f,3.31f,.54f);
                m.box(c,.63f,1.47f,.27f,.39f,3.31f,.17f);
                if(tip)m.glow(true).star(c,0,3.67f,.16f,2.31f);
            }
        }
    }
    private void crown(){
        m.glow(true);
        for(int k=0;k<9;k++){
            double t=k*2*Math.PI/9;
            float x=sine(t)*3.33f,z=-sine(Math.PI*.5+t)*3.33f;
            m.bead(k%3==0?GOLD:c,x,0,z,.77f);
            if(k%3==0)m.star(c,x,-1.28f,z,1.51f);
        }
    }
}
