package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.photo.Prints;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** A live preview of the center square. Capturing always requires the dedicated shutter. */
final class ViewfinderScreen extends Screen {
    private final Stationery paper=new Stationery(Camera.theme,Camera.contrast);
    private ClientLevel world;
    private LocalPlayer viewer;
    private CameraType original;
    private boolean hudHidden,restored,dragging,grid=true,compact;
    private float yaw,pitch;
    private int left,top,side,rail,row,step,hint;
    private int walkIndex;
    private int zoom=1;
    private NatureWalk.Subject animal;
    private boolean clues=true;
    ViewfinderScreen(){this(-1);}
    ViewfinderScreen(int index){
        super(Component.literal(index<0?"Viewfinder":"Photo walk"));
        walkIndex=index;
    }
    int walkIndex(){return walkIndex;}
    int magnification(){return zoom;}
    private void zoom(int next){
        int value=Math.clamp(next,1,4);
        if(zoom==value)return;
        zoom=value;rebuildWidgets();
    }
    @Override public boolean mouseScrolled(double x,double y,double across,double vertical){
        if(vertical==0 || dragging)return super.mouseScrolled(x,y,across,vertical);
        zoom(zoom+(vertical>0?1:-1));
        return true;
    }
    private boolean walking(){return walkIndex>=0;}
    private void target(int delta){
        walkIndex=Math.floorMod(walkIndex+delta,NatureWalk.ALL.size());
        clues=true;rebuildWidgets();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractBackground(GuiGraphicsExtractor g){}
    @Override public Component getNarrationMessage(){
        if(walking()){
            var subject=NatureWalk.ALL.get(walkIndex);
            return Component.literal("Photo walk. Look for "+subject.title+". "+subject.where+
                ". Use arrow keys or drag to aim. Scroll to zoom. Keep the photo to pin it. "+
                (animal==null?"Center an animal.":animal.title+" in focus."));
        }
        return Component.literal("Viewfinder. The square is your picture. Drag or use arrow keys to aim. Hold Shift for smaller steps. Scroll to zoom. Home resets. G toggles the grid. Tab to choose controls.");
    }
    @Override protected void init(){
        if(original==null){
            world=minecraft.level;
            viewer=minecraft.player;
            if(viewer==null || world==null)return;
            original=minecraft.options.getCameraType();
            hudHidden=minecraft.gui.hud.isHidden();
            yaw=viewer.getYRot();pitch=viewer.getXRot();hint=110;
        }
        dragging=false;
        if(!minecraft.gui.hud.isHidden())minecraft.gui.hud.toggle();
        minecraft.options.setCameraType(walking()?CameraType.FIRST_PERSON:Camera.lens());
        side=Math.min(width,height);
        left=(width-side)/2;top=(height-side)/2;
        compact=left<68 || height<211;
        rail=compact?(width-10)/4:Math.min(102,left-12);
        step=compact?22:Math.min(31,(height-64)/5);
        row=compact?3:(height-5*step)/2+9;
        if(walking()){
            control(0,"Previous","Previous animal to look for",false,()->target(-1));
            control(1,"Next","Next animal to look for",false,()->target(1));
            control(2,"Reset","Return to your starting angle",false,()->{
                if(live()){viewer.setYRot(yaw);viewer.setXRot(pitch);}
            });
        }else{
            control(0,"Scene","Look through your own eyes",Camera.mode==0,()->lens(0));
            control(1,"Selfie","Look back at yourself",Camera.mode==1,()->lens(1));
            control(2,"Behind","Over the shoulder",Camera.mode==2,()->lens(2));
        }
        control(3,"Grid","G toggles the guides. They stay off the picture.",grid,()->{grid=!grid;rebuildWidgets();});
        control(8,"Zoom "+zoom+"x","Scroll or use + and - to zoom",zoom>1,()->zoom(zoom%4+1));
        control(4,Camera.delay==0?"Timer off":"Timer "+Camera.delay+"s","Off, 3, 5 or 10 seconds",Camera.delay>0,()->{
            Camera.cycleTimer();rebuildWidgets();
        });
        String pose=Desk.human(Prints.POSES.get(Camera.pose));
        if(walking())control(5,"Clue",NatureWalk.ALL.get(walkIndex).hint,clues,()->{clues=!clues;rebuildWidgets();});
        else control(5,pose,"Pose at the shutter  ·  "+pose,Camera.pose!=0 && Camera.mode!=0,()->{
            Camera.cyclePose();rebuildWidgets();
        });
        control(6,"Take photo","Preview before saving",true,()->Camera.shoot(minecraft));
        control(7,"Back",walking()?"Return to photo walks":"Restore the view and return to the camera",false,this::onClose);
    }
    private void control(int i,String name,String description,boolean selected,Runnable action){
        boolean leftRail=i<4 || i==8;
        int column=i==8?4:i%4;
        int stride=compact && leftRail?(width-10)/5:rail;
        int x=compact?5+column*stride:(leftRail?left/2:width-left/2)-rail/2;
        int y=compact?(leftRail?row:height-step-1):row+step*column+(i==6||i==7?step/2:0);
        int available=compact?stride-2:stride;
        addRenderableWidget(new Button(x,y,available,step-3,Component.literal(name),b->action.run(),java.util.function.Supplier::get){
            {setTooltip(Tooltip.create(Component.literal(description)));}
            @Override protected void extractContents(GuiGraphicsExtractor g){
                int xx=getX(),yy=getY(),w=getWidth(),h=getHeight();
                box(g,xx,yy,w,h,isHighlighted()?paper.trim:selected?paper.cloth:paper.paper);
                String label=i==5 && !walking() && font.width("Pose  ·  "+name)<=w-12?"Pose  ·  "+name:name;
                center(g,font,label,xx+w/2,yy+(h-8)/2,isHighlighted()?paper.onTrim:selected?0xfffff9ed:paper.ink,w-4);
                if(selected && i!=6)box(g,xx+3,yy+3,3,3,isHighlighted()?paper.cloth:GOLD);
            }
        });
    }
    private void lens(int next){Camera.mode=next;rebuildWidgets();}
    private boolean live(){
        return world!=null && minecraft.level==world && viewer!=null && minecraft.player==viewer && viewer.isAlive();
    }
    @Override public void tick(){
        if(!live()){minecraft.gui.setScreen(null);return;}
        if(walking())animal=NatureWalk.focus(minecraft);
        if(hint>0)hint--;
    }
    void restore(boolean cancel){
        if(restored || original==null)return;
        restored=true;
        minecraft.options.setCameraType(original);
        if(hudHidden!=minecraft.gui.hud.isHidden())minecraft.gui.hud.toggle();
        if(cancel && live()){viewer.setYRot(yaw);viewer.setXRot(pitch);}
    }
    @Override public void removed(){restore(true);super.removed();}
    @Override public void onClose(){
        if(live() && walking())minecraft.gui.setScreen(new PhotoWalkScreen(walkIndex));
        else if(live())Camera.open(minecraft);
        else super.onClose();
    }
    private void aim(float horizontal,float vertical){
        if(!live())return;
        hint=0;
        viewer.setYRot(viewer.getYRot()+horizontal);
        viewer.setXRot(Math.clamp(viewer.getXRot()+(!walking() && Camera.mode==1?-vertical:vertical),-90f,90f));
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(super.mouseClicked(event,twice))return true;
        if(event.isLeftMouse() && event.x()>=left && event.x()<left+side && event.y()>=top && event.y()<top+side){
            setFocused(null);dragging=true;
            return true;
        }
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(!dragging)return super.mouseDragged(event,dx,dy);
        float degrees=70f/Math.max(1,side)/zoom*(event.hasShiftDown()?.2f:1f);
        aim((float)-dx*degrees,(float)-dy*degrees);return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(dragging){dragging=false;return true;}
        return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(KeyEvent key){
        float n=(key.hasShiftDown()?.25f:2f)/zoom;
        switch(key.key()){
            case InputConstants.KEY_LEFT -> aim(-n,0);
            case InputConstants.KEY_RIGHT -> aim(n,0);
            case InputConstants.KEY_UP -> aim(0,-n);
            case InputConstants.KEY_DOWN -> aim(0,n);
            case InputConstants.KEY_HOME -> {if(live()){viewer.setYRot(yaw);viewer.setXRot(pitch);}}
            case InputConstants.KEY_G -> {grid=!grid;rebuildWidgets();}
            case InputConstants.KEY_EQUALS, InputConstants.KEY_ADD -> zoom(zoom+1);
            case InputConstants.KEY_MINUS -> zoom(zoom-1);
            default -> {return super.keyPressed(key);}
        }
        return true;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        int right=left+side,bottom=top+side;
        int mat=0xd5251929,white=0xfffff9ed;
        if(left>0){
            g.fill(0,0,left,height,mat);g.fill(right,0,width,height,mat);
        }
        if(top>0){
            g.fill(left,0,right,top,mat);g.fill(left,bottom,right,height,mat);
        }
        if(grid){
            for(int i=1;i<3;i++){
                int x=left+side*i/3,y=top+side*i/3;
                g.fill(x,top,x+1,bottom,0x62ffffff);
                g.fill(left,y,right,y+1,0x62ffffff);
                g.fill(x+1,top,x+2,bottom,0x21201527);
                g.fill(left,y+1,right,y+2,0x21201527);
            }
        }
        for(int sign=-1;sign<=1;sign+=2)for(int sy=-1;sy<=1;sy+=2){
            int xx=sign<0?left:right-2,yy=sy<0?top:bottom-2;
            int x1=sign<0?xx:xx-12,y1=sy<0?yy:yy-12;
            g.fill(xx,y1,xx+2,y1+14,white);g.fill(x1,yy,x1+14,yy+2,white);
        }
        if(compact){
            g.fill(0,0,width,step+3,mat);g.fill(0,height-step-3,width,height,mat);
        }else{
            int a=left/2,b=width-left/2;
            sprite(g,"camera",a-10,row-39,20,20);
            center(g,font,walking()?"Look for":"Lens",a,row-14,white,rail);
            sprite(g,"star",b-9,row-39,18,18);
            center(g,font,"Shutter",b,row-14,white,rail);
            center(g,font,"Drag to aim",a,row+step*5,GOLD,rail);
            center(g,font,"or use arrows",a,row+step*5+11,white,rail);
            center(g,font,"Grid stays",b,row+step*5,GOLD,rail);
            center(g,font,"off photos",b,row+step*5+11,white,rail);
        }
        if(walking()){
            var subject=NatureWalk.ALL.get(walkIndex);
            if(clues){
                String name="Find  ·  "+subject.title;
                int tw=Math.min(Math.max(font.width(name),font.width(subject.where))+30,side-12);
                int yy=top+(compact?28:8),cx=left+side/2;
                box(g,cx-tw/2,yy,tw,25,0xdd251424);
                sprite(g,subject.art,cx-tw/2+3,yy+3,19,19);
                center(g,font,name,cx+10,yy+3,GOLD,tw-24);
                center(g,font,subject.where,cx+10,yy+14,white,tw-24);
            }
            String tip=animal==null?"Center an animal":animal.title+"  ·  In focus";
            int tw=Math.min(font.width(tip)+14,side-12),yy=bottom-(compact?44:22);
            box(g,left+(side-tw)/2,yy,tw,15,animal==null?0xdb251424:0xf1275e46);
            center(g,font,tip,left+side/2,yy+4,white,tw-6);
        }else if(hint>0 && !dragging){
            String tip=compact?"Drag to aim  ·  G for grid":"Shift for fine aim  ·  Home to reset";
            int tw=Math.min(font.width(tip)+12,side-12);
            int yy=bottom-(compact?44:20);
            box(g,left+(side-tw)/2,yy,tw,14,0xc0251424);
            center(g,font,tip,left+side/2,yy+3,white,tw-6);
        }
        super.extractRenderState(g);
    }
}
