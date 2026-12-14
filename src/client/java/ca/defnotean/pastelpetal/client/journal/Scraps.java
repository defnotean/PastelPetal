package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.journal.Journal;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Private notes, one per file. Page records contain roll file names, never remote links or image bytes. */
final class Scraps {
    static final int TITLE=32, NOTES=240;
    private static final Gson JSON=new GsonBuilder().setStrictness(Strictness.STRICT).disableHtmlEscaping().create();
    private static final Pattern NAME=Pattern.compile("[0-9]{13}-[a-f0-9-]{36}\\.json");
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("MMM d, uuuu",Locale.ENGLISH)
        .withZone(ZoneId.systemDefault());
    private final Path album,dir;
    private Scraps(Path album){this.album=album;this.dir=album.resolve("Scrapbook");}
    static Scraps open(Minecraft mc){return new Scraps(Film.directory(mc));}
    static Scraps at(Path folder){return new Scraps(folder);}
    record Entry(String title,String notes,String first,String second,int paper,int sticker,boolean archived){
        Entry {
            if(!text(title,TITLE,false) || !text(notes,NOTES,true) || !image(first) || !image(second)
                || paper<0 || paper>=Journal.THEMES.length || sticker<0 || sticker>=Film.STICKERS.length+CardBook.cards().size())
                throw new IllegalArgumentException("Invalid scrapbook entry");
        }
        static Entry fresh(int theme,String photo){
            return new Entry("","",photo,"",theme,0,false);
        }
        private static boolean text(String s,int length,boolean lines){
            return s!=null && s.length()<=length && s.codePoints().noneMatch(c->
                (Character.isISOControl(c) && !(lines && c=='\n')) || c==0xa7 || c>=0xd800 && c<=0xdfff);
        }
        private static boolean image(String name){return name!=null && (name.isEmpty() || Film.photoName(name));}
        boolean empty(){return title.isBlank() && notes.isBlank() && first.isEmpty() && second.isEmpty();}
        String heading(){return title.isBlank()?"A little memory":title.strip();}
        Entry archive(boolean value){return new Entry(title,notes,first,second,paper,sticker,value);}
        Entry withPhotos(String left,String right){return new Entry(title,notes,left,right,paper,sticker,archived);}
        Entry decorate(int theme,int mark){return new Entry(title,notes,first,second,theme,mark,archived);}
        Entry write(String heading,String text){return new Entry(heading,text,first,second,paper,sticker,archived);}
    }
    record Page(String name,Entry data){
        Page {
            if(!NAME.matcher(name).matches() || data==null || data.empty())throw new IllegalArgumentException("Bad page");
        }
        String date(){return DATE.format(Instant.ofEpochMilli(Long.parseLong(name.substring(0,13))));}
        boolean archived(){return data.archived();}
    }
    record Shelf(List<Page> pages,int unreadable){}
    List<Path> pictures(Entry entry){
        var images=new ArrayList<Path>(2);
        if(!entry.first.isEmpty())images.add(album.resolve(entry.first));
        if(!entry.second.isEmpty())images.add(album.resolve(entry.second));
        return List.copyOf(images);
    }
    Shelf shelf() throws IOException {
        if(Files.notExists(dir,LinkOption.NOFOLLOW_LINKS))return new Shelf(List.of(),0);
        if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new IOException("Expected a private scrapbook folder");
        var pages=new ArrayList<Page>();
        int bad=0;
        try(var stream=Files.newDirectoryStream(dir,"*.json")){
            for(var path:stream){
                if(!NAME.matcher(path.getFileName().toString()).matches())continue;
                try{pages.add(read(path));}
                catch(IOException | RuntimeException e){bad++;}
            }
        }
        pages.sort(Comparator.comparing(Page::name).reversed());
        return new Shelf(List.copyOf(pages),bad);
    }
    private Page read(Path path) throws IOException {
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS) || Files.size(path)>8192)throw new IOException("Bad page file");
        return new Page(path.getFileName().toString(),JSON.fromJson(Files.readString(path,StandardCharsets.UTF_8),Entry.class));
    }
    Page save(Page old,Entry data) throws IOException {
        if(data.empty())throw new IllegalArgumentException("Add a picture or a note first");
        Files.createDirectories(dir);
        if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new IOException("Expected a private scrapbook folder");
        String name=old!=null?old.name:System.currentTimeMillis()+"-"+UUID.randomUUID()+".json";
        var target=dir.resolve(name);
        var temp=Files.createTempFile(dir,".writing-",".tmp");
        try{
            var json=JSON.toJson(data);
            Files.writeString(temp,json,StandardCharsets.UTF_8);
            if(!data.equals(JSON.fromJson(Files.readString(temp,StandardCharsets.UTF_8),Entry.class)))throw new IOException("Incomplete write");
            if(old==null)Files.move(temp,target);
            else {
                if(!old.equals(read(target)))throw new FileSystemException("Page has changed");
                Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }
        }finally{
            Files.deleteIfExists(temp);
        }
        return new Page(name,data);
    }
}
