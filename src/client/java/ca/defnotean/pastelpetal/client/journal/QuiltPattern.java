package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.social.FriendshipQuilt;
import ca.defnotean.pastelpetal.social.FriendshipQuilt.Patch;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import java.util.Arrays;

/** Original needlework at map scale. Render the same pattern locally for the book and the optional print. */
final class QuiltPattern {
    private static final int SIDE=128, BLOCK=30;
    private static final Identifier PREVIEW=Workshop.id("journal/quilt");
    private static final int[][] CLOTH={
        {0x873847,0xd75471,0xffbecc,0xffedd3,0xfda88e,0xffddc8},
        {0x3c6048,0x749559,0xd5e4a4,0xf7e2b5,0x9bd2aa,0xecebbb},
        {0x432450,0x6b4887,0x947fce,0xd1b5ee,0x8091c8,0xb8bdec},
        {0x714136,0xac664a,0xe19d69,0xf1d493,0xd49c96,0xffe7c5},
        {0x255464,0x4399ad,0x88d6e1,0xc7f7e5,0x9abfee,0xf9eacd},
        {0x704c87,0x9f76b6,0xdac2ff,0xffdef1,0xe5abde,0xffeddb},
        {0x465032,0x819640,0xaecd85,0xeeecac,0xd2ca8a,0xffebc4},
        {0x451225,0xb62b48,0xd65b79,0xfbae98,0x9d6376,0xffdb9a}
    };
    private static String motif(Patch patch){return switch(patch){
        case HELLO -> """
            ..##.##......
            .#RR#RR#.....
            #RWRRRRR#....
            #RRRRRRR#.##.
            #RRRRR##b#BB#
            .#RRr#BbbbBB#
            ..#r#BWWBBBB#
            ...##BBBBBBB#
            ....##BBBBBb#
            ......#BBBb#.
            .......#Bb#..
            ........##...
            """;
        case LETTER -> """
            .###########.
            #WWWWWWWWWWW#
            #oWWWWWWWWWo#
            #WoWRRWRRWoW#
            #WWRRRRRRRWW#
            #WWWRRRRRWWW#
            #WWooRRRooWW#
            #WooWWRWWooW#
            #oWWWWWWWWWo#
            #ooooooooooo#
            .###########.
            """;
        case GIFT -> """
            ..###...###..
            .#RRR#.#RRR#.
            .#R#RR#RR#R#.
            ..#rRrRrRr#..
            .###########.
            #YYYYRRRYYYY#
            #OYOYRRRYOYO#
            .###########.
            .#YYORRROYY#.
            .#YYORRROYY#.
            .#YYORRROYY#.
            .#OOOrRrOOO#.
            ..#########..
            """;
        case FIVE -> """
            ......#......
            ....##o##..W.
            ..W#Y#Y#Y#...
            ...#Y#Y#Y##..
            ...#Y#Y#Y#Y#.
            .#.#YYYYY#Y#.
            #Y##YYYYYYY#.
            #YYY#YYYYYO#.
            .#YYYYYYYYO#.
            ..#YYYYYYO#..
            ...#######...
            ...#RSSSR#...
            ...#######...
            """;
        case TEA -> """
            ...#..#......
            ..#..#..#....
            ...#..#......
            .#########...
            #WWWWWWWWW#..
            #oqqqqqqqo##.
            #MMMMMMMM#WM#
            #MMWWMMMM#WM#
            #MMMMMMMM###.
            .#mMMMMm#....
            ..######.....
            #PPPPPPPPPP#.
            .##########..
            """;
        case PICNIC -> """
            ....#####....
            ...#OOOOO#...
            ..#O#####O#..
            ..#O#...#O#..
            .###.##.###..
            #PWP#RR#OWO#.
            #############
            #OWRWRWROOOO#
            #OORWRWRYOYO#
            .#oWRWRoYYO#.
            .#OYoooYOYO#.
            ..#OOOOOOO#..
            ...#######...
            """;
        case MOVIE -> """
            .....##......
            ..###WW#.##..
            .#YYY#W##YW#.
            #YWYWY#WWYW#.
            #WYYWYYW#WW#.
            .###########.
            .#RWWRRRWWR#.
            .#RWWRRRWWR#.
            .#RWWWYWWWR#.
            ..#RWWYWWR#..
            ..#RWRRRWR#..
            ..#rWrrrWr#..
            ...#######...
            """;
        case PHOTO -> """
            ....#####....
            .####bbb####.
            #RRR#####RRR#
            #P##BBBBB#PR#
            #P#b#####b#Y#
            #r#b#WbW#b#R#
            #r#b#bbb#b#R#
            #R#b#####b#R#
            #RR#bbbbb#RR#
            #RRR#####RRR#
            .###########.
            """;
        case FAIR -> """
            #...........#
            .##.......##.
            .#R#######B#.
            ..#R#WWW#B#..
            ..#R#YRY#B#..
            ...#.#Y#.#...
            .....#Y#.....
            ..W...#..W...
            .OYO....OMO..
            ..O...W..O...
            .....OYO.....
            ......O......
            """;
        case WISH -> """
            ......#......
            .....#Y#.....
            .....#Y#.....
            ....#YWY#....
            ####YYWYY####
            #YYYYYYYYYYY#
            .#OYYYYYYYO#.
            ..#OYYYYYO#..
            ..#YYYYYYO#..
            ..#YYY#YYO#..
            .#YO##.##YO#.
            .#O#.....#O#.
            ..#.......#..
            """;
        case DANCE -> """
            ........####.
            .....###MMM#.
            ...##MMmmmm#.
            ...#Mmm####..
            ...####...#..
            ...#..W...#..
            ...#.....##..
            ...#...##BB#.
            ..##..#BBBb#.
            .##R#.#bbb#..
            #RRr#..###...
            #rr#.........
            .##..........
            """;
        case MATCH -> """
            .###.....###.
            #RWR#...#RWR#
            .#RRR###RRR#.
            ..#rrRYRrr#..
            ..##RR#RR##..
            .#Gb#bbb#GG#.
            .#bWBBBBBBb#.
            .#bBWWBBBBb#.
            .#bBBBWWBBb#.
            .#bBBBBBBBb#.
            .#GbbbbbbbG#.
            ..#########..
            """;
        case BAKERY -> """
            ....#####....
            ..##WWYYY##..
            .#YY#YYYY#Y#.
            .#YY#YYY#YY#.
            #Y#YY#OO#YYY#
            #YYOYY##YOYY#
            #YO##OOO##OY#
            #YO#.....#OY#
            .#Y#.....#Y#.
            .#OO#...#OO#.
            ..##.....##..
            """;
        case STUDIO -> """
            ......#..##..
            .....#R#.#o#.
            ....#RPR##o#.
            ...#RPRRR#o#.
            ..#RPRRRRR#..
            .#RPRRRRRRR#.
            #R#########R#
            .#WWWWWWWWW#.
            .#WbbWW###W#.
            .#WbbWW#M#W#.
            .#WWWWW#m#W#.
            .#ooooo#m#o#.
            ..#########..
            """;
        case RESCUE -> """
            ...##..##....
            ..#PP##PP#...
            ..#PR##RP#...
            .#.##..##.##.
            #PP#.....#PP#
            #RR#.###.#RR#
            .##.#WWW#.##.
            ...#WPPPW#...
            ..#WPPPPPW#..
            .#WPPPPPPPW#.
            .#RPPPRPPPR#.
            ..#RR#.#RR#..
            ...##...##...
            """;
        case SLEEPOVER -> """
            ....####.....
            ...#YYO#..Y..
            ..#YYO#..YWY.
            .#YWO#....Y..
            .#YWO#.......
            #YYYO#......W
            #YYYO#.......
            #YYYYO#....#.
            .#YYYYO####Y#
            .#YYYYYOOOYO#
            ..#YYYYYYYO#.
            ...##OOOO##..
            .....####....
            """;
    };}
    private static int floss(char stitch){
        return 0xff000000|switch(stitch){
            case '#' -> 0x593346;
            case 'R' -> 0xe84761;
            case 'r' -> 0xb3314f;
            case 'P' -> 0xff8caa;
            case 'M' -> 0x3bc4a6;
            case 'm' -> 0x207575;
            case 'B' -> 0x7191ed;
            case 'b' -> 0x514b93;
            case 'Y' -> 0xffdc54;
            case 'O' -> 0xf59e44;
            case 'o' -> 0xc26d39;
            case 'q' -> 0x844034;
            case 'G' -> 0xffcd5d;
            case 'W' -> 0xfffbde;
            case 'S' -> 0xffd3de;
            default -> throw new IllegalArgumentException("Unknown stitch");
        };
    }
    private static int mix(int a,int b,int amount) {
        int left=16-amount;
        return Film.color(((a>>16&255)*left+(b>>16&255)*amount)/16,
            ((a>>8&255)*left+(b>>8&255)*amount)/16,((a&255)*left+(b&255)*amount)/16);
    }

