package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.petalborn.Epilogue;
import ca.defnotean.pastelpetal.petalborn.Origin;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.material.MapColor;

/** Private, device-local 384 px square originals. Prints are deliberately a separate operation. */
final class Film {
    static final int SIDE=384;
    static final String[] FILTERS={"Natural","Sunmilk","Lilac haze","Mint tea","Moonlight","Silver"};
    static final String[] FRAMES={"Bare","Instant","Candystripe","Wildflower","Night sky","Seashell"};
    static final String[] STICKERS={"None","Heart","Daisy","Star","Paw","Bow","Cherries","Moon","Bear","Cup"};
    static final String[] CORNERS={"Lower right","Lower left","Upper left","Upper right"};
    static final Identifier PREVIEW=Workshop.id("camera/local_preview");
    private static final int[] PALETTE=new int[256];
    static {for(int i=0;i<256;i++)PALETTE[i]=MapColor.getColorFromPackedId(i);}
    private final int[] capture;
    private int[] image;
    int filter,frame,corner;
    NatureWalk.Subject portrait;
    int walkIndex=-1;
    boolean collage;
    final int[] stickers=new int[4];
    private static final Map<Integer,int[]> STAMPS=new HashMap<>();
    String caption="";
    Film(int[] data) {
        if(data.length!=SIDE*SIDE)throw new IllegalArgumentException("Unexpected frame size");
        capture=data;
    }
    static Film crop(NativeImage scene) {
        int w=scene.getWidth(),h=scene.getHeight(),size=Math.min(w,h);
        try(var out=new NativeImage(SIDE,SIDE,false)) {
            scene.resizeSubRectTo((w-size)/2,(h-size)/2,size,size,out);
            return new Film(out.getPixels());
        }
    }
    private static NativeImage pixels(int[] pix) {
        return pixels(pix,SIDE);
    }
    private static NativeImage pixels(int[] pix,int side) {
        var n=new NativeImage(side,side,false);
        for(int i=0;i<pix.length;i++)n.setPixel(i%side,i/side,pix[i]);
        return n;
    }
    void display(Minecraft mc){display(mc,false);}
    void display(Minecraft mc,boolean plain) {
        image=new int[SIDE*SIDE];
        for(int i=0;i<image.length;i++)image[i]=filter(capture[i],filter);
        if(!plain)decorate();
        upload(mc,PREVIEW,image,SIDE);
    }
    static void upload(Minecraft mc,Identifier texture,int[] copy,int side) {
        mc.getTextureManager().registerProvider(texture,new TextureProvider2d() {
            @Override public TextureContents prepareState(ResourceManager resources,Identifier id) {
                return new TextureContents(pixels(copy,side),null);
            }
        });
    }
    int[] previewPixels(int side) {
        try(var source=pixels(capture);var out=new NativeImage(side,side,false)) {
            source.resizeSubRectTo(0,0,SIDE,SIDE,out);
            return out.getPixels();
        }
    }
    /** Average the original pixels in each cell. Uniform painted blocks round-trip exactly. */
    int[] samples(int side) {
        if(side<=0 || SIDE%side!=0)throw new IllegalArgumentException("Invalid sample size");
        int step=SIDE/side,n=step*step;
        int[] result=new int[side*side];
        for(int y=0;y<side;y++)for(int x=0;x<side;x++){
            int r=0,g=0,b=0;
            for(int dy=0;dy<step;dy++)for(int dx=0;dx<step;dx++){
                int c=capture[(y*step+dy)*SIDE+x*step+dx];
                r+=c>>16&255;g+=c>>8&255;b+=c&255;
            }
            result[y*side+x]=color((r+n/2)/n,(g+n/2)/n,(b+n/2)/n);
        }
        return result;
    }
    static Path directory(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve("screenshots").resolve("PastelPetal").resolve(mc.getUser().getProfileId().toString());
    }
    private static final java.util.regex.Pattern PHOTO_NAME=java.util.regex.Pattern.compile("[0-9]{13}-[a-f0-9-]{36}\\.png");
    static boolean photoName(String name){return PHOTO_NAME.matcher(name).matches();}
    static List<Path> roll(Minecraft mc) throws IOException {
        Path dir=directory(mc);
        if(!Files.isDirectory(dir))return List.of();
        try(var files=Files.list(dir)) {
            return files.filter(f->Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)
                && photoName(f.getFileName().toString()))
                .sorted(Comparator.reverseOrder()).toList();
        }
    }
    private static Path label(Path png) {return png.resolveSibling(png.getFileName().toString().replace(".png",".txt"));}
    Path keep(Minecraft mc) throws IOException {
        var dir=directory(mc);
        Files.createDirectories(dir);
        var file=dir.resolve(System.currentTimeMillis()+"-"+UUID.randomUUID()+".png");
        var temp=Files.createTempFile(dir,".developing-", ".tmp");
        boolean written=false;
        try {
            try(var png=pixels(image)) {png.writeToFile(temp);}
            Files.writeString(label(file),Desk.clean(caption,48),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            written=true;
            Files.move(temp,file);
            return file;
        } catch(IOException | RuntimeException e) {
            if(written)Files.deleteIfExists(label(file));
            throw e;
        } finally {Files.deleteIfExists(temp);}
    }
    static Film open(Path png) throws IOException {
        if(!Files.isRegularFile(png,LinkOption.NOFOLLOW_LINKS)||Files.size(png)>1024*1024)throw new IOException("Unexpected PNG size");
        var bytes=Files.readAllBytes(png);
        if(bytes.length<26 || java.nio.ByteBuffer.wrap(bytes).getInt(16)!=SIDE || java.nio.ByteBuffer.wrap(bytes).getInt(20)!=SIDE)
            throw new IOException("Invalid camera image");
        try(var data=NativeImage.read(bytes)) {
            Film film=new Film(data.getPixels());
            var txt=label(png);
            try {
                if(Files.isRegularFile(txt,LinkOption.NOFOLLOW_LINKS) && Files.size(txt)<1024)
                    film.caption=Desk.clean(Files.readString(txt),48);
            } catch(IOException ignored) {
                // A damaged or removed caption should not hide the picture.
            }
            return film;
        }
    }
    static int color(int r,int g,int b) {
        return 0xff000000|Math.clamp(r,0,255)<<16|Math.clamp(g,0,255)<<8|Math.clamp(b,0,255);
    }
    private static int filter(int p,int how) {
        int r=(p>>16)&255,g=(p>>8)&255,b=p&255;
        int l=(r*54+g*183+b*19)>>8;
        return switch(how) {
            case 1 -> color((r*91)/100+32,(g*93)/100+16,(b*83)/100+14);
            case 2 -> color((r*8+l)/10+33,(g*8+l)/10+13,(b*8+l)/10+41);
            case 3 -> color((r*8+l)/10+13,(g*9+l)/10+15,(b*9+l)/10+8);
            case 4 -> color((r*6+l)/10+14,(g*6+l)/10+14,(b*8+l)/10+37);
            case 5 -> color(l+8,l+5,l+2);
            default -> p|0xff000000;
        };
    }
    private static final Map<Integer,int[]> BORDERS=new HashMap<>();
    static final int STARTER_FRAMES=6;
    static int frameCount(){return Epilogue.FIRST_FRAME+Origin.ALL.size();}
    static String frameName(int id){
        if(id>=Epilogue.FIRST_FRAME)return Epilogue.of(Origin.at(id-Epilogue.FIRST_FRAME)).frame();
        return id<STARTER_FRAMES?FRAMES[id]:ca.defnotean.pastelpetal.journal.DayTrips.ALL.get(id-STARTER_FRAMES).frame();
    }
    static String thumbnail(int id){
        if(id>=Epilogue.FIRST_FRAME)return Origin.at(id-Epilogue.FIRST_FRAME).seal();
        return id<STARTER_FRAMES?"frames/preview_"+id:"trips/"+(id-STARTER_FRAMES);
    }
    private void decorate(){
        if(frame>0){
            int[] edge=BORDERS.computeIfAbsent(frame,k->artwork("frames/"+k,128));
            for(int y=0;y<SIDE;y++)for(int x=0;x<SIDE;x++){
                int pixel=edge[(y/3)*128+x/3];
                if((pixel>>>24)>0)image[y*SIDE+x]=pixel;
            }
        }
        for(int slot=0;slot<stickers.length;slot++)if(stickers[slot]!=0)stamp(slot,stickers[slot]);
    }
    static String stickerName(int id){
        return id<STICKERS.length?STICKERS[id]:CardBook.cards().get(id-STICKERS.length).title();
    }
    static String stickerArt(int id){
        return id<STICKERS.length?"stickers/start_"+id:CardBook.cards().get(id-STICKERS.length).sticker();
    }
    /** Only read fixed-size bundled designs. Resource packs cannot insert unrelated pixels in a print. */
    static int[] artwork(String art,int side){
        String file="/assets/pastelpetal/textures/gui/journal/"+art+".png";
        try(var input=Film.class.getResourceAsStream(file)){
            if(input!=null)try(var sprite=NativeImage.read(input.readAllBytes())){
                if(sprite.getWidth()==side && sprite.getHeight()==side)return sprite.getPixels();
            }
        }catch(IOException ignored){}
        return new int[side*side];
    }
    private void stamp(int slot,int id){
        int[] sprite=STAMPS.computeIfAbsent(id,k->artwork(stickerArt(k),48));
        int sx=slot==0||slot==3?SIDE-74:10,sy=slot<2?SIDE-74:10;
        for(int y=0;y<64;y++)for(int x=0;x<64;x++){
            int pixel=sprite[(y*3/4)*48+x*3/4],alpha=pixel>>>24;
            if(alpha==0)continue;
            int to=(sy+y)*SIDE+sx+x;
            if(alpha==255)image[to]=pixel;
            else{
                int bg=image[to],a=255-alpha;
                image[to]=color(((pixel>>16&255)*alpha+(bg>>16&255)*a)/255,
                    ((pixel>>8&255)*alpha+(bg>>8&255)*a)/255,((pixel&255)*alpha+(bg&255)*a)/255);
            }
        }
    }
    /** Area sampling and gentle ordered dithering preserve chrome and textile detail on a vanilla map. */
    byte[] paper() {
        byte[] out=new byte[128*128];
        for(int y=0;y<128;y++)for(int x=0;x<128;x++) {
            int r=0,g=0,b=0;
            for(int j=0;j<3;j++)for(int i=0;i<3;i++){
                int p=image[(y*3+j)*SIDE+x*3+i];
                r+=(p>>16)&255;g+=(p>>8)&255;b+=p&255;
            }
            int noise=((x&1)^(y&1))*9+(y&1)*4-6;
            r=r/9+noise;g=g/9+noise;b=b/9+noise;
            int pick=4,best=Integer.MAX_VALUE;
            for(int k=4;k<256;k++){
                int p=PALETTE[k];if(p==0)continue;
                int dr=r-((p>>16)&255),dg=g-((p>>8)&255),db=b-(p&255);
                int error=3*dr*dr+5*dg*dg+2*db*db;
                if(error<best){best=error;pick=k;}
            }
            out[y*128+x]=(byte)pick;
        }
        return out;
    }
}
