package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.entity.PetJournal;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class JourneyChecks {
    @GameTest public void changeOfPlans(GameTestHelper h){
        var p=Players.survival(h);
        var profile=CozyProfileManager.get(p);
        var corner=profile.quests.get(0);
        var hug=profile.quests.get(1);
        var festival=profile.quests.get(2);
        CozyQuestManager.recordProgress(p,"decor",1);
        CozyQuestManager.recordProgress(p,"cuddle",1);
        int start=profile.petals;
        h.assertTrue(CozyQuestManager.alternatives(profile,hug).isEmpty(),"Keep finished quests");
        h.assertFalse(CozyQuestManager.swapQuest(p,corner,0,"berry_picker"),"A stale preview cannot discard progress");
        profile.giftDay=java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay();
        profile.giftQuestCredits=1;
        var alternatives=CozyQuestManager.alternatives(profile,festival);
        h.assertTrue(alternatives.size()>=6 && alternatives.stream().map(q->q.type()).distinct().count()==alternatives.size(),"Distinct activities");
        h.assertTrue(alternatives.stream().noneMatch(q->Set.of("decor","cuddle","festival","gift").contains(q.type())),"Current activities and spent daily credits excluded");
        h.assertFalse(CozyQuestManager.swapQuest(p,festival,0,"sweetest_bestie"),"Daily limit checked at swap time");
        h.assertTrue(CozyQuestManager.swapQuest(p,festival,0,"berry_picker"),"One free exchange");
        h.assertTrue(profile.quests.get(0)==corner && corner.progress==1 && profile.quests.get(1)==hug && hug.completed
            && profile.quests.get(2).id.equals("berry_picker") && profile.quests.get(2).progress==0 && profile.petals==start,"Other progress stays put");
        h.assertFalse(CozyQuestManager.swapQuest(p,corner,1,"tea_kitchen"),"No second swap");
        h.assertTrue(Spread.JSON.fromJson(Spread.JSON.toJson(profile),CozyProfile.class).usedQuestSwap,"Saved swap");
        CozyQuestManager.recordProgress(p,"harvest",4);
        CozyQuestManager.recordProgress(p,"decor",1);
        h.assertTrue(profile.questsCompleted==3 && !profile.usedQuestSwap,"New set earns another choice");
        h.assertFalse(CozyQuestManager.swapQuest(p,festival,0,"berry_picker"),"No stale choice on the next set");
        h.succeed();
    }
    @GameTest public void longNames(GameTestHelper h) {
        var view=new Spread();
        String value="\"🌷\\\n".repeat(72);
        String cut=Desk.fit(value,38);
        h.assertTrue(cut.length()<=38 && cut.endsWith("…")
                && !Character.isHighSurrogate(cut.charAt(cut.length()-2)),"Clip at complete characters");
        for(int i=0;i<120;i++)view.entries.add(new Spread.Entry("item:pastelpetal:bear_backpack",
            Desk.fit(value,128),Desk.fit(value,256),-1,true));
        String encoded=Desk.encode(view);
        h.assertTrue(encoded.length()<=32000 && Spread.JSON.fromJson(encoded,Spread.class).entries.size()==120,"All actions intact");
        h.succeed();
    }
    @GameTest public void souvenirs(GameTestHelper h) {
        var p=Players.survival(h);
        var diary=CozyProfileManager.get(p).diary;
        h.assertTrue(DayTrips.frames(diary)==0 && DayTrips.ALL.size()==8,"An empty souvenir album");
        for(var trip:DayTrips.ALL)h.assertFalse(DayTrips.claim(diary,trip),"Stamps before frames");
        diary.pets.put(UUID.randomUUID().toString(),new PetJournal.Card());
        for(String key:List.of("fashion:first","pet:cuddled","pet:styled","star:0"))diary.collect(key);
        for(String key:List.of("decorations","toys","cooked","served","picnics","harvests","flowers","scents",
            "insects","released","fed","festival_games","marigold","built","premieres","songs","plans","fish"))diary.increment(key);
        h.assertTrue(DayTrips.ALL.getFirst().count(diary)==2 && DayTrips.ALL.getLast().count(diary)==2,"Partial trips");
        diary.increment("decorations");diary.increment("fish");
        var unique=new HashSet<String>();
        for(var trip:DayTrips.ALL){
            h.assertTrue(unique.add(trip.frame()) && DayTrips.claim(diary,trip),"A souvenir for "+trip.name());
            h.assertFalse(DayTrips.claim(diary,trip),"Only once");
        }
        var prefs=new Comfort.Preferences(1<<(2*Comfort.Option.values().length),(DayTrips.frames(diary)<<8)+64+16+3,3L);
        h.assertTrue(prefs.theme()==3 && !prefs.contrast() && prefs.silent() && !prefs.simple() && prefs.guideStars(),"Other settings unchanged");
        for(int i=-1;i<=8;i++)h.assertTrue(prefs.souvenir(i)==(i>=0 && i<8),"Frame bit "+i);
        h.succeed();
    }
    @GameTest public void firstAfternoon(GameTestHelper h){
        var p=Players.survival(h);
        var profile=CozyProfileManager.get(p);
        int start=profile.petals;
        h.assertTrue(profile.quests.stream().map(q->q.type).toList().equals(List.of("decor","cuddle","festival")),"Starter quests");
        CozyQuestManager.recordProgress(p,"decor",1);
        CozyQuestManager.recordProgress(p,"cuddle",1);
        CozyQuestManager.recordProgress(p,"cuddle",1);
        CozyQuestManager.recordProgress(p,"festival",1);
        CozyQuestManager.recordProgress(p,"decor",1);
        h.assertTrue(profile.petals==start+45 && profile.questsCompleted==3 && profile.unlockedTitles.contains("boba_queen"),"Exactly three completions");
        h.assertTrue(profile.quests.stream().map(q->q.type).distinct().count()==3 && profile.quests.stream().noneMatch(q->q.completed),"Fresh board");
        var q=profile.quests.stream().filter(v->v.type.equals("gift")).findFirst().orElse(profile.quests.getFirst());
        q.id="sweetest_bestie";q.type="gift";q.description="old description";q.target=2;q.progress=0;
        CozyQuestManager.ensureQuests(p);
        h.assertTrue(q.description.contains("woodland") && q.description.contains("UTC"),"Older quest gets solo instructions");
        CozyQuestManager.sharing(p);CozyQuestManager.sharing(p);
        h.assertTrue(q.completed && profile.giftQuestCredits==2,"Two credits for kindness");
        q.completed=false;q.progress=0;
        CozyQuestManager.sharing(p);
        h.assertTrue(q.progress==0,"All sharing paths share one limit");
        profile.giftDay--;
        CozyQuestManager.sharing(p);
        h.assertTrue(q.progress==1 && profile.giftQuestCredits==1,"Next day resets the credit");
        h.succeed();
    }
}
