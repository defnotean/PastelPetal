package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.JournalPackets;
import ca.defnotean.pastelpetal.journal.Spread;
import ca.defnotean.pastelpetal.season.Board;
import ca.defnotean.pastelpetal.season.Festival;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** Plays the public faces of a server round. The board keeps focus as the lights change. */
final class FestivalScreen extends Screen {
    private final Stationery paper;
    private final Tile[] tiles=new Tile[6];
    private Spread.Table table;
    private int page,wait,cooldown;
    private int x,y,w,h,cx,rx,col,right,span;
    private boolean confirm;
    private String notice="";
    FestivalScreen(Spread spread){
        super(Component.literal("Festival table"));
        paper=new Stationery(spread.theme,spread.contrast);
        page=spread.id;
        table=spread.table;
    }
    int pageId(){return page;}
    Spread.Table visible(){return table;}
    private Festival game(){return Festival.ALL.get(table.game());}
    private boolean playing(){return table.result()==0;}
    private boolean together(){return !table.companion().isEmpty();}
    private String heading(){
        if(confirm)return together()?"End for both of you?":"End this game?";
        return switch(table.result()){
            case 1 -> table.perfect()?"Perfect game!":"Well played!";
            case 2 -> "Game ended";
            default -> table.prompt();
        };
    }
    @Override public Component getNarrationMessage(){
        String action=playing() && !confirm?" Press one through six to choose. H gives a hint.":"";
        return Component.literal(game().game+". "+heading()+". "+table.tip()+action);
    }
    void update(Spread spread){
        if(spread.id!=spread.replyTo){
            wait=0;
            page=spread.id;
            notice=spread.notice;
        }
        var prior=table;
        table=spread.table;
        if(prior.result()!=table.result() || prior.game()!=table.game()){
            confirm=false;
            cooldown=0;
            rebuildWidgets();
        }else if(playing() && !confirm)for(var tile:tiles)tile.refresh();
    }
    @Override public void tick(){
        if(wait>0)--wait;
        if(cooldown>0)--cooldown;
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive())onClose();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){
        if(confirm){confirm(false);return;}
        if(minecraft.getConnection()!=null)ClientPlayNetworking.send(new JournalPackets.Pick(page,Spread.CLOSE,""));
        super.onClose();
    }
    private void choose(int action){
        if(wait>0 || minecraft.getConnection()==null)return;
        if(action>=0 && action<7){
            if(cooldown>0 || !playing() || confirm)return;
            if(action<6 && !tiles[action].active)return;
            cooldown=action==6?3:game()==Festival.BALL?7:3;
        }
        wait=16;
        ClientPlayNetworking.send(new JournalPackets.Pick(page,action,""));
    }
    private void confirm(boolean value){
        confirm=value;
        rebuildWidgets();
    }
    @Override public boolean keyPressed(KeyEvent key){
        if(!key.hasControlDown() && !key.hasAltDown()){
            if(playing() && !confirm){
                int n=key.key()-InputConstants.KEY_1;
                if(n<0 || n>=6)n=key.key()-InputConstants.KEY_NUMPAD1;
                if(n>=0 && n<6){choose(n);return true;}
                if(key.key()==InputConstants.KEY_H){choose(6);return true;}
            }
            if(key.key()==InputConstants.KEY_BACKSPACE){
                if(confirm)confirm(false);else choose(7);
                return true;
            }
            if(JournalScreen.toggle(key)){onClose();return true;}
        }
        return super.keyPressed(key);
    }
    @Override protected void init(){
        w=Math.min(448,width-14)&~1;
        h=Math.min(274,height-16);
        x=(width-w)/2;y=(height-h)/2;
        col=w/2-30;
        cx=x+16+col/2;right=x+w/2+14;rx=right+col/2;
        span=Math.max(12,Math.min(col/3,(h-76)/2));
        int lower=y+h-34;
        if(confirm){
            button(right,lower-24,col,"Keep playing","Return to the board",true,()->confirm(false));
            button(right,lower,col,"End game","Clear this board",false,()->choose(8));
        }else if(playing()){
            for(int i=0;i<6;i++){
                int tx=rx-span*3/2+i%3*span,ty=y+h/2-span+i/3*span;
                tiles[i]=addRenderableWidget(new Tile(tx,ty,span-2,i));
            }
            button(right,lower,col/2-1,"Hint (H)","Mark a tile. You still earn the stamp and rewards.",true,()->choose(6));
            button(right+col/2+1,lower,col/2-1,"End","End this game",false,()->confirm(true));
        }else{
            if(table.result()==1)button(right,lower-48,col,"Rewards","Outfit and recipe",true,()->choose(11));
            button(right,lower-24,col,"Play solo again","Start a fresh game",table.result()==2,()->choose(9));
            button(right,lower,col,"All festivals","Choose a different game",false,()->choose(10));
        }
        button(x+16,lower,col-12,"Calendar",playing()?"Resume from Calendar within five minutes":"Return to Calendar",false,()->choose(7));
        addRenderableWidget(new Key(x+w-24,y-1,18,15,"x","Close",true,this::onClose));
    }
    private void button(int x,int y,int width,String text,String help,boolean strong,Runnable onPress){
        addRenderableWidget(new Key(x,y,width,19,text,help,strong,onPress));
    }
    private final class Key extends Button {
        final boolean strong;
        Key(int x,int y,int w,int h,String label,String tip,boolean strong,Runnable action){
            super(x,y,w,h,Component.literal(label),b->action.run(),DEFAULT_NARRATION);
            this.strong=strong;
            setTooltip(Tooltip.create(Component.literal(tip)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            box(g,x,y,w,h,isHighlighted()?paper.edge:strong?paper.cloth:paper.wash);
            if(isHighlighted())box(g,x+1,y+1,w-2,h-2,paper.trim);
            center(g,font,getMessage().getString(),x+w/2,y+(h-8)/2,isHighlighted()?paper.onTrim:strong?0xffffffff:paper.ink,w-4);
        }
    }
    private final class Tile extends Button {
        private final int index;
        private Board.Tile face;
        Tile(int x,int y,int size,int index){
            super(x,y,size,size,Component.empty(),b->choose(index),DEFAULT_NARRATION);
            this.index=index;
            refresh();
        }
        private boolean lit(){return face.color()==Board.Color.LIT;}
        private String label(){
            var glyph=face.glyph();
            if(glyph==Board.Glyph.CHECK)return "";
            return switch(game()){
                case LANTERNS -> glyph.name.split(" ")[0];
                case BERRY -> switch(glyph){case BUD->"Green";case GOLD->"Golden";default->"Ripe";};
                case MASQUE -> glyph==Board.Glyph.JACK?"Glowing":"Dark";
                case LIGHTS,WINTER -> glyph.name;
                case BALL -> glyph==Board.Glyph.STAR?"Step":"";
                default -> "";
            };
        }
        private boolean selected(){return face.color()==Board.Color.SELECTED;}
        private void refresh(){
            var next=Board.Tile.read(table.faces().get(index));
            if(next.equals(face))return;
            face=next;
            active=face.color()!=Board.Color.DONE;
            setMessage(Component.literal((index+1)+" · "+face.glyph().name+(selected()?" · Chosen":lit()?" · Star":"")+(active?"":" · Done")));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int x=getX(),y=getY(),s=getWidth();
            boolean star=lit(),hover=isHighlighted();
            int color=switch(face.color()){
                case ROSE->0xffffc4cc;
                case BLUE->0xffbfe4ef;
                case PEACH->0xffffd4ad;
                case MINT->0xffc4e8d8;
                case GRAPE->0xffdecdfc;
                case GOLD->0xffffe2a3;
                case LIT->0xffffed91;
                case SELECTED->0xffd0ecfa;
                default->0xffcee0d4;
            };
            box(g,x,y+1,s,s,star?0xff924513:paper.shadow);
            box(g,x,y,s,s,star?0xff98450d:hover?paper.ink:paper.cloth);
            box(g,x+1,y+1,s-2,s-2,star?0xffffae23:hover?0xffffffff:color);
            box(g,x+3,y+3,s-6,s-6,hover?0xfffff9de:color);
            String label=label();
            boolean named=s>=49 && !label.isEmpty() && font.width(label)<=s-4;
            int size=Math.clamp(s-(named?22:14),12,named?40:46);
            int gx=x+(s-size)/2;
            sprite(g,face.glyph().icon(),gx,y+(s-size-(named?8:0))/2,size,size);
            if(!active)g.fill(x+2,y+2,x+s-2,y+s-2,0x5bedeadf);
            box(g,x+2,y+2,10,11,star?0xff884017:paper.edge);
            center(g,font,Integer.toString(index+1),x+7,y+4,0xffffffff,9);
            if(star)sprite(g,"star",x+s-15,y+1,14,14);
            if(selected())sprite(g,"flower",x+s-15,y+1,14,14);
            if(face.color()==Board.Color.DONE && face.glyph()!=Board.Glyph.CHECK)
                sprite(g,Board.Glyph.CHECK.icon(),x+s-17,y+s-17,15,15);
            if(named)center(g,font,label,x+s/2,y+s-12,0xff471f35,s-4);
        }
    }
    private void paragraph(GuiGraphicsExtractor g,String text,int mid,int start,int end,int color){
        var lines=font.split(Component.literal(text),col-2);
        int at=start+Math.max(0,(end-start-lines.size()*10)/2);
        for(var line:lines){
            if(at+8>end)break;
            g.text(font,line,mid-font.width(line)/2,at,color,false);
            at+=10;
        }
    }
    private String instructions(){
        return switch(game()){
            case BLOSSOM -> "Flip two cards. Remember the flowers and find all three pairs.";
            case BERRY -> "Collect eight berries. Gold counts twice. Give green ones time to ripen.";
            case LIGHTS -> "Watch each star. Repeat the tune in order when the lights stop.";
            case MASQUE -> "Tap to switch a pumpkin and its neighbors. Light all six.";
            case LANTERNS -> "Count the stars. Send up six wishes in order.";
            case WINTER -> "Add the ingredients in order for each of the three guests.";
            case HEARTS -> "Pick a letter, then a mailbox with the same stamp.";
            case BALL -> "Follow the star for ten steps. Take a turn or let your partner lead.";
        };
    }
    private String tip(){
        if(!notice.isEmpty())return notice;
        if(!playing())return table.result()==1?"Festival stamp":"Play anytime";
        if(confirm)return "No progress is saved";
        if(game()==Festival.LIGHTS)for(var tile:tiles)if(tile.lit())return tile.getMessage().getString();
        if(!table.tip().isEmpty())return table.tip();
        for(var tile:tiles)if(tile.isHighlighted())return tile.getMessage().getString();
        return "Click or press 1 to 6";
    }
    private void result(GuiGraphicsExtractor g){
        center(g,font,heading(),rx,y+15,paper.ink,col-3);
        int size=Math.min(58,(h-121)/2);
        sprite(g,game().icon(),rx-size/2,y+27,size,size);
        int base=y+31+size;
        if(table.result()==1){
            String reward=table.petals()>0?"+"+table.petals()+" Petals":"Stamp collected";
            center(g,font,reward,rx,base,paper.score,col);
            if(table.perfect())sprite(g,"star",rx+size/2-8,y+26,18,18);
            paragraph(g,table.first()?"New outfit and recipe":table.perfect()?"No misses or hints":"Thanks for playing",rx,base+12,y+h-86,paper.ink);
        }else{
            String reason=confirm?together()?"This also ends the game for "+table.companion()+".":"Keep your place by closing the book instead.":table.tip();
            paragraph(g,reason,rx,base,y+h-61,paper.ink);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){
        g.fillGradient(0,0,width,height,0x89271630,0xb7291930);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        paper.binding(g,x,y,w,h);
        center(g,font,game().game,cx,y+13,paper.ink,col);
        String caption=together()?"With "+table.companion():game().title;
        center(g,font,caption,cx,y+25,paper.soft,col);
        String story=!playing() && table.result()==1?game().outfit+"  ·  "+game().recipe().name():instructions();
        int lines=font.split(Component.literal(story),col-2).size();
        int ah=Math.max(24,Math.min(74,Math.min(col*74/144,h-98-lines*10)));
        int aw=ah*144/74;
        box(g,cx-aw/2-2,y+36,aw+4,ah+4,paper.cloth);
        sprite(g,game().art(),cx-aw/2,y+38,aw,ah);
        paragraph(g,story,cx,y+42+ah,y+h-54,paper.ink);
        box(g,x+16,y+h-51,col,13,paper.wash);
        center(g,font,tip(),cx,y+h-48,paper.score,col-3);
        if(playing() && !confirm)paragraph(g,heading(),rx,y+10,y+h/2-span-2,paper.ink);
        else result(g);
        super.extractRenderState(g);
    }
}
