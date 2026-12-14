package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.cafe.Blend.Finish;
import ca.defnotean.pastelpetal.cafe.Blend.Flavor;
import ca.defnotean.pastelpetal.cafe.MixingCounter;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.cafe.TastingBook;
import ca.defnotean.pastelpetal.cafe.Visitor;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.journal.JournalPackets.Pick;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.journal.Spread;
import com.mojang.blaze3d.platform.InputConstants;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** Local play surface. Only Review sends a draft. Ingredient payment always happens in the journal. */
final class MixingScreen extends Screen {
    private enum Tab {
        POUR("Pour","Choose two syrups",0),
        BASE("Base","Choose the base",1),
        MIX("Mix","Layer, swirl or shake",-1),
        TOP("Top","Add a topping",2),
        CUP("Cup","Choose a cup",3);
        final String title,hint;
        final int layer;
        Tab(String title,String hint,int layer){this.title=title;this.hint=hint;this.layer=layer;}
        Tab move(int n){return values()[Math.floorMod(ordinal()+n,values().length)];}
    }
    private final Spread page;
    private final Spread.Mixer view;
    private final Stationery p;
    private final DrinkDraft draft;
    private final CounterGlass glass;
    private final List<Tile> tiles=new ArrayList<>();
    private Tab tab=Tab.POUR;
    private int x,y,w,h,left,lw,cx,right,rw,rx,bottom,top,artX,artY,artW,artH;
    private int wait,life;
    private String notice="",supply="";
    private Key review,undo,clear,next;
    private record Tip(String heading,String art,String body){}
    private static final List<Tip> HELP=List.of(
        new Tip("Pour","berry","Click or drag syrups onto the glass. Use four pours of two flavors. More pours make that effect last longer. Undo takes back the last pour."),
        new Tip("Mix","swirl","Pick a base, finish, topping and cup in any order. Tap a full glass to flip the layers. Draw a circle on it to swirl or drag side to side to shake."),
        new Tip("Ingredients","milk","Bring one glass bottle, one of each syrup ingredient, a base and any topping. Hover over a tile to see its ingredient. Repeated pours are free."),
        new Tip("Review","glass","Review the recipe at any time after four pours. Save it free anywhere. Make blend uses your ingredients at a Little Espresso Bar."),
        new Tip("Shortcuts","moon","Use 1 to 6 to choose. Q and E change tabs. U undoes one pour. F flips the glass. R opens Review. H shows help. Backspace goes back."),
        new Tip("With a friend","picnic","For Mix together, each hold a different single-flavor drink. Stand close and open the Cookbook. Your friend can reply under Invitations."));
    private int help=-1,keepAlive;
    private Tile lifted;
    private boolean moved,stir;
    private double startX,startY,turn,pathX,pathY,prevX,prevY;
    private int lastDir,reversals;
    private boolean compact;

