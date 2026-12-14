package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Spread;
import ca.defnotean.pastelpetal.petalborn.Origin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** Illustrated chapter plates. All motion is page-local and never delays navigation. */
final class RitualArt {
    private RitualArt(){}
    static void draw(GuiGraphicsExtractor g,Spread page,Stationery paper,int x,int y,int col,int height,int ticks){
        boolean ceremony=page.art.equals("origins/awakening");
        var origin=ceremony?Origin.find(page.preview):null;
        int w=Math.max(6,Math.min(col-4,(height-3)*12/7)),h=w*7/12,left=x-w/2,top=y+(height-h)/2-1;
        box(g,left-2,top-2,w+4,h+4,paper.ink);
        box(g,left-1,top-1,w+2,h+2,0xffffd796);
        sprite(g,ceremony?"origins/twilight":page.art,left,top,w,h);
        int age=page.simple?60:ticks;
        if(origin!=null){
            double t=Math.min(1,age/27.0);
            double rise=Math.pow(1-t,3);
            int size=(int)(w*(.292-.175*rise));
            int cy=top+(int)(h*(.393+.27*rise)+(page.simple?0:Math.sin(age*.095)*h*.016));
            sprite(g,origin.seal(),x-size/2,cy-size/2,size,size);
            for(int i=0;i<8;i++){
                double phi=age*.022+i*Math.PI/4;
                int xx=x+(int)(Math.sin(phi)*w*.195);
                int yy=cy+(int)(Math.cos(phi)*h*.135);
                spark(g,xx,yy,i%3==0?2:1,0xffffe69b);
            }
        }
        if(!page.simple && h>30){
            for(int i=0;i<9;i++){
                double t=((i*79+age)%114)/114.;
                int xx=left+(int)(w*(.06+.11*i+.022*Math.sin(i+t*6)));
                int yy=top+(int)(h*(.91-t*.57-.21*(i%2)));
                int alpha=(int)(215*Math.sin(t*Math.PI));
                if(alpha<30 || !ceremony && i>2 && i<6)continue;
                spark(g,xx,yy,alpha>190?1:0,(alpha<<24)|0xfff8cb);
            }
        }
    }
    private static void spark(GuiGraphicsExtractor g,int x,int y,int r,int color){
        g.fill(x-r,y,x+r+1,y+1,color);
        if(r>0)g.fill(x,y-r,x+1,y+r+1,color);
    }
}
