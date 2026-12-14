package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.journal.Journal;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static ca.defnotean.pastelpetal.client.journal.Stationery.*;
import static ca.defnotean.pastelpetal.client.journal.Scraps.*;

/** Local scrapbook. It only references photos the player has chosen from this profile's roll. */
final class ScrapbookScreen extends Screen {
    private enum View { LOADING, READ, INDEX, EDIT, PHOTOS, STICKERS, LEAVE }
    private final String initialPhoto;
    private View mode=View.LOADING;
    private Scraps store;
    private Stationery paper;
    private List<Page> shelf=List.of(),index=List.of();
    private boolean navigation;
    private Page current,editing;
    private Entry draft,start;
    private boolean archived,stars;
    private int indexPage,photoPage,slot,markPage,markPages,notePage,lines;
    private List<Path> photos=List.of(),shown=List.of();
    private Set<Path> favorites=Set.of();
    private AlbumPage preview,grid;
    private List<FormattedCharSequence> notes=List.of();
    private int x,y,w,h,col,left,right,cx,end,noticeTime,bodyTop,bodyH,step;
    private String notice="";
    private EditBox heading;
    private MultiLineEditBox body;
    ScrapbookScreen(String photo){
        super(Component.literal("My scrapbook"));
        initialPhoto=photo;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(minecraft.level==null || minecraft.player==null || !minecraft.player.isAlive())minecraft.gui.setScreen(null);
        if(noticeTime>0)noticeTime--;
    }
    @Override public void removed(){
        if(preview!=null)preview.close(minecraft);
        if(grid!=null)grid.close(minecraft);
        preview=grid=null;
        super.removed();
    }
    private void message(String text){notice=text;noticeTime=88;}
    private void show(View view){
        mode=view;
        noticeTime=0;
        if(grid!=null && view!=View.PHOTOS){grid.close(minecraft);grid=null;}
        rebuildWidgets();
    }
    private void open(){
        var mc=minecraft;
        store=Scraps.open(mc);
        var archive=store;
        CompletableFuture.supplyAsync(()->{
            try{return archive.shelf();}catch(IOException | RuntimeException e){return null;}
        }).thenAccept(book->mc.execute(()->{
            if(mc.gui.screen()!=this || mode!=View.LOADING)return;
            if(book!=null)shelf=book.pages();
            current=shelf.stream().filter(p->!p.archived()).findFirst().orElse(null);
            if(!initialPhoto.isEmpty())edit(null,initialPhoto);
            else show(View.READ);
            if(book==null)message("Could not open the scrapbook");
            else if(book.unreadable()>0)message("Could not read "+book.unreadable()+(book.unreadable()==1?" page":" pages"));
        }));
    }
    private void read(Page page){
        current=page;editing=null;draft=start=null;notePage=0;
        show(View.READ);
    }
    private void turn(int direction){
        if(current==null)return;
        var list=shelf.stream().filter(p->p.archived()==current.archived()).toList();
        read(list.get(Math.floorMod(list.indexOf(current)+direction,list.size())));
        Camera.sound(minecraft,"turn");
    }
    private void browse(boolean tucked){
        archived=tucked;
        index=shelf.stream().filter(p->p.archived()==tucked).toList();
        indexPage=Math.max(0,index.indexOf(current))/5;
        show(View.INDEX);
    }
    private void edit(Page page,String photo){
        editing=page;
        start=page==null?Entry.fresh(Camera.theme,""):page.data();
        draft=photo.isEmpty()?start:start.withPhotos(photo,"");
        show(View.EDIT);
    }
    private void finish(Page page){
        var contents=new ArrayList<>(shelf);
        contents.removeIf(p->p.name().equals(page.name()));
        contents.add(page);
        contents.sort(Comparator.comparing(Page::name).reversed());
        shelf=List.copyOf(contents);
        Camera.sound(minecraft,"stamp");
        read(page);
    }
    private void save(boolean copy){
        if(draft.empty()){message("Add a picture, a title or a note");return;}
        try{
            finish(store.save(copy?null:editing,draft.archive(false)));
            message("Saved on this device");
        }catch(IOException | RuntimeException e){message("Page unavailable. Your draft is still here.");}
    }
    private void archive(){
        boolean tuck=!current.archived();
        try{
            finish(store.save(current,current.data().archive(tuck)));
            message(tuck?"Moved to the archive":"Returned to your pages");
        }catch(IOException | RuntimeException e){message("Could not move this page");}
    }
    @Override public void onClose(){
        switch(mode){
            case INDEX -> show(View.READ);
            case EDIT -> {if(!draft.equals(start))show(View.LEAVE);else read(current);}
            case PHOTOS,STICKERS,LEAVE -> show(View.EDIT);
            default -> super.onClose();
        }
    }
    @Override public boolean keyPressed(KeyEvent e){
        if(mode==View.EDIT && e.key()==InputConstants.KEY_S && (e.hasControlDown() || e.hasControlDownWithQuirk())){
            save(false);return true;
        }
        if(mode==View.READ && current!=null){
            if(e.key()==InputConstants.KEY_PAGEUP){turn(-1);return true;}
            if(e.key()==InputConstants.KEY_PAGEDOWN){turn(1);return true;}
        }
        return super.keyPressed(e);
    }
    @Override public Component getNarrationMessage(){
        String text=switch(mode){
            case READ -> current==null?"Make your first page.":current.data().heading()+". "+current.data().notes();
            case EDIT -> "Write a title and a note. Choose photos and a sticker. Control S to save privately.";
            case LEAVE -> "Your changes are unsaved.";
            case PHOTOS -> "Select a picture from your private album.";
            case STICKERS -> "Choose a sticker.";
            case INDEX -> archived?"Archived pages":"My pages";
            case LOADING -> "Opening your pages.";
        };
        return Component.literal("My scrapbook. "+text);
    }
    @Override protected void init(){
        w=Math.min(448,width-14)&~1;h=Math.min(274,height-16);
        x=(width-w)/2;y=(height-h)/2;col=w/2-30;left=x+16;cx=left+col/2;right=x+w/2+14;
        end=y+h-44;step=Math.min(23,(h-60)/7);
        heading=null;body=null;navigation=false;
        var data=data();
        paper=new Stationery(data==null?Camera.theme:data.paper(),Camera.contrast);
        var paths=data==null?List.<Path>of():store.pictures(data);
        if(preview!=null && !preview.matches(paths)){preview.close(minecraft);preview=null;}
        if(preview==null && !paths.isEmpty())preview=new AlbumPage(minecraft,paths,true);
        switch(mode){
            case READ -> readControls();
            case INDEX -> indexControls();
            case EDIT -> editor();
            case PHOTOS -> picker();
            case STICKERS -> stickers();
            case LEAVE -> leave();
            case LOADING -> {if(store==null)open();}
        }
        button(x+w-24,y-2,18,16,"x","Close",true,this::onClose);
    }
    private Entry data(){return draft!=null?draft:current==null?null:current.data();}
    private void button(int xx,int yy,int ww,int hh,String title,String tip,boolean active,Runnable task){
        addRenderableWidget(new Key(xx,yy,ww,hh,title,tip,active,task));
    }
    private void half(int row,boolean second,String title,String tip,boolean on,Runnable task){
        button(right+(second?col/2+1:0),row,col/2-1,step-2,title,tip,on,task);
    }
    private void full(int row,String title,String tip,boolean on,Runnable task){
        button(right,row,col,step-2,title,tip,on,task);
    }
    private void readControls(){
        if(current!=null){
            notes=font.split(Component.literal(current.data().notes().isBlank()?"":current.data().notes()),col-8);
            lines=Math.max(1,(end-step-y-49)/11);
            int pages=Math.max(1,Math.ceilDiv(notes.size(),lines));
            notePage=Math.clamp(notePage,0,pages-1);
            if(pages>1)full(end-2*step,"More  ·  "+(notePage+1)+" / "+pages,"Read the next part",false,()->{
                notePage=(notePage+1)%pages;rebuildWidgets();
            });
            String label=current.archived()?"Restore":"Archive";
            half(end-step,true,label,current.archived()?"Return this page to the book":"Keep this page in the archive",false,this::archive);
            if(!current.archived())half(end-step,false,"Edit","Change this page",false,()->edit(current,""));
            else half(end-step,false,"Copy","Start a fresh page like this one",false,()->{
                edit(null,"");draft=current.data().archive(false);rebuildWidgets();
            });
            navigation=shelf.stream().anyMatch(p->p!=current && p.archived()==current.archived());
            if(navigation){
                button(left,end,col/2-1,step-2,"Previous","Page Up",false,()->turn(-1));
                button(left+col/2+1,end,col/2-1,step-2,"Next","Page Down",false,()->turn(1));
            }
        } else notes=List.of();
        if(!shelf.isEmpty()){
            half(end,false,"Pages","Browse all pages and the archive",false,()->browse(current!=null && current.archived()));
            half(end,true,"New page","Write a private page",true,()->edit(null,""));
        }else full(end,"New page","Write a private page",true,()->edit(null,""));
    }
    private void indexControls(){
        int from=indexPage*5,to=Math.min(index.size(),from+5);
        int pages=Math.max(1,Math.ceilDiv(index.size(),5));
        for(int i=from;i<to;i++){
            var page=index.get(i);
            full(y+32+step*(i-from),page.data().heading(),page.data().heading()+"  ·  "+page.date(),page.equals(current),()->read(page));
        }
        if(pages>1){
            half(end-step,false,"Previous","Earlier group",false,()->{indexPage=Math.floorMod(indexPage-1,pages);rebuildWidgets();});
            half(end-step,true,"Next","Next group",false,()->{indexPage=(indexPage+1)%pages;rebuildWidgets();});
        }
        half(end,false,archived?"My pages":"Archive",archived?"See current pages":"See archived pages",false,()->browse(!archived));
        half(end,true,"Back","Return to reading",true,this::onClose);
    }
    private static String plain(String input,int limit,boolean lines){
        var s=new StringBuilder();
        for(int i=0;i<input.length();){
            int c=input.codePointAt(i);
            i+=Character.charCount(c);
            if(c==0xa7 || c>=0xd800 && c<=0xdfff || Character.isISOControl(c) && !(lines && c=='\n'))continue;
            if(s.length()+Character.charCount(c)>limit)break;
            s.appendCodePoint(c);
        }
        return s.toString();
    }
    private void editor(){
        int titleY=y+32;
        heading=addRenderableWidget(new EditBox(font,right+5,titleY+1,col-10,12,Component.literal("Page title")));
        heading.setMaxLength(TITLE);
        heading.setBordered(false);heading.setTextShadow(false);heading.setTextColor(paper.ink);
        heading.setValue(draft.title());
        heading.setResponder(text->draft=draft.write(plain(text,TITLE,false),draft.notes()));
        bodyTop=y+49;bodyH=end-3*step-4-bodyTop;
        body=addRenderableWidget(MultiLineEditBox.builder().setX(right+1).setY(bodyTop+1)
            .setShowBackground(false).setShowDecorations(false).setTextShadow(false)
            .setTextColor(paper.ink).setCursorColor(paper.ink)
            .build(font,col-2,bodyH-2,Component.literal("My note")));
        body.setCharacterLimit(NOTES);
        body.setValue(draft.notes());
        body.setValueListener(text->draft=draft.write(draft.title(),plain(text,NOTES,true)));
        half(end-3*step,false,"Photo 1","Choose a photo or drawing",!draft.first().isEmpty(),()->photos(0));
        half(end-3*step,true,"Photo 2","Add a second picture",!draft.second().isEmpty(),()->photos(1));
        full(end-2*step,"Paper  ·  "+Journal.THEMES[draft.paper()],"Change page color",false,()->{
            draft=draft.decorate((draft.paper()+1)%Journal.THEMES.length,draft.sticker());rebuildWidgets();
        });
        full(end-step,"Sticker  ·  "+Film.stickerName(draft.sticker()),"Choose a sticker",false,()->{markPage=0;show(View.STICKERS);});
        half(end,false,"Cancel","Return to reading",false,this::onClose);
        half(end,true,"Save page","Keep privately  ·  Ctrl + S",true,()->save(false));
    }
    private void leave(){
        int row=end-step*(editing==null?2:3);
        full(row,"Keep writing","Return to this draft",true,this::onClose);
        full(row+step,"Save page","Keep on this device",false,()->save(false));
        if(editing!=null)full(end-step,"Save a copy","Save as a separate page",false,()->save(true));
        full(end,"Discard changes","Return to the last saved page",false,()->read(current));
    }
    private void photos(int which){
        try{
            photos=Film.roll(minecraft);
            favorites=AlbumPage.favorites(photos);
        }catch(IOException | RuntimeException e){message("Could not open the private album");return;}
        slot=which;
        stars=false;
        photoPage=0;
        shown=photos;
        show(View.PHOTOS);
    }
    private void choose(String name){
        String first=slot==0?name:draft.first(),second=slot==1?name:draft.second();
        if(!first.isEmpty() && first.equals(second)){
            if(slot==0)second=draft.first();
            else first=draft.second();
        }
        draft=draft.withPhotos(first,second);
        show(View.EDIT);
    }
    private void picker(){
        int offset=photoPage*AlbumPage.COUNT;
        var part=shown.subList(offset,Math.min(offset+AlbumPage.COUNT,shown.size()));
        if(grid==null || !grid.matches(part)){
            if(grid!=null)grid.close(minecraft);
            grid=new AlbumPage(minecraft,part);
        }
        int size=Math.min(col/3,(end-2*step-y-29)/3);
        int startX=right+(col-3*size)/2;
        for(int k=0;k<part.size();k++)addRenderableWidget(
            new Picture(startX+k%3*size,y+27+k/3*size,size-2,k,part.get(k)));
        int pages=Math.max(1,Math.ceilDiv(shown.size(),9));
        if(pages>1){
            half(end-2*step,false,"Previous","Previous photos",false,()->{photoPage=Math.floorMod(photoPage-1,pages);rebuildWidgets();});
            half(end-2*step,true,"Next","More photos",false,()->{photoPage=(photoPage+1)%pages;rebuildWidgets();});
        }
        if(!favorites.isEmpty())full(end-step,stars?"All photos":"Favorites","Choose from starred photos",stars,()->{
            var list=stars?photos:photos.stream().filter(favorites::contains).toList();
            if(list.isEmpty()){message("No favorites yet");return;}
            stars=!stars;shown=list;photoPage=0;rebuildWidgets();
        });
        half(end,false,"Remove","Take this photo off the page",false,()->choose(""));
        half(end,true,"Back","Keep this photo",true,this::onClose);
    }
    private List<Integer> motifs(){
        var ids=new ArrayList<Integer>();
        for(int i=1;i<Film.STICKERS.length;i++)ids.add(i);
        for(var card:CardBook.cards())if(card.visible(Settings.preferences.stickers()))ids.add(Film.STICKERS.length+card.id());
        return ids;
    }
    private void stick(int id){
        draft=draft.decorate(draft.paper(),id);
        show(View.EDIT);
    }
    private void stickers(){
        var ids=motifs();
        int count=markPages=Math.ceilDiv(ids.size(),16);
        markPage=Math.min(markPage,count-1);
        int size=Math.min(col/4,(end-step-y-29)/4);
        int startX=right+(col-4*size)/2;
        for(int i=0;i<16 && markPage*16+i<ids.size();i++){
            int id=ids.get(markPage*16+i);
            addRenderableWidget(new Sticker(startX+i%4*size,y+27+i/4*size,size-2,id));
        }
        if(count>1){
            half(end-step,false,"Previous","Earlier stickers",false,()->{markPage=Math.floorMod(markPage-1,count);rebuildWidgets();});
            half(end-step,true,"Next","More stickers",false,()->{markPage=(markPage+1)%count;rebuildWidgets();});
        }
        half(end,false,"Remove","Peel off the sticker",false,()->stick(0));
        half(end,true,"Back","Keep this sticker",true,this::onClose);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g){g.fillGradient(0,0,width,height,0x89271630,0xb7291930);}
    private void picture(GuiGraphicsExtractor g,int i,int px,int py,int side,float angle){
        var id=preview.image(i);
        int a=-side/2;
        g.pose().pushMatrix();
        g.pose().translate(px,py);
        g.pose().rotate(angle);
        box(g,a-3,a-2,side+8,side+13,paper.shadow);
        box(g,a-4,a-4,side+8,side+12,0xfffffbec);
        box(g,a-1,a-1,side+2,side+2,paper.trim);
        if(id!=null)g.blit(GuiPipeline.TEXTURED,id,a,a,0,0,side,side,side,side);
        else{
            box(g,a,a,side,side,paper.wash);
            sprite(g,preview.caption(i)==null?"camera":"lock",-9,-9,18,18);
        }
        int tape=side/3;
        box(g,-tape/2,a-7,tape,8,paper.trim);
        for(int n=-tape/2+2;n<tape/2-1;n+=4)g.fill(n,a-6,n+1,a,0x80fff5e3);
        g.pose().popMatrix();
    }
    private void collage(GuiGraphicsExtractor g){
        var entry=data();
        int center=(y+30+end-5)/2,span=end-y-35;
        boolean hasLeft=entry!=null && !entry.first().isEmpty();
        boolean hasRight=entry!=null && !entry.second().isEmpty();
        int count=(hasLeft?1:0)+(hasRight?1:0);
        if(count==0){
            int ww=Math.min(col-14,(span-14)*5/3);
            int hh=ww*3/5,xx=cx-ww/2,yy=center-hh/2;
            box(g,xx-3,yy-2,ww+8,hh+11,paper.shadow);
            box(g,xx-4,yy-4,ww+8,hh+12,0xfffffaeb);
            sprite(g,"meadow",xx,yy,ww,hh);
            box(g,xx+7,yy-7,23,6,paper.trim);box(g,xx+ww-30,yy-7,23,6,paper.trim);
        } else if(count==1){
            int size=Math.min(col-22,span-18);
            picture(g,0,cx,center,size,-.048f);
        } else {
            int size=Math.min((col-20)*3/5,(span-18)*3/5);
            int shift=Math.min((col-size-16)/2,size/2-3);
            int drop=(span-size-18)/2;
            picture(g,0,cx-shift,center-drop,size,-.075f);
            picture(g,1,cx+shift,center+drop,size,.066f);
        }
        int stamp=Math.clamp(col/5,20,36);
        if(entry!=null && entry.sticker()!=0)
            sprite(g,Film.stickerArt(entry.sticker()),left+3,end-stamp-4,stamp,stamp);
        if(preview!=null && (preview.caption(0)!=null && preview.image(0)==null ||
            count==2 && preview.caption(1)!=null && preview.image(1)==null))
            center(g,font,"Photo unavailable",cx,end+step,paper.soft,col-26);
    }
    private int paragraph(GuiGraphicsExtractor g,String text,int top){
        int next=top;
        for(var line:font.split(Component.literal(text),col-8)){
            g.text(font,line,right+4,next,paper.ink,false);
            next+=11;
        }
        return next;
    }
    private void readPage(GuiGraphicsExtractor g){
        if(current==null){
            paragraph(g,"Save photos or sketches in your private album, or start with a note. Choose a paper color and a sticker.",y+34);
            return;
        }
        int from=notePage*lines;
        for(int i=0;i<lines;i++){
            int lineY=y+33+i*11;
            g.fill(right+4,lineY+9,right+col-4,lineY+10,paper.shadow);
            if(from+i<notes.size())g.text(font,notes.get(from+i),right+4,lineY,paper.ink,false);
        }
        if(notes.isEmpty())sprite(g,"flower",right+col/2-9,y+47,18,18);
        if(font.width(current.data().heading())>col-6 && g.mouseX()>right && g.mouseY()<y+27)
            g.setTooltipForNextFrame(font,Component.literal(current.data().heading()),g.mouseX(),g.mouseY());
    }
    private void editorBackground(GuiGraphicsExtractor g){
        int yy=y+28;
        box(g,right,yy,col,17,heading.isFocused()?paper.ink:paper.soft);
        box(g,right+1,yy+1,col-2,15,paper.wash);
        if(!heading.isFocused() && heading.getValue().isEmpty())
            g.text(font,"Title",right+5,yy+5,paper.soft,false);
        box(g,right,bodyTop,col,bodyH,body.isFocused()?paper.ink:paper.soft);
        box(g,right+1,bodyTop+1,col-2,bodyH-2,paper.wash);
        if(!body.isFocused() && body.getValue().isEmpty())
            g.text(font,fit(font,"A little note…",col-12),right+5,bodyTop+5,paper.soft,false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        paper.binding(g,x,y,w,h);
        String title=switch(mode){
            case LOADING -> "Opening…";
            case READ -> current==null?"Your first page":current.data().heading();
            case INDEX -> (archived?"Archive":"Pages")+"  ·  "+(indexPage+1)+" / "+Math.max(1,Math.ceilDiv(index.size(),5));
            case EDIT -> editing==null?"New page":"Edit page";
            case PHOTOS -> "Photo "+(slot+1)+"  ·  "+(photoPage+1)+" / "+Math.max(1,Math.ceilDiv(shown.size(),9));
            case STICKERS -> "Stickers  ·  "+(markPage+1)+" / "+markPages;
            case LEAVE -> "Unsaved page";
        };
        boolean read=mode==View.READ && current!=null;
        center(g,font,read?current.date():"My scrapbook",cx,y+13,paper.ink,col-8);
        center(g,font,title,right+col/2,y+13,paper.ink,col-6);
        collage(g);
        if(!navigation)
            center(g,font,read && current.archived()?"Archived":"Only on this device",cx,end+4,paper.soft,col-6);
        switch(mode){
            case INDEX -> {if(index.isEmpty())paragraph(g,archived?"No archived pages yet.":"Your active pages will appear here.",y+34);}
            case READ -> readPage(g);
            case EDIT -> editorBackground(g);
            case LEAVE -> paragraph(g,"Save this page to keep it on this device.",y+32);
            case PHOTOS -> {if(shown.isEmpty())paragraph(g,"Save a picture with Keep privately in the camera or sketchpad first.",y+32);}
            default -> {}
        }
        super.extractRenderState(g);
        if(mode==View.EDIT)center(g,font,draft.notes().length()+" / "+NOTES,right+col/2,end+step+1,paper.soft,col);
        if(noticeTime>0){
            int span=Math.min(w-16,font.width(notice)+14);
            box(g,x+(w-span)/2,y-4,span,15,paper.edge);
            center(g,font,notice,x+w/2,y,0xfffff4e3,span-5);
        }
    }

    private final class Key extends Button {
        private final boolean activeColor;
        Key(int x,int y,int w,int h,String title,String tip,boolean on,Runnable task){
            super(x,y,w,h,Component.literal(title),b->task.run(),DEFAULT_NARRATION);
            activeColor=on;
            setTooltip(Tooltip.create(Component.literal(tip)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int xx=getX(),yy=getY(),ww=getWidth(),hh=getHeight();
            box(g,xx,yy,ww,hh,isHighlighted()?paper.trim:activeColor?paper.cloth:paper.wash);
            center(g,font,getMessage().getString(),xx+ww/2,yy+(hh-8)/2,isHighlighted()?paper.onTrim:activeColor?0xfffff9ed:paper.ink,ww-4);
        }
    }
    private final class Sticker extends Button {
        private final int id;
        Sticker(int x,int y,int size,int id){
            super(x,y,size,size,Component.literal(Film.stickerName(id)),b->stick(id),DEFAULT_NARRATION);
            this.id=id;
            setTooltip(Tooltip.create(getMessage()));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int size=getWidth();
            box(g,getX(),getY(),size,size,isHighlighted()?paper.trim:draft.sticker()==id?paper.cloth:paper.wash);
            sprite(g,Film.stickerArt(id),getX()+1,getY()+1,size-2,size-2);
        }
    }
    private final class Picture extends Button {
        private final int at;
        private final Path file;
        private boolean named;
        Picture(int x,int y,int size,int at,Path file){
            super(x,y,size,size,Component.literal("Pick picture "+(at+1)),b->{
                if(grid.image(at)!=null)choose(file.getFileName().toString());
                else message(grid.caption(at)==null?"Still loading":"Photo unavailable");
            },DEFAULT_NARRATION);
            this.at=at;this.file=file;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g){
            int xx=getX(),yy=getY(),size=getWidth();
            var texture=grid.image(at);
            if(!named && grid.caption(at)!=null){setTooltip(Tooltip.create(Component.literal(grid.caption(at))));named=true;}
            boolean current=file.getFileName().toString().equals(slot==0?draft.first():draft.second());
            box(g,xx,yy,size,size,isHighlighted()?paper.ink:current?paper.cloth:paper.shadow);
            box(g,xx+2,yy+2,size-4,size-4,0xfffff8ec);
            int s=size-8;
            if(texture!=null)g.blit(GuiPipeline.TEXTURED,texture,xx+4,yy+3,0,0,s,s,s,s);
            else sprite(g,named?"lock":"camera",xx+size/2-7,yy+size/2-7,14,14);
            if(favorites.contains(file))sprite(g,"star",xx+size-12,yy+size-12,12,12);
        }
    }
}
