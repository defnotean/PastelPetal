package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.petalborn.*;
import net.minecraft.client.Minecraft;

public final class GuideChecks {
    private GuideChecks(){}
    public static boolean off(){return PocketGuide.guide==null;}
    public static boolean showing(Origin o,int mode,int chapter){
        var view=PocketGuide.guide;
        return view!=null && view.mode()==mode && view.path()==o.ordinal() && view.chapter()==chapter;
    }
    public static void counters(Minecraft mc){
        var view=PocketGuide.guide;
        if(view==null || view.extra()<=0)throw new AssertionError("No personal gift timer");
        if(!PocketGuide.timer(31,10).equals("2s") || !PocketGuide.timer(30,10).equals("1s")
            || !PocketGuide.timer(30,30).isEmpty() || !PocketGuide.timer(80_000,0).isEmpty())
            throw new AssertionError("Guide timer should match server");
        for(var o:Origin.ALL)for(int i=1;i<=5;i++){
            var text=PocketGuide.goal(o,i);
            if(text.isBlank() || mc.font.width(text)>159)throw new AssertionError("Long guide text for "+o+" "+text);
        }
    }
}
