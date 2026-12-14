package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.nature.FieldKind;
import ca.defnotean.pastelpetal.nature.Flutter;
import ca.defnotean.pastelpetal.nature.Woodlander;
import java.io.IOException;
import java.nio.file.*;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import static ca.defnotean.pastelpetal.nature.FieldKind.*;

/** Only available through the opt-in Photo walks viewfinder. The index contains relative filenames, never world data. */
final class NatureWalk {
    private NatureWalk(){}
    static final List<String> WALKS=List.of("Daylight","Nightfall","Companions");
    enum Subject {
        ROSEWING(ROSE), BLUE(AZURE), MARMALADE(AMBER), GLASSWING(CLOVER), LADYBIRD(LADY), CINNAMON(SQUIRREL),
        DUSKY(DUSK), PEARL(MOON), FIREFLY(LANTERN), HEDGE(HEDGEHOG), DORMOUSE(MOUSE), BRAMBLE(BADGER),
        BUNNY("pastel_bunny","Pastel Bunny","Meadows and plains","Try a bunny egg from the Petal shop.",27),
        PUP("corgi_pup","Corgi Pup","Plains and meadows","Catch a corgi coming back from a game of fetch.",28),
        KITTY("sakura_kitty","Sakura Kitty","Cherry groves","Look for a cat by a scratching post.",29),
        FAIRY("star_fairy","Star Fairy","Flower forests","Keep the bright wings in the square.",30),
        FOX("peach_fox","Peach Fox","Birch forests","Look beside the birch trunks for a peach tail.",31),
        MOOSE("mochi_moose","Mochi Moose","Taiga and groves","Make room for the antlers.",32);

        final String id,title,where,hint,art;
        final FieldKind kind;
        Subject(FieldKind kind){
            this.kind=kind;
            id=kind.id();title=kind.title;where=kind.where;hint=kind.note;art=kind.art();
        }
        Subject(String id,String title,String where,String hint,int card){
            this.id=id;this.title=title;this.where=where;this.hint=hint;
            art="cards/"+card;kind=null;
        }
        int group(){return ordinal()/6;}
        static Subject of(Entity e){
            var type=e.getType();
            if(type==ModEntities.PASTEL_BUNNY)return BUNNY;
            if(type==ModEntities.CORGI_PUP)return PUP;
            if(type==ModEntities.SAKURA_KITTY)return KITTY;
            if(type==ModEntities.STAR_FAIRY)return FAIRY;
            if(type==ModEntities.PEACH_FOX)return FOX;
            if(type==ModEntities.MOCHI_MOOSE)return MOOSE;
            FieldKind field=e instanceof Flutter insect?insect.kind():e instanceof Woodlander critter?critter.kind():null;
            if(field!=null)for(var s:ALL)if(s.kind==field)return s;
            return null;
        }
    }
    static final List<Subject> ALL=List.of(Subject.values());
    static List<Subject> subjects(int group){return ALL.subList(group*6,group*6+6);}

    /** Aiming is entirely local and only in first person. Prefer the visible animal nearest the crosshair. */
    static Subject focus(Minecraft mc) {
        var p=mc.player;
        if(mc.level==null || p==null || !p.isAlive() || !mc.options.getCameraType().isFirstPerson())return null;
        var eye=p.getEyePosition();
        var view=p.getViewVector(1f);
        float lens=mc.gameRenderer.mainCamera().getFov();
        if(!(lens>0 && lens<179))return null;
        double radius=Math.tan(Math.toRadians(lens/2.0))*.5;
        double best=Double.POSITIVE_INFINITY;
        Subject result=null;
        for(Entity e:mc.level.getEntities(p,p.getBoundingBox().inflate(13),entity->entity.isAlive() &&
                (entity instanceof Flutter || entity instanceof Woodlander ||
                    entity instanceof ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity))){
            if(e.isInvisibleTo(p) || e.isRemoved())continue;
            var center=e.getBoundingBox().getCenter().subtract(eye);
            double forward=center.dot(view);
            if(forward<=.38 || forward>12)continue;
            double offset=center.subtract(view.scale(forward)).lengthSqr()/(forward*forward);
            if(offset>radius*radius || !p.hasLineOfSight(e))continue;
            var subject=Subject.of(e);
            if(subject==null)continue;
            double score=offset+forward*.00017;
            if(score<best){result=subject;best=score;}
        }
        return result;
    }

