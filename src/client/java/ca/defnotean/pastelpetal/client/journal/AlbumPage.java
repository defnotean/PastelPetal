package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.studio.Workshop;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** One page of private, device-local thumbnails. No file paths or pixels are sent to the server. */
final class AlbumPage {
    static final int COUNT=9;
    private static final int SIDE=96;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("MMM d, uuuu",Locale.ENGLISH)
        .withZone(ZoneId.systemDefault());

    private record Preview(int[] pixels,String caption) {}
    private final List<Path> paths;
    private final Identifier[] loaded=new Identifier[COUNT];
    private final String[] captions=new String[COUNT];
    private volatile boolean closed;

    /** One worker per page. Paging away skips remaining IO and drops already queued uploads. */
    AlbumPage(Minecraft mc,List<Path> paths) {this(mc,paths,false);}
    AlbumPage(Minecraft mc,List<Path> paths,boolean scrapbook) {
        if(paths.size()>COUNT)throw new IllegalArgumentException("Too many photos");
        int side=scrapbook?192:SIDE;
        this.paths=List.copyOf(paths);
        CompletableFuture.runAsync(()->{
            for(int i=0;i<this.paths.size() && !closed;i++){
                var preview=decode(this.paths.get(i),side);
                int slot=i;
                mc.execute(()->{
                    if(closed)return;
                    if(preview!=null) {
                        var id=Workshop.id((scrapbook?"camera/scrapbook_":"camera/contact_")+slot);
                        Film.upload(mc,id,preview.pixels,side);
                        loaded[slot]=id;
                        captions[slot]=preview.caption;
                    } else captions[slot]="Unavailable";
                });
            }
        });
    }

    private static Preview decode(Path path,int side){
        try{
            var film=Film.open(path);
            var date=DATE.format(Instant.ofEpochMilli(Long.parseLong(path.getFileName().toString().substring(0,13))));
            return new Preview(film.previewPixels(side),film.caption.isBlank()?date:film.caption+"\n"+date);
        }catch(IOException | RuntimeException e) {return null;}
    }

    Identifier image(int slot){return loaded[slot];}
    String caption(int slot){return captions[slot];}
    boolean matches(List<Path> page){return !closed && paths.equals(page);}
    void close(Minecraft mc){
        closed=true;
        for(var id:loaded)if(id!=null)mc.getTextureManager().release(id);
    }

    private static Path flag(Path png){
        return png.resolveSibling(png.getFileName()+".favorite");
    }

    static Set<Path> favorites(List<Path> photos) throws IOException {
        var found=new HashSet<Path>();
        if(photos.isEmpty())return found;
        Path dir=photos.getFirst().getParent();
        try(var files=Files.newDirectoryStream(dir,"*.png.favorite")){
            for(var file:files){
                var name=file.getFileName().toString();
                if(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS) && Files.size(file)==0)
                    found.add(dir.resolve(name.substring(0,name.length()-".favorite".length())));
            }
        }
        return found;
    }

    static void toggle(Set<Path> favorites,Path photo) throws IOException {
        Path file=flag(photo);
        if(favorites.contains(photo)){
            if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS) || Files.size(file)!=0)
                throw new IOException("This favorite has changed");
            Files.delete(file);
            favorites.remove(photo);
        } else {
            Files.createFile(file);
            favorites.add(photo);
        }
    }
}
