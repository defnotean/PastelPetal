package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Journal;

public final class PaletteChecks {
    private PaletteChecks() {}

    private static double component(int value) {
        double v=(value&255)/255d;
        return v<=.04045 ? v/12.92 : Math.pow((v+.055)/1.055,2.4);
    }
    private static double luminance(int color) {
        return .05+.2126*component(color>>16)+.7152*component(color>>8)+.0722*component(color);
    }
    private static void pair(int fg,int bg,double min,String description) {
        double ratio=luminance(fg)/luminance(bg);
        if(Math.max(ratio,1/ratio)<min)throw new AssertionError(description+" ratio "+Math.max(ratio,1/ratio));
    }
    public static void check() {
        for(int i=0;i<Journal.THEMES.length;i++)for(boolean contrast:new boolean[]{false,true}) {
            var palette=new Stationery(i,contrast);
            double goal=contrast?7:4.5;
            var title=Journal.THEMES[i]+" high contrast="+contrast;
            for(int color:new int[]{palette.ink,palette.soft}) {
                pair(color,palette.paper,goal,title+" labels");
                pair(color,palette.wash,goal,title+" button labels");
            }
            pair(palette.score,palette.paper,goal,title+" subtitle");
            pair(palette.onTrim,palette.trim,goal,title+" camera hover");
            pair(0xfffff9ed,palette.cloth,goal,title+" navigation");
            pair(0xfffff4e3,palette.edge,goal,title+" notice");
        }
    }
}
