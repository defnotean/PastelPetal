package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Diary;
import ca.defnotean.pastelpetal.studio.MusicBox;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import java.util.List;

/** The guest book uses existing visit totals, so returning worlds keep their place in each story. */
public final class Guestbook {
    private Guestbook() {}

    record Reply(String answer,String middle,String ending,String tune,String notes) {}
    record Story(String subject,String question,Reply left,Reply right) {
        Reply reply(int choice){return choice==1?left:choice==2?right:null;}
    }
    static final List<Story> STORIES=List.of(
        new Story("The long way home","I leave the meadow before dawn. My little brother wants to follow me here. How will he find the way?",
            new Reply("Hang little bells",
                "I tied a bell to each gate. This morning I heard them ringing all at once. He’s brought his whole class!",
                "The bells ring in order now. He plays the way home for me when it gets dark. Here, try the gate song.",
                "Seven Gates","C-EGAG-E"+"D-FABA-F"+"E-GcBAG-"+"E-DC-C--"),
            new Reply("Plant a trail",
                "He put little arrows on the seed packets. I asked which way. He said, ‘Whichever way the flowers look.’",
                "At sunrise the flowers point here. At sunset they face home. He’s rather pleased with himself.",
                "Turn to the Sun","G-E-D-CE"+"F-A-G-E-"+"CDE-GA-c"+"B-G-E-C-")),
        new Story("The last page","Someone keeps returning my library books with new endings tucked inside. Should I leave them a note?",
            new Reply("Write the first line",
                "I wrote, ‘On Tuesday the sea went missing.’ This morning I found a tiny blue envelope on page nine.",
                "The sea was hiding in a teacup. We’ve written twelve chapters. You’re in the dedication.",
                "Tuesday at Sea","A-E-AGFE"+"D-F-EDC-"+"A-E-ABcB"+"A-G-E-A-"),
            new Reply("Leave a blank book",
                "The first page came back with a drawing of my shop. In the window, a very small bear is reading.",
                "I put a chair in the window. The bear came in today. We read each other’s endings until closing time.",
                "Window Seat","C--EG-E-"+"D--FA-F-"+"E--Gc-B-"+"A-G-EDC-")),
        new Story("The usual table","A sunbeam slides across the café floor every afternoon. I’m trying to catch it. Any ideas?",
            new Reply("Set out a mirror",
                "I tilted the mirror. The sunbeam landed on Maple’s book. Apparently that’s where the sea was hiding.",
                "The light reaches all the way to the bookshop. We flash it twice when there’s a good seat free.",
                "Two Flashes","EE--GG--"+"ccBAG-E-"+"FF--AA--"+"G-EDC---"),
            new Reply("Follow it outside",
                "I followed it into the garden and fell asleep on the warm bricks. A butterfly took my seat.",
                "The butterfly comes back at four. We get half a sunbeam each. You can have my seat by the window.",
                "Four in the Garden","C-DEC-EG"+"A--G-E--"+"C-EFG-AB"+"c--G-C--")),
        new Story("A spare wish","I found a four-leaf clover on the walk over. Everyone says you get one wish. I’d like to share mine.",
            new Reply("Make a bookmark",
                "Maple pressed it into a bookmark. There’s just enough room on the back for a wish in tiny writing.",
                "I checked the book today. There are wishes in six different hands. The last one says, ‘More pages.’",
                "Tiny Writing","E-GFEDA-"+"G-E-C---"+"C-DFAGE-"+"D-C-DE--"),
            new Reply("Grow a patch",
                "I dug a bed beside the door. Someone’s stuck up a sign that says ‘Wishes, help yourself.’",
                "Nothing but three-leaf clovers so far. Pip brings a brush and paints an extra leaf on every single one.",
                "Leaf by Leaf","FG-A-GF-"+"EG-F-ED-"+"FA-c-AG-"+"FE-DC-F-")),
        new Story("The rain band","My band has three frogs and one empty biscuit tin. It sounds lovely in the rain. Where should we play?",
            new Reply("Under the eaves",
                "Every drop off the roof lands right on the beat. We’ve had to move the tin twice to keep up.",
                "It stopped raining halfway through our encore. The people upstairs finished it with watering cans.",
                "Tin Roof Trio","D-D-FG-A"+"D-D-FG-A"+"F-E-DC-D"+"A-G-F-D-"),
            new Reply("On the pond",
                "We borrowed a lily pad. The first rehearsal ended with all three of us swimming after the biscuit tin.",
                "Juniper made us a little stage that floats. We play a waltz and the whole pond spins.",
                "Lily Pad Waltz","G-CECE"+"A-CFCF"+"B-DGDG"+"c-BAG-"+"E-DC--")),
        new Story("Last train","I look after a station in the pines. The last train is always empty. I wonder who it’s waiting for.",
            new Reply("Ride to the end",
                "The conductor gave me a paper ticket with a little moon punched out of it. Next stop, the orchard.",
                "The platform was full of moths. They ride back in the lamps, all the way to the pines.",
                "The Moth Express","C-G-C-G-"+"D-A-D-A-"+"E-G-ABc-"+"G-EDC---"),
            new Reply("Leave a light on",
                "I lit the waiting room last night. There were six little shadows outside, all carrying instruments.",
                "The rain band brought friends. Now we play the last train out and wave until the very last light goes.",
                "Last Light","c-BA-G--"+"A-GE-D--"+"C-D-E-G-"+"F-EDC---"))
    );

