package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.fashion.Look;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;
import static ca.defnotean.pastelpetal.client.journal.Stationery.box;

/** Four lacquer samples, in the same order as the details on each sleeve. */
final class Manicure {
    private Manicure() {}

    private static void sparkle(GuiGraphicsExtractor g,int x,int y,int color) {
        g.fill(x-2,y,x+3,y+1,color);
        g.fill(x,y-2,x+1,y+3,color);
        g.fill(x-1,y-1,x+2,y+2,color);
    }
    static void draw(GuiGraphicsExtractor g,int cx,int top,int width,int height,Look look) {
        float scale=Math.min(2f,Math.min((width-4)/90f,(height-4)/44f));
        if(scale<=0)return;
        g.pose().pushMatrix();
        g.pose().translate(cx-45*scale,top+height/2f-22*scale-2);
        g.pose().scale(scale,scale);
        // Velvet tray, brass piping and a scalloped edge
        box(g,1,5,88,37,0x4a461f3b);
        box(g,0,2,90,38,0xff582d50);
        box(g,1,3,88,35,0xffe5ac7f);
        box(g,2,4,86,33,0xff4e2948);
        box(g,4,5,82,31,0xff764362);
        for(int x=7;x<84;x+=5){
            g.fill(x,7,x+2,8,0x45ffcfb7);
            g.fill(x,33,x+2,34,0x45ffcfb7);
        }
        sparkle(g,6,6,0xffffe5af);sparkle(g,83,35,0xffffe5af);
        int style=look.get(NAILS);
        for(int i=0;i<4;i++) {
            int x=10+i*18, y=i==0 || i==3 ? 11 : 9;
            int color=style==3 && i%2==0?look.rgb(TRIM):look.rgb(POLISH);
            int edge=0xff351e3e;
            box(g,x-1,y+3,17,21,0x6440173f);
            box(g,x,y+1,15,20,edge);
            box(g,x+2,y,11,22,edge);
            box(g,x+1,y+2,13,18,color);
            box(g,x+3,y+1,9,20,color);
            box(g,x+2,y+3,11,14,0x14ffffff);
            g.fill(x+11,y+3,x+13,y+18,0x240e0020);
            g.fill(x+12,y+4,x+14,y+16,0x220e0020);
            if(style==2 || style==4 && i==2) {
                int tip=style==2?0xfffff2d4:0xffffc759;
                g.fill(x+1,y+15,x+14,y+19,tip);
                g.fill(x+2,y+19,x+13,y+20,tip);
                g.fill(x+4,y+20,x+11,y+21,tip);
                g.fill(x+3,y+15,x+12,y+16,color);
            }
            g.fill(x+3,y+4,x+5,y+11,0x8dffffff);
            g.fill(x+5,y+3,x+8,y+4,0x86ffffff);
            g.fill(x+3,y+12,x+5,y+14,0x5bffffff);
            g.fill(x+3,y+19,x+12,y+20,0x1c1f0628);
            if(style==4 && i==2){
                sparkle(g,x+8,y+8,0xffffd36b);
                g.fill(x+8,y+8,x+9,y+9,0xffffffff);
                g.fill(x+5,y+12,x+7,y+14,0xffffdb8e);
                g.fill(x+11,y+4,x+12,y+5,0xffffe699);
            }
        }
        g.pose().popMatrix();
    }
}