    private final int[] stitches=new int[SIDE*SIDE];
    private final int[] cloth;
    private final int patch;
    private QuiltPattern(int mask,int color,int patch){
        this.patch=patch;
        cloth=CLOTH[Math.floorMod(color,CLOTH.length)];
        Arrays.fill(stitches,0xff000000|cloth[0]);
        for(int y=1;y<SIDE-1;y++)for(int x=1;x<SIDE-1;x++){
            boolean edge=x<4 || y<4 || x>=SIDE-4 || y>=SIDE-4;
            if(edge)stitches[y*SIDE+x]=0xff000000|cloth[1];
            if(((x==2 || x==125) && (y+1)%4<2) || ((y==2 || y==125) && (x+1)%4<2))stitches[y*SIDE+x]=0xffffe7ac;
        }
        for(int i=0;i<16;i++)block(i, (mask&1<<i)!=0);
    }
    static QuiltPattern read(String art,String source) {
        if(art.equals("quilt")){
            int split=source.indexOf('/');
            if(split<=0 || split==source.length()-1)return null;
            try{return new QuiltPattern(Integer.parseInt(source.substring(0,split)),Integer.parseInt(source.substring(split+1)),-1);}
            catch(NumberFormatException ignore){return null;}
        }
        if(art.startsWith("patch/")){
            try{
                int n=Integer.parseInt(art.substring(6));
                if(n>=0 && n<16)return new QuiltPattern(1<<n,0,n);
            }catch(NumberFormatException ignore){}
        }
        return null;
    }
    private void block(int id,boolean sewn){
        int row=id/4,col=id%4,x0=4+BLOCK*col,y0=4+BLOCK*row;
        int base=cloth[2+((col+row)%2)+2*(row%2)];
        if(!sewn)base=mix(base,0xfff6db,10);
        int thread=mix(base,cloth[0],sewn?9:4);
        for(int y=0;y<BLOCK;y++)for(int x=0;x<BLOCK;x++){
            int value=0xff000000|base;
            if((x+y)%4==2)value=mix(value,0xffffff,2);
            if(x==0 || y==0)value=mix(base,0xffffff,6);
            if(x==BLOCK-1 || y==BLOCK-1)value=mix(base,cloth[0],8);
            if(((x==1 || x==BLOCK-2) && (y+1)%4<2) || ((y==1 || y==BLOCK-2) && (x+1)%4<2))value=thread;
            if(!sewn && Math.abs(x-14)+Math.abs(y-14)==5)value=thread;
            stitches[(y0+y)*SIDE+x0+x]=value;
        }
        if(!sewn)return;
        var lines=motif(FriendshipQuilt.PATCHES.get(id)).strip().split("\n");
        int top=y0+(BLOCK-lines.length*2)/2;
        for(int y=0;y<lines.length;y++){
            String line=lines[y];
            int left=x0+(BLOCK-line.length()*2)/2;
            for(int x=0;x<line.length();x++){
                char c=line.charAt(x);
                if(c=='.')continue;
                int ink=floss(c);
                int off=(top+y*2)*SIDE+left+x*2;
                stitches[off]=mix(ink,0xffffff,1);
                stitches[off+1]=stitches[off+SIDE]=ink;
                stitches[off+SIDE+1]=mix(ink,cloth[0],1);
            }
        }
    }
    Film copy(){
        int[] full=new int[Film.SIDE*Film.SIDE];
        for(int y=0;y<Film.SIDE;y++)for(int x=0;x<Film.SIDE;x++)
            full[y*Film.SIDE+x]=stitches[(y*SIDE/Film.SIDE)*SIDE+x*SIDE/Film.SIDE];
        Film film=new Film(full);
        film.caption="Our quilt";
        return film;
    }
    int[] colors(){return stitches.clone();}
    void upload(Minecraft mc){
        if(patch<0){Film.upload(mc,PREVIEW,stitches,SIDE);return;}
        int[] swatch=new int[BLOCK*BLOCK];
        for(int i=0;i<BLOCK;i++)System.arraycopy(stitches,
            (4+BLOCK*(patch/4)+i)*SIDE+4+BLOCK*(patch%4),swatch,i*BLOCK,BLOCK);
        Film.upload(mc,PREVIEW,swatch,BLOCK);
    }
    void close(Minecraft mc){mc.getTextureManager().release(PREVIEW);}
    void draw(GuiGraphicsExtractor g,int cx,int y,int height,int width){
        int size=Math.max(1,Math.min(patch<0?128:82,Math.min(height-3,width-4)));
        int x=cx-size/2,top=y+(height-size)/2-2;
        Stationery.box(g,x+1,top+2,size,size,0x5f5c3248);
        g.blit(GuiPipeline.TEXTURED,PREVIEW,x,top,0,0,size,size,size,size);
    }
}
