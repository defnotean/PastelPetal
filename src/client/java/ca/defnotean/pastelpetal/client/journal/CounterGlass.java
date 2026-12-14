package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.cafe.Blend.Finish;
import ca.defnotean.pastelpetal.cafe.Blend.Flavor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** The worktop uses a 192 by 144 pixel plane. Pouring and stirring move independently of screen ticks. */
final class CounterGlass {
    private final DrinkDraft draft;
    private final boolean still;
    private final long opened=System.nanoTime();
    private long action;
    private double duration;
    private Flavor poured;
    private Finish mixing;
    private boolean garnish;

    CounterGlass(DrinkDraft draft,boolean still){this.draft=draft;this.still=still;}

    void pour(Flavor syrup){begin(.55);poured=syrup;}
    void finish(Finish style){begin(style==Finish.LAYER?.52:.93);mixing=style;}
    void garnish(){begin(.36);garnish=true;}
    void cancel(){begin(0);}
    private void begin(double seconds){
        poured=null;
        mixing=null;
        garnish=false;
        duration=seconds;
        action=System.nanoTime();
    }
    private static void art(GuiGraphicsExtractor g,String sprite,int x,int y,int w,int h){
        sprite(g,"mixing/"+sprite,x,y,w,h);
    }
    private static int solid(int rgb){return rgb|0xff000000;}
    private static int round(double v){return (int)Math.round(v);}
    private static int tint(int a,int b,double fraction){return solid(Blend.mix(a,b,fraction));}
    private static double ease(double v){v=Math.clamp(v,0,1);return v*v*(3-2*v);}
    private static void sparkle(GuiGraphicsExtractor g,int x,int y,int size){
        g.fill(x-size,y,x+size+1,y+1,0xfffff4ae);
        g.fill(x,y-size-1,x+1,y+size+2,0xffffffff);
    }
    void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean target){
        long now=System.nanoTime();
        double t=still?0:(now-opened)/1e9;
        double f=still || duration==0?1:Math.min(1,(now-action)/1e9/duration);
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate(x,y);
        pose.scale(w/192f,h/144f);
        art(g,"counter",0,0,192,144);
        int cat=draft.full() && (still || f<1 || t%8<2.3)?2:!still && t%4.2>4?1:0;
        art(g,"cat"+cat,1,61,48,48);
        if(!still){
            for(int i=0;i<4;i++){
                double wave=Math.sin(t*2.2+i*1.8);
                if(wave>.15)sparkle(g,39+37*i,38+(13*i)%18,wave>.72?2:1);
            }
        }
        if(target){
            for(int i=0;i<4;i++)sparkle(g,56+i%2*79,55+i/2*55,4);
        }
        pose.pushMatrix();
        pose.translate(48,23);
        boolean shake=mixing==Finish.SHAKE && f<1;
        if(shake){
            double wave=Math.sin(Math.PI*f);
            pose.translate(48+round(Math.sin(8*Math.PI*f)*8*wave),54-round((10+Math.cos(8*Math.PI*f)*5)*wave));
            pose.rotate((float)(Math.sin(8*Math.PI*f)*.20*wave));
            pose.translate(-48,-54);
        }
        if(draft.cup().equals("leaf"))art(g,"handle",0,0,96,112);
        art(g,"behind",0,0,96,112);
        int top=82-12*draft.size();
        if(poured!=null && f<1)top+=round(12*(1-ease((f-.17)*1.48)));
        liquid(g,t,f,top);
        if(draft.full() && !shake && !(poured!=null && f<.9) && !(mixing==Finish.SWIRL && f<.9)){
            int offset=garnish?-round(16*(1-ease(f*1.2))):0;
            art(g,"top_"+draft.top(),0,offset,96,112);
        }
        art(g,"badge_"+draft.cup(),0,0,96,112);
        art(g,"reflection",0,0,96,112);
        if(f<1){
            if(shake){
                box(g,18,26,60,11,0xff61384e);
                box(g,20,28,56,7,0xffd0617b);
                box(g,29,21,38,8,0xff72364b);
                box(g,30,22,36,6,0xfffeb282);
                g.fill(23,29,73,30,0xffffeabd);
            }
            if(mixing==Finish.SWIRL)spoon(g,f,top);
            if(poured!=null)stream(g,top,f);
            if(mixing==Finish.LAYER || garnish){
                sparkle(g,15,52-round(f*18),3);
                sparkle(g,77,33-round(f*13),2);
            }
        }
        pose.popMatrix();
        pose.popMatrix();
    }

    private int base(){
        return switch(draft.base()){
            case "coffee" -> 0x955135;
            case "tea" -> 0xe59d37;
            case "soda" -> 0x77d4e0;
            default -> 0xfff1d5;
        };
    }
    private static int extent(int y){return 24-(y-34)/9;}
    private void liquid(GuiGraphicsExtractor g,double t,double f,int top){
        int n=draft.size();
        int base=base();
        int a=n==0?base:Blend.tint(draft.first(),draft.base());
        int b=draft.second()==null?a:Blend.tint(draft.second(),draft.base());
        int average=Blend.mix(a,b,draft.amount(draft.second())/(double)Math.max(n,1));
        int cut=90-round((90-top)*(draft.amount(draft.first())/(double)Math.max(1,n)));
        var style=draft.full()?draft.finish():Finish.LAYER;
        boolean swirling=style==Finish.SWIRL;
        boolean shaken=style==Finish.SHAKE;
        if(shaken)average=draft.recipe().blend().shakenTint(draft.base());
        double blend=shaken?(mixing==Finish.SHAKE?ease(f*1.6):1):0;
        double spin=mixing==Finish.SWIRL && f<1?Math.sin(Math.PI*f)*11:0;
        int split=90-cut;
        if(swirling){
            // Interleaving ribbons. Their widths depend on the split in the recipe.
            for(int col=-24;col<24;col++){
                int lo=Math.min(90,34+(24-(col<0?-col:col+1)+1)*9);
                int phase=round(Math.sin(col*.115+t*.6+spin*.2)*3.4+col*.095+spin);
                for(int y=top;y<lo;){
                    int r=Math.floorMod(y+phase,24);
                    int d=split*24/(90-top);
                    int next=Math.min(lo,y+(r<d?d:24)-r);
                    g.fill(48+col,y,49+col,next,solid(r<d?a:b));
                    if(next<lo)g.fill(48+col,next-1,49+col,next,solid(average));
                    y=next;
                }
            }
        }
        for(int y=top;y<90;){
            int half=extent(y);
            int next=Math.min(90,34+(25-half)*9);
            if(y<cut)next=Math.min(next,cut);
            int color=y<cut?b:a;
            if(!swirling)g.fill(48-half,y,48+half,next,tint(color,average,blend));
            g.fill(48-half,y,51-half,next,0x22602248);
            g.fill(45+half,y,48+half,next,0x33602248);
            g.fill(51-half,y,53-half,next,0x21ffffff);
            if(!swirling && !shaken && y==cut && y>top && n>1){
                g.fill(48-half,y,48+half,y+1,tint(b,0xffefdc,.66));
                g.fill(55-half,y+1,41+half,y+2,0x8cffe9c8);
            }
            y=next;
        }
        int half=extent(top);
        int foam=tint(base,0xfffbe6,shaken?.73:.35);
        box(g,48-half,top-2,half*2,5,foam);
        box(g,51-half,top-3,half*2-6,4,solid(base));
        if(shaken){
            for(int j=0;j<8;j++)box(g,48-half+j*5+1,top-3+j%2,7,4+(j*7)%3,foam);
        }
        g.fill(41,top-1,53,top,0xccfffdec);
        if(n>0 || draft.base().equals("soda")){
            int bubbles=shaken || draft.base().equals("soda")?13:4;
            for(int i=0;i<bubbles;i++){
                int by=86-(int)((t*(7+i%3*4)+i*17)%(84-top));
                int bx=34+(i*13)%28+round(Math.sin(i+t*1.7));
                int s=i%4==0?2:1;
                g.fill(bx,by,bx+s,by+s,0xabffffff);
            }
        }
    }

    private void spoon(GuiGraphicsExtractor g,double f,int top){
        double angle=4*Math.PI*f;
        int x=48+round(13*Math.sin(angle));
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate(x,top+round(Math.cos(angle)*3));
        pose.rotate((float)(Math.sin(angle)*.28));
        art(g,"spoon",-8,-36,16,46);
        pose.popMatrix();
        g.fill(x-3,top+2,x+4,top+7,0x78f49a82);
    }
    private void stream(GuiGraphicsExtractor g,int top,double f){
        int x=49;
        double tilt=ease(f*6)*(1-ease((f-.77)*4.5));
        int left=x-15-round((1-tilt)*21);
        int y=1-round(6*tilt);
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate(left,y);
        pose.rotate((float)(1.99*tilt));
        art(g,poured.key(),-19,-19,38,38);
        pose.popMatrix();
        if(f<.13 || f>.94)return;
        int start=2+round((top-1)*ease((f-.72)*4.7));
        int end=3+round((top-2)*ease((f-.13)*5));
        if(end>start){
            g.fill(x-2,start,x+2,end,solid(poured.rgb));
            g.fill(x-1,start,x,end,tint(poured.rgb,0xffffff,.56));
        }
        if(f>.33){
            int spread=round(5+f*7);
            int splash=top-3-round(5*Math.sin((f-.33)*Math.PI/.61));
            box(g,x-spread,splash,3,3,solid(poured.rgb));
            box(g,x+spread,splash-2,3,4,tint(poured.rgb,0xffffff,.35));
        }
    }
}
