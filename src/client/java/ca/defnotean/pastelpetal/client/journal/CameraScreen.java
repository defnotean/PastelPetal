package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.petalborn.Epilogue;

import ca.defnotean.pastelpetal.photo.Prints;
import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.collection.CardBook;
import static ca.defnotean.pastelpetal.client.journal.Stationery.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The shutter and all private-roll controls are client-owned buttons. */
public final class CameraScreen extends Screen {
    private final Stationery paper=new Stationery(Camera.theme,Camera.contrast);
    private enum View { SHOOT, EDIT, FRAMES, STICKERS, ROLL, GRID, PRINT, DISCARD }
    private View mode,previous;
    private boolean stories;
    private Film film;
    private SketchScreen drawing;
    private boolean quilt;
    private List<Path> files=List.of();
    private Set<Path> favorites=new HashSet<>();
    private List<Integer> albumIds=List.of();
    private AlbumPage thumbnails;
    private int albumPage,albumPages;
    private boolean favoritesOnly;
    private int index,stickerPage,stickerPages;
    private boolean saved,previewReady;
    private String savedCaption;
    private int x,y,w,h,cx,right,col,step,row,noticeAge,pending;
    private String notice="";
    private EditBox titleField;
    private final Map<Key,Integer> frameButtons=new LinkedHashMap<>();
    static CameraScreen quilt(Film copy){
        var screen=new CameraScreen(copy);
        screen.quilt=true;
        return screen;
    }
    CameraScreen(Film film) {this(film,null,false);}
    CameraScreen(Film film, SketchScreen drawing, boolean alreadySaved) {
        super(Component.literal("Pocket camera"));
        this.drawing=drawing;
        this.film=film;mode=film==null?View.SHOOT:View.EDIT;
        if(alreadySaved){saved=true;savedCaption=film.caption;}
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick() {
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive()) {minecraft.gui.setScreen(null);return;}
        if(noticeAge>0)noticeAge--;
        if(pending>0 && --pending==0)message("No print response yet");
    }
    void message(String line) {
        notice=line;noticeAge=100;
        if(mode==View.PRINT) {
            pending=0;
            if(line.startsWith("Printed")){mode=previous;Camera.sound(minecraft,"stamp");}
            rebuildWidgets();
        }
    }
    @Override public void removed() {
        releasePage();
        if(previewReady)minecraft.getTextureManager().release(Film.PREVIEW);
        previewReady=false;
        super.removed();
    }
    @Override public void onClose() {
        if(mode==View.GRID){show(film==null?View.SHOOT:View.ROLL);return;}
        if(mode==View.FRAMES){film.display(minecraft);show(View.EDIT);return;}
        if(mode==View.STICKERS){show(View.EDIT);return;}
        if(mode==View.PRINT||mode==View.DISCARD){mode=previous;pending=0;rebuildWidgets();return;}
        if(mode==View.EDIT && !saved) {previous=mode;mode=View.DISCARD;rebuildWidgets();return;}
        super.onClose();
    }
    private void show(View view) {
        if(view!=View.GRID)releasePage();
        mode=view;noticeAge=0;rebuildWidgets();
    }
    private void releasePage() {
        if(thumbnails!=null)thumbnails.close(minecraft);
        thumbnails=null;
    }
    private void controls(int count) {
        step=Math.min(32,(h-48)/count);
        row=y+30;
    }
    private Key add(String art,String label,Runnable task) {
        var key=addRenderableWidget(new Key(right,row,col,step-2,art,label,task));
        row+=step;
        return key;
    }
    private void update() {
        saved=false;savedCaption=null;
        film.display(minecraft);previewReady=true;rebuildWidgets();
    }
    private void keep() {
        if(saved){message("Already in your private roll");return;}
        try {
            var file=film.keep(minecraft);saved=true;savedCaption=film.caption;
            if(drawing!=null)drawing.saved();
            Camera.sound(minecraft,"stamp");rebuildWidgets();message("Saved on this device");
            if(film.portrait!=null){
                try{
                    NatureWalk.pin(minecraft,film.portrait,file);
                    message("Pinned  ·  "+film.portrait.title);
                }catch(IOException | RuntimeException e){message("Photo saved  ·  Could not pin");}
            }
        } catch(IOException | RuntimeException e){message("Could not save your photo");}
    }
    static void openAlbum(net.minecraft.client.Minecraft mc,Path chosen){
        var screen=new CameraScreen(null);
        mc.gui.setScreen(screen);
        screen.album(chosen);
    }
    private void album(){album(null);}
    private void album(Path chosen) {
        try {
            files=Film.roll(minecraft);
            if(files.isEmpty()){message("No saved photos yet");return;}
            try {favorites=AlbumPage.favorites(files);}catch(IOException e){favorites=new HashSet<>();}
            favoritesOnly=false;
            if(chosen==null)load(0,1);
            else if(files.contains(chosen))load(files.indexOf(chosen),0);
            else message("Photo no longer available");
        } catch(IOException | RuntimeException e){message("Could not open the roll");}
    }
    private void load(int cursor,int direction) {
        if(files.isEmpty())return;
        for(int attempt=0;attempt<(direction==0?1:Math.min(10,files.size()));attempt++) {
            int next=Math.floorMod(cursor+direction*attempt,files.size());
            try {
                var pic=Film.open(files.get(next));
                pic.display(minecraft);
                previewReady=true;index=next;film=pic;saved=true;drawing=null;quilt=false;
                show(View.ROLL);return;
            }catch(IOException | RuntimeException ignored){}
        }
        if(mode!=View.GRID)browse(false);
        message("Cannot read that photo");
    }
    private void star() {
        var current=files.get(index);
        try {
            AlbumPage.toggle(favorites,current);
            if(favorites.isEmpty())favoritesOnly=false;
            rebuildWidgets();
            message(favorites.contains(current)?"Saved as a favorite":"Removed from favorites");
            Camera.sound(minecraft,"stamp");
        }catch(IOException | RuntimeException e){message("Could not save favorite");}
    }
    private void browse(boolean only) {
        var visible=new ArrayList<Integer>();
        for(int i=0;i<files.size();i++)if(!only || favorites.contains(files.get(i)))visible.add(i);
        if(visible.isEmpty()){message("Mark a photo as a favorite first");return;}
        favoritesOnly=only;
        albumIds=visible;
        albumPages=Math.ceilDiv(visible.size(),AlbumPage.COUNT);
        albumPage=Math.max(0,visible.indexOf(index))/AlbumPage.COUNT;
        show(View.GRID);
    }
    private void turn(int direction) {
        albumPage=Math.floorMod(albumPage+direction,albumPages);
        rebuildWidgets();
        Camera.sound(minecraft,"turn");
    }
    private void contactSheet() {
        int offset=albumPage*AlbumPage.COUNT;
        var ids=albumIds.subList(offset,Math.min(offset+AlbumPage.COUNT,albumIds.size()));
        var paths=ids.stream().map(files::get).toList();
        if(thumbnails==null || !thumbnails.matches(paths)){
            releasePage();
            thumbnails=new AlbumPage(minecraft,paths);
        }
        int cell=Math.min(col/3,(h-85)/3);
        int start=right+(col-3*cell)/2;
        for(int i=0;i<ids.size();i++)
            addRenderableWidget(new Picture(start+i%3*cell,y+29+i/3*cell,cell-2,i,ids.get(i)));
        int footer=y+h-54;
        if(albumPages>1) {
            addRenderableWidget(new Key(right,footer,col/2-1,18,"","Previous",()->turn(-1)));
            addRenderableWidget(new Key(right+col/2+1,footer,col/2-1,18,"","Next",()->turn(1)));
        }
        addRenderableWidget(new Key(right,footer+21,col*2/3-1,18,"",favoritesOnly?"All photos":"Favorites",()->browse(!favoritesOnly)));
        addRenderableWidget(new Key(right+col*2/3+1,footer+21,col-col*2/3-1,18,"","Back",this::onClose));
    }
    private void print() {
        if(!ClientPlayNetworking.canSend(Prints.Develop.TYPE)){message("Printing unavailable in this world");return;}
        previous=mode;show(View.PRINT);
    }
    private void submit() {
        if(pending>0 || film==null || !ClientPlayNetworking.canSend(Prints.Develop.TYPE))return;
        pending=120;
        ClientPlayNetworking.send(new Prints.Develop(film.paper(),film.caption));
        rebuildWidgets();
    }
    private void tool(String name,String[] values,int current,Runnable onPress) {
        add("star",name+"  ·  "+values[current],onPress);
    }
    private void chooseFrame(int id) {
        if(id==film.frame){onClose();return;}
        film.frame=id;
        mode=View.EDIT;update();
    }
    private void frames(){
        int count=0;
        int cell=col/2;
        boolean bonus=(Settings.preferences.style()>>>16)!=0;
        stories&=bonus;
        int rows=stories?8:7;
        controls(rows+1);
        for(int i=stories?Epilogue.FIRST_FRAME:0;i<(stories?Film.frameCount():Epilogue.FIRST_FRAME);i++){
            int id=i;
            if(stories){
                if(!Settings.preferences.storyFrame(id-Epilogue.FIRST_FRAME))continue;
            }else if(id>=Film.STARTER_FRAMES && !Settings.preferences.souvenir(id-Film.STARTER_FRAMES))continue;
            var key=new Key(right+cell*(count%2),row+step*(count/2),cell-2,step-2,Film.thumbnail(id),
                Film.frameName(id),()->chooseFrame(id));
            key.selected=film.frame==id;
            frameButtons.put(key,id);
            addRenderableWidget(key);
            count++;
        }
        row+=rows*step;
        if(bonus){
            addRenderableWidget(new Key(right,row,cell-1,step-2,"",stories?"Classic":"Stories",()->{
                stories=!stories;rebuildWidgets();
            }));
            addRenderableWidget(new Key(right+cell,row,col-cell-1,step-2,"","Back",this::onClose));
        }else add("home","Back",this::onClose);
    }
    private int hoveredFrame(){
        for(var entry:frameButtons.entrySet())if(entry.getKey().highlighted())return entry.getValue();
        return film.frame;
    }
    private void pick(int id){
        if(film.stickers[film.corner]==id){show(View.EDIT);return;}
        film.stickers[film.corner]=id;
        mode=View.EDIT;
        update();
    }
    private void stickerSheet(){
        var ids=new ArrayList<Integer>();
        for(int i=1;i<Film.STICKERS.length;i++)ids.add(i);
        for(var card:CardBook.cards())if(card.visible(Settings.preferences.stickers()))ids.add(Film.STICKERS.length+card.id());
        stickerPages=(ids.size()+15)/16;
        stickerPage=Math.clamp(stickerPage,0,stickerPages-1);
        controls(6);
        int cell=col/4;
        for(int n=0;n<16 && n+16*stickerPage<ids.size();n++){
            int id=ids.get(n+16*stickerPage);
            var key=new Key(right+cell*(n%4),row+step*(n/4),cell-2,step-2,Film.stickerArt(id),Film.stickerName(id),()->pick(id));
            key.selected=film.stickers[film.corner]==id;
            addRenderableWidget(key);
        }
        row+=step*4;
        if(stickerPages>1){
            addRenderableWidget(new Key(right,row,col/2-1,step-2,"","Previous",()->{
                stickerPage=Math.floorMod(stickerPage-1,stickerPages);rebuildWidgets();
            }));
            addRenderableWidget(new Key(right+col/2+1,row,col/2-1,step-2,"","Next",()->{
                stickerPage=(stickerPage+1)%stickerPages;rebuildWidgets();
            }));
        }
        row+=step;
        addRenderableWidget(new Key(right,row,col/2-1,step-2,"","Remove",()->pick(0)));
        addRenderableWidget(new Key(right+col/2+1,row,col/2-1,step-2,"","Back",this::onClose));
    }
    @Override protected void init() {
        w=Math.min(448,width-14)&~1;h=Math.min(274,height-16);
        x=(width-w)/2;y=(height-h)/2;col=w/2-30;cx=x+16+col/2;right=x+w/2+14;
        titleField=null;
        frameButtons.clear();
        if(film!=null&&!previewReady){film.display(minecraft);previewReady=true;}
        switch(mode) {
            case SHOOT -> {
                controls(9);
                add("camera","Viewfinder",()->minecraft.gui.setScreen(new ViewfinderScreen()));
                add("camera","Take photo",()->Camera.shoot(minecraft));
                add("profile",new String[]{"Scene","Selfie","Over the shoulder"}[Camera.mode],()->{
                    Camera.mode=(Camera.mode+1)%3;rebuildWidgets();
                });
                add("date","Timer  ·  "+(Camera.delay==0?"Off":Camera.delay+" seconds"),()->{
                    Camera.cycleTimer();rebuildWidgets();
                });
                add("friends","Pose  ·  "+ca.defnotean.pastelpetal.journal.Desk.human(Prints.POSES.get(Camera.pose)),()->{
                    Camera.cyclePose();
                    rebuildWidgets();
                });
                add("pets","Photo walks",()->minecraft.gui.setScreen(new PhotoWalkScreen(0)));
                add("note","Private album",this::album);
                add("note","My scrapbook",()->minecraft.gui.setScreen(new ScrapbookScreen("")));
                add("home","Close",this::onClose);
            }
            case EDIT -> {
                controls(8);
                titleField=addRenderableWidget(new EditBox(font,right+5,row+(step-10)/2,col-10,12,Component.literal("Caption")));
                titleField.setBordered(false);
                titleField.setTextShadow(false);
                titleField.setTextColor(paper.ink);
                titleField.setMaxLength(48);titleField.setValue(film.caption);
                row+=step;
                tool("Filter",Film.FILTERS,film.filter,()->{film.filter=(film.filter+1)%Film.FILTERS.length;update();});
                add("star","Frame  ·  "+Film.frameName(film.frame),()->{
                    stories=film.frame>=Epilogue.FIRST_FRAME;
                    film.display(minecraft,true);show(View.FRAMES);
                });
                add("star","Sticker  ·  "+Film.stickerName(film.stickers[film.corner]),()->show(View.STICKERS));
                tool("Place",Film.CORNERS,film.corner,()->{film.corner=(film.corner+1)%4;rebuildWidgets();});
                var save=add("note",saved?"Private album":"Keep privately",()->{
                    if(saved)album();else keep();
                });
                titleField.setResponder(s->{
                    film.caption=s;
                    boolean stored=s.equals(savedCaption);
                    if(saved!=stored){
                        saved=stored;
                        save.rename(stored?"Private album":"Keep privately");
                    }
                });
                add("gift","Print a postcard",this::print);
                if(drawing!=null)add("note","Back to drawing",()->drawing.resume(saved));
                else if(quilt)add("home","Close",this::onClose);
                else if(film.walkIndex>=0 && (saved || film.collage))add("pets","Photo walks",()->{
                    if(saved)minecraft.gui.setScreen(new PhotoWalkScreen(film.walkIndex));
                    else {previous=mode;show(View.DISCARD);}
                });
                else add("camera","Retake",()->{
                    if(saved){film=null;show(View.SHOOT);}
                    else {previous=mode;show(View.DISCARD);}
                });
            }
            case STICKERS -> stickerSheet();
            case FRAMES -> frames();
            case GRID -> contactSheet();
            case ROLL -> {
                controls(10);
                add("camera","Browse photos",()->browse(favoritesOnly));
                add("star",favorites.contains(files.get(index))?"Unfavorite":"Favorite",this::star);
                add("note","Older",()->load(index+1,1));
                add("note","Newer",()->load(index-1,-1));
                add("star","Edit a copy",()->{saved=false;savedCaption=null;show(View.EDIT);});
                add("note","Sketch a copy",()->minecraft.gui.setScreen(new SketchScreen(Sketch.from(film))));
                add("note","Start a page",()->minecraft.gui.setScreen(new ScrapbookScreen(files.get(index).getFileName().toString())));
                add("gift","Print a postcard",this::print);
                add("camera","Take another",()->{film=null;show(View.SHOOT);});
                add("home","Close",this::onClose);
            }
            case PRINT -> {
                controls(6);row+=step*3;
                add("gift",pending>0?"Printing…":"Share & print",this::submit);
                add("home","Cancel",this::onClose);
            }
            case DISCARD -> {
                controls(5);row+=step;
                add("note","Keep editing",this::onClose);
                if(drawing!=null)add("note","Back to drawing",()->drawing.resume(saved));
                else if(film.walkIndex>=0){
                    if(film.collage)add("pets","Discard and go back",()->minecraft.gui.setScreen(new PhotoWalkScreen(film.walkIndex)));
                    else add("camera","Discard and retake",()->minecraft.gui.setScreen(new ViewfinderScreen(film.walkIndex)));
                }else if(!quilt)add("camera","Discard and retake",()->{film=null;saved=false;show(View.SHOOT);});
                add("home","Discard and close",() -> minecraft.gui.setScreen(null));
            }
        }
        addRenderableWidget(new Key(x+w-24,y-2,18,16,"","x",this::onClose));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fillGradient(0,0,width,height,0x89271630,0xb7291930);}
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        paper.binding(g,x,y,w,h);
        String heading=switch(mode) {
            case SHOOT -> "Pocket camera";
            case EDIT -> quilt?"Friendship quilt":film.collage?"Walk collage":film.walkIndex>=0?"Photo walk":drawing==null?"Develop":"My drawing";
            case STICKERS -> "Sticker sheet";
            case FRAMES -> "Photo frames";
            case PRINT -> drawing==null?"Print this photo?":"Print drawing?";
            case DISCARD -> quilt?"Unsaved quilt":drawing==null?"Unsaved photo":"Unsaved drawing";
            case ROLL -> "Private album";
            case GRID -> favoritesOnly?"Favorites":"Photo album";
        };
        center(g,font,heading,cx,y+13,paper.ink,col);
        // Keep both caption lines clear of the bookmark, even at the minimum GUI size.
        int size=Math.min(col-12,h-88);
        int top=y+32;
        if(mode==View.SHOOT) {
            int iconSize=Math.min(size-12,88);
            box(g,cx-size/2-3,top-3,size+6,size+6,paper.wash);
            sprite(g,"camera",cx-iconSize/2,top+(size-iconSize)/2,iconSize,iconSize);
            sprite(g,"star",cx+iconSize/2-3,top+6,14,14);
            sprite(g,"flower",cx-iconSize/2-10,top+size-26,15,15);
        } else if(film!=null) {
            box(g,cx-size/2-4,top-4,size+8,size+12,paper.shadow);
            box(g,cx-size/2-3,top-4,size+6,size+10,0xfffff9ed);
            g.blit(GuiPipeline.TEXTURED,Film.PREVIEW,cx-size/2,top,0,0,size,size,size,size);
            if(mode==View.FRAMES){
                int id=hoveredFrame();
                if(id!=0)sprite(g,"frames/"+id,cx-size/2,top,size,size);
                for(int i=0;i<4;i++)if(film.stickers[i]>0) {
                    int stamp=size/6,margin=Math.max(1,size*10/Film.SIDE);
                    int sx=cx-size/2+(i==0||i==3?size-stamp-margin:margin);
                    int sy=top+(i<2?size-stamp-margin:margin);
                    sprite(g,Film.stickerArt(film.stickers[i]),sx,sy,stamp,stamp);
                }
            }
        }
        String sub=switch(mode) {
            case SHOOT -> "Only the game view";
            case EDIT -> film.portrait!=null?film.portrait.title:film.walkIndex>=0 && !film.collage?"No animal in focus":film.caption.isBlank()?"On this device":film.caption;
            case STICKERS -> Film.CORNERS[film.corner];
            case FRAMES -> Film.frameName(hoveredFrame());
            case PRINT -> "1 paper + 1 ink sac";
            case DISCARD -> "This edit is local";
            case ROLL -> film.caption.isEmpty()?"A little moment":film.caption;
            case GRID -> film==null?"Choose a photo":film.caption.isEmpty()?"A little moment":film.caption;
        };
        String line=switch(mode) {
            case SHOOT -> Camera.cancelHint();
            case EDIT -> saved?"Kept privately":film.portrait!=null?"Keep to pin photo":"Save before leaving";
            case STICKERS -> "One for each corner";
            case FRAMES -> "Select a border";
            case PRINT -> "Need a free slot";
            case DISCARD -> "Original stays safe";
            case ROLL -> (index+1)+" / "+files.size()+"  ·  Local";
            case GRID -> albumIds.size()+(favoritesOnly?" starred  ·  Local":" on this device");
        };
        if(titleField!=null) {
            int ay=y+30;
            box(g,right,ay,col,step-2,titleField.isFocused()?paper.ink:paper.soft);
            box(g,right+1,ay+1,col-2,step-4,paper.wash);
            if(titleField.getValue().isEmpty() && !titleField.isFocused())
                g.text(font,fit(font,"Caption (optional)",col-10),right+5,titleField.getY(),paper.soft,false);
        }
        if(mode==View.ROLL && favorites.contains(files.get(index)))sprite(g,"star",cx+size/2-9,top-5,14,14);
        center(g,font,sub,cx,top+size+12,paper.score,col);
        if(font.width(sub)>col && g.mouseX()<right && g.mouseY()>top+size)
            g.setTooltipForNextFrame(font,Component.literal(sub),g.mouseX(),g.mouseY());
        center(g,font,line,cx,top+size+24,paper.soft,col);
        String rightTitle=switch(mode){
            case SHOOT -> "Choose a view";
            case EDIT -> "Make it yours";
            case STICKERS -> "Stickers  ·  "+(stickerPage+1)+" / "+stickerPages;
            case FRAMES -> stories?"Story frames":"Choose a frame";
            case ROLL -> "Camera roll";
            case GRID -> "Photos  ·  "+(albumPage+1)+" / "+albumPages;
            case PRINT -> "Share with this world";
            case DISCARD -> "Leave the studio?";
        };
        g.text(font,fit(font,rightTitle,col-4),right+1,y+13,paper.ink,false);
        if(mode==View.PRINT) {
            var lines=font.split(Component.literal("Sends this picture and caption to the server as a map. Other players can see the print."),col);
            int yy=y+29;
            for(var l:lines){g.text(font,l,right+1,yy,paper.soft,false);yy+=10;}
        }
        if(mode==View.STICKERS && stickerPages==1)
            center(g,font,"Find more in Keepsake cards",right+col/2,y+30+4*step+(step-8)/2,paper.soft,col);
        if(mode==View.FRAMES && frameButtons.size()<=(stories?14:12))
            center(g,font,stories?"Explore epilogues":"Day trips unlock more",right+col/2,y+30+(stories?7:6)*step+(step-8)/2,paper.soft,col);
        super.extractRenderState(g);
        if(noticeAge>0) {
            int width=Math.min(w-16,font.width(notice)+14);
            box(g,x+(w-width)/2,y-4,width,15,paper.edge);
            center(g,font,notice,x+w/2,y,0xfffff4e3,width-5);
        }
    }
    private final class Picture extends Button {
        private final int slot,number;
        private boolean described;
        Picture(int x,int y,int size,int slot,int number) {
            super(x,y,size,size,Component.literal("Photo "+(number+1)),b->load(number,0),DEFAULT_NARRATION);
            this.slot=slot;
            this.number=number;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            if(thumbnails==null)return;
            int x=getX(),y=getY(),side=getWidth();
            var id=thumbnails.image(slot);
            String title=thumbnails.caption(slot);
            if(!described && title!=null) {
                setTooltip(Tooltip.create(Component.literal(title)));
                described=true;
            }
            box(g,x,y,side,side,isHighlighted()?paper.ink:number==index?paper.cloth:paper.shadow);
            box(g,x+2,y+2,side-4,side-4,0xfffff8ec);
            int size=side-8;
            if(id!=null)g.blit(GuiPipeline.TEXTURED,id,x+4,y+3,0,0,size,size,size,size);
            else sprite(g,title==null?"camera":"lock",x+side/2-7,y+side/2-7,14,14);
            if(favorites.contains(files.get(number)))sprite(g,"star",x+side-14,y+side-14,13,13);
        }
    }
    private final class Key extends Button {
        private final String id;
        private String label;
        private boolean selected;
        boolean highlighted(){return isHighlighted();}
        Key(int x,int y,int w,int h,String icon,String label,Runnable action) {
            super(x,y,w,h,Component.literal(label),b->action.run(),DEFAULT_NARRATION);
            this.id=icon;this.label=label;
            setTooltip(Tooltip.create(Component.literal(label)));
        }
        private void rename(String title) {
            label=title;
            setMessage(Component.literal(title));
            setTooltip(Tooltip.create(getMessage()));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            if(frameButtons.containsKey(this)) {
                int size=Math.min(21,h-2);
                box(g,x,y,w,h,highlighted()?paper.trim:selected?paper.cloth:paper.wash);
                sprite(g,id,x+2,y+(h-size)/2,size,size);
                float scale=Math.min(1f,(float)(w-size-7)/Math.max(1,font.width(label)));
                g.pose().pushMatrix();
                g.pose().translate(x+size+4,y+(h-8*scale)/2);
                g.pose().scale(scale,scale);
                g.text(font,label,0,0,highlighted()?paper.onTrim:selected?0xfffff9ed:paper.ink,false);
                g.pose().popMatrix();
                return;
            }
            if(id.startsWith("stickers/")){
                int size=Math.min(w,h)-2;
                box(g,x,y,w,h,isHighlighted()?paper.trim:selected?paper.cloth:paper.wash);
                sprite(g,id,x+(w-size)/2,y+(h-size)/2,size,size);
                return;
            }
            boolean bright=label.equals("Take photo")||label.equals("Keep privately")||label.equals("Share & print")||id.isEmpty();
            box(g,x,y,w,h,isHighlighted()?paper.trim:bright?paper.cloth:paper.wash);
            if(!id.isEmpty()){
                int icon=Math.min(12,h);
                sprite(g,id,x+3,y+(h-icon)/2,icon,icon);
            }
            int shift=id.isEmpty()?0:14;
            center(g,font,label,x+(w+shift)/2,y+(h-8)/2,isHighlighted()?paper.onTrim:bright?0xfffff9ed:paper.ink,w-shift-6);
        }
    }
}
