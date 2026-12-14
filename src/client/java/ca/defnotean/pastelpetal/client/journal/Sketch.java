package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.fashion.Look;
import java.util.*;

/** The drawing and its history never leave this client. Each continuous pencil stroke is one undo step. */
final class Sketch {
    static final int SIZE=16, PAPER=1, HISTORY=64;
    enum Tool {
        DRAW("Draw","Drag a line. Right-click erases."),ERASE("Erase","Restore the paper color."),
        FILL("Fill","Color the connected area."),PICK("Pick","Sample an ink from the page.");
        final String title,tip;
        Tool(String title,String tip){this.title=title;this.tip=tip;}
    }
    private final Deque<byte[]> past=new ArrayDeque<>(),future=new ArrayDeque<>();
    private byte[] cells=new byte[SIZE*SIZE];
    private byte[] before,original;
    private int end=-1;
    private int held;
    int ink=8;
    boolean mirror;
    Tool tool=Tool.DRAW;
    Sketch(){Arrays.fill(cells,(byte)PAPER);original=cells.clone();}
    static int color(int shade){return 0xff000000|Look.RGB[shade];}
    static String name(int shade){return Look.Slot.BASE.options.get(shade);}
    int get(int i){return cells[i];}
    boolean dirty(){return !Arrays.equals(original,cells);}
    void markSaved(){original=cells.clone();}
    boolean canUndo(){return !past.isEmpty();}
    boolean canRedo(){return !future.isEmpty();}
    static Sketch from(Film photo) {
        var sketch=new Sketch();
        var samples=photo.samples(SIZE);
        for(int k=0;k<samples.length;k++) {
            int p=samples[k],best=Integer.MAX_VALUE;
            for(int i=0;i<Look.RGB.length;i++) {
                int q=color(i);
                int dr=(q>>16&255)-(p>>16&255),dg=(q>>8&255)-(p>>8&255),db=(q&255)-(p&255);
                int distance=dr*dr*3+dg*dg*5+db*db*2;
                if(distance<best){best=distance;sketch.cells[k]=(byte)i;}
            }
        }
        sketch.markSaved();
        return sketch;
    }
    Film develop() {
        end();
        int n=Film.SIDE;
        int[] pixels=new int[n*n];
        for(int y=0;y<n;y++)for(int x=0;x<n;x++)
            pixels[y*n+x]=color(get(y*SIZE/n*SIZE+x*SIZE/n));
        return new Film(pixels);
    }
    void pick(int next){
        if(next<0 || next>=Look.RGB.length)return;
        ink=next;
        if(tool!=Tool.FILL)tool=Tool.DRAW;
    }
    void start(int cell,Tool tool){
        end();
        if(cell<0 || cell>=cells.length)return;
        if(tool==Tool.PICK){pick(get(cell));this.tool=Tool.DRAW;return;}
        before=cells.clone();
        held=tool==Tool.ERASE?PAPER:ink;
        if(tool==Tool.FILL){
            flood(cell);
            if(mirror)flood(opposite(cell));
            end();
        } else {
            end=cell;point(cell);
        }
    }
    private static int opposite(int cell){return cell/SIZE*SIZE+SIZE-1-cell%SIZE;}
    private void point(int cell) {
        cells[cell]=(byte)held;
        if(mirror)cells[opposite(cell)]=(byte)held;
    }
    void drag(int next) {
        if(before==null || next==end)return;
        if(next<0 || next>=cells.length){end=-1;return;}
        if(end<0){end=next;point(next);return;}
        int x=end%SIZE,y=end/SIZE;
        int dx=next%SIZE-x,dy=next/SIZE-y;
        int steps=Math.max(Math.abs(dx),Math.abs(dy));
        for(int k=1;k<=steps;k++)point((y+Math.round((float)(dy*k)/steps))*SIZE+x+Math.round((float)(dx*k)/steps));
        end=next;
    }
    private void flood(int cell) {
        int old=get(cell);
        if(old==held)return;
        var work=new ArrayDeque<Integer>();
        work.add(cell);
        while(!work.isEmpty()) {
            int i=work.removeFirst();
            if(get(i)!=old)continue;
            cells[i]=(byte)held;
            if(i>=SIZE)work.add(i-SIZE);
            if(i+SIZE<cells.length)work.add(i+SIZE);
            if(i%SIZE>0)work.add(i-1);
            if(i%SIZE<SIZE-1)work.add(i+1);
        }
    }
    void end(){
        if(before!=null && !Arrays.equals(before,cells)){
            past.push(before);future.clear();
            if(past.size()>HISTORY)past.removeLast();
        }
        end=-1;before=null;
    }
    void apply(Patterns.Sample sample){
        end();before=cells.clone();
        for(int i=0;i<cells.length;i++)cells[i]=(byte)sample.get(i);
        end();
    }
    void undo(){
        end();
        if(canUndo()){future.push(cells);cells=past.pop();}
    }
    void redo(){
        end();
        if(canRedo()){past.push(cells);cells=future.pop();}
    }
}
