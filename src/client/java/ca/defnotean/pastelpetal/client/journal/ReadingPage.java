package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Spread;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** A local reading copy. Moving around it never sends an action or changes the server's bookmark. */
final class ReadingPage {
    private static final float SCALE=1.5f;
    private static final int STEP=18;
    private record Line(FormattedCharSequence run,String words,int block,int offset,boolean accent){}
    private final List<Line> lines=new ArrayList<>();
    private final Spread page;
    private final int first,last;
    private int x,y,w,h,rows,leaf;
    private boolean choices;
    private int textLeaf,choicesLeaf;

    ReadingPage(Spread page,int first,int last) {
        this.page=page;
        this.first=first;
        this.last=last;
    }

    boolean hasChoices(){return first<last;}
    boolean choices(){return choices;}
    int base(){return y+h-26;}
    int tabX(){return x+w-86;}
    int tabY(){return y+8;}
    boolean canTurn(int step){return leaf+step>=0 && leaf+step<pages();}
    private int pages(){return Math.max(1,Math.ceilDiv(lines.size(),rows));}

    void section(){
        if(choices){choicesLeaf=leaf;leaf=textLeaf;}
        else{textLeaf=leaf;leaf=choicesLeaf;}
        choices=!choices;
        lines.clear();
    }
    void turn(int step){if(canTurn(step))leaf+=step;}

    private void add(Font font,String text,int block,boolean accent) {
        if(text.isBlank())return;
        int offset=0;
        for(var run:font.split(Component.literal(text),(int)((w-46)/SCALE))) {
            StringBuilder words=new StringBuilder();
            run.accept((i,style,point)->{words.appendCodePoint(point);return true;});
            lines.add(new Line(run,words.toString(),block,offset,accent));
            offset+=words.length()+1;
        }
    }

    void layout(Font font,int width,int height){
        // If the GUI scale changes, keep the old first line in view after reflow.
        Line anchor=lines.isEmpty()?null:lines.get(leaf*rows);
        w=Math.min(548,width-16)&~1;
        h=Math.min(404,height-16);
        x=(width-w)/2;
        y=(height-h)/2-1;
        rows=Math.max(1,(h-66)/STEP);
        lines.clear();
        if(choices) {
            add(font,page.heading,0,true);
            for(int i=first;i<last;i++){
                var entry=page.entries.get(i);
                int start=lines.size();
                add(font,entry.label(),1+i*2,true);
                add(font,entry.hint(),2+i*2,false);
                int size=lines.size()-start;
                int left=rows-start%rows;
                if(size<=rows && left<size){
                    // Keep the name and hint together when both fit on a fresh page.
                    for(int pad=0;pad<left;pad++)lines.add(start,new Line(
                        FormattedCharSequence.EMPTY,"",i*2,Integer.MAX_VALUE,false));
                }
            }
        } else {
            add(font,page.title,0,false);
            add(font,page.sub,1,true);
            add(font,page.body,2,false);
            add(font,page.notice,3,true);
        }
        if(anchor!=null)for(int i=0;i<lines.size();i++) {
            var line=lines.get(i);
            if(line.block()>anchor.block() || line.block()==anchor.block() && line.offset()>anchor.offset())break;
            leaf=i/rows;
        }
        leaf=Math.clamp(leaf,0,pages()-1);
    }

    Component narration(){
        var voice=Component.literal((choices?"Choices":"Large text")+", page "+(leaf+1)+" of "+pages()+". ");
        for(int i=leaf*rows;i<Math.min(lines.size(),(leaf+1)*rows);i++)voice.append(lines.get(i).words()+" ");
        return voice;
    }

    void draw(GuiGraphicsExtractor g,Font font,Stationery paper) {
        box(g,x+2,y+4,w,h,0x630e0716);
        box(g,x,y,w,h,paper.edge);
        box(g,x+1,y+1,w-2,h-3,paper.cloth);
        for(int i=5;i<w-7;i+=5){
            g.fill(x+i,y+2,x+i+2,y+3,paper.trim);
            g.fill(x+i,y+h-5,x+i+2,y+h-4,paper.trim);
        }
        box(g,x+5,y+6,w-10,h-12,paper.paper);
        box(g,x+7,y+7,w-14,21,paper.wash);
        sprite(g,choices?"note":"flower",x+12,y+9,15,15);
        g.text(font,choices?"Choices":"Large text",x+31,y+14,paper.ink,false);
        center(g,font,(leaf+1)+" / "+pages(),x+w/2,y+14,paper.ink,w-185);
        boolean shortText=!choices && leaf==0 && lines.size()<=rows-2;
        int gap=shortText?(rows-lines.size())*STEP/3:0;
        for(int i=0;i<rows && i+leaf*rows<lines.size();i++){
            var line=lines.get(i+leaf*rows);
            int px=!choices && (line.block()<2 || shortText && lines.size()<=4)?
                x+(int)((w-font.width(line.run())*SCALE)/2):x+23;
            int py=y+34+i*STEP+gap+(shortText && line.block()>=2?8:0);
            g.pose().pushMatrix();
            g.pose().translate(px,py);
            g.pose().scale(SCALE,SCALE);
            g.text(font,line.run(),0,0,line.accent()?paper.score:paper.ink,false);
            g.pose().popMatrix();
        }
        if(shortText && gap>17){
            int mid=x+w/2,cy=base()-24;
            sprite(g,"star",mid-7,cy-7,14,14);
            for(int i=12;i<46;i+=5){
                g.fill(mid-i-2,cy,mid-i,cy+1,paper.trim);
                g.fill(mid+i,cy,mid+i+2,cy+1,paper.trim);
            }
        }
        g.fill(x+21,base()-4,x+w-21,base()-3,paper.shadow);
    }
}
