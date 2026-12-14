package ca.defnotean.pastelpetal.season;

import java.util.*;
import java.util.random.RandomGenerator;

/** Six reusable squares. Only the visible face of a square is synchronized, never the solution. */
public final class Board {
    public enum Glyph {
        CARD("Picnic card"), BLOOM("Cherry blossom"), DAISY("Daisy"), TULIP("Tulip"),
        BUD("Not ripe yet"), BERRY("Ripe berry"), GOLD("Golden berry"),
        C("Do"),D("Re"),E("Mi"),G("Sol"),A("La"),HIGH("High Do"),
        PUMPKIN("Unlit pumpkin"),JACK("Lit pumpkin"),
        ONE("One wish"),TWO("Two wishes"),THREE("Three wishes"),FOUR("Four wishes"),FIVE("Five wishes"),SIX("Six wishes"),
        CHOCOLATE("Cocoa"),CANE("Candy cane"),CREAM("Cream"),MINT("Mint"),COOKIE("Cookie"),MILK("Milk"),
        HEART_NOTE("Heart letter"),STAR_NOTE("Star letter"),FLOWER_NOTE("Flower letter"),
        HEART_BOX("Heart mailbox"),STAR_BOX("Star mailbox"),FLOWER_BOX("Flower mailbox"),
        MOON("Moon"),STAR("Dance here"),CHECK("Done");
        public final String name;
        Glyph(String name){this.name=name;}
        public String icon(){return "festival/tiles/"+name().toLowerCase(Locale.ROOT);}
        public static final List<Glyph> ALL=List.of(values());
    }
    public enum Color { ROSE, MINT, GOLD, GRAPE, BLUE, PEACH, LIT, DONE, SELECTED }
    public record Tile(Glyph glyph,Color color) {
        public int pack(){return glyph.ordinal()+64*color.ordinal();}
        public static Tile read(int value) {
            var glyphs=Glyph.ALL;
            var colors=HUES;
            return new Tile(glyphs.get(Math.min(value&63,glyphs.size()-1)),colors[Math.min(value>>>6,colors.length-1)]);
        }
    }
    public enum Result { HIT, MISS, WAIT, WIN }
    private static final int[] SWITCH={0b001011,0b010111,0b100110,0b011001,0b111010,0b110100};
    private static final int[] SOLVE=solutions();
    private static final Glyph[] NOTES={Glyph.C,Glyph.D,Glyph.E,Glyph.G,Glyph.A,Glyph.HIGH};
    private static final Glyph[] CUPS={Glyph.CHOCOLATE,Glyph.CANE,Glyph.CREAM,Glyph.MINT,Glyph.COOKIE,Glyph.MILK};
    private static final Glyph[] LIGHTS={Glyph.ONE,Glyph.TWO,Glyph.THREE,Glyph.FOUR,Glyph.FIVE,Glyph.SIX};
    private static final Glyph[] MAIL={Glyph.HEART_NOTE,Glyph.STAR_NOTE,Glyph.FLOWER_NOTE,Glyph.HEART_BOX,Glyph.STAR_BOX,Glyph.FLOWER_BOX};
    private static final Glyph[] FLOWERS={Glyph.BLOOM,Glyph.DAISY,Glyph.TULIP};
    private static final String[] ORDERS={"Maple","Pip","Nori"};
    private static final Color[] HUES=Color.values();
    public final Festival game;
    private final RandomGenerator rng;
    private final int[] bag={0,1,2,3,4,5};
    private final int[] tune=new int[4];
    private final int[][] drinks={{5,0},{5,0,2},{5,0,3,1}};
    private int mask,stage,choice=-1,second=-1,unlock,turn,progress,errors,hints,finish,help=-1,lastHint=-200;
    public Board(Festival game,RandomGenerator rng) {
        this.game=game;this.rng=rng;
        shuffle(bag);
        switch(game) {
            case MASQUE -> {
                // Initial boards are reached from the goal, never sampled from impossible combinations.
                do {
                    mask=63;
                    for(int s:SWITCH)if(rng.nextBoolean())mask^=s;
                } while(Integer.bitCount(SOLVE[mask])<2);
            }
            case LIGHTS -> {
                for(int i=0;i<4;i++)tune[i]=different(i==0?-1:tune[i-1]);
                unlock=20;
            }
            case WINTER -> {
                drinks[0][1]=rng.nextBoolean()?0:4;
                drinks[1][1]=rng.nextBoolean()?0:3;
                drinks[1][2]=rng.nextBoolean()?2:1;
                shuffle(drinks[2]);
            }
            case BALL -> choice=rng.nextInt(6);
            case BERRY -> ripen();
            default -> {}
        }
    }
    private static int[] solutions(){
        int[] solutions=new int[64];
        Arrays.fill(solutions,-1);
        for(int subset=0;subset<64;subset++) {
            int board=63;
            for(int i=0;i<6;i++)if((subset>>i&1)>0)board^=SWITCH[i];
            int old=solutions[board];
            if(old==-1 || Integer.bitCount(old)>Integer.bitCount(subset))solutions[board]=subset;
        }
        return solutions;
    }
    private int different(int avoid){int i=rng.nextInt(5);return avoid<0?rng.nextInt(6):i>=avoid?i+1:i;}
    private void shuffle(int[] values) {
        for(int i=values.length-1;i>0;i--) {
            int other=rng.nextInt(i+1);
            int v=values[other];values[other]=values[i];values[i]=v;
        }
    }
    public boolean won(){return finish!=0;}
    public int mistakes(){return errors;}
    public int hints(){return hints;}
    public int progress(){return progress;}
    public int age(){return turn;}
    public int pitch(int i){return switch(i){case 1->2;case 2->4;case 3->7;case 4->9;case 5->12;default->0;};}
    private boolean done(int i){return (mask & 1<<i)!=0;}
    private void ripen() {
        shuffle(bag);
        choice=bag[0];
        second=rng.nextInt(3)==0?bag[1]:-1;
        unlock=turn+70;
    }
    private boolean resting() {
        return switch(game) {
            case BLOSSOM -> second>=0;
            case LIGHTS -> turn<unlock+(stage+2)*18;
            default -> false;
        };
    }
    private int playing() {
        int t=turn-unlock;
        return t>=0 && t/18<stage+2 && t%18<13?tune[t/18]:-1;
    }
    /** Advance one tick, optionally returning a note to play at a particular square. */
    public int tick(){
        if(won())return -1;
        turn++;
        if(game==Festival.BLOSSOM && second>=0 && turn>=unlock){choice=second=-1;}
        if(game==Festival.BERRY && turn>=unlock){ripen();help=-1;}
        if(game==Festival.LIGHTS && turn>=unlock && (turn-unlock)%18==0)return playing();
        return -1;
    }
    public int hint() {
        if(resting() || won() || turn-lastHint<15)return -1;
        hints++;lastHint=turn;
        return help=solution();
    }
    int solution() {
        if(won()||resting())return -1;
        return switch(game) {
            case BLOSSOM -> index(i->!done(i) && i!=choice && (choice==-1 || bag[i]%3==bag[choice]%3));
            case BERRY -> choice;
            case LIGHTS -> tune[progress];
            case MASQUE -> Integer.numberOfTrailingZeros(SOLVE[mask]);
            case LANTERNS -> index(i->bag[i]==progress);
            case WINTER -> index(i->bag[i]==drinks[stage][progress]);
            case HEARTS -> index(i->!done(i) && (choice<0?bag[i]<3:bag[i]==bag[choice]+3));
            case BALL -> choice;
        };
    }
    private int index(java.util.function.IntPredicate test) {
        for(int i=0;i<6;i++)if(test.test(i))return i;
        throw new IllegalStateException("Unsolvable round of "+game);
    }
    private Result miss(){errors++;return Result.MISS;}
    private Result hit(boolean win) {
        if(win) {finish=1;return Result.WIN;}
        return Result.HIT;
    }
    public Result press(int i) {
        if(i<0 || i>=6 || resting() || won())return Result.WAIT;
        help=-1;
        return switch(game) {
            case BLOSSOM -> {
                if(done(i)||i==choice)yield Result.WAIT;
                if(choice<0){choice=i;yield Result.HIT;}
                if(bag[choice]%3!=bag[i]%3) {
                    second=i;unlock=turn+26;yield miss();
                }
                mask|=1<<choice|1<<i;
                choice=-1;
                yield hit(++progress==3);
            }
            case BERRY -> {
                if(i!=choice && i!=second)yield miss();
                progress+=i==second?2:1;
                int previous=i;
                ripen();
                if(choice==previous)choice=bag[2];
                if(second==previous)second=bag[3];
                yield hit(progress>=8);
            }
            case LIGHTS -> {
                if(i!=tune[progress]) {progress=0;unlock=turn+19;yield miss();}
                if(++progress==stage+2) {
                    if(++stage==3)yield hit(true);
                    progress=0;unlock=turn+26;
                }
                yield Result.HIT;
            }
            case MASQUE -> {mask^=SWITCH[i];progress=Integer.bitCount(mask);yield hit(mask==63);}
            case LANTERNS -> {
                if(done(i))yield Result.WAIT;
                if(bag[i]!=progress)yield miss();
                mask|=1<<i;yield hit(++progress==6);
            }
            case WINTER -> {
                if(bag[i]!=drinks[stage][progress]){progress=0;yield miss();}
                if(++progress==drinks[stage].length){progress=0;stage++;}
                yield hit(stage==drinks.length);
            }
            case HEARTS -> {
                if(done(i))yield Result.WAIT;
                if(bag[i]<3){choice=i;yield Result.HIT;}
                if(choice<0 || bag[choice]+3!=bag[i])yield miss();
                mask|=1<<choice|1<<i;
                choice=-1;
                yield hit(++progress==3);
            }
            case BALL -> {
                if(i!=choice)yield miss();
                choice=different(choice);
                yield hit(++progress==10);
            }
        };
    }
    public Tile tile(int i) {
        if(won())return new Tile(Glyph.STAR,Color.LIT);
        boolean lit=i==help && turn-lastHint<90;
        Color base=HUES[i];
        Glyph g;
        switch(game) {
            case BLOSSOM -> {
                if(done(i))base=Color.DONE;
                else if(choice==i||second==i)base=Color.SELECTED;
                g=done(i)||i==choice||i==second?FLOWERS[bag[i]%3]:Glyph.CARD;
            }
            case BERRY -> {
                g=i==second?Glyph.GOLD:i==choice?Glyph.BERRY:Glyph.BUD;
                base=i==second?Color.GOLD:i==choice?Color.ROSE:Color.MINT;
            }
            case LIGHTS -> {lit|=playing()==i;g=NOTES[i];}
            case MASQUE -> {g=done(i)?Glyph.JACK:Glyph.PUMPKIN;base=done(i)?Color.GOLD:Color.GRAPE;}
            case LANTERNS -> {g=done(i)?Glyph.CHECK:LIGHTS[bag[i]];if(done(i))base=Color.DONE;}
            case WINTER -> g=CUPS[bag[i]];
            case HEARTS -> {
                g=done(i)?Glyph.CHECK:MAIL[bag[i]];
                base=done(i)?Color.DONE:choice==i?Color.SELECTED:HUES[bag[i]%3];
            }
            case BALL -> {
                lit|=choice==i;g=choice==i?Glyph.STAR:Glyph.MOON;
            }
            default -> throw new AssertionError();
        }
        return new Tile(g,lit?Color.LIT:base);
    }
    public String prompt() {
        if(won())return "All done!";
        return switch(game) {
            case BLOSSOM -> progress+"/3 pairs  ·  "+(resting()?"Remember those two":choice<0?"Flip a picnic card":"Find the other "+FLOWERS[bag[choice]%3].name.toLowerCase(Locale.ROOT));
            case BERRY -> Math.min(progress,8)+"/8  ·  Pick red or gold berries";
            case LIGHTS -> "Round "+(stage+1)+"/3  ·  "+(resting()?"Watch and listen":"Echo the lights  "+progress+"/"+(stage+2));
            case MASQUE -> "Light all six  ·  Each tap switches neighbors too";
            case LANTERNS -> "Launch lantern "+(progress+1)+" of 6  ·  Count the stars";
            case WINTER -> {
                StringJoiner line=new StringJoiner(" + ");
                for(int j=progress;j<drinks[stage].length;j++)line.add(CUPS[drinks[stage][j]].name);
                yield ORDERS[stage]+" wants "+line;
            }
            case HEARTS -> progress+"/3 letters  ·  "+(choice<0?"Pick up a letter":"Find the "+MAIL[bag[choice]+3].name.toLowerCase(Locale.ROOT));
            case BALL -> progress+"/10  ·  Step on the star or tap it";
        };
    }
}