    static int visits(Diary diary,int guest){return diary.count("visitor:"+guest);}
    private static String name(int i){return Visitor.NAMES.get(i);}
    private static String portrait(int i){return "guests/"+i;}
    private static String key(int i){return "reply:"+i;}
    private static Reply reply(Diary diary,int i) {return STORIES.get(i).reply(diary.count(key(i)));}
    static boolean answer(Diary diary,int i,int choice) {
        if(i<0 || i>=STORIES.size() || visits(diary,i)<1 || STORIES.get(i).reply(choice)==null)return false;
        diary.counts.put(key(i),choice);
        ca.defnotean.pastelpetal.gameplay.CozyProfileManager.markDirty();
        return true;
    }
    public static MusicBox.Song tune(Diary diary,int i) {
        if(i<0 || i>=STORIES.size() || visits(diary,i)<3)return null;
        Reply r=reply(diary,i);
        return r==null?null:new MusicBox.Song(r.tune(),r.notes(),name(i));
    }
    static String greeting(Diary diary,int i,String first){
        int n=visits(diary,i);
        if(n<1)return first;
        Reply r=reply(diary,i);
        if(r==null)return "I left a question for you in the guest book. Have a look when you get a moment.";
        if(n==1)return "I tried your idea! I’ll leave you a note with my order.";
        if(n==2)return "I brought a song for your music box. I’ll put the notes in the guest book.";
        return switch(n%3){
            case 0 -> "I was humming “"+r.tune()+"” all the way here.";
            case 1 -> "I think I’ll stay a little longer today. I like the sound the cups make.";
            default -> first;
        };
    }

    public static int finished(Diary diary) {
        int n=0;
        for(int i=0;i<STORIES.size();i++)if(tune(diary,i)!=null)n++;
        return n;
    }
    public static void open(Desk d){open(d,null);}
    public static void open(Desk d,Site playerBox) {
        var diary=d.diary();
        d.page("Regulars","coffee",finished(diary)+" of 6 stories",
            "Serve each guest three times. Your reply changes their story and the song they leave you.","Guest book");
        for(int i=0;i<STORIES.size();i++){
            int guest=i;
            int n=visits(diary,i);
            if(n==0)d.note("lock","Unknown visitor","Ring the bell at your till");
            else {
                int stage=reply(diary,i)==null?1:Math.min(n,3);
                String tip=reply(diary,i)==null?"Waiting for your reply":n>=3?"★  "+reply(diary,i).tune():n+" of 3 visits";
                d.row(portrait(i),name(i),tip,stage*100/3,()->d.go(a->chapter(a,guest,stage,playerBox)));
            }
        }
        d.link("house","Run a café","Find a till",Cafe::guide);
        d.link("coffee","The usuals","Favorite drinks and notes",TastingBook::regularsPage);
    }

    private static void chapter(Desk d,int i,int requested,Site playerBox) {
        var diary=d.diary();
        int visits=visits(diary,i);
        var story=STORIES.get(i);
        var reply=reply(diary,i);
        int stage=reply==null?1:Math.min(requested,Math.min(3,visits));
        String note=stage==1?story.question():stage==2?reply.middle():reply.ending();
        d.page(name(i),portrait(i),story.subject(),note,"Note "+stage+" of 3");
        if(stage==1){
            for(int choice=1;choice<=2;choice++) {
                int selected=choice;
                var answer=story.reply(choice);
                d.button(answer==reply?"star":"note",answer.answer(),answer==reply?"Your reply":"Choose this reply",()->{
                    if(!answer(diary,i,selected)){d.say("Meet this guest first");return;}
                    if(visits>=2)d.replace(b->chapter(b,i,2,playerBox));
                    else d.say("Reply saved for "+name(i));
                });
            }
            d.note("flower","You can change it","Both endings stay available");
        }
        if(stage==3) {
            var song=tune(diary,i);
            d.link("note",song.title(),"Play, copy or edit the tune",a->MusicBox.guestTune(a,
                playerBox!=null?playerBox:Cookbook.near(a.player(),"music"),i));
        }
        if(stage>1)d.button("profile","Your reply",reply.answer(),()->d.replace(b->chapter(b,i,1,playerBox)));
        if(stage==3)d.button("note","Earlier note","Read the second visit",()->d.replace(b->chapter(b,i,2,playerBox)));
        if(stage<3 && reply!=null){
            if(visits>stage)d.button("gift","Next note","Read on",()->d.replace(b->chapter(b,i,stage+1,playerBox)));
            else d.note("coffee","More next time","Serve "+name(i)+" again");
        }
        d.note("star","Visits",visits+" orders served");
    }
}
