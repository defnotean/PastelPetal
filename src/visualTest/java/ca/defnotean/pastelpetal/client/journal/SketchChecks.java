package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.fashion.Look;
import java.io.IOException;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public final class SketchChecks {
    private SketchChecks(){}
    private static void check(boolean pass,String label){
        if(!pass)throw new AssertionError(label);
    }
    private static void compare(Sketch a, Sketch b){
        for(int i=0;i<256;i++)check(a.get(i)==b.get(i),"Sketch differs at "+i+": "+a.get(i)+" vs "+b.get(i));
    }
    private static Sketch starter(String title){
        var s=new Sketch();
        s.apply(Patterns.ALL.stream().filter(p->p.title().equals(title)).findFirst().orElseThrow());
        return s;
    }
    public static void exercise(){
        var unique=new HashSet<String>();
        for(var sample:Patterns.ALL){
            check(sample.image().length()==256 && unique.add(sample.image()),"Duplicate or invalid pattern "+sample.title());
            var s=starter(sample.title());
            for(int i=0;i<256;i++)check(s.get(i)>=0 && s.get(i)<Look.RGB.length,"Ink outside palette");
            compare(s,Sketch.from(s.develop()));
            if(!sample.title().equals("Blank")){
                check(s.dirty() && s.canUndo(),"Pattern undo");
                s.undo();check(!s.dirty() && !s.canUndo(),"Revert to blank");
                s.redo();compare(s,starter(sample.title()));
            }
        }
        check(unique.size()==9,"Pattern count");
        var s=new Sketch();
        for(int i=0;i<Look.RGB.length;i++){s.pick(i);s.start(i,Sketch.Tool.DRAW);s.end();}
        compare(s,Sketch.from(s.develop()));
        s=new Sketch();s.pick(8);s.start(8,Sketch.Tool.DRAW);s.drag(248);s.end();
        s.pick(16);s.start(0,Sketch.Tool.FILL);
        for(int i=0;i<256;i++)check(s.get(i)==(i%16<8?16:i%16==8?8:Sketch.PAPER),"Flood boundary "+i);
        s.undo();s.undo();check(!s.dirty() && !s.canUndo() && s.canRedo(),"Grouped stroke");
        s.mirror=true;s.start(17,Sketch.Tool.DRAW);s.drag(225);s.end();
        check(!s.canRedo(),"New drawing clears redo");
        for(int i=1;i<=14;i++)check(s.get(16*i+1)==16 && s.get(16*i+14)==16,"Mirrored stroke");
        s.markSaved();s.start(17,Sketch.Tool.ERASE);s.end();
        check(s.dirty() && s.get(17)==Sketch.PAPER && s.get(30)==Sketch.PAPER,"Mirrored eraser");
        s.undo();check(!s.dirty(),"Return to saved state");
        s.pick(12);s.start(17,Sketch.Tool.PICK);
        check(s.ink==16 && s.tool==Sketch.Tool.DRAW && !s.dirty(),"Eyedropper");
        s.mirror=false;s.start(0,Sketch.Tool.DRAW);s.drag(-1);s.drag(255);s.end();
        check(s.get(255)==16 && s.get(0)==16 && s.get(119)==Sketch.PAPER,"No line across a gap");
        for(int i=0;i<100;i++){s.pick(i%2+4);s.start(0,Sketch.Tool.DRAW);s.end();}
        int count=0;
        while(s.canUndo()){count++;s.undo();}
        check(count==Sketch.HISTORY,"Undo history is bounded");
    }
    private static MouseButtonEvent event(Button grid,int i,int button){
        int cell=grid.getWidth()/16;
        return new MouseButtonEvent(grid.getX()+(i%16+.5)*cell,grid.getY()+(i/16+.5)*cell,new MouseButtonInfo(button,0));
    }
    public static void stroke(Minecraft mc,int from,int to,int button){
        var s=(SketchScreen)mc.gui.screen();
        var grid=s.children().stream().filter(c->c instanceof Button b && b.getMessage().getString().startsWith("Drawing grid"))
            .map(c->(Button)c).findFirst().orElseThrow();
        var start=event(grid,from,button);var end=event(grid,to,button);
        check(s.mouseClicked(start,false),"Start a stroke");
        if(from!=to)check(s.mouseDragged(end,end.x()-start.x(),end.y()-start.y()),"Drag a stroke");
        s.mouseReleased(end);
    }
    public static int saved(Minecraft mc){
        try{return Film.roll(mc).size();}catch(IOException x){throw new AssertionError(x);}
    }
    public static void captions(Minecraft mc,int originals,String first,String second){
        try{
            var files=Film.roll(mc);
            check(files.size()==originals+1,"Save a new copy of the edited photo");
            check(Film.open(files.get(1)).caption.equals(first),"Changed original caption");
            check(Film.open(files.getFirst()).caption.equals(second),"New caption not saved");
        }catch(IOException e){throw new AssertionError(e);}
    }
    public static void matches(Minecraft mc,int before,boolean edited){
        try{
            var files=Film.roll(mc);
            check(files.size()==before+(edited?2:1),"Expected only explicit album saves");
            var expected=starter("Moth");
            var original=Film.open(files.get(edited?1:0));
            check(original.caption.equals("Moth in the garden"),"Original drawing caption");
            compare(expected,Sketch.from(original));
            if(edited){
                expected.pick(2);expected.mirror=true;expected.start(17,Sketch.Tool.DRAW);expected.drag(225);expected.end();
                expected.start(17,Sketch.Tool.ERASE);expected.end();
                expected.start(18,Sketch.Tool.DRAW);expected.end();
                compare(expected,Sketch.from(Film.open(files.getFirst())));
            }
        }catch(IOException e){throw new AssertionError(e);}
    }
}
