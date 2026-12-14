package ca.defnotean.pastelpetal.season;

/** Match sky conditions to the same calendar the journal shows. All dates use the world clock. */
public final class SkyDates {
    private SkyDates(){}
    public static int yearDay(long clock){return Math.floorMod(clock/24000L,32);}
    public static int festival(long clock){return yearDay(clock)/4;}
    public static boolean lights(long clock) {
        int day=yearDay(clock);
        return day%8==0 || day>=28 || (day>=20 && day<=23) || day==15;
    }
    public static boolean shower(long clock){return festival(clock)==7 || yearDay(clock)%8==3;}
    public static boolean night(long clock){return Math.floorMod(clock,24000L)>=13500 && Math.floorMod(clock,24000L)<22600;}
}
