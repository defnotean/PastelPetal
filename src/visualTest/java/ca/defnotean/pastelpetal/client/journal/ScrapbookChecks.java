package ca.defnotean.pastelpetal.client.journal;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.MultiLineEditBox;

public final class ScrapbookChecks {
    private ScrapbookChecks(){}
    public static final String NOTE="We waited out the rain under the cherry tree.\nPebble stole my seat. I gave him the last berry.";
    private static final Map<Path,byte[]> originals=new HashMap<>();
    private static List<Path> album;
    private static void check(boolean good,String reason){if(!good)throw new AssertionError(reason);}
    private static Path privateRoot(Minecraft mc){
        var path=Film.directory(mc).toAbsolutePath().normalize();
        var here=Path.of("").toAbsolutePath().normalize();
        check(path.startsWith(here.resolve("screenshots")) && System.getenv("PETAL_QA_DESKTOP")!=null
                && here.getFileName().toString().matches("visual-test|client-[a-z0-9_-]+"),"Require isolated album");
        return path;
    }
    public static void seed(Minecraft mc) {
        try {
            var base=privateRoot(mc);Files.createDirectories(base);
            var folder=Files.createTempDirectory(base,"test-book-");
            var store=Scraps.at(folder);
            var sample=Scraps.Entry.fresh(2,"").write("In the meadow","Tea\nAprès la pluie  •  おかえり");
            var first=store.save(null,sample);
            var path=folder.resolve("Scrapbook").resolve(first.name());
            var bytes=Files.readAllBytes(path);
            var revised=store.save(first,sample.write("Changed","Tea for two"));
            check(store.shelf().pages().equals(List.of(revised)),"Round trip");
            try{
                store.save(first,sample);
                throw new AssertionError("Stale edit replaced a page");
            }catch(IOException expected){}
            check(store.shelf().pages().getFirst().equals(revised),"Changed page must survive");
            try{
                sample.withPhotos("../outside.png","");
                throw new AssertionError("Expected a relative album filename");
            }catch(IllegalArgumentException expected){}
            try{
                sample.decorate(1000,0);throw new AssertionError("Invalid paper");
            }catch(IllegalArgumentException expected){}
            var other=store.save(null,sample);
            Files.writeString(path,"{unfinished");
            check(store.shelf().unreadable()==1 && store.shelf().pages().equals(List.of(other)),"Bad neighbor hides healthy page");
            Files.write(path,bytes);
            var restored=store.shelf().pages().stream().filter(p->p.name().equals(first.name())).findFirst().orElseThrow();
            check(restored.equals(first),"Unicode scrapbook persistence");
            for(int i=1;i<=11;i++){
                var sketch=new Sketch();
                sketch.apply(Patterns.ALL.get(i%8+1));
                var film=sketch.develop();
                film.caption="Our little adventure "+i;film.display(mc);film.keep(mc);
            }
            mc.getTextureManager().release(Film.PREVIEW);
            album=Film.roll(mc);
            var stars=AlbumPage.favorites(album);
            if(!stars.contains(album.getFirst()))AlbumPage.toggle(stars,album.getFirst());
            for(Path p:album)originals.put(p,Files.readAllBytes(p));
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    public static void note(Minecraft mc,String value){
        var field=mc.gui.screen().children().stream().filter(MultiLineEditBox.class::isInstance)
            .map(MultiLineEditBox.class::cast).findFirst().orElseThrow();
        field.setValue(value);
        check(field.getValue().equals(value),"Text box truncated the saved memory");
    }
    public static void inspect(Minecraft mc,String title,boolean tucked){
        try{
            privateRoot(mc);
            var shelf=Scraps.open(mc).shelf();
            var page=shelf.pages().stream().filter(p->p.data().title().equals(title)).findFirst().orElseThrow();
            var entry=page.data();
            check(entry.notes().equals(NOTE) && entry.sticker()==2 && entry.paper()==1 && page.archived()==tucked,"Page fields "+entry);
            check(entry.first().equals(album.getFirst().getFileName().toString()) &&
                entry.second().equals(album.get(1).getFileName().toString()),"Wrong photos");
            check(Film.roll(mc).equals(album),"Scrapbook added an album file");
            for(var pair:originals.entrySet())check(Arrays.equals(pair.getValue(),Files.readAllBytes(pair.getKey())),"Photo changed");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    public static void manyPages(Minecraft mc){
        try{
            privateRoot(mc);
            var store=Scraps.open(mc);
            for(int i=0;i<7;i++){
                var entry=Scraps.Entry.fresh(i,"").write("Tea party "+(i+1),("We watched all the butterflies.\n").repeat(7));
                store.save(null,entry);
            }
            var missing=System.currentTimeMillis()+"-"+UUID.randomUUID()+".png";
            store.save(null,Scraps.Entry.fresh(5,missing).write("On the shelf","The picture moved, but this story is safe."));
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
