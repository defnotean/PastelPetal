package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.fashion.Look;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;

import static ca.defnotean.pastelpetal.client.journal.Sketch.SIZE;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** A local 16-by-16 drawing surface. Only the separate, confirmed map-print operation uses a network packet. */
public final class SketchScreen extends Screen {
    private enum View { DRAW, PATTERNS, LEAVE }
    private final Stationery paper=new Stationery(Camera.theme,Camera.contrast);
    private final Sketch sketch;
    private View view=View.DRAW;
    private int left,top,w,h,cx,right,col,cell,gx,gy,cursor,buttonsTop,stride;
    private boolean grid=true,dragging,keys,unsavedEdit,kept;
    private Button canvas;
    private Film last;
    SketchScreen(Sketch sketch) {
        super(Component.literal("Pocket Sketchpad"));
        this.sketch=sketch;
    }
    private void finishStroke(){dragging=false;sketch.end();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive())minecraft.gui.setScreen(null);
    }
    @Override public void removed(){finishStroke();super.removed();}
    private void show(View next){
        finishStroke();
        view=next;
        keys=false;
        rebuildWidgets();
    }
    @Override public void onClose() {
        finishStroke();
        if(view!=View.DRAW)show(View.DRAW);
        else if(sketch.dirty() || unsavedEdit)show(View.LEAVE);
        else super.onClose();
    }
    private void develop() {
        finishStroke();
        var next=sketch.develop();
        if(last!=null) {
            next.caption=last.caption;
            next.filter=last.filter;next.frame=last.frame;next.corner=last.corner;
            System.arraycopy(last.stickers,0,next.stickers,0,next.stickers.length);
        }
        last=next;
        view=View.DRAW;
        minecraft.gui.setScreen(new CameraScreen(next,this,kept && !sketch.dirty() && !unsavedEdit));
    }
    void resume(boolean saved){unsavedEdit=!saved;minecraft.gui.setScreen(this);}
    void saved(){kept=true;unsavedEdit=false;sketch.markSaved();}
    @Override public Component getNarrationMessage(){
        String tip=switch(view) {
            case DRAW -> "Move across the grid with arrow keys. Space applies your tool. Delete erases. Tab to choose colors and tools. Home returns to the grid.";
            case PATTERNS -> "Choose a starting picture. Undo will restore your drawing.";
            case LEAVE -> "Your sketch is unsaved. Choose Finish to preview and save.";
        };
        return Component.literal("Pocket Sketchpad. "+tip);
    }
    @Override protected void init(){
        finishStroke();
        w=Math.min(448,width-14)&~1;h=Math.min(274,height-16);
        left=(width-w)/2;top=(height-h)/2;col=w/2-30;cx=left+16+col/2;right=left+w/2+14;
        cell=Math.max(1,Math.min(col-4,h-56)/SIZE);
        gx=cx-SIZE*cell/2;gy=top+25+(h-54-SIZE*cell)/2;
        canvas=null;
        if(view==View.DRAW)drawControls();
        else if(view==View.PATTERNS)patternControls();
        else leaveControls();
        addRenderableWidget(new Key(left+w-24,top-2,18,16,"x","Close",this::onClose,()->true));
    }
    private void button(int row,int side,String label,String help,Runnable action,BooleanSupplier selected){
        int x=right+(side==1?col/2+1:0),width=side<0?col:col/2-1;
        addRenderableWidget(new Key(x,buttonsTop+row*stride,width,stride-2,label,help,action,selected));
    }
    private void drawControls(){
        canvas=addRenderableWidget(new Canvas());
        int size=Math.min(col/8,Math.min(22,(h-114)/5));
        size=Math.max(4,size);
        int base=right+(col-8*size)/2;
        for(int i=0;i<Look.RGB.length;i++)addRenderableWidget(new Ink(base+(i%8)*size,top+26+(i/8)*size,size-1,i));
        buttonsTop=top+30+5*size;
        stride=Math.min(27,(top+h-buttonsTop-12)/5);
        for(var tool:Sketch.Tool.values()) {
            int n=tool.ordinal();
            button(n/2,n%2,tool.title,tool.tip,()->sketch.tool=tool,()->sketch.tool==tool);
        }
        button(2,0,"Undo","Ctrl + Z",sketch::undo,()->false);
        button(2,1,"Redo","Ctrl + Y",sketch::redo,()->false);
        button(3,0,"Mirror","Draw on both sides",()->sketch.mirror=!sketch.mirror,()->sketch.mirror);
        button(3,1,"Grid","These lines stay off prints",()->grid=!grid,()->grid);
        button(4,0,"Patterns","Pick a starter or blank page",()->show(View.PATTERNS),()->false);
        button(4,1,"Finish","Review, frame and save",this::develop,()->true);
        describe();
        setFocused(canvas);
    }
    private void patternControls(){
        int size=Math.min(col/3,(h-62)/3);
        int start=right+(col-3*size)/2;
        for(int i=0;i<Patterns.ALL.size();i++)addRenderableWidget(
            new Pattern(start+i%3*size,top+27+i/3*size,size-2,Patterns.ALL.get(i)));
        buttonsTop=top+h-33;stride=20;
        button(0,-1,"Back","Return to drawing",this::onClose,()->true);
    }
    private void leaveControls(){
        buttonsTop=top+h/2-12;stride=24;
        button(0,-1,"Keep drawing","Stay on this page",this::onClose,()->true);
        button(1,-1,"Finish","Review, frame and save",this::develop,()->false);
        button(2,-1,"Discard & close","Lose this unsaved sketch",()->minecraft.gui.setScreen(null),()->false);
    }

    private int hit(double x,double y){
        if(x<gx || y<gy || x>=gx+cell*SIZE || y>=gy+cell*SIZE)return -1;
        return (int)(x-gx)/cell+SIZE*((int)(y-gy)/cell);
    }
    private void describe() {
        if(canvas==null)return;
        canvas.setMessage(Component.literal("Drawing grid, column "+(cursor%SIZE+1)+", row "+(cursor/SIZE+1)+". "
            +Sketch.name(sketch.get(cursor))+". "+sketch.tool.title+" with "+Sketch.name(sketch.ink)+"."));
    }
    private void paint(Sketch.Tool action) {
        sketch.start(cursor,action);sketch.end();keys=true;describe();
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        int at=hit(e.x(),e.y());
        if(view==View.DRAW && at>=0 && (e.isLeftMouse() || e.isRightMouse() || e.isMiddleMouse())) {
            keys=false;setFocused(canvas);cursor=at;
            var tool=e.isRightMouse()?Sketch.Tool.ERASE:e.isMiddleMouse()?Sketch.Tool.PICK:sketch.tool;
            sketch.start(at,tool);
            dragging=tool==Sketch.Tool.DRAW || tool==Sketch.Tool.ERASE;
            describe();
            return true;
        }
        keys=false;
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if(!dragging)return super.mouseDragged(e,dx,dy);
        int at=hit(e.x(),e.y());
        if(at>=0)cursor=at;
        sketch.drag(at);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if(dragging){
            int at=hit(e.x(),e.y());
            if(at>=0){cursor=at;sketch.drag(at);}
            finishStroke();describe();return true;
        }
        return super.mouseReleased(e);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if(view==View.DRAW) {
            if(e.key()==InputConstants.KEY_HOME){
                finishStroke();keys=true;setFocused(canvas);describe();return true;
            }
            if(e.hasControlDown() || e.hasControlDownWithQuirk()){
                if(e.key()==InputConstants.KEY_Z || e.key()==InputConstants.KEY_Y){
                    finishStroke();
                    if(e.key()==InputConstants.KEY_Z && !e.hasShiftDown())sketch.undo();else sketch.redo();
                    describe();return true;
                }
            }
            if(canvas==getFocused() || getFocused()==null) {
                int x=cursor%SIZE,y=cursor/SIZE;
                switch(e.key()) {
                    case InputConstants.KEY_LEFT -> x--;
                    case InputConstants.KEY_RIGHT -> x++;
                    case InputConstants.KEY_UP -> y--;
                    case InputConstants.KEY_DOWN -> y++;
                    case InputConstants.KEY_SPACE,InputConstants.KEY_RETURN -> {paint(sketch.tool);return true;}
                    case InputConstants.KEY_DELETE,InputConstants.KEY_BACKSPACE -> {paint(Sketch.Tool.ERASE);return true;}
                    default -> {return super.keyPressed(e);}
                }
                cursor=Math.clamp(x,0,SIZE-1)+Math.clamp(y,0,SIZE-1)*SIZE;
                keys=true;setFocused(canvas);describe();return true;
            }
        }
        return super.keyPressed(e);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fillGradient(0,0,width,height,0x89271630,0xb7291930);}
    private static void outline(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){
        g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
        g.fill(x,y,x+1,y+h,color);g.fill(x+w-1,y,x+w,y+h,color);
    }
    private void cursor(GuiGraphicsExtractor g,int i,int ink) {
        int x=gx+i%SIZE*cell,y=gy+i/SIZE*cell;
        outline(g,x,y,cell,cell,0xff25172a);
        outline(g,x+1,y+1,cell-2,cell-2,0xffffffff);
        if(cell>=6)g.fill(x+2,y+2,x+cell-2,y+cell-2,ink);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        paper.binding(g,left,top,w,h);
        center(g,font,"Pocket Sketchpad",cx,top+12,paper.ink,col);
        String heading=switch(view){
            case PATTERNS->"Pick a pattern";
            case DRAW->Sketch.name(sketch.ink);
            case LEAVE->"Unsaved sketch";
        };
        if(view==View.DRAW) {
            int mark=right+col/2-font.width(heading)/2-8;
            box(g,mark-8,top+10,12,12,paper.ink);
            box(g,mark-7,top+11,10,10,Sketch.color(sketch.ink));
        }
        center(g,font,heading,right+col/2+(view==View.DRAW?6:0),top+12,paper.ink,col-18);
        int size=cell*SIZE;
        box(g,gx-3,gy-3,size+6,size+6,paper.cloth);
        g.fill(gx-1,gy-1,gx+size+1,gy+size+1,paper.trim);
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){
            int xx=gx+x*cell,yy=gy+y*cell;
            g.fill(xx,yy,xx+cell,yy+cell,Sketch.color(sketch.get(y*SIZE+x)));
        }
        if(grid && view==View.DRAW)for(int i=1;i<SIZE;i++){
            int tone=sketch.mirror && i==SIZE/2?0x9b893d70:0x25351a3f;
            g.fill(gx+i*cell,gy,gx+i*cell+1,gy+size,tone);
            g.fill(gx,gy+i*cell,gx+size,gy+i*cell+1,0x25351a3f);
        }
        int cellAt=keys?cursor:hit(g.mouseX(),g.mouseY());
        String foot=view==View.PATTERNS?"Undo restores your art":view==View.LEAVE?"Only on this device":"Right-click to erase";
        if(cellAt>=0 && view==View.DRAW){
            int ink=sketch.tool==Sketch.Tool.ERASE?Sketch.PAPER:sketch.tool==Sketch.Tool.PICK?sketch.get(cellAt):sketch.ink;
            cursor(g,cellAt,Sketch.color(ink));
            if(sketch.mirror && sketch.tool!=Sketch.Tool.PICK)cursor(g,cellAt/SIZE*SIZE+SIZE-1-cellAt%SIZE,Sketch.color(ink));
            foot=(cellAt%SIZE+1)+", "+(cellAt/SIZE+1)+"  ·  "+Sketch.name(sketch.get(cellAt));
        }
        center(g,font,foot,cx,top+h-21,paper.soft,col);
        if(view==View.LEAVE){
            var lines=font.split(Component.literal("Finish to preview your picture and save it in your private album."),col-6);
            int y=top+28;
            for(var line:lines){
                g.text(font,line,right+(col-font.width(line))/2,y,paper.ink,false);
                y+=10;
            }
        }
        super.extractRenderState(g);
    }

    private final class Canvas extends Button {
        Canvas(){super(gx,gy,SIZE*cell,SIZE*cell,Component.literal("Drawing grid"),
            b->paint(sketch.tool),DEFAULT_NARRATION);}
        @Override protected void extractContents(GuiGraphicsExtractor g){}
    }
    private final class Key extends Button {
        private final BooleanSupplier selected;
        private final String title;
        Key(int x,int y,int w,int h,String label,String tip,Runnable action,BooleanSupplier selected) {
            super(x,y,w,h,Component.literal(label),b->{action.run();describe();},DEFAULT_NARRATION);
            this.selected=selected;title=label;
            setTooltip(Tooltip.create(Component.literal(tip)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean on=selected.getAsBoolean(), hover=isHighlighted();
            boolean available=(!title.equals("Undo")||sketch.canUndo()) && (!title.equals("Redo")||sketch.canRedo());
            box(g,x,y,w,h,hover?paper.trim:on?paper.cloth:paper.wash);
            int color=hover?paper.onTrim:on?0xfffff9ed:available?paper.ink:paper.soft;
            center(g,font,title,x+w/2,y+(h-8)/2,color,w-4);
            if(on && !title.equals("x") && !title.equals("Finish") && title.length()<9) {
                box(g,x+3,y+h/2-1,3,3,hover?paper.cloth:GOLD);
            }
        }
    }
    private final class Ink extends Button {
        private final int id;
        Ink(int x,int y,int size,int id) {
            super(x,y,size,size,Component.literal(Sketch.name(id)),b->{sketch.pick(id);describe();},DEFAULT_NARRATION);
            this.id=id;
            setTooltip(Tooltip.create(Component.literal(Sketch.name(id))));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int x=getX(),y=getY(),s=getWidth();
            box(g,x,y,s,s,isHighlighted()?paper.ink:paper.shadow);
            box(g,x+1,y+1,s-2,s-2,Sketch.color(id));
            g.fill(x+2,y+s-3,x+s-2,y+s-2,0x28200013);
            if(sketch.ink==id){
                outline(g,x,y,s,s,0xff38182f);
                outline(g,x+1,y+1,s-2,s-2,0xffffffff);
                box(g,x+s/2-2,y+s/2-2,5,5,0xff38182f);
                box(g,x+s/2-1,y+s/2-1,3,3,0xffffffff);
            }
        }
    }
    private final class Pattern extends Button {
        private final Patterns.Sample sample;
        Pattern(int x,int y,int size,Patterns.Sample sample) {
            super(x,y,size,size,Component.literal(sample.title()),b->{
                sketch.apply(sample);
                show(View.DRAW);
                Camera.sound(minecraft,"stamp");
            },DEFAULT_NARRATION);
            this.sample=sample;
            setTooltip(Tooltip.create(Component.literal(sample.title())));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int x=getX(),y=getY(),s=getWidth();
            box(g,x,y,s,s,isHighlighted()?paper.cloth:paper.wash);
            int span=s-6;
            for(int i=0;i<SIZE*SIZE;i++){
                int u=i%SIZE,v=i/SIZE;
                g.fill(x+3+u*span/SIZE,y+3+v*span/SIZE,x+3+(u+1)*span/SIZE,y+3+(v+1)*span/SIZE,
                    Sketch.color(sample.get(i)));
            }
            if(sample==Patterns.ALL.getFirst())center(g,font,"+",x+s/2,y+s/2-4,0xff78526b,span);
        }
    }
}
