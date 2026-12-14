package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.cafe.Cookbook;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;

public final class Almanac {
    private Almanac(){}
    public static void register(){Workshop.station("calendar",(d,site)->open(d));}
    public static void open(Desk d) {
        long day=Social.day(d.player());
        int current=(int)(day%32);
        Festival now=Festival.at(day);
        var game=FestivalGames.current(d.player());
        var diary=d.diary();
        int seals=0;
        for(var f:Festival.ALL)if(diary.discoveries.contains(f.stamp()))seals|=1<<f.ordinal();
        long time=d.server().overworld().getOverworldClockTime();
        String sky=SkyDates.lights(time)?"Aurora night":SkyDates.shower(time)?"Meteor shower":"Stargazing";
        d.page("Calendar","calendar","Day "+(current+1)+" / 32   ·   Year "+(day/32+1),
            "Today is "+now.title+". Play any festival, in any season.", "In this world");
        d.preview(current+"/"+seals+"/"+diary.social.birthday);
        if(game!=null) {
            if(game.table!=null)d.button("star","Open game board",game.board.game.game,()->{
                if(!FestivalTable.resume(d))d.say("This game has ended");
            });
            else {
                d.button("star","Back to the game",game.board.prompt(),d::close);
                d.button("note","Show a hint","Light the next square",()->{d.close();game.hint();});
            }
            d.link("lock","Leave the game","End this round",a->{
                if(FestivalGames.current(a.player())!=game){a.replace(Almanac::open);open(a);return;}
                boolean shared=game.people.size()>1;
                a.page("End this game?",game.board.game.icon(),game.board.game.game,
                    shared?"Ending this round clears the game for both players. You can invite each other again any time.":
                    "End now or keep your place. Games stay open for up to five idle minutes.","Your choice");
                a.button("star","Keep playing","Return to the game",()->{
                    if(!FestivalTable.resume(a))a.close();
                });
                a.button("lock","End game",shared?"End for both players":"Clear this board",()->{
                    if(FestivalGames.current(a.player())==game)FestivalGames.cancel(a.player());
                    a.back();
                });
            });
        }
        d.link(now.icon(),now.title,"Today  ·  "+now.game,a->party(a,now));
        d.link("date","All festivals",Integer.bitCount(seals)+" of 8 stamps",Almanac::year);
        d.link("star","Night sky",sky,Stargazing::open);
        d.link("bag","Marigold","A travelling shop",Marigold::visit);
        d.link("friends","Celebrations","Birthdays and anniversaries",Friends::celebrations);
        var event=CozyWorldEventManager.getActiveEvent();
        String label=event==null?"Next event in ":"Ends in ";
        d.link("flower","World events",label+CozyWorldEventManager.eventTime(),Almanac::event);
        d.button("note","Check the time","Refresh the calendar",()->{});
    }
    public static void event(Desk d) {
        var active=CozyWorldEventManager.getActiveEvent();
        String when=(active!=null?"Ends in ":"Starts in about ")+CozyWorldEventManager.eventTime();
        d.page(active==null?"World events":CozyWorldEventManager.getDisplayName(active),"star",when,
            "Step into the sparks for 15 Petals and a treat. Friends in the same light share the wish. Catch all four for the Wishkeeper title.", "Little bonuses");
        for(var type:CozyWorldEventManager.EventType.values()) {
            String bonus=switch(type) {
                case SAKURA_BREEZE->"Extra strawberries";
                case WISHING_STARFALL->"More shooting stars";
                case FIREFLY_FESTIVAL->"Fireflies in the air";
                case CAFE_RUSH->"Longer café buffs";
            };
            boolean caught=d.diary().discoveries.contains("beacon:"+type.ordinal());
            String label=CozyWorldEventManager.getDisplayName(type);
            d.note(caught?"star":"date",label+(caught?"  ★":""),bonus);
        }
        d.note("flower","Up next",CozyWorldEventManager.getDisplayName(CozyWorldEventManager.nextEvent()));
        d.note("coin","Beacons caught",""+d.diary().count("beacons"));
        d.link("settings","Settings","Manage event notices",Journal::settings);
        d.button("note","Refresh",when,()->{});
    }
    public static void year(Desk d) {
        long day=Social.day(d.player());
        d.page("Festivals","calendar",d.diary().count("festivals")+" / 8 stamps",
            "A new festival every four days. Play an old favorite here whenever you like.", "Four seasons");
        int seals=0;
        for(var f:Festival.ALL)if(d.diary().discoveries.contains(f.stamp()))seals|=1<<f.ordinal();
        d.preview(day%32+"/"+seals+"/"+d.diary().social.birthday);
        for(var f:Festival.ALL){
            boolean done=d.diary().discoveries.contains(f.stamp());
            boolean perfect=d.diary().discoveries.contains("perfect:"+f.ordinal());
            d.link(f.icon(),f.title,f.dates()+(perfect?"  ★":done?"  ·  Stamped":Festival.at(day)==f?"  ·  Today":""),a->party(a,f));
        }
    }
    public static void party(Desk d,Festival f) {
        boolean stamped=d.diary().discoveries.contains(f.stamp());
        long day=Social.day(d.player());
        boolean today=Festival.at(day)==f && day/32>=d.diary().lastFestivalCycle[f.ordinal()];
        var current=FestivalGames.current(d.player());
        d.page(f.title,f.art(),f.game,f.instructions,"Festival");
        if(current==null) {
            d.button("star","Play solo","Start on clear ground",()->{
                String err=FestivalGames.start(f,d.player(),null);
                if(err==null)d.close();else d.say(err);
            });
            d.link("friends","Play together","Invite someone nearby",a->guests(a,f));
            d.button("note","Play in journal","Use keys 1 to 6 or click",()->FestivalTable.start(d,f,false));
            d.link("friends","Invite to journal","Share a board from your seats",a->FestivalTable.guests(a,f));
        } else {
            d.link("date","Game in progress","Return, get a hint or leave",Almanac::open);
        }
        d.link("quests","How to play",f.dates(),a->tips(a,f));
        boolean bonus=today;
        d.link("coin",stamped?"Stamp earned":"Festival rewards",(!stamped?"12 Petals":"Keep replaying")+(bonus?"  ·  +6 this year":""),a->prizes(a,f));
        var r=f.recipe();
        d.link(icon(r.item()),r.name(),"See the recipe",a->Cookbook.special(a,r));
        d.button(stamped?"wardrobe":"lock",f.outfit,stamped?"Wear this outfit":"Win to add to wardrobe",stamped?()->{
            if(d.diary().discoveries.contains(f.stamp())) {
                Salon.wear(d.player(),Salon.seasonalLook(f.ordinal()));
                d.go(Salon::open);
            }
        }:null);
        d.link("date","All festivals","Try another game",Almanac::year);
    }
    private static void prizes(Desk d,Festival f) {
        d.page("Festival prizes",f.icon(),f.title,
            "Your first win unlocks a look, a recipe and 12 Petals. Earn 6 extra Petals once per year in season.", "Rewards");
        boolean done=d.diary().discoveries.contains(f.stamp());
        d.note(done?"star":"lock",f.outfit,done?"In your wardrobe":"Finish the game");
        d.note(icon(f.recipe().item()),f.recipe().name(),"Also earned with six different bakes");
        d.note(d.diary().discoveries.contains("perfect:"+f.ordinal())?"star":"lock","Gold star","Finish without a mistake or hint");
    }
    private static void tips(Desk d,Festival f) {
        d.page(f.game,f.art(),"On the ground",f.instructions,"Playing together");
        d.note("note","Play in journal","No floor needed. Use keys 1 to 6");
        d.note("house","Find a little space","Flat 5 × 4 area, or at least 3 × 2");
        d.note("flower","Use a tile","Face a symbol and right-click");
        d.note("star","Stuck?","Sneak and use a tile to see a clue");
        d.note("friends","Share a game","Both players can tap the tiles");
        d.note("date","Take a break","Open Calendar for hints or to leave");
        d.note("note","Cleanup","Ends after five idle minutes or leaving");
    }
    private static void guests(Desk d,Festival f) {
        d.page("For two",f.art(),f.title,"This starts when they accept. Stay within six blocks on clear ground.","Invite to play");
        boolean empty=true;
        for(var person:d.player().level().players())if(Social.near(d.player(),person,6)&&Social.invitable(d.player(),person)) {
            UUID id=person.getUUID();
            d.button("friends",person.getPlainTextName(),f.game,()->{
                var other=d.server().getPlayerList().getPlayer(id);
                if(!Social.near(d.player(),other,6)){d.say("Move closer to each other");return;}
                String result=Invitations.send(d.player(),other,f.title,"Play "+f.game+" nearby? Both can tap the six tiles. Leave at any time.",(a,b)->FestivalGames.start(f,a,b));
                if(result==null) {d.close();Social.notify(d.player(),"Invitation sent  ·  Meet on open ground");}
                else d.say(result);
            });
            empty=false;
        }
        if(empty)d.note("flower","No guests nearby","Meet on open ground");
        d.button("note","Refresh","Check again",()->{});
    }
}
