package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.JournalPackets.*;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.journal.Spread;
import ca.defnotean.pastelpetal.client.studio.Projection;
import ca.defnotean.pastelpetal.fashion.Look;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.petalborn.Spirit;
import ca.defnotean.pastelpetal.client.petalborn.OriginLayer;
import ca.defnotean.pastelpetal.petalborn.Traits;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

public final class JournalScreen extends Screen {
    private QuiltPattern quilt;
    private ReadingPage reading;
    private ModelPreview model;
    private boolean inspecting;
    private int firstChoice,lastChoice;
    private static KeyMapping journal;
    static boolean toggle(KeyEvent event){return journal!=null && journal.matches(event);}
    private Spread page;
    private Stationery paper;
    private EditBox editor;
    private int left, top, w, h, middle, col, rightX, bottom, index, pageCount, age, wait;
    private String draft = "";
    private float rotation = -12;
    private boolean dragging;
    private Projection show;
    private boolean large;
    private int focus,bookmark=-1;

    public static void register(KeyMapping.Category category) {
        journal = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.pastelpetal.journal",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_J, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (journal.consumeClick()) {
                if (mc.gui.screen() == null && mc.player != null && mc.getConnection() != null && ClientPlayNetworking.canSend(Pick.TYPE))
                    ClientPlayNetworking.send(new Pick(0, Spread.HOME, ""));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Pages.TYPE, (pkt, ctx) -> {
            Minecraft mc = ctx.client();
            if (pkt.json().isEmpty()) {
                if (mc.gui.screen() instanceof JournalScreen || mc.gui.screen() instanceof FestivalScreen
                        || mc.gui.screen() instanceof MixingScreen) mc.gui.setScreen(null);
                return;
            }
            var data = Spread.JSON.fromJson(pkt.json(), Spread.class);
            // A player can close or replace the book while a click or invitation is in flight.
            int current=mc.gui.screen() instanceof JournalScreen prior?prior.page.id:
                mc.gui.screen() instanceof FestivalScreen table?table.pageId():
                mc.gui.screen() instanceof MixingScreen counter?counter.pageId():0;
            if(data.replyTo!=0 && current!=data.replyTo)return;
            if(data.mixer!=null){
                if(mc.gui.screen() instanceof JournalScreen || mc.gui.screen() instanceof MixingScreen
                        || mc.gui.screen()==null)mc.gui.setScreen(new MixingScreen(data));
                return;
            }
            if(data.table!=null){
                if(mc.gui.screen() instanceof FestivalScreen table)table.update(data);
                else if(mc.gui.screen() instanceof JournalScreen && data.id!=data.replyTo)mc.gui.setScreen(new FestivalScreen(data));
                return;
            }
            if(mc.gui.screen() instanceof FestivalScreen || mc.gui.screen() instanceof MixingScreen){
                mc.gui.setScreen(new JournalScreen(data));return;
            }
            if (mc.gui.screen() instanceof JournalScreen open) open.display(data);
            else if (mc.gui.screen() == null || mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)
                mc.gui.setScreen(new JournalScreen(data));
        });
    }

    private JournalScreen(Spread data) {
        super(Component.literal("Cozy Journal"));
        applyPage(data);
    }
    private void applyPage(Spread data) {
        reading=null;
        dragging=false;
        if (!data.stay) index = 0;
        bookmark=data.bookmark;
        page = data;
        inspecting=false;
        model=ModelPreview.forArt(page.art);
        show=page.art.equals("movie") || page.art.equals("still") ? Projection.parse(data.preview) : null;
        large=false;
        Camera.theme=data.theme;Camera.silent=data.silent;Camera.contrast=data.contrast;
        paper = new Stationery(data.theme, data.contrast);
        draft = page.initial;
        editor = null;
        age = 0;
        wait = 0;
    }
    private void display(Spread data) {
        applyPage(data);
        rebuildWidgets();
        if(page.audition>=0)ca.defnotean.pastelpetal.client.studio.RoomMusic.testNote(minecraft,page.audition);
        else sound(page.stay ? "stamp" : "turn");
    }

    @Override public Component getNarrationMessage() {
        if(reading!=null)return reading.narration();
        if(inspecting)return Component.literal(model.title()+". Preview. Arrows turn and tilt the design. Press Escape to return.");
        var voice=Component.literal(page.title + ". " + page.sub + ". " + page.body + ". " + page.heading + ". " + page.notice);
        if(page.controls>0 && page.controls<=page.entries.size())for(int i=0;i<page.controls;i++)voice.append(". "+page.entries.get(i).label()+". "+page.entries.get(i).hint());
        if(page.art.equals("grid") && page.grid.size()==9)for(int i=0;i<9;i++) {
            if(i%3==0)voice.append(". Row "+(1+i/3));
            var part=page.grid.get(i);
            voice.append(", ");
            if(part.item().isEmpty())voice.append("empty");
            else voice.append(stack(part.item()).getHoverName()).append(part.missing()?" missing":"");
        }
        return voice;
    }
    @Override public boolean isPauseScreen() { return false; }
    private boolean roomPhoto(){return page.art.startsWith("rooms/");}
    private boolean canZoomRoom(){return roomPhoto() && page.preview.equals("zoom");}
    private int photoX,photoY,photoW,photoH;
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if(reading!=null)return super.mouseClicked(event,doubleClick);
        if(inspecting){
            dragging=event.isLeftMouse() && event.y()>27 && event.y()<height-(model.canDye()?72:50);
            return dragging || super.mouseClicked(event,doubleClick);
        }
        if(!large && canZoomRoom() && event.isLeftMouse() && event.x()>=photoX && event.x()<photoX+photoW
            && event.y()>=photoY && event.y()<photoY+photoH) {
            pick(0);
            return true;
        }
        dragging = page.art.equals("avatar") && event.isLeftMouse() && (large?event.y()<height-25:
            event.x()>left && event.x()<middle && event.y()>top+30 && event.y()<bottom-42);
        return dragging || super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if(dragging && inspecting){model.rotate(dx*1.5,dy*.74);return true;}
        if (dragging) { rotation += (float)dx * 1.8f; return true; }
        return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }
    @Override public void onClose() {
        if (minecraft.getConnection() != null) ClientPlayNetworking.send(new Pick(page.id, Spread.CLOSE, ""));
        super.onClose();
    }
    @Override public void tick() {
        age++;
        if (wait > 0) wait--;
        if (minecraft.player == null || !minecraft.player.isAlive()) onClose();
    }

    private void sound(String sound) {
        if (!page.silent) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PetalSounds.get(sound), 1f, .62f));
    }
    private void pick(int action) {
        if (wait > 0 || minecraft.getConnection() == null) return;
        if(action==0 && ((show!=null && page.art.equals("movie")) || canZoomRoom())) {
            large=true;
            rebuildWidgets();
            return;
        }
        if(action>=0 && action==page.controls && page.entries.get(action).label().equals("Change shortcuts")){
            minecraft.gui.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this,minecraft.options));
            return;
        }
        if(action>=0 && action==page.quilt && quilt!=null && page.art.equals("quilt")){
            Film pattern=quilt.copy();
            onClose();
            minecraft.gui.setScreen(CameraScreen.quilt(pattern));
            return;
        }
        if(action>=0 && action==page.scrapbook && page.entries.get(action).label().equals("My scrapbook")) {
            onClose();
            minecraft.gui.setScreen(new ScrapbookScreen(""));
            return;
        }
        if(action>=0 && action==page.sketch && page.entries.get(action).label().equals("Start drawing")) {
            onClose();
            minecraft.gui.setScreen(new SketchScreen(new Sketch()));
            return;
        }
        if(action>=0 && action==page.camera && page.entries.get(action).label().equals("Open camera")) {
            onClose();
            Camera.open(minecraft);
            return;
        }
        wait = 15;
        ClientPlayNetworking.send(new Pick(page.id, action, editor == null ? "" : editor.getValue()));
    }
    private void turn(int step) {
        if (index + step < 0 || index + step >= pageCount) return;
        index += step;
        age = 0;
        rebuildWidgets();
        sound("turn");
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if(inspecting){model.zoom(dy);return true;}
        if(reading!=null){
            if(dy!=0)readTurn(dy<0?1:-1);
            return true;
        }
        if(large) {
            if(page.art.equals("avatar") && dy!=0)focus=Math.floorMod(focus+(dy>0?1:-1),4);
            return true;
        }
        if (dy != 0) turn(dy < 0 ? 1 : -1);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if(inspecting){
            switch(event.key()){
                case InputConstants.KEY_ESCAPE,InputConstants.KEY_BACKSPACE -> {inspect(false);return true;}
                case InputConstants.KEY_LEFT -> {model.rotate(-15,0);return true;}
                case InputConstants.KEY_RIGHT -> {model.rotate(15,0);return true;}
                case InputConstants.KEY_UP -> {model.rotate(0,8);return true;}
                case InputConstants.KEY_DOWN -> {model.rotate(0,-8);return true;}
                case InputConstants.KEY_PAGEUP -> {model.zoom(1);return true;}
                case InputConstants.KEY_PAGEDOWN -> {model.zoom(-1);return true;}
                case InputConstants.KEY_HOME -> {model.reset();rebuildWidgets();return true;}
            }
            return super.keyPressed(event);
        }
        if(reading!=null){
            switch(event.key()){
                case InputConstants.KEY_R,InputConstants.KEY_ESCAPE,InputConstants.KEY_BACKSPACE -> {finishReading();return true;}
                case InputConstants.KEY_RIGHT,InputConstants.KEY_PAGEDOWN -> {readTurn(1);return true;}
                case InputConstants.KEY_LEFT,InputConstants.KEY_PAGEUP -> {readTurn(-1);return true;}
            }
            return super.keyPressed(event);
        }
        if(large){
            switch(event.key()){
                case InputConstants.KEY_ESCAPE,InputConstants.KEY_BACKSPACE -> {shrink();return true;}
                case InputConstants.KEY_LEFT -> {rotation-=15;return true;}
                case InputConstants.KEY_RIGHT -> {rotation+=15;return true;}
            }
            return super.keyPressed(event);
        }
        if((event.hasControlDown() || event.hasControlDownWithQuirk()) &&
                (event.key()==InputConstants.KEY_F || event.shortcutKey()==InputConstants.KEYCODE_F)) {
            if(page.finder && editor!=null)setFocused(editor);
            else pick(Spread.FIND);
            return true;
        }
        if(editor!=null && editor.isFocused() && page.submit>=0 &&
            (event.key()==InputConstants.KEY_RETURN || event.key()==InputConstants.KEY_NUMPADENTER)) {
            pick(page.submit);
            return true;
        }
        if (editor == null || !editor.isFocused()) {
            if (journal.matches(event)) { onClose(); return true; }
            switch (event.key()) {
                case InputConstants.KEY_R -> {startReading();return true;}
                case InputConstants.KEY_BACKSPACE -> { pick(Spread.BACK); return true; }
                case InputConstants.KEY_PAGEDOWN -> { turn(1); return true; }
                case InputConstants.KEY_PAGEUP -> { turn(-1); return true; }
                case InputConstants.KEY_HOME -> { pick(Spread.HOME); return true; }
            }
        }
        return super.keyPressed(event);
    }

    private void shrink(){large=false;rebuildWidgets();}
    private void inspect(boolean on){
        dragging=false;
        inspecting=on;
        if(!on)bookmark=firstChoice;
        editor=null;
        rebuildWidgets();
        sound("turn");
    }
    private void modelControls(){
        if(model.canDye()) {
            int cell=Math.min(74,(width-10)/6);
            for(int i=0;i<6;i++){
                int color=i;
                var option=new Spread.Entry("hue"+i,ModelPreview.SWATCHES[i],"",-1,true);
                addRenderableWidget(new PaperButton(width/2+(i-3)*cell+1,height-47,cell-2,19,option,
                    ()->{model.recolor(color);sound("stamp");},true));
            }
        }
        int n=model.canSwitch()?6:5,unit=Math.min(74,(width-10)/n),left=(width-n*unit)/2;
        nav(left+1,height-23,unit-2,"< Turn",()->model.rotate(-45,0));
        nav(left+unit+1,height-23,unit-2,"Turn >",()->model.rotate(45,0));
        nav(left+2*unit+1,height-23,unit-2,"Tilt",model::tilt);
        if(model.canSwitch())nav(left+3*unit+1,height-23,unit-2,model.switchLabel(),()->{
            model.toggle();rebuildWidgets();sound("stamp");
        });
        nav(left+(n-2)*unit+1,height-23,unit-2,"Reset",()->{model.reset();rebuildWidgets();});
        nav(left+(n-1)*unit+1,height-23,unit-2,"Done",()->inspect(false));
    }
    private void startReading(){
        if(wait>0)return;
        dragging=false;
        reading=new ReadingPage(page,firstChoice,lastChoice);
        editor=null;
        rebuildWidgets();
        sound("turn");
    }
    private void finishReading(){
        reading=null;
        bookmark=firstChoice;
        rebuildWidgets();
        // A closing R keypress can still be followed by a text event. Do not append it to a draft.
        if(editor!=null && editor.isFocused())setFocused(null);
        sound("turn");
    }
    private void readTurn(int step){
        if(!reading.canTurn(step))return;
        reading.turn(step);
        rebuildWidgets();
        sound("turn");
    }
    private void readingControls(){
        reading.layout(font,width,height);
        if(reading.hasChoices())nav(reading.tabX(),reading.tabY(),74,reading.choices()?"Page text":"Choices",()->{
            reading.section();
            rebuildWidgets();
            sound("turn");
        });
        int mid=width/2,y=reading.base();
        if(reading.canTurn(-1))nav(mid-113,y,72,"Previous",()->readTurn(-1));
        nav(mid-36,y,72,"Done",this::finishReading);
        if(reading.canTurn(1))nav(mid+41,y,72,"Next",()->readTurn(1));
    }
    @Override public void removed(){
        if(quilt!=null){quilt.close(minecraft);quilt=null;}
        super.removed();
    }
    @Override protected void init() {
        if(inspecting){modelControls();return;}
        if(reading!=null){readingControls();return;}
        if(quilt!=null)quilt.close(minecraft);
        if(page.controls>=0)Shortcuts.describe(page,minecraft.options);
        if(page.gifts>=0)Shortcuts.gifts(page,minecraft.options);
        quilt=QuiltPattern.read(page.art,page.preview);
        if(quilt!=null)quilt.upload(minecraft);
        photoW=photoH=0;
        if(large) {
            if(show!=null || roomPhoto())nav(width/2-42,height-22,84,"Smaller view",this::shrink);
            else {
                String[] labels={"Full","Face","Clothes","Shoes","Turn","Done"};
                int cell=Math.min(60,(width-6)/6);
                for(int i=0;i<6;i++){
                    int k=i;
                    nav(width/2+(k-3)*cell+1,height-22,cell-2,labels[i],()->{
                        if(k==5)shrink();
                        else if(k==4)rotation+=180;
                        else focus=k;
                    });
                }
            }
            return;
        }
        w = Math.min(440, width-14) & ~1;
        h = Math.min(274, height-20);
        left = (width-w)/2;
        top = (height-h)/2-1;
        bottom = top+h-14;
        middle = left+w/2;
        col = w/2-30;
        rightX = middle+14;
        int start = top + 34;
        if (!page.prompt.isEmpty()) {
            editor = addRenderableWidget(new EditBox(font, rightX+5, start+5, col-10, 12, Component.literal(page.prompt)));
            editor.setBordered(false);
            editor.setTextShadow(false);
            editor.setTextColor(paper.ink);
            editor.setMaxLength(page.limit);
            editor.setValue(draft);
            editor.setResponder(s -> draft = s);
            if(page.finder)setFocused(editor);
            start += 23;
        }
        int offset=0;
        if(page.art.equals("composer") && page.entries.size()>=8) {
            int height=Math.clamp(bottom-start-96,20,43);
            for(int i=0;i<8;i++) {
                int note=i;
                var entry=page.entries.get(i);
                String name=i==7?"C+":ca.defnotean.pastelpetal.studio.MusicBox.KEYS.substring(i,i+1);
                int x=rightX+col*i/8;
                addRenderableWidget(new PaperButton(x,start,rightX+col*(i+1)/8-x-1,height,
                    new Spread.Entry("piano"+i,name,entry.label(),-1,true),()->pick(note),false));
            }
            start+=height+4;
            offset=8;
        }
        int usable = bottom - start - 22;
        int columns = page.home ? 2 : 1;
        int rows = page.home ? 6 : Math.clamp(usable/(offset>0?18:29), 2, 7);
        int stride = Math.min(page.home ? 34 : 36, usable / rows);
        int perPage = columns * rows;
        pageCount = Math.max(1, Math.ceilDiv(page.entries.size()-offset, perPage));
        if(bookmark>=offset)index=(bookmark-offset)/perPage;
        bookmark=-1;
        index = Math.clamp(index,0,pageCount-1);
        firstChoice=offset+index*perPage;
        lastChoice=Math.min(page.entries.size(),firstChoice+perPage);
        for (int i=0; i<perPage; i++) {
            int action = offset+index*perPage+i;
            if (action >= page.entries.size()) break;
            Spread.Entry entry = page.entries.get(action);
            int dx = rightX + i%columns * (col+3)/columns;
            int dy = start + (i/columns)*stride;
            var b = addRenderableWidget(new PaperButton(dx, dy, (col+3)/columns-3, stride-2,
                entry, () -> pick(action), false));
            b.active = entry.enabled();
        }
        int center = left+16 + col/2;
        int unit = Math.min(56, (col-24)/2);
        boolean clipped=font.width(page.title)>col || font.width(page.sub)>col ||
            font.split(Component.literal(page.body),col-2).size()>Math.max(1,(h-128)/10);
        if(clipped || page.contrast) {
            var more=new Spread.Entry("",clipped?"Read more":"Large text","R · Read this page in larger text",-1,true);
            addRenderableWidget(new PaperButton(center-40,bottom-38,80,13,more,this::startReading,true));
        }
        if (page.home) {
            int span=Math.min(80,col/2-2);
            nav(center-span-2,bottom-20,span,"Day trips",()->pick(Spread.TRIPS));
            nav(center+2,bottom-20,span,"Close",this::onClose);
            if(pageCount==1){
                int mid=rightX+col/2;
                nav(mid-span-2,bottom-20,span,"Petalborn",()->pick(Spread.ORIGINS));
                nav(mid+2,bottom-20,span,"Find",()->pick(Spread.FIND));
            }
        } else if(page.art.equals("avatar") || model!=null){
            int cell=Math.min(60,col/3);
            nav(center-cell*3/2,bottom-20,cell-2,"< Back",()->pick(Spread.BACK));
            if(model!=null)nav(center-cell/2,bottom-20,cell-2,"3D view",()->inspect(true));
            else nav(center-cell/2,bottom-20,cell-2,"Mirror",()->{focus=page.preview.equals("face")?1:0;large=true;rebuildWidgets();});
            nav(center+cell/2,bottom-20,cell-2,"Index",()->pick(Spread.HOME));
        } else {
            nav(center-unit-3,bottom-20,unit,"< Back", () -> pick(Spread.BACK));
            nav(center+2,bottom-20,unit,"Index", () -> pick(Spread.HOME));
        }
        if (index > 0) nav(rightX,bottom-20,25,"<", () -> turn(-1));
        if (index+1 < pageCount) nav(rightX+col-25,bottom-20,25,">", () -> turn(1));
        nav(left+w-24,top-3,18,"x",this::onClose);
    }
    private void nav(int x, int y, int width, String label, Runnable action) {
        addRenderableWidget(new PaperButton(x,y,width,17,new Spread.Entry("", label,"",-1,true),action,true));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0,0,width,height,0x78352442,0xa4261628);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        if(inspecting){
            model.draw(minecraft,g,font,paper,width,height);
            super.extractRenderState(g);
            return;
        }
        if(reading!=null){
            reading.draw(g,font,paper);
            super.extractRenderState(g);
            return;
        }
        if(large && roomPhoto()) {
            g.fill(0,0,width,height,0xfa160f22);
            drawRoom(g,width/2,4,width-12,height-34,paper.wash);
            box(g,width/2-44,height-24,88,21,paper.paper);
            super.extractRenderState(g);
            return;
        }
        if(large && show==null) {
            g.fill(0,0,width,height,0xf230192e);
            int aw=Math.min(width-6,(height-30)*8/5),ah=aw*5/8;
            int y=(height-26-ah)/2,x=width/2;
            box(g,x-aw/2-2,y-2,aw+4,ah+4,0xff82475a);
            sprite(g,"mirror",x-aw/2,y,aw,ah);
            picture(g,x,y,ah);
            int cell=Math.min(60,(width-6)/6);
            box(g,x+(focus-3)*cell+1,height-3,cell-2,2,GOLD);
            super.extractRenderState(g);
            return;
        }
        if(large && show!=null) {
            g.fill(0,0,width,height,0xfa160f22);
            screening(g,width/2,4,width-16,height-32,true);
            box(g,width/2-44,height-24,88,21,paper.paper);
            super.extractRenderState(g);
            return;
        }
        paper.binding(g,left,top,w,h);
        int cx = left+16+col/2;
        int start = top+16;
        int dy = page.simple ? 0 : Math.max(0,4-age);
        int titleW = font.width(page.title);
        float scale = Math.clamp((float) col / Math.max(1,titleW),1f,1.5f);
        g.pose().pushMatrix();
        g.pose().translate(cx, start+dy);
        g.pose().scale(scale,scale);
        center(g,font,page.title,0,0,paper.ink,(int)(col/scale));
        g.pose().popMatrix();
        int subY = bottom-39;
        var lines = font.split(Component.literal(page.body),col-2);
        int count = Math.min(Math.max(1, (h-128)/10), lines.size());
        int artY = start+20;
        int artH = Math.max(0,subY-count*10-14-artY);
        if (artH > 18) picture(g, cx, artY, artH);
        int pos = subY-count*10-1;
        center(g,font,page.sub,cx,pos-11,paper.score,col);
        for (int i=0;i<count;i++) {
            var line = lines.get(i);
            g.text(font,line,cx-font.width(line)/2,pos+i*10,paper.ink,false);
        }
        String money = Integer.toString(page.petals);
        int coinX = rightX+col-font.width(money)-15;
        g.text(font,fit(font,page.heading,coinX-rightX-2),rightX,start+2,paper.ink,false);
        sprite(g,"coin",coinX,start,12,12);
        g.text(font,money,coinX+15,start+2,paper.soft,false);
        g.fill(rightX,top+29,rightX+col,top+30,paper.trim);
        for (int i=rightX;i<rightX+col-1;i+=4) g.fill(i,top+30,i+2,top+31,paper.shadow);
        if(editor!=null) {
            box(g,rightX,top+34,col,19,editor.isFocused()?paper.ink:paper.soft);
            box(g,rightX+1,top+35,col-2,17,paper.wash);
            g.fill(rightX+3,top+50,rightX+col-3,top+51,paper.shadow);
            if(editor.getValue().isEmpty() && !editor.isFocused())
                g.text(font,fit(font,page.prompt,col-10),rightX+5,top+39,paper.soft,false);
        }
        if (pageCount > 1) center(g,font,(index+1)+" / "+pageCount,rightX+col/2,bottom-15,paper.soft,col-54);
        super.extractRenderState(g);
        if ((!page.notice.isBlank() && age < 65) || wait > 0 && wait < 9) {
            String message = fit(font, wait>0 ? "Opening..." : page.notice,w-60);
            int width = font.width(message)+20;
            g.nextStratum();
            box(g,middle-width/2,top-6,width,17,paper.edge);
            center(g,font,message,middle,top-2,0xfffff5de,width-8);
        }
    }

    private void screening(GuiGraphicsExtractor g,int x,int y,int area,int ah,boolean big) {
        long now=minecraft.level==null?0:minecraft.level.getGameTime();
        String text=show.caption(now);
        var lines=font.split(Component.literal(text),area);
        int available=ah-(text.isEmpty()?0:lines.size()*10+8);
        int wide=Math.min(area,Math.max(16,available*16/9)),tall=wide*9/16;
        int left=x-wide/2,top=y+(available-tall)/2;
        box(g,left-3,top-3,wide+6,tall+6,big?0xff442639:paper.ink);
        show.draw(g,now,left,top,wide,tall,page.simple);
        if(!text.isEmpty()) {
            int progress=Math.clamp(now-show.start(),0,480)*wide/480;
            g.fill(left,top+tall,left+progress,top+tall+2,GOLD);
            int cy=top+tall+6;
            for(var line:lines) {
                g.text(font,line,x-font.width(line)/2,cy,big?0xffffeddb:paper.ink,false);
                cy+=10;
            }
        }
    }

    private void month(GuiGraphicsExtractor g,int x,int y,int ah) {
        var data=page.preview.split("/");
        if(data.length!=3)return;
        int day,stamps,birthday;
        try {
            day=Integer.parseInt(data[0]);stamps=Integer.parseInt(data[1]);birthday=Integer.parseInt(data[2]);
        } catch(NumberFormatException e){return;}
        int cw=(col-4)/8,ch=Math.clamp(ah/4,10,22);
        int start=x-4*cw,top=y+Math.max(0,(ah-4*ch)/2)-1;
        int[] colors={0xffffd3df,0xffffbab1,0xffceedf1,0xffffc287,0xffffda91,0xffcedfff,0xffffbfd8,0xffd9c4f9};
        for(int i=0;i<32;i++) {
            int xx=start+(i%8)*cw+(i%8>=4?1:-1),yy=top+(i/8)*ch;
            int n=i/4;
            box(g,xx,yy,cw-1,ch-1,i==day?0xff5a284b:colors[n]);
            int color=i==day?0xfffffbdf:0xff42223e;
            if(i==birthday && ch>=14)box(g,xx+cw-6,yy+1,4,4,0xffd34168);
            center(g,font,""+(i+1),xx+cw/2,yy+(ch-9)/2,color,cw-1);
            if((stamps&(1<<n))!=0 && ch>=13)g.fill(xx+2,yy+ch-3,xx+cw-3,yy+ch-2,i==day?GOLD:0xff277c61);
        }
    }
    private void grid(GuiGraphicsExtractor g,int x,int y,int ah) {
        if(page.grid.size()!=9 || !page.preview.startsWith("item:"))return;
        int cell=Math.min(31,Math.min((col-18)/4,(ah-3)/3));
        if(cell<6)return;
        int left=x-cell*2-7,top=y+(ah-3*cell)/2;
        int arrow=left+cell*3+3,mid=top+cell+cell/2;
        g.fill(arrow,mid-1,arrow+8,mid+1,paper.ink);
        for(int i=0;i<4;i++)g.fill(arrow+5+i,mid-4+i,arrow+7+i,mid+4-i,paper.ink);
        for(int i=0;i<10;i++) {
            boolean result=i==9;
            var entry=result?new Spread.Cell(page.preview,false):page.grid.get(i);
            int l=result?left+cell*3+14:left+i%3*cell,t=result?top+cell:top+i/3*cell;
            boolean hover=g.mouseX()>=l && g.mouseX()<l+cell && g.mouseY()>=t && g.mouseY()<t+cell;
            int edge=hover?paper.ink:entry.missing()?0xffaf3f55:result?paper.score:paper.trim;
            box(g,l,t,cell-1,cell-1,edge);
            box(g,l+1,t+1,cell-3,cell-3,result?0xffd2efca:entry.missing()?0xffffded7:paper.wash);
            if(!entry.item().startsWith("item:"))continue;
            var item=stack(entry.item());
            int size=cell-5;
            g.pose().pushMatrix();
            g.pose().translate(l+2,t+2);
            g.pose().scale(size/16f,size/16f);
            g.item(item,0,0);
            g.pose().popMatrix();
            if(entry.missing()) {
                box(g,l+cell-7,t+1,6,5,0xff9b2347);
                g.fill(l+cell-6,t+3,l+cell-2,t+4,0xffffffff);
            }
            if(hover)g.setTooltipForNextFrame(font,item.getHoverName().copy().append(entry.missing()?" · Missing":""),g.mouseX(),g.mouseY());
        }
    }
    private void resultPreview(GuiGraphicsExtractor g,int x,int y,int ah) {
        Spread.Entry match=null;
        for(var widget:children()) {
            if(!(widget instanceof PaperButton button) || button.nav || button.entry==page.entries.getFirst())continue;
            if(match==null)match=button.entry;
            if(button.isHighlighted()){match=button.entry;break;}
        }
        if(match==null)return;
        boolean label=ah>=57;
        int size=Math.min(70,ah-(label?24:8));
        int left=x-size/2, top=y+(ah-size-(label?12:0))/2-2;
        box(g,left-3,top-1,size+10,size+8,paper.shadow);
        box(g,left-5,top-4,size+10,size+8,paper.soft);
        box(g,left-4,top-3,size+8,size+6,paper.wash);
        g.pose().pushMatrix();
        g.pose().translate(left,top);
        g.pose().scale(size/16f,size/16f);
        icon(g,match.icon(),0,0);
        g.pose().popMatrix();
        if(size>28) {
            sprite(g,"star",left-10,top+size-8,12,12);
            sprite(g,"star",left+size-4,top-6,13,13);
        }
        if(label)center(g,font,match.label(),x,top+size+9,paper.ink,col);
    }

    private void drawRoom(GuiGraphicsExtractor g,int cx,int top,int area,int height,int trim) {
        photoW=Math.max(1,Math.min(area,(height-4)*854/480));
        photoH=Math.max(1,photoW*480/854);
        photoX=cx-photoW/2;
        photoY=top+(height-photoH)/2-1;
        box(g,photoX-2,photoY-2,photoW+4,photoH+4,trim);
        sprite(g,page.art,photoX,photoY,photoW,photoH);
    }

    private void picture(GuiGraphicsExtractor g,int x,int y,int ah) {
        if(page.art.startsWith("origins/") && !page.art.endsWith("_seal") && !page.art.startsWith("origins/tint_")){
            RitualArt.draw(g,page,paper,x,y,col,ah,age);
            return;
        }
        if(quilt!=null){quilt.draw(g,x,y,ah,col);return;}
        if(page.art.startsWith("guests/")){
            int size=Math.max(1,Math.min(90,Math.min(ah-1,col-5)));
            sprite(g,page.art,x-size/2,y+(ah-size)/2-2,size,size);
            return;
        }
        if(page.art.equals("polish")){
            Manicure.draw(g,x,y,col,ah,Look.read(page.preview));
            return;
        }
        if(roomPhoto()) {
            drawRoom(g,x,y,col-4,ah,paper.ink);
            return;
        }
        if(page.finder && !page.entries.isEmpty()) {
            resultPreview(g,x,y,ah);
            return;
        }
        if(page.art.startsWith("nook/")) {
            int bits;
            try{bits=Integer.parseInt(page.art.substring(5));}catch(NumberFormatException e){return;}
            int w=Math.min(col-4,(ah-3)*144/74),h=w*74/144,t=y+(ah-h)/2-1;
            box(g,x-w/2-2,t-2,w+4,h+4,paper.ink);
            sprite(g,"nook/base",x-w/2,t,w,h);
            for(int i=0;i<5;i++)if((bits&(1<<i))!=0)sprite(g,"nook/"+i,x-w/2,t,w,h);
            return;
        }
        if(page.art.equals("grid")) {
            grid(g,x,y,ah);
            return;
        }
        if(page.art.equals("calendar")) {
            month(g,x,y,ah);
            return;
        }
        if(page.art.startsWith("stars/") || page.art.startsWith("plans/") || page.art.startsWith("mixing/tastes/")
                || page.art.matches("festival/[0-7]")) {
            float ratio=page.art.startsWith("stars/")?1.5f:144f/74;
            int w=Math.min(col-6,(int)((ah-3)*ratio)),h=(int)(w/ratio),yy=y+(ah-h)/2-3;
            box(g,x-w/2-2,yy-2,w+4,h+4,paper.ink);
            sprite(g,page.art,x-w/2,yy,w,h);
            return;
        }
        if(page.art.equals("composer")) {
            int size=Math.min(50,ah-5);
            if(page.preview.isBlank() || ah<34) {
                sprite(g,"note",x-size/2,y+(ah-size)/2,size,size);
                return;
            }
            int rows=page.preview.length()>16 && ah>64?2:1;
            int start=Math.max(0,Math.ceilDiv(page.preview.length(),16)-rows)*16;
            int width=Math.min(160,col-4),left=x-width/2;
            for(int r=0;r<rows;r++) {
                int base=y+(ah-rows*32)/2+r*32+22;
                for(int i=0;i<5;i++)g.fill(left,base-i*4,left+width,base+1-i*4,paper.soft);
                for(int i=0;i<16;i++) {
                    int n=start+r*16+i;
                    if(n>=page.preview.length())break;
                    int bit=ca.defnotean.pastelpetal.studio.MusicBox.KEYS.indexOf(page.preview.charAt(n));
                    int xx=left+width*(2*i+1)/32;
                    if(bit<0 || bit>7){g.fill(xx-2,base-9,xx+2,base-7,paper.ink);continue;}
                    int yy=base-bit*2;
                    int ink=n+1==page.preview.length()?paper.score:paper.ink;
                    box(g,xx-2,yy-1,5,4,ink);
                    if(bit<4)g.fill(xx+2,yy-9,xx+3,yy+1,ink);
                    else g.fill(xx-2,yy,xx-1,yy+10,ink);
                }
            }
        } else if (show!=null)screening(g,x,y,col-6,ah,false);
        else if (page.art.equals("print") && minecraft.level!=null) {
            var id=new net.minecraft.world.level.saveddata.maps.MapId(Integer.parseInt(page.preview));
            var data=minecraft.level.getMapData(id);
            int size=Math.min(col-8,ah-7);
            if(data!=null && size>0) {
                var texture=minecraft.getMapTextureManager().prepareMapTexture(id,data);
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED,texture,x-size/2,y,0,0,size,size,size,size);
            }
        } else if (page.art.equals("pet") && minecraft.level != null) {
            var pet = minecraft.level.getEntity(Integer.parseInt(page.preview));
            if (pet instanceof ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity) {
                var state = (ca.defnotean.pastelpetal.client.PastelPetRenderState)
                    minecraft.getEntityRenderDispatcher().getRenderer(pet).createRenderState(pet,1f);
                state.bodyRot=202;
                state.nameTag=null;
                state.xRot=5;
                state.yRot=-9;
                state.walkAnimationSpeed=0;
                if(state.activity==0)state.expression=0;
                state.shadowRadius=0;
                var angle=new Quaternionf().rotationX(-.12f);
                float portraitHeight=pet instanceof ca.defnotean.pastelpetal.entity.MochiMooseEntity ? 1.54f :
                    pet instanceof ca.defnotean.pastelpetal.entity.PastelBunnyEntity ? 1.07f : .96f;
                g.entity(state,ah*.87f/portraitHeight,new Vector3f(0,portraitHeight*.52f,0),
                    new Quaternionf().rotateZ((float)Math.PI).mul(angle),angle,x-col/2,y-4,x+col/2,y+ah-4);
            } else sprite(g,"pets",x-20,y+ah/2-20,40,40);
        } else if (page.art.equals("meadow")) {
            int size = Math.min(col-2,ah*5/3);
            int yy = y+(ah-size*3/5)/2-4;
            box(g,x-size/2-2,yy-2,size+4,size*3/5+5,paper.shadow);
            box(g,x-size/2-1,yy-1,size+2,size*3/5+2,paper.ink);
            sprite(g,"meadow",x-size/2,yy,size,size*3/5);
            for(int dx : new int[]{-size/2-2,size/2-12}) {
                int tape = dx<0 ? yy-2 : yy+size*3/5-3;
                g.fill(x+dx,tape,x+dx+15,tape+5,0xd6ffca82);
                for(int i=1;i<14;i+=4)g.fill(x+dx+i,tape+2,x+dx+i+2,tape+3,0xffe89473);
            }
        } else if (page.art.equals("avatar") && minecraft.player != null) {
            net.minecraft.world.entity.player.Player subject=minecraft.player;
            if(page.preview.startsWith("friend:") && minecraft.level!=null) {
                if(!(minecraft.level.getEntity(Integer.parseInt(page.preview.substring(7))) instanceof net.minecraft.world.entity.player.Player other)) {
                    sprite(g,"friends",x-19,y+ah/2-19,38,38);
                    return;
                }
                subject=other;
            }
            if(!large && page.frame>0 && ah>30) {
                int w=Math.min(col-16,ah+8),h=ah-4;
                int color=switch(page.frame){case 1->0xffde6d93;case 2->0xff5099bb;case 4->0xffe4a436;default->0xff80509a;};
                String seal=switch(page.frame){case 1->"flower";case 2->"theme4";case 4->"stickers/33";default->"star";};
                box(g,x-w/2,y-4,w,h,color);
                box(g,x-w/2+2,y-2,w-4,h-4,paper.wash);
                for(int i:new int[]{-1,1})for(int j:new int[]{0,1})
                    sprite(g,seal,x+i*(w/2-2)-5,y-8+j*(h-2),11,11);
            }
            var state = (AvatarRenderState)minecraft.getEntityRenderDispatcher().getRenderer(subject)
                .createRenderState(subject,1f);
            state.nameTag = null;
            state.scoreText = null;
            state.bodyRot = 180+rotation;
            state.yRot = 0;
            state.xRot = 0;
            state.walkAnimationSpeed = 0;
            state.scale = 1;
            state.shadowRadius = 0;
            var angle = new Quaternionf().rotationX(-.045f);
            int part=large?focus:page.preview.equals("face")?1:0;
            String code=Salon.worn(subject);
            char hat=code.length()>1?code.charAt(Look.Slot.HAT.ordinal()):'A';
            boolean tall=hat=='A'+14;
            boolean high=hat=='A'+10 || hat=='A'+17 || hat=='A'+18;
            float scale=switch(part){case 1->tall?.88f:high?.97f:1.04f;case 2->.86f;case 3->1.13f;default->tall?.354f:large?.376f:.391f;};
            float offset=switch(part){case 1->tall?1.80f:high?1.72f:1.66f;case 2->1.08f;case 3->.32f;default->tall?1.10f:large?.999f:1.09f;};
            long spirit=Spirit.of(subject);
            if(subject==minecraft.player && page.reflection!=0 && Spirit.origin(page.reflection)!=null){
                spirit=page.reflection;
                OriginLayer.tryOn(state,spirit);
            }
            if(Spirit.has(spirit,Spirit.FOX|Spirit.CURL)){
                boolean kitten=Spirit.has(spirit,Spirit.CURL);
                scale=kitten?.74f:.521f;
                offset=kitten?.39f:.61f;
                angle=new Quaternionf().rotationX(-.22f);
            }else if((Spirit.traits(spirit)&32767)!=0 || Spirit.has(spirit,Spirit.FORM)){
                int style=Spirit.traits(spirit);
                boolean crown=Spirit.stage(spirit)==5;
                boolean horns=Traits.Slot.ANTLERS.index(style)>1;
                if(part==0){
                    if(horns || crown){scale=Math.min(scale,crown?.313f:.341f);offset=crown?1.24f:1.18f;}
                    else if(Traits.Slot.EARS.index(style)!=0){scale=Math.min(scale,.36f);offset=1.14f;}
                }else if(part==1 && (horns || crown || Traits.Slot.EARS.index(style)!=0)){
                    scale=crown?.69f:.79f;offset=crown?1.88f:1.79f;
                }
            }
            int area=large?ah*8/5:col,yy=large?y:y-4;
            g.entity(state,Math.max(9,ah*scale),new Vector3f(0,offset,0),new Quaternionf().rotateZ((float)Math.PI).mul(angle),
                angle,x-area/2,yy,x+area/2,yy+ah);
        } else {
            int size = Math.min(col-12,Math.min(74,ah-5));
            int cy = y+ah/2-4;
            box(g,x-size/2-4,cy-size/2-4,size+8,size+8,paper.wash);
            int lift = page.simple ? 0 : Math.round(1.3f*(float)Math.sin(age*.12));
            if (page.art.startsWith("item:")) {
                g.pose().pushMatrix();
                g.pose().translate(x-size/2,cy-size/2+lift);
                g.pose().scale(size/16f,size/16f);
                g.item(stack(page.art),0,0);
                g.pose().popMatrix();
            } else sprite(g,page.art,x-size/2,cy-size/2+lift,size,size);
            sprite(g,"star",x+size/2-3,cy-size/2-4-lift,10,10);
            sprite(g,"star",x-size/2-10,cy+size/4+lift,8,8);
        }
    }

    private final class PaperButton extends Button {
        final Spread.Entry entry;
        final boolean nav;
        PaperButton(int x,int y,int w,int h,Spread.Entry entry,Runnable action,boolean nav) {
            super(x,y,w,h,Component.literal(entry.label()),b -> action.run(),DEFAULT_NARRATION);
            this.entry = entry;
            this.nav = nav;
            if (!entry.hint().isEmpty()) setTooltip(Tooltip.create(Component.literal(entry.label()+"\n"+entry.hint())));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean hover = isHighlighted() && active;
            int ink = paper.ink;
            if(entry.icon().startsWith("hue")){
                int id=entry.icon().charAt(3)-'0';
                boolean selected=model.swatch()==id;
                int color=ca.defnotean.pastelpetal.block.PastelColor.byIndex(id).getColorHex()|0xff000000;
                box(g,x,y+1,w,h,paper.edge);
                box(g,x,y,w,h,hover?paper.ink:selected?GOLD:paper.soft);
                box(g,x+1,y+1,w-2,h-2,color);
                if(selected)box(g,x+3,y+h-4,w-6,2,0xff583446);
                center(g,font,entry.label(),x+w/2,y+5,0xff351e35,w-3);
                return;
            }
            if(entry.icon().startsWith("piano")) {
                int n=entry.icon().charAt(5)-'0';
                int[] colors={0xffffb2ad,0xffffcf91,0xffffebac,0xffc2e9b7,0xff98e1db,0xff9ac9fa,0xffc2b5f9,0xfff2c0eb};
                box(g,x,y,w,h,paper.edge);
                box(g,x+1,y+1,w-2,h-(hover?2:4),hover?0xfffff1dc:colors[n]);
                center(g,font,entry.label(),x+w/2,y+h-13,0xff452740,w-1);
                if(n!=2 && n!=6 && n!=7 && h>=28)box(g,x+w-3,y,5,h/3,0xff412637);
                return;
            }
            if (nav) {
                box(g,x,y+1,w,h,paper.edge);
                box(g,x,y,w,h,hover ? paper.ink : paper.cloth);
                center(g,font,entry.label(),x+w/2,y+h/2-4,hover ? paper.paper : 0xfffff9ed,w-3);
                return;
            }
            if (hover) box(g,x,y,w,h,paper.wash);
            g.fill(x+2,y+h-1,x+w-2,y+h,hover?paper.cloth:paper.shadow);
            int dx = page.home ? 1 : 3;
            icon(g,entry.icon(),x+dx,y+(h-16)/2-(hover&&!page.simple?1:0));
            if(page.home && entry.icon().equals("friends") && page.alerts>0) {
                box(g,x+10,y,10,10,0xffba2459);
                center(g,font,page.alerts>9?"+":Integer.toString(page.alerts),x+15,y+1,0xffffffff,9);
            }
            int tx = x+dx+18;
            int max = w-dx-20;
            if(h<22 && !page.home) {
                g.text(font,fit(font,entry.label(),max),tx,y+h/2-4,ink,false);
                return;
            }
            if (page.home) {
                String label = entry.label();
                float scale = Math.min(1f,(float)max/Math.max(1,font.width(label)));
                g.pose().pushMatrix();
                g.pose().translate(tx,y+(h-8*scale)/2);
                g.pose().scale(scale,scale);
                g.text(font,label,0,0,ink,false);
                g.pose().popMatrix();
            } else {
                int ty = y+h/2-10;
                g.text(font,fit(font,entry.label(),max),tx,ty,ink,false);
                g.text(font,fit(font,entry.hint(),max),tx,ty+10,paper.soft,false);
                if (entry.meter() >= 0) {
                    g.fill(tx,y+h-4,x+w-3,y+h-2,paper.shadow);
                    g.fill(tx,y+h-4,tx+(w-3-(tx-x))*entry.meter()/100,y+h-2,paper.score);
                }
            }
        }
    }
}
