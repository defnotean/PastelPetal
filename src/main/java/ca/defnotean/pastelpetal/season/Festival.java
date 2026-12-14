package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.cafe.Recipes;
import java.util.List;

public enum Festival {
    BLOSSOM("Cherry Picnic","Petal Pairs","Turn over two picnic cards at a time. Remember where the flowers are and match all three pairs.","Petal dance"),
    BERRY("Strawberry Fair","Berry Basket","Pick eight ripe berries. Wait for green ones to ripen. A golden berry is worth two.","Jam maker"),
    LIGHTS("Firefly Beach","Firefly Chorus","Watch the lights and echo the notes. The melody grows with each round. Sneak and tap for a hint.","Sun shower"),
    MASQUE("Pumpkin Parade","Jacklight","Light all six pumpkins. Tapping one also switches its neighbors, but never diagonally.","Little shadow"),
    LANTERNS("Harvest Moon","Lantern Wishes","Launch the lanterns from one to six. Count the stars or follow the numbers. A wish goes up with each one.","Amber harvest"),
    WINTER("Winter Market","Snow Café","Three visitors need warm drinks. Tap the ingredients in the order on each ticket. A mistake only restarts that cup.","Snow day"),
    HEARTS("Heart Festival","Sweet Post","Pick a letter, then tap the mailbox with a matching stamp. Deliver all three without losing a letter.","Twin hearts"),
    BALL("Moonlight Ball","Star Steps","Walk onto the shining star or tap it to dance. Follow ten steps. Your duet partner can take any step.","Moon garden");
    public static final List<Festival> ALL=List.of(values());
    public final String title,game,instructions,outfit;
    Festival(String title,String game,String instructions,String outfit) {
        this.title=title;this.game=game;this.instructions=instructions;this.outfit=outfit;
    }
    public String stamp(){return "festival:"+ordinal();}
    public String dates(){return "Days "+(ordinal()*4+1)+"–"+(ordinal()*4+4);}
    public String art(){return "festival/"+ordinal();}
    public String icon(){return "festival/seal_"+ordinal();}
    public Recipes.Recipe recipe(){return Recipes.BOOK.values().stream().filter(r->r.festival()==ordinal()).findFirst().orElseThrow();}
    public static Festival at(long day){return ALL.get((int)(Math.floorMod(day,32L)/4));}
}
