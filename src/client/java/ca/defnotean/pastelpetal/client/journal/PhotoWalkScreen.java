package ca.defnotean.pastelpetal.client.journal;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import static ca.defnotean.pastelpetal.client.journal.Stationery.*;
import static ca.defnotean.pastelpetal.client.journal.NatureWalk.*;

/** Three private six-photo walks. Empty spaces have the same field art as the rest of the journal. */
final class PhotoWalkScreen extends Screen {
    private final Stationery paper=new Stationery(Camera.theme,Camera.contrast);
    private Subject selected;
    private EnumMap<Subject,Path> pictures;
    private AlbumPage thumbs;
    private List<Path> paths;
    private int x,y,w,h,right,col,top,step,cell,notice;
    private boolean pending;
    PhotoWalkScreen(int index){
        super(Component.literal("Photo walks"));
        selected=ALL.get(index);
    }
    private int score(int group){return (int)subjects(group).stream().filter(pictures::containsKey).count();}
    private void select(Subject subject){
        selected=subject;notice=0;Camera.sound(minecraft,"turn");rebuildWidgets();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public Component getNarrationMessage(){
        return Component.literal("Photo walks. "+selected.title+". "+selected.where+". "+
            selected.hint+" Center any animal in the viewfinder and keep the photo to pin it here. Keep six in one walk to make a collage.");
    }
    @Override public void removed(){
        if(thumbs!=null)thumbs.close(minecraft);
        thumbs=null;
        super.removed();
    }
    @Override public void tick(){
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive()){minecraft.gui.setScreen(null);return;}
        if(notice>0)notice--;
        if(!pending || thumbs==null)return;
        boolean broken=false;
        pending=false;
        for(int i=0;i<paths.size();i++){
            if(thumbs.caption(i)==null)pending=true;
            else if(thumbs.image(i)==null) {
                pictures.values().removeAll(Set.of(paths.get(i)));broken=true;
            }
        }
        if(broken){notice=100;rebuildWidgets();}
    }
    @Override public void onClose(){Camera.open(minecraft);}
    @Override public boolean keyPressed(KeyEvent event){
        if(event.key()==InputConstants.KEY_PAGEUP || event.key()==InputConstants.KEY_PAGEDOWN){
            select(ALL.get(Math.floorMod(selected.ordinal()+(event.key()==InputConstants.KEY_PAGEUP?-6:6),ALL.size())));
            return true;
        }
        return super.keyPressed(event);
    }
    private void collage(){
        try{minecraft.gui.setScreen(new CameraScreen(NatureWalk.collage(selected.group(),pictures)));}
        catch(IOException | RuntimeException e){notice=100;pictures=NatureWalk.pictures(minecraft);rebuildWidgets();}
    }
    @Override protected void init(){
        if(pictures==null)pictures=NatureWalk.pictures(minecraft);
        var group=subjects(selected.group());
        paths=group.stream().map(pictures::get).filter(Objects::nonNull).toList();
        if(thumbs==null || !thumbs.matches(paths)){
            if(thumbs!=null)thumbs.close(minecraft);
            thumbs=new AlbumPage(minecraft,paths);
            pending=!paths.isEmpty();
        }
        w=Math.min(472,width-12)&~1;h=Math.min(276,height-12);
        x=(width-w)/2;y=(height-h)/2;
        cell=Math.min((h-58)/2,(w*59/100)/3);
        int start=x+10;
        right=start+cell*3+5;col=x+w-10-right;
        top=y+47+(h-56-cell*2)/2;
        step=Math.min(24,(h-108)/4);
        int tab=(w-18)/3;
        for(int i=0;i<3;i++){
            final int n=i;
            String label=WALKS.get(i)+"  "+score(i)+"/6";
            button(x+10+tab*i,y+23,tab-2,19,label,selected.group()==i,
                "Keep six portraits to make a collage",()->select(subjects(n).getFirst()));
        }
        for(int i=0;i<group.size();i++){
            var subject=group.get(i);
            addRenderableWidget(new Stamp(start+cell*(i%3),top+cell*(i/3),cell-3,subject,pictures.containsKey(subject)?paths.indexOf(pictures.get(subject)):-1));
        }
        int row=y+h-8-step*4;
        button(right,row,col,step-2,"Viewfinder",true,"Center any animal and keep the photo",()->minecraft.gui.setScreen(new ViewfinderScreen(selected.ordinal())));
        var pic=pictures.get(selected);
        if(pic!=null)button(right,row+step,col,step-2,"Open photo",false,"See this portrait in your private album",()->CameraScreen.openAlbum(minecraft,pic));
        if(score(selected.group())==6)button(right,row+step*2,col,step-2,"Make collage",true,"Combine six portraits into one new picture",this::collage);
        button(right,row+step*3,col,step-2,"Back",false,"Back to the pocket camera",this::onClose);
    }
    private void button(int x,int y,int width,int height,String label,boolean primary,String tip,Runnable onPress){
        addRenderableWidget(new Button(x,y,width,height,Component.literal(label),b->onPress.run(),java.util.function.Supplier::get){
            {setTooltip(Tooltip.create(Component.literal(tip)));}
            @Override protected void extractContents(GuiGraphicsExtractor g){
                int a=getX(),b=getY();
                box(g,a,b,getWidth(),getHeight(),isHighlighted()?paper.trim:primary?paper.cloth:paper.wash);
                center(g,font,label,a+getWidth()/2,b+(getHeight()-8)/2,isHighlighted()?paper.onTrim:primary?0xfffff9ed:paper.ink,getWidth()-6);
            }
        });
    }
    private final class Stamp extends Button{
        private final Subject subject;
        private final int slot;
        Stamp(int x,int y,int side,Subject subject,int slot){
            super(x,y,side,side,Component.literal(subject.title),b->select(subject),DEFAULT_NARRATION);
            this.subject=subject;this.slot=slot;
            setTooltip(Tooltip.create(Component.literal(subject.title+"\n"+subject.where+"\n"+subject.hint)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int a=getX(),b=getY(),sz=getWidth();
            boolean chosen=selected==subject;
            box(g,a+1,b+2,sz,sz,paper.shadow);
            box(g,a,b,sz,sz,isHighlighted()?paper.ink:chosen?paper.cloth:paper.wash);
            box(g,a+2,b+2,sz-4,sz-4,slot>=0?0xfffffaee:chosen?paper.trim:paper.paper);
            var image=slot>=0?thumbs.image(slot):null;
            if(image!=null){
                int side=sz-10;
                g.blit(GuiPipeline.TEXTURED,image,a+5,b+4,0,0,side,side,side,side);
                sprite(g,"star",a+sz-14,b+sz-14,13,13);
            }else{
                int size=sz*3/4;
                sprite(g,subject.art,a+(sz-size)/2,b+(sz-size)/2,size,size);
            }
            if(chosen)box(g,a+sz/2-8,b-1,16,4,GOLD);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fillGradient(0,0,width,height,0x89271630,0xb7291930);}
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        box(g,x+2,y+4,w,h,0x74211520);
        box(g,x,y,w,h,paper.edge);
        box(g,x+1,y+1,w-2,h-2,paper.cloth);
        box(g,x+3,y+3,w-6,h-6,paper.paper);
        sprite(g,"camera",x+10,y+6,15,15);
        g.text(font,"Photo walks",x+29,y+10,paper.ink,false);
        String count=pictures.size()+" / "+ALL.size()+"   ·   On this device";
        g.text(font,count,x+w-11-font.width(count),y+10,paper.score,false);
        int cx=right+col/2,row=y+h-8-step*4;
        int yy=y+49;
        center(g,font,selected.title,cx,yy,paper.ink,col);
        center(g,font,selected.where,cx,yy+12,paper.score,col);
        yy+=26;
        var tip=font.split(Component.literal("Center an animal and keep its photo to pin it here."),col-6);
        var note=font.split(Component.literal(selected.hint),col-6);
        if(yy+10*(note.size()+tip.size())+7<=row){
            for(var s:note){g.text(font,s,right+4,yy,paper.soft,false);yy+=10;}
            yy+=5;
        }
        if(yy+tip.size()*10<=row){
            for(var s:tip){g.text(font,s,right+4,yy,paper.ink,false);yy+=10;}
        }else center(g,font,"Keep to pin a photo",cx,yy,paper.ink,col);
        if(!pictures.containsKey(selected))center(g,font,"No portrait yet",cx,row+step+(step-10)/2,paper.soft,col);
        if(score(selected.group())<6)center(g,font,"6 unlock a collage",cx,row+step*2+(step-10)/2,paper.score,col);
        super.extractRenderState(g);
        if(notice>0){
            box(g,x+w/2-93,y,186,17,paper.edge);
            center(g,font,"A portrait is unavailable",x+w/2,y+4,0xfffff4e3,180);
        }
    }
}
