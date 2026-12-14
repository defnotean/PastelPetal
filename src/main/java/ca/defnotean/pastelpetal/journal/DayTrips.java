package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.cafe.*;
import ca.defnotean.pastelpetal.collection.*;
import ca.defnotean.pastelpetal.entity.PetJournal;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.studio.*;
import java.util.List;
import java.util.function.Predicate;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Self-directed field trips. Stamps come from real discoveries, even if made before opening the map. */
public final class DayTrips {
    private DayTrips(){}
    record Stop(String name,String hint,String details,Predicate<Diary> completed,Page page){}
    public record Trip(int id,String name,String frame,String intro,String ending,List<Stop> stops){
        public String art(){return "trips/"+id;}
        public String stamp(){return "trip:"+id;}
        public boolean collected(Diary d){return d.discoveries.contains(stamp());}
        public int count(Diary d){
            int n=0;
            for(var step:stops)if(step.completed.test(d))n++;
            return n;
        }
    }
    public static final List<Trip> ALL=List.of(
        new Trip(0,"A soft landing","Patchwork","The cottage key fits. The rooms are empty and there’s a basket with your name on it.",
            "A little pink thread came loose from the quilt. It made a perfect border for a photograph.",List.of(
                new Stop("Pick a look","Try on a piece","Open Collections in the wardrobe, try a look and turn around in the mirror. You can return to your original skin at any time.",
                    d->d.discoveries.contains("fashion:first"),Salon::open),
                new Stop("Make a corner","Place two decorations","Claim your Starter Basket under Profile. Put the sofa in a quiet spot and place a plushie nearby. Any two decorations work.",
                    d->d.count("decorations")>=2,Journal::profile),
                new Stop("Give a hug","Squeeze a plushie","Use the placed plushie with an empty hand. Find its little story on the plushie shelf.",
                    d->d.count("toys")>0,Plushies::open))),
        new Trip(1,"Pawprints","Paw parade","There are muddy footprints on the step. Someone small is waiting to be invited in.",
            "A nose print on the camera, paw prints on the windowsill. Now the place feels like home.",List.of(
                new Stop("Meet a companion","Use a treat","Use a pet egg on clear ground. Offer boba, a strawberry or a star cookie. Eggs and boba are in your Starter Basket.",
                    d->!d.pets.isEmpty(),Journal::profile),
                new Stop("Say hello","Pet your companion","Sneak and use an empty hand on your pet. Watch their face as they lean in.",
                    d->d.discoveries.contains("pet:cuddled"),PetJournal::open),
                new Stop("Dress up","Pick an accessory","Stand next to your companion. Open their journal entry, choose Dress up and try a collar, ribbon or raincoat.",
                    d->d.discoveries.contains("pet:styled"),PetJournal::open))),
        new Trip(2,"Tea for three","Tea lace","The café smells of sugar. There’s just enough time to test the oven before the first guest arrives.",
            "The last guest left a lace doily on the counter. It still smells faintly of vanilla.",List.of(
                new Stop("Test the kitchen","Make a treat","Try a recipe at a Sugar Oven, decorate a cake or blend a drink at the espresso machine. Your own flavors count.",
                    d->d.count("cooked")>0,Cookbook::open),
                new Stop("Ring the bell","Serve a visitor","Set up a café till. Put something you have on the menu before you invite a woodland guest.",
                    d->d.count("served")>0,Cafe::guide),
                new Stop("Pack a picnic","Have a bite outside","Place a picnic basket near a picnic blanket, bring a treat and sit down to eat. Bring a friend or keep the view to yourself.",
                    d->d.count("picnics")>0,Picnic::guide))),
        new Trip(3,"The sunroom","Wisteria","A single bud has opened on the sill. Keep its color on paper and its fragrance in a bottle.",
            "The flowers in the press kept their color. A violet thread winds around the bottle.",List.of(
                new Stop("At the window","Pick ripe flowers","Grow flowers in a Seasonal Window Box. Pick them with an empty hand after the third stage. Rain helps.",
                    d->d.count("harvests")>0,Garden::open),
                new Stop("Keep a petal","Add a pressed flower","Use a flower and paper at a Flower Press or study a pressed flower from a friend.",
                    d->d.count("flowers")>0,Garden::open),
                new Stop("A signature scent","Learn a perfume","Choose a seasonal flower and a second note. Blend them with a glass bottle at a perfume station, or try a friend's bottle.",
                    d->d.count("scents")>0,Perfumery::open))),
        new Trip(4,"Off the path","Meadow","Someone has been nibbling the edges of your field guide. Take a snack and see who comes out.",
            "One butterfly followed you all the way back to the gate. Then it went looking for daisies.",List.of(
                new Stop("Look closer","Sketch an insect","Check the field guide for times and places. Use an empty hand to sketch a visitor. You can also leave a little offering.",
                    d->d.count("insects")>0,FieldGuide::bugs),
                new Stop("Let go","Release an insect","Catch an insect using a Butterfly Net. Use the full net and choose an open space in the Overworld to let it fly.",
                    d->d.count("released")>0,FieldGuide::bugs),
                new Stop("A little snack","Feed a woodland friend","Look up a woodland friend's favorite food. Offer it to them by hand.",
                    d->d.count("fed")>0,FieldGuide::woods))),
        new Trip(5,"Lantern walk","Lanterns","The market opens at dusk. Marigold is late, so there’s time for a game before the stars appear.",
            "Marigold handed you a paper lantern for the walk back. It looks just like the smallest star.",List.of(
                new Stop("At the fair","Finish a festival game","All eight games are available year-round. Play alone or invite a friend to join. Use a hint if you get stuck.",
                    d->d.count("festival_games")>0,Almanac::year),
                new Stop("The traveling cart","Fill a request","Ring for Marigold on open ground. Bring her the things she needs for her stall.",
                    d->d.count("marigold")>0,Marigold::visit),
                new Stop("Look up","Trace a constellation","Wait for a clear night and look up outside. Visit the night sky page to trace the stars in that direction.",
                    d->Stargazing.count(d)>0,Stargazing::open))),
        new Trip(6,"After hours","Cinema","Tonight is opening night. The screen is ready, the front row is empty and the score is up to you.",
            "Long after the lights came on, someone in the front row was still humming your tune.",List.of(
                new Stop("Save a seat","Place a workshop piece","Choose any furniture design in Interiors and place it. A sofa, chair or the Cinema Console itself is a good start.",
                    d->d.count("built")>0,Catalogue::rooms),
                new Stop("Roll the credits","Finish a film","Use the Cinema Console. Pick a short film and stay near the screen through the credits to collect the score.",
                    d->d.count("premieres")>0,a->Catalogue.detail(a,Workshop.get("movie_projector"))),
                new Stop("Encore","Write a tune","Choose New tune and save a short melody. You can put it on paper and mail it to someone.",
                    d->d.count("songs")>0,a->MusicBox.library(a,null)))),
        new Trip(7,"Under glass","Sea glass","The old conservatory needs a window into another world. Start with a sketch and a bucket of water.",
            "The afternoon light danced across the floor. For a moment you could see the sea from here.",List.of(
                new Stop("A pencil sketch","Learn a blueprint","Place a piece from Interiors and sketch it at a design table with paper and an ink sac. You can also study a friend's blueprint.",
                    d->d.count("plans")>0,Blueprints::open),
                new Stop("A little lagoon","Fill an aquarium","Use a bucket with an aquatic friend on an empty aquarium. Use an empty hand to take the original bucket back.",
                    d->d.count("fish")>0,Lagoon::open),
                new Stop("Two views","Meet a second species","Try a different kind of aquatic friend. Keep two tanks or swap the first bucket out.",
                    d->d.count("fish")>=2,Lagoon::open)))
    );
    public static int frames(Diary diary){
        int mask=0;
        for(var trip:ALL)if(trip.collected(diary))mask|=1<<trip.id;
        return mask;
    }
    public static boolean claim(Diary diary,Trip trip) {
        if(!ALL.contains(trip) || trip.count(diary)!=trip.stops.size() || !diary.collect(trip.stamp()))return false;
        diary.remember("Finished "+trip.name+" and kept the "+trip.frame+" camera frame.");
        return true;
    }
    public static void open(Desk d) {
        int done=Integer.bitCount(frames(d.diary()));
        d.page("Day trips","trips/0",done+" / "+ALL.size()+" frames","Three little stops per outing. Go in any order and take your time. Earlier discoveries count.","Pick an outing");
        for(var trip:ALL){
            int n=trip.count(d.diary());
            d.row(trip.art(),trip.name,trip.collected(d.diary())?"★  "+trip.frame:n==3?"Open your souvenir":n+" / 3 stops",n*100/3,()->d.go(a->trip(a,trip)));
        }
        d.link("quests","Quests","Earn more Petals",Journal::quests);
    }
    static void trip(Desk d,Trip trip){
        var diary=d.diary();
        int n=trip.count(diary);
        boolean done=trip.collected(diary);
        d.page(trip.name,trip.art(),done?trip.frame:n+" / 3 stops",done?trip.ending:trip.intro,"Your day out");
        if(n==3 && !done)d.button("gift","Open souvenir",trip.frame+" camera frame",()->{
            if(claim(d.diary(),trip)){Comfort.sync(d.player());d.say(trip.frame+" frame unlocked");}
        });
        if(done)d.link("camera","Take a photo","Choose Frame after the shot",Journal::memories);
        for(var step:trip.stops){
            boolean complete=step.completed.test(diary);
            d.link(complete?"star":"note",step.name,complete?"Stamped":step.hint,a->{
                a.page(step.name,trip.art(),step.hint,step.details,"Try it out");
                a.link("flower","Take me there","Open the guide",step.page);
                if(!a.profile().kitClaimed)a.link("gift","Starter Basket","A gift for you",Journal::profile);
                a.button("home","Back to my trip","See all three stops",a::back);
            });
        }
        if(!done)d.note("camera",trip.frame,"A photo frame for three stamps");
    }
}
