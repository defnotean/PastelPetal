package ca.defnotean.pastelpetal.client.journal;

import java.io.*;
import java.nio.file.*;
import java.util.UUID;
import net.minecraft.client.Minecraft;

/** Build a paged roll from a test-world photo. No access outside the isolated client. */
public final class AlbumChecks {
    private AlbumChecks() {}
    public static void frame(Minecraft mc,int id) {
        try {
            dir(mc);
            int[] pixels=Film.open(Film.roll(mc).getFirst()).samples(128);
            int[] edge=Film.artwork("frames/"+id,128);
            int count=0;
            for(int i=0;i<edge.length;i++)if((edge[i]>>>24)==255){
                count++;
                if(edge[i]!=pixels[i])throw new AssertionError("Saved frame pixel "+i+" of "+id);
            }
            if(count<900)throw new AssertionError("Sparse frame "+id);
            System.out.println("Checked "+count+" border pixels of "+Film.frameName(id));
        } catch(IOException e){throw new AssertionError(e);}
    }
    private static Path dir(Minecraft mc) {
        var root=Path.of("").toAbsolutePath().normalize();
        var path=Film.directory(mc).toAbsolutePath().normalize();
        if(!path.startsWith(root.resolve("screenshots")) || !root.getFileName().toString().matches("visual-test|client-[a-z0-9_-]+")
                || System.getenv("PETAL_QA_DESKTOP")==null)throw new AssertionError("Isolated album required");
        return path;
    }
    public static void seed(Minecraft mc) {
        try {
            var dir=dir(mc);
            var first=Film.roll(mc).getFirst();
            var shot=Film.open(first);
            for(int i=0;i<12;i++){
                shot.filter=i%Film.FILTERS.length;
                shot.frame=(i+1)%Film.FRAMES.length;
                shot.stickers[i%4]=i+1;
                shot.caption="Sunday in the garden "+(i+1);
                shot.display(mc);
                shot.keep(mc);
            }
            Path recent=Film.roll(mc).getFirst();
            Path label=recent.resolveSibling(recent.getFileName().toString().replace(".png",".txt"));
            if(!label.startsWith(dir))throw new AssertionError("Caption outside test");
            Files.write(label,new byte[]{(byte)0x80},StandardOpenOption.TRUNCATE_EXISTING);
            if(!Film.open(recent).caption.isEmpty())throw new AssertionError("Invalid caption fallback");
            var broken=dir.resolve((System.currentTimeMillis()+60000)+"-"+UUID.randomUUID()+".png");
            Files.write(broken,new byte[3],StandardOpenOption.CREATE_NEW);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    public static void stars(Minecraft mc,int expected) {
        try {
            dir(mc);
            var pics=Film.roll(mc);
            if(pics.size()<14 || AlbumPage.favorites(pics).size()!=expected)
                throw new AssertionError("Local favorites did not match. Expected "+expected);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