    MixingScreen(Spread data) {
        super(Component.literal("Mixing counter"));
        page=data;
        view=data.mixer;
        p=new Stationery(data.theme,data.contrast);
        draft=new DrinkDraft(view.code());
        glass=new CounterGlass(draft,data.simple);
        if(!page.notice.isBlank())say(page.notice);
    }
    int pageId(){return page.id;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public Component getNarrationMessage(){
        if(help>=0)return Component.literal(HELP.get(help).heading()+". "+HELP.get(help).body());
        String name=draft.full()?draft.recipe().name():"Four pours, two flavors.";
        return Component.literal("Mixing counter. "+name+" "+draft.measures()+". "+tab.hint+". "+
            "Number keys choose. Q and E change tabs. U undoes a pour. R reviews the recipe. "+
            (life>0?notice:tip()));
    }
    @Override public void tick(){
        if(wait>0)--wait;
        if(life>0)--life;
        // A long local edit has no other packets. Keep this read-only spread alive while visible.
        if(++keepAlive>=2400 && minecraft.getConnection()!=null){
            keepAlive=0;
            ClientPlayNetworking.send(new Pick(page.id,Spread.MIXING_ACTIVE,""));
        }
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive())onClose();
    }
    @Override public void onClose(){
        if(help>=0 && minecraft.player!=null && minecraft.player.isAlive() && minecraft.level!=null){
            help(-1);return;
        }
        if(minecraft.getConnection()!=null)ClientPlayNetworking.send(new Pick(page.id,Spread.CLOSE,""));
        super.onClose();
    }
    private void say(String text){life=44;notice=text;}
    private void sound(String sound,float pitch){
        if(!page.silent)minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PetalSounds.get(sound),pitch,.56f));
    }
    private void send(int action,String code){
        if(wait>0 || minecraft.getConnection()==null)return;
        wait=24;
        ClientPlayNetworking.send(new Pick(page.id,action,code));
    }
    private void back(){send(Spread.BACK,"");}
    private void review(){
        if(!draft.full()){show(Tab.POUR);say("Four pours · Two flavors");return;}
        send(view.review(),draft.recipe().code());
    }
    private void show(Tab selected){
        if(wait>0)return;
        tab=selected;
        life=0;
        sound("turn",1.1f);
        rebuildWidgets();
    }
    private void help(int step){
        help=step;
        life=0;
        sound("turn",1.08f);
        rebuildWidgets();
    }
    private void undo(boolean all){
        if(wait>0 || draft.size()==0)return;
        if(all)draft.clear();else draft.undo();
        glass.cancel();
        sound("stamp",.9f);
        if(tab!=Tab.POUR)show(Tab.POUR);
        refresh();
    }
    private void flip(){
        if(!draft.full() || wait>0)return;
        draft.flip();
        glass.finish(draft.finish());
        sound("mix_pour",1.08f);
        refresh();
    }
    private void pour(Flavor f){
        if(wait>0)return;
        if(!draft.pour(f)){say(draft.blocked(f));return;}
        glass.pour(f);
        sound("mix_pour",.86f+.085f*draft.size());
        refresh();
    }
    private void finish(Finish finish){
        if(wait>0)return;
        draft.blend(finish);
        glass.finish(finish);
        sound(switch(finish){
            case LAYER->"mix_pour";
            case SWIRL->"mix_stir";
            case SHAKE->"mix_shake";
        },1f);
        refresh();
        if(!draft.full())say("Finish saved · Keep pouring");
    }
    private void choose(int i){
        if(wait>0 || i<0 || i>=tiles.size())return;
        if(tab==Tab.POUR){pour(Flavor.values()[i]);return;}
        if(tab==Tab.MIX){finish(Finish.values()[i]);return;}
        var option=Recipes.DRINKS.get(tab.layer).options().get(i);
        draft.select(tab.layer,option.key());
        if(tab==Tab.TOP && draft.full())glass.garnish();
        if(tab==Tab.BASE && draft.full())glass.finish(Finish.LAYER);
        sound(tab==Tab.BASE?"mix_pour":"stamp",tab==Tab.TOP?1.2f:1f);
        refresh();
        if(tab==Tab.TOP && !draft.full())say("Topping saved for later");
    }
    private String pantry(Item item){
        if(item==Items.AIR)return "Included";
        var name=new ItemStack(item).getHoverName().getString();
        return name+" · "+(view.creative()?"Creative":stock(item)+" in bag");
    }
    private int stock(Item item){return view.stock().getOrDefault(MixingCounter.key(item),0);}
    private String supply(){
        if(!draft.full())return view.equipped()?"At the espresso bar":"Plan anywhere";
        if(!view.equipped())return "Plan · No espresso bar";
        if(view.creative())return "Creative · Free";
        for(var pair:Supplies.total(draft.recipe().needs()).entrySet()){
            int missing=pair.getValue()-stock(pair.getKey());
            if(missing>0)return "Need "+missing+" "+new ItemStack(pair.getKey()).getHoverName().getString();
        }
        return "Ingredients ready";
    }
    private void refresh(){
        life=0;
        for(var tile:tiles)tile.sync();
        undo.active=clear.active=draft.size()>0;
        review.active=draft.full();
        supply=supply();
        review.help(supply+". Review ingredients before making the drink. R");
        next.strong=!draft.full() || tab!=Tab.CUP;
        scheduleNarration();
    }

    @Override protected void init(){
        lifted=null;
        stir=false;
        tiles.clear();
        w=Math.min(476,width-12);
        h=Math.min(282,height-14);
        compact=w<406 || h<239;
        x=(width-w)/2;y=(height-h)/2;
        int inset=compact?9:13;
        left=x+inset;
        lw=(w-inset*3)*45/100;
        cx=left+lw/2;
        right=left+lw+inset;
        rw=x+w-inset-right;
        rx=right+rw/2;
        top=y+(compact?26:31);
        int bh=compact?17:20;
        bottom=y+h-bh-inset+1;
        int spare=bottom-top-(compact?39:47);
        artH=Math.max(48,Math.min(spare,lw*3/4));
        artW=Math.min(lw,artH*4/3);
        artX=cx-artW/2;artY=top+Math.max(0,(spare-artH)/2);
        if(help>=0){
            key(right,bottom,rw/2-2,bh,"Done","Return to my glass",true,()->help(-1));
            key(right+rw/2+1,bottom,rw-rw/2-1,bh,"Next tip","Turn the page",false,()->help((help+1)%HELP.size()));
            key(x+w-20,y+4,16,15,"x","Back to the counter",true,()->help(-1));
            return;
        }
        var tabs=Tab.values();
        for(Tab t:tabs){
            int at=right+rw*t.ordinal()/tabs.length;
            int until=right+rw*(t.ordinal()+1)/tabs.length;
            key(at,top,until-at-1,bh,t.title,t.hint+". Q or E to change tab",t==tab,()->show(t));
        }
        int count=tab==Tab.MIX?3:Recipes.DRINKS.get(tab.layer).options().size();
        int cols=tab==Tab.MIX?1:count==4 || rw<202?2:3;
        int rows=(count+cols-1)/cols;
        int begin=top+bh+(compact?16:22);
        int end=bottom-(compact?26:32);
        int gap=compact?2:4;
        int slot=(rw+gap)/cols;
        int slotH=(end-begin+gap)/rows;
        for(int i=0;i<count;i++){
            int row=i/cols;
            int pieces=Math.min(cols,count-row*cols);
            int start=rx-(slot*pieces-gap)/2;
            Tile tile=new Tile(start+i%cols*slot,begin+row*slotH,slot-gap,slotH-gap,i);
            tiles.add(addRenderableWidget(tile));
        }
        int third=(lw+2)/3;
        key(left,bottom,third-2,bh,"< Back","Back to journal · Backspace",false,this::back);
        undo=key(left+third,bottom,third-2,bh,"Undo","Remove the last pour · U",false,()->undo(false));
        clear=key(left+third*2,bottom,lw-2*third,bh,"Clear","Empty the glass and keep your other choices",false,()->undo(true));
        next=key(right,bottom,rw/2-2,bh,tab==Tab.CUP?"< Pour":tab.move(1).title+" >",
            "Continue to "+tab.move(1).title+" · E",true,()->show(tab.move(1)));
        review=key(right+rw/2+1,bottom,rw-rw/2-1,bh,"Review","Review ingredients · R",true,this::review);
        key(x+w-39,y+4,16,15,"?","Mixing tips · H",true,()->help(0));
        key(x+w-20,y+4,16,15,"x","Close · Escape",true,this::onClose);
        refresh();
    }
    private Key key(int x,int y,int w,int h,String label,String tip,boolean strong,Runnable action){
        return addRenderableWidget(new Key(x,y,w,h,label,tip,strong,action));
    }

    private final class Key extends Button {
        private boolean strong;
        Key(int x,int y,int w,int h,String label,String tip,boolean strong,Runnable action){
            super(x,y,w,h,Component.literal(label),b->action.run(),DEFAULT_NARRATION);
            this.strong=strong;
            help(tip);
        }
        void help(String value){
            setTooltip(Tooltip.create(Component.literal(value)));
            setTooltipDelay(Duration.ofMillis(600));
        }
        @Override public void playDownSound(SoundManager manager){}
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int a=getX(),b=getY(),sx=getWidth(),sy=getHeight();
            boolean lit=isHighlighted() && active;
            int fill=lit?p.trim:strong && active?p.cloth:p.wash;
            int ink=lit?p.onTrim:strong && active?0xffffffff:active?p.ink:p.soft;
            box(g,a,b,sx,sy,active?p.edge:p.wash);
            box(g,a+1,b+1,sx-2,sy-2,fill);
            if(active && !lit)g.fill(a+3,b+1,a+sx-3,b+2,0x33fff2c6);
            center(g,font,getMessage().getString(),a+sx/2,b+(sy-8)/2,ink,sx-3);
        }
    }

    private final class Tile extends Button {
        private final int slot;
        private String sprite,label,description,item;
        private int count;
        private boolean chosen,wanted;
        Tile(int x,int y,int w,int h,int slot){
            super(x,y,w,h,Component.empty(),b->choose(slot),DEFAULT_NARRATION);
            this.slot=slot;
        }
        void sync(){
            count=0;
            if(tab==Tab.MIX){
                var finish=Finish.values()[slot];
                label=finish.action;
                sprite=finish.name().toLowerCase(Locale.ROOT);
                description=finish.hint;
                item=finish.hint;
                chosen=finish==draft.finish();
            }else{
                var choice=Recipes.DRINKS.get(tab.layer).options().get(slot);
                label=choice.label();
                sprite=choice.key();
                item=pantry(choice.item());
                if(view.guest()>=0 && view.guest()<TastingBook.USUALS.size()){
                    var pair=TastingBook.USUALS.get(view.guest());
                    wanted=tab==Tab.POUR && (sprite.equals(pair.house.first().key()) || sprite.equals(pair.house.second().key()))
                        || tab==Tab.BASE && sprite.equals(pair.base);
                }
                if(tab==Tab.POUR){
                    var flavor=Flavor.values()[slot];
                    count=draft.amount(flavor);
                    chosen=count>0;
                    String limit=draft.blocked(flavor);
                    description=limit.isBlank()?flavor.dose(1)+" per pour":limit;
                }else{
                    chosen=choice.equals(draft.option(tab.layer));
                    description=chosen?"Selected":tab.hint;
                }
            }
            setMessage(Component.literal(label));
            var tooltip=label+" · "+(slot+1)+(count>0?" · "+count+" poured":chosen?" · Selected":"")+"\n"+item;
            if(wanted)tooltip+="\n★ "+Visitor.NAMES.get(view.guest())+"'s usual";
            if(tab==Tab.POUR)tooltip+="\n"+Flavor.values()[slot].dose(1)+" per pour";
            setTooltip(Tooltip.create(Component.literal(tooltip)));
            setTooltipDelay(Duration.ofMillis(725));
        }
        @Override public void playDownSound(SoundManager manager){}
        @Override protected MutableComponent createNarrationMessage(){
            var message=super.createNarrationMessage().append(". "+(slot+1)+". "+description+". ");
            if(!item.equals(description))message.append(item+". ");
            if(count>0)message.append(count+" poured. ");
            if(wanted)message.append("Part of the requested drink. ");
            return message;
        }
        private String shortName(int max){
            if(font.width(label)<=max)return label;
            return switch(sprite){
                case "berry" -> "Berry";
                case "twilight" -> "Dusk";
                case "plain" -> "Straw";
                case "cream" -> "Cream";
                case "starlight" -> "Stars";
                case "pearls" -> "Boba";
                case "fruit" -> "Fruit";
                case "moon" -> "Moon";
                case "glass" -> "Heart";
                case "leaf" -> "Mug";
                case "picnic" -> "Picnic";
                default -> label;
            };
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int a=getX(),b=getY(),sx=getWidth(),sy=getHeight();
            boolean hover=isHighlighted() || lifted==this;
            int highlight=tab==Tab.POUR?0xff000000|Flavor.values()[slot].rgb:p.trim;
            int ink=p.ink;
            box(g,a,b+1,sx,sy,p.shadow);
            box(g,a,b,sx,sy,hover?p.edge:chosen?p.cloth:p.wash);
            box(g,a+1,b+1,sx-2,sy-2,chosen?p.wash:p.paper);
            if(hover || chosen){
                box(g,a+1,b+1,sx-2,sy-2,hover?p.trim:highlight);
                box(g,a+2,b+2,sx-4,sy-4,chosen?p.wash:p.paper);
            }
            boolean horizontal=tab==Tab.MIX || sy<44;
            if(horizontal){
                int size=Math.min(36,Math.min(sy-3,Math.max(16,sx-font.width(label)-(wanted?19:11))));
                int start=a+4;
                if(tab==Tab.MIX){
                    size=Math.min(38,sy-2);
                    start+=9;
                }
                sprite(g,"mixing/"+sprite,start,b+(sy-size)/2,size,size);
                int textX=start+size+1;
                boolean two=tab==Tab.MIX && sy>=28;
                int tw=sx-(textX-a)-(wanted || chosen && tab==Tab.MIX?13:3);
                g.text(font,fit(font,shortName(tw),tw),textX,b+sy/2-(two?9:4),ink,false);
                if(two)g.text(font,fit(font,description,tw),textX,b+sy/2+2,p.soft,false);
                if(tab==Tab.MIX)g.text(font,""+(slot+1),a+4,b+sy/2-4,p.soft,false);
            }else{
                int size=Math.min(45,sy-15);
                sprite(g,"mixing/"+sprite,a+(sx-size)/2,b+2+(sy-size-15)/2,size,size);
                center(g,font,shortName(sx-6),a+sx/2,b+sy-12,ink,sx-6);
                g.text(font,""+(slot+1),a+4,b+4,p.soft,false);
            }
            if(chosen){
                int bx=horizontal && tab!=Tab.MIX?a+1:a+sx-13,by=b+2;
                box(g,bx,by,11,11,p.cloth);
                if(count>0)center(g,font,""+count,bx+5,by+2,0xffffffff,10);
                else {
                    g.fill(bx+2,by+5,bx+4,by+7,0xffffffff);
                    g.fill(bx+4,by+7,bx+6,by+9,0xffffffff);
                    for(int j=0;j<4;j++)g.fill(bx+5+j,by+6-j,bx+7+j,by+8-j,0xffffffff);
                }
            }
            if(wanted)sprite(g,"star",a+sx-13,chosen && !horizontal?b+14:b+2,11,11);
        }
    }

    @Override public boolean keyPressed(KeyEvent key){
        if(!key.hasControlDown() && !key.hasAltDown()){
            if(JournalScreen.toggle(key)){onClose();return true;}
            if(key.key()==InputConstants.KEY_H){help(help<0?0:-1);return true;}
            if(help>=0){
                if(key.key()==InputConstants.KEY_E){help((help+1)%HELP.size());return true;}
                if(key.key()==InputConstants.KEY_Q){help(Math.floorMod(help-1,HELP.size()));return true;}
                if(key.key()==InputConstants.KEY_BACKSPACE){help(-1);return true;}
                return super.keyPressed(key);
            }
            int n=key.key()-InputConstants.KEY_1;
            if(n<0 || n>=tiles.size())n=key.key()-InputConstants.KEY_NUMPAD1;
            if(n>=0 && n<tiles.size()){choose(n);return true;}
            switch(key.key()){
                case InputConstants.KEY_BACKSPACE -> {back();return true;}
                case InputConstants.KEY_Q -> {show(tab.move(-1));return true;}
                case InputConstants.KEY_E -> {show(tab.move(1));return true;}
                case InputConstants.KEY_U -> {undo(false);return true;}
                case InputConstants.KEY_F -> {flip();return true;}
                case InputConstants.KEY_R -> {review();return true;}
            }
        }
        return super.keyPressed(key);
    }
    private boolean inside(double mx,double my){
        return mx>=artX && mx<artX+artW && my>=artY && my<artY+artH;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(help>=0 || !event.isLeftMouse() || wait>0)return super.mouseClicked(event,twice);
        startX=prevX=event.x();startY=prevY=event.y();
        moved=false;
        if(tab==Tab.POUR){
            for(Tile tile:tiles)if(tile.isMouseOver(event.x(),event.y())){
                lifted=tile;
                setFocused(tile);
                return true;
            }
        }
        if(inside(event.x(),event.y()) && draft.full()){
            stir=true;
            turn=pathX=pathY=0;
            lastDir=reversals=0;
            return true;
        }
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(lifted==null && !stir)return super.mouseDragged(event,dx,dy);
        if(!event.isLeftMouse())return false;
        double mx=event.x(),my=event.y();
        moved|=Math.hypot(mx-startX,my-startY)>3;
        if(stir){
            double ox=artX+artW*.5,oy=artY+artH*.56;
            double step=Math.atan2(my-oy,mx-ox)-Math.atan2(prevY-oy,prevX-ox);
            turn+=Math.atan2(Math.sin(step),Math.cos(step));
            pathX+=Math.abs(mx-prevX);pathY+=Math.abs(my-prevY);
            if(Math.abs(mx-prevX)>.5){
                int dir=mx>prevX?1:-1;
                if(lastDir==-dir)reversals++;
                lastDir=dir;
            }
            prevX=mx;prevY=my;
        }
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(event.isLeftMouse() && lifted!=null){
            Tile tile=lifted;
            lifted=null;
            if(tile.isMouseOver(event.x(),event.y()) || inside(event.x(),event.y()))choose(tile.slot);
            else say("Drop over the glass to pour");
            return true;
        }
        if(event.isLeftMouse() && stir){
            stir=false;
            if(!inside(event.x(),event.y()))return true;
            if(!moved)flip();
            else if(Math.abs(turn)>Math.PI && pathY>artH*.17)finish(Finish.SWIRL);
            else if(pathX>artW*.28 && reversals>0 && pathX>pathY)finish(Finish.SHAKE);
            else say("Circle to stir · Zigzag to shake");
            return true;
        }
        return super.mouseReleased(event);
    }

    private String prompt(){
        if(tab!=Tab.POUR)return tab.hint;
        if(draft.full())return "Glass full · Try a finish";
        if(draft.size()==3 && draft.second()==null)return "Choose a second flavor";
        if(draft.second()!=null)return "Keep pouring these two";
        return "Four pours · Two flavors";
    }
    private String tip(){
        if(wait>0)return "Opening the journal…";
        if(life>0)return notice;
        if(lifted!=null && moved)return "Release on the glass";
        if(stir)return "Circle to stir · Zigzag to shake";
        for(var tile:tiles)if(tile.isHighlighted()){
            if(tab==Tab.POUR || tab==Tab.MIX)return tile.description;
            return tile.item;
        }
        return switch(tab){
            case POUR -> draft.full()?"Click glass to flip layers":"Tap or drag · Keys 1 to 6";
            case MIX -> "Circle to stir · Zigzag to shake";
            case BASE -> "Costs one ingredient";
            case TOP -> "Striped straw is free";
            case CUP -> "All cups are included";
        };
    }
    private String order(){
        if(view.guest()<0 || view.guest()>=TastingBook.USUALS.size())return "";
        var usual=TastingBook.USUALS.get(view.guest());
        return Visitor.NAMES.get(view.guest())+" · "+usual.flavors()+" · "+Recipes.DRINKS.get(1).choice(usual.base).label();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){
        g.fillGradient(0,0,width,height,0x8b2e1936,0xbf261a30);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        box(g,x+1,y+5,w+1,h+1,0x6416041c);
        box(g,x-1,y-1,w+2,h+3,p.edge);
        box(g,x,y,w,h,p.cloth);
        for(int i=6;i<w-6;i+=6)g.fill(x+i,y+h-3,x+i+3,y+h-2,p.trim);
        box(g,x+3,y+22,w-6,h-27,p.paper);
        int divider=left+lw+(right-left-lw)/2;
        g.fill(divider,y+28,divider+1,y+h-10,p.wash);
        sprite(g,"mixing/berry",left-1,y+2,18,18);
        g.text(font,"Mixing counter",left+19,y+8,0xffffffff,false);
        if(!compact){
            sprite(g,"star",divider-48,y+4,14,14);
            g.text(font,view.cards()+"/15",divider-33,y+8,0xffffe3a6,false);
        }
        String header=order();
        if(header.isEmpty())header=view.equipped()?"Little Espresso Bar":"Planning · Free to try";
        if(help>=0)header="Mixing tips";
        if(font.width(header)>rw-39 && !order().isEmpty())header=Visitor.NAMES.get(view.guest())+"'s usual";
        center(g,font,header,rx-17,y+8,0xffffffff,rw-39);
        int gx=g.mouseX(),gy=g.mouseY();
        boolean target=lifted!=null && moved && inside(gx,gy);
        box(g,artX-2,artY-2,artW+4,artH+4,target?p.score:p.edge);
        glass.draw(g,artX,artY,artW,artH,target);
        String name=draft.full()?draft.recipe().name():draft.size()==0?"A fresh glass":draft.size()+" of 4 pours";
        int barY=bottom-(compact?34:41);
        int bw=Math.min(29,(lw-20)/4);
        for(int i=0;i<4;i++){
            int a=cx-(2*bw+3)+(bw+2)*i;
            box(g,a,barY,bw,5,p.wash);
            if(i<draft.size()){
                var f=draft.measure(i);
                box(g,a,barY,bw,5,p.edge);
                g.fill(a+1,barY+1,a+bw-1,barY+4,0xff000000|f.rgb);
                g.fill(a+3,barY+1,a+bw-5,barY+2,0x55ffffff);
            }
        }
        center(g,font,name,cx,barY+(compact?9:12),p.ink,lw);
        center(g,font,draft.measures(),cx,barY+(compact?20:24),p.soft,lw);
        if(help>=0){
            drawTip(g);
            super.extractRenderState(g);
            return;
        }
        center(g,font,prompt(),rx,top+(compact?21:26),p.ink,rw);
        String feedback=tip();
        if(draft.full() && inside(gx,gy) && !stir && lifted==null && life<=0)feedback="Click to flip · F";
        center(g,font,feedback,rx,bottom-(compact?23:28),p.score,rw);
        String info=draft.option(1).label()+" · "+draft.finish().label+" · "+draft.option(2).label();
        if(draft.full() && view.guest()>=0 && TastingBook.matches(view.guest(),draft.recipe()))
            info="★ "+Visitor.NAMES.get(view.guest())+"'s usual";
        else if(view.guest()>=0 && view.guest()<TastingBook.USUALS.size() && (tab==Tab.POUR || tab==Tab.BASE)){
            var pair=TastingBook.USUALS.get(view.guest());
            info="★ "+(tab==Tab.POUR?pair.flavors():Recipes.DRINKS.get(1).choice(pair.base).label()+" base");
        }
        if(review.isHighlighted())info=supply;
        center(g,font,info,rx,bottom-(compact?12:15),p.soft,rw);
        super.extractRenderState(g);
        if(lifted!=null && moved){
            sprite(g,"mixing/"+lifted.sprite,gx-16,gy-27,32,32);
        }
    }
    private void drawTip(GuiGraphicsExtractor g){
        var tip=HELP.get(help);
        var lines=font.split(Component.literal(tip.body()),rw-6);
        int available=bottom-top-25-lines.size()*10;
        int size=Math.max(0,Math.min(48,available));
        int start=top+Math.max(2,(available-size)/2);
        if(size>=16)sprite(g,"mixing/"+tip.art(),rx-size/2,start,size,size);
        int yy=start+size+2;
        center(g,font,tip.heading()+" · "+(help+1)+"/"+HELP.size(),rx,yy,p.score,rw);
        yy+=15;
        for(var line:lines){g.text(font,line,rx-font.width(line)/2,yy,p.ink,false);yy+=10;}
    }
}
