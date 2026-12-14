package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Spread;
import ca.defnotean.pastelpetal.season.Board;
import ca.defnotean.pastelpetal.season.Festival;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import static ca.defnotean.pastelpetal.season.Board.Glyph.*;

/** No access to the shuffle, notes, matching pairs or solution. Read the exact faces and text sent to a player. */
public final class TableChecks {
    public static Spread.Table board(ClientGameTestContext ctx){
        return ctx.computeOnClient(mc->{
            if(mc.gui.screen() instanceof FestivalScreen s)return s.visible();
            throw new AssertionError("Expected a festival table, got "+mc.gui.screen());
        });
    }
    private static Board.Tile tile(Spread.Table s,int i){return Board.Tile.read(s.faces().get(i));}
    private static int find(Spread.Table s,Predicate<Board.Tile> match){
        for(int i=0;i<6;i++)if(match.test(tile(s,i)))return i;
        return -1;
    }
    private static int require(Spread.Table s,Predicate<Board.Tile> match){
        int i=find(s,match);
        if(i<0)throw new AssertionError("No matching tile for "+s);
        return i;
    }
    private static void tap(ClientGameTestContext ctx,int index){
        ctx.getInput().pressKey(InputConstants.KEY_1+index);
        ctx.waitTicks(10);
    }
    public static void letter(ClientGameTestContext ctx,int n){
        var target=List.of(HEART_NOTE,HEART_BOX,STAR_NOTE,STAR_BOX,FLOWER_NOTE,FLOWER_BOX).get(n);
        tap(ctx,require(board(ctx),t->t.glyph()==target));
    }
    private static void concert(ClientGameTestContext ctx){
        for(int round=0;round<3;round++){
            var notes=new ArrayList<Integer>();
            for(int t=0;t<140;t++){
                var s=board(ctx);
                if(s.prompt().contains("Echo the lights"))break;
                int n=find(s,v->v.color()==Board.Color.LIT);
                if(n>=0 && (notes.isEmpty() || notes.getLast()!=n)){
                    notes.add(n);
                    if(round==0 && notes.size()==1)ctx.takeScreenshot("tablelight");
                }
                ctx.waitTicks(1);
            }
            if(notes.size()!=round+2)throw new AssertionError("Unreadable sequence "+round+" "+notes+" "+board(ctx));
            for(int n:notes)tap(ctx,n);
        }
    }
    private static void pumpkins(ClientGameTestContext ctx){
        var s=board(ctx);
        for(int solution=1;solution<64;solution++){
            boolean lit=true;
            for(int square=0;square<6;square++){
                boolean on=tile(s,square).glyph()==JACK;
                for(int i=0;i<6;i++)if((solution&1<<i)!=0 && Math.abs(i%3-square%3)+Math.abs(i/3-square/3)<=1)on=!on;
                lit&=on;
            }
            if(lit){
                for(int i=0;i<6;i++)if((solution&1<<i)!=0)tap(ctx,i);
                return;
            }
        }
        throw new AssertionError("Impossible puzzle "+s);
    }
    private static void small(ClientGameTestContext ctx,String name){
        ctx.runOnClient(mc->mc.gui.screen().resize(320,200));
        ctx.waitTicks(4);
        ctx.takeScreenshot(name);
        ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
        ctx.waitTicks(3);
    }
    public static void play(ClientGameTestContext ctx,Festival game){
        if(board(ctx).game()!=game.ordinal() || board(ctx).result()!=0)throw new AssertionError("Wrong game");
        ctx.takeScreenshot("table"+game.ordinal());
        switch(game){
            case BLOSSOM -> {
                small(ctx,"tinytable");
                for(int n=0;n<6;n++){
                    ctx.getInput().pressKey(InputConstants.KEY_H);
                    ctx.waitTicks(9);
                    if(n==1)ctx.takeScreenshot("tablehint");
                    var s=board(ctx);
                    int i=require(s,t->t.color()==Board.Color.LIT && t.glyph()==CARD);
                    if(n==0){
                        ctx.clickScreenButton((i+1)+" · Picnic card · Star");
                        ctx.waitTicks(10);
                    }else tap(ctx,i);
                }
            }
            case BERRY -> {
                for(int n=0;n<8 && board(ctx).result()==0;n++){
                    var s=board(ctx);
                    int gold=find(s,t->t.glyph()==GOLD);
                    tap(ctx,gold>=0?gold:require(s,t->t.glyph()==BERRY));
                }
            }
            case LIGHTS -> concert(ctx);
            case MASQUE -> pumpkins(ctx);
            case LANTERNS -> {
                for(var glyph:List.of(ONE,TWO,THREE,FOUR,FIVE,SIX)){
                    int i=require(board(ctx),t->t.glyph()==glyph);
                    ctx.getInput().pressKey(InputConstants.KEY_NUMPAD1+i);
                    ctx.waitTicks(9);
                }
            }
            case WINTER -> {
                for(int n=0;n<9;n++){
                    if(n==5)small(ctx,"tinydrink");
                    var s=board(ctx);
                    String next=s.prompt().split(" wants ")[1].split(" \\+ ")[0];
                    tap(ctx,require(s,t->t.glyph().name.equals(next)));
                }
            }
            case HEARTS -> {for(int n=0;n<6;n++)letter(ctx,n);}
            case BALL -> {for(int n=0;n<10;n++)tap(ctx,require(board(ctx),t->t.glyph()==STAR));}
        }
        var result=board(ctx);
        ctx.takeScreenshot("tablewin"+game.ordinal());
        if(result.result()!=1 || !result.first() || result.petals()<12 || result.perfect()!=(game!=Festival.BLOSSOM))
            throw new AssertionError("Unexpected journal finish "+result);
        if(game==Festival.WINTER)small(ctx,"tinytablewin");
    }
}
