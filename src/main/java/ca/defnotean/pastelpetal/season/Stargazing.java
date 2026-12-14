package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.fashion.Look;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Fixed bearings, shared by the guide drawn in the sky and the server-side observation check. */
public final class Stargazing {
    public record Sign(String direction,String name,String story) {}
    public static final List<Sign> SIGNS=List.of(
        new Sign("South","Paper Boat","A little ferry sails straight into the Milky Way."),
        new Sign("Southwest","The Rabbit","Pip keeps a lantern lit for late travellers."),
        new Sign("West","The Teacup","The last hot cup on a winter windowsill."),
        new Sign("Northwest","First Flower","This one opens only when the sun goes down."),
        new Sign("North","The Crown","A promise to leave room for a little wonder."),
        new Sign("Northeast","The Letter","Somewhere, someone saved the envelope."),
        new Sign("East","The Heart","Two stars leaning towards one another."),
        new Sign("Southeast","The Kite","The wind got hold of a ribbon and never let go.")
    );
    private Stargazing(){}
    public static int bearing(float yaw){return Math.floorMod(Math.round(yaw/45f),8);}
    public static String art(int id){return "stars/"+id;}
    public static int count(Diary d) {
        int n=0;
        for(int i=0;i<SIGNS.size();i++)if(d.discoveries.contains("star:"+i))n++;
        return n;
    }
    public static String conditions(ServerPlayer p) {
        if(p.level().dimension()!=Level.OVERWORLD)return "Return to the Overworld";
        if(!SkyDates.night(p.level().getOverworldClockTime()))return "Come back after dark";
        if(p.level().isRaining())return "Wait for a clear night";
        if(!p.level().canSeeSky(p.blockPosition().above()))return "Find an open sky";
        if(p.getXRot()>-12 || p.getXRot() < -67)return "Look a little above the horizon";
        return null;
    }
    public static String trace(ServerPlayer p,int id) {
        String issue=conditions(p);
        if(issue!=null)return issue;
        if(bearing(p.getYRot())!=id)return "Face that direction again";
        Diary diary=Social.diary(p);
        if(!diary.collect("star:"+id))return "Already in your star chart";
        int n=count(diary);
        if(n==SIGNS.size()) {
            diary.collect("secret:stars");
            diary.remember("Drew all eight constellations and found the Wish Crown.");
            return "Wish Crown unlocked!";
        }
        return SIGNS.get(id).name+"  ·  "+n+" / 8";
    }
    public static void open(Desk d) {
        var p=d.player();
        var diary=d.diary();
        int id=bearing(p.getYRot());
        var target=SIGNS.get(id);
        String issue=conditions(p);
        long clock=d.server().overworld().getOverworldClockTime();
        int n=count(diary);
        d.page("Night sky",art(id),target.direction+"  ·  "+n+" / 8",
            "Look up outside on a clear night, then open this page. Turn to face each of the eight directions.", "Stargazing");
        d.button("star","Trace "+target.name,issue==null?"Ready to trace":issue,()->d.say(trace(p,id)));
        d.button("flower","Guide stars",diary.guideStars?"On  ·  Join the dots":"Off  ·  Show lines at night",()->{
            diary.guideStars=!diary.guideStars;d.changed();Comfort.sync(p);
            if(diary.guideStars && Comfort.Option.SKY.strength(diary.comfort)==0)d.say("Turn Night sky on in Atmosphere");
        });
        d.button("house","Look up","Return to your world",d::close);
        d.link("note","Star chart",n+" / 8 constellations",Stargazing::chart);
        String forecast=SkyDates.lights(clock)?"Aurora":SkyDates.shower(clock)?"Meteor shower":"Occasional meteors";
        d.link("date","Tonight",forecast,a->{
            a.page("Tonight",art(id),forecast,"Rain can hide the stars. Auroras and meteor showers come back each year.", "Forecast");
            for(int i=0;i<8;i++) {
                long t=clock+i*24000L;
                boolean lights=SkyDates.lights(t),stars=SkyDates.shower(t);
                a.note(lights?"flower":"star","Day "+(SkyDates.yearDay(t)+1),lights&&stars?"Aurora & meteors":lights?"Aurora":stars?"Meteor shower":"Occasional meteors");
            }
        });
        if(diary.discoveries.contains("secret:stars"))d.button("wardrobe","Wear Wish Crown","A little bit of starlight",()->{
            Salon.wear(p,Look.read(diary.outfit).change(Look.Slot.HAT,10));d.go(Salon::open);
        });
        else d.note("lock","Wish Crown","Trace every constellation");
    }
    private static void chart(Desk d) {
        d.page("Star chart","star",count(d.diary())+" / 8 traced","Each sign stays in the same part of the sky. Choose one to read its story.", "The eight signs");
        for(int i=0;i<SIGNS.size();i++) {
            int id=i;
            var sign=SIGNS.get(id);
            if(d.diary().discoveries.contains("star:"+i))d.link("star",sign.name,sign.direction,a->
                a.page(sign.name,art(id),sign.direction,sign.story,"Collected"));
            else d.note("lock",sign.direction,"Look up and trace this sign");
        }
    }
}