    static void pin(Minecraft mc,Subject subject,Path photo) throws IOException {
        Path dir=Film.directory(mc);
        String name=photo.getFileName().toString();
        if(!photo.getParent().equals(dir) || !Film.photoName(name) || !Files.isRegularFile(photo,LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Not a camera picture");
        var tmp=Files.createTempFile(dir,".walk-",".tmp");
        Path note=dir.resolve(subject.id+".portrait");
        try{
            Files.writeString(tmp,name);
            try{Files.move(tmp,note,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,note,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
    static EnumMap<Subject,Path> pictures(Minecraft mc){
        EnumMap<Subject,Path> found=new EnumMap<>(Subject.class);
        var dir=Film.directory(mc);
        for(var s:ALL){
            try{
                var note=dir.resolve(s.id+".portrait");
                if(Files.isRegularFile(note,LinkOption.NOFOLLOW_LINKS) && Files.size(note)<96){
                    String name=Files.readString(note);
                    if(Film.photoName(name) && Files.isRegularFile(dir.resolve(name),LinkOption.NOFOLLOW_LINKS))
                        found.put(s,dir.resolve(name));
                }
            }catch(IOException | SecurityException ignored){/* A damaged shortcut does not affect other photos. */}
        }
        return found;
    }

    private record Ribbon(int light,int medium,int dark,int trim,int sticker){}
    private static final List<Ribbon> RIBBONS=List.of(
        new Ribbon(0xfffaf4d2,0xffdee7ba,0xff799d69,0xffe69469,2),
        new Ribbon(0xff544274,0xff473667,0xff30234e,0xffb998d3,7),
        new Ribbon(0xffffead6,0xffffd2c2,0xffa96169,0xffef9385,4));

    /** A printable six-picture contact sheet assembled solely from kept photos. */
    static Film collage(int group,java.util.Map<Subject,Path> photos) throws IOException {
        Ribbon ribbon=RIBBONS.get(group);
        final int cream=0xfffffbeb, gold=0xffffcc70;
        int[] data=new int[Film.SIDE*Film.SIDE];
        for(int y=0;y<Film.SIDE;y++)for(int x=0;x<Film.SIDE;x++){
            int warp=(x/12+y/12)&1;
            data[y*Film.SIDE+x]=warp==0?ribbon.light:ribbon.medium;
        }
        for(int i=0;i<2;i++){
            int edge=i==0?5:376;
            rect(data,edge,5,3,374,ribbon.dark);
            rect(data,5,edge,374,3,ribbon.dark);
            for(int j=11;j<375;j+=12){
                rect(data,edge,j,3,6,cream);
                rect(data,j,edge,6,3,cream);
            }
            int mid=i==0?30:354;
            for(int side=-1;side<=1;side+=2){
                rect(data,side<0?42:218,mid,124,3,ribbon.dark);
                for(int j=0;j<=6;j++){
                    int sx=192+side*(63+j*15),dy=j%2==1?4:-7;
                    rect(data,sx-3,mid+dy,6,6,j%2==1?ribbon.trim:ribbon.dark);
                    rect(data,sx-3+side*3,mid+dy+(dy>0?3:-3),6,3,j%2==1?ribbon.trim:ribbon.dark);
                }
                int cx=192+side*159;
                rect(data,cx-3,mid-9,6,18,ribbon.dark);
                rect(data,cx-9,mid-3,18,6,ribbon.dark);
                rect(data,cx-3,mid-3,6,6,gold);
            }
            int[] sticker=Film.artwork(Film.stickerArt(i==0?ribbon.sticker:3),48);
            for(int y=0;y<42;y++)for(int x=0;x<42;x++){
                int pixel=sticker[(y*48/42)*48+x*48/42];
                if((pixel>>>24)>100)data[(mid-21+y)*Film.SIDE+x+171]=pixel|0xff000000;
            }
        }
        int slot=0;
        for(var subject:subjects(group)){
            Path file=photos.get(subject);
            if(file==null)throw new IOException("Missing a portrait");
            int[] pixels=Film.open(file).previewPixels(102);
            int x=15+120*(slot%3),y=59+138*(slot/3);
            rect(data,x+3,y+3,114,126,ribbon.dark);
            rect(data,x,y,114,126,cream);
            rect(data,x+3,y+3,108,108,ribbon.dark);
            for(int j=0;j<102;j++)System.arraycopy(pixels,j*102,data,(y+6+j)*Film.SIDE+x+6,102);
            rect(data,x+39,y-6,36,12,ribbon.trim);
            for(int i=0;i<4;i++)rect(data,x+42+i*9,y-3,3,6,cream);
            rect(data,x+48,y+117,18,3,ribbon.dark);
            rect(data,x+42,y+117,3,3,ribbon.trim);
            rect(data,x+69,y+117,3,3,ribbon.trim);
            slot++;
        }
        Film sheet=new Film(data);
        sheet.caption=WALKS.get(group)+"  ·  Photo walk";
        sheet.walkIndex=group*6;
        sheet.collage=true;
        return sheet;
    }

    private static void rect(int[] data,int x,int y,int w,int h,int color){
        for(int j=y;j<y+h;j++)java.util.Arrays.fill(data,j*Film.SIDE+x,j*Film.SIDE+x+w,color);
    }
}
