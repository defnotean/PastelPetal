package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Spread;
import ca.defnotean.pastelpetal.social.Invitations;
import ca.defnotean.pastelpetal.social.Social;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;

/** A journal presentation of a normal festival round, for small rooms and keyboard play. */
public final class FestivalTable {
    private record Reader(Desk desk,int page){}
    private record Prize(int petals,boolean first){}
    private final Map<ServerPlayer,Reader> open=new HashMap<>();
    private final Map<ServerPlayer,Prize> winnings=new HashMap<>();
    private final FestivalGames.Round round;
    private String tip="";
    private int until;

    FestivalTable(FestivalGames.Round round){this.round=round;}

    void message(String line,int duration){
        tip=line;
        until=round.board.age()+duration;
    }
    void feedback(ServerPlayer p,int index,Board.Result result){
        if(result==Board.Result.MISS){
            message(switch(round.board.game){
                case BLOSSOM -> "Remember those flowers";
                case BERRY -> "Choose red or gold";
                case LIGHTS -> "Watch the lights again";
                case WINTER -> "Restart this drink";
                case LANTERNS -> "Try the next number";
                case HEARTS -> "Match the stamp";
                default -> "Give it another try";
            },28);
        }else message(round.people.size()==2?p.getPlainTextName()+" chose "+(index+1):"",26);
    }
    void prize(ServerPlayer p,int amount,boolean first){winnings.put(p,new Prize(amount,first));}
    Spread.Table visible(ServerPlayer p){
        var board=round.board;
        var tiles=new ArrayList<Integer>(6);
        for(int i=0;i<6;i++)tiles.add(board.tile(i).pack());
        var other=round.people.stream().filter(who->who!=p).findFirst().orElse(null);
        var prize=winnings.get(p);
        int state=round.closed?(board.won()?1:2):0;
        return new Spread.Table(board.game.ordinal(),tiles,board.prompt(),board.age()<until?tip:"",
            other==null?"":other.getPlainTextName(),state,prize==null?0:prize.petals(),
            prize!=null && prize.first(),state==1 && board.mistakes()==0 && board.hints()==0);
    }
    void sync(){
        open.entrySet().removeIf(e->!e.getValue().desk.updateTable(e.getValue().page,visible(e.getKey())));
    }
    void finish(){
        sync();
        open.clear();
    }

    private void page(Desk d){
        var p=d.player();
        if(!round.people.contains(p)){Almanac.open(d);return;}
        var game=round.board.game;
        d.page(game.game,game.art(),game.title,game.instructions,"Festival table");
        int id=d.table(visible(p));
        if(!round.closed)open.put(p,new Reader(d,id));
        // Keep the action indices fixed even for a round that just ended on the partner's turn.
        for(int i=0;i<6;i++){
            int slot=i;
            d.button("note","Tile "+(slot+1),"Play",()->round.onPaper(p,slot));
        }
        d.button("star","Hint","Highlight a tile",()->round.onPaper(p,6));
        d.button("date","Calendar","Come back through the calendar",()->d.replace(Almanac::open));
        d.button("lock","End game","End for all players",()->{
            if(FestivalGames.current(p)==round)FestivalGames.cancel(p);
            d.replace(Almanac::open);
        });
        d.button("star","Play solo again","Play by yourself",()->{
            if(round.closed)start(d,game,true);
        });
        d.button("date","All festivals","Choose a game",()->d.replace(Almanac::year));
        d.button("flower","Rewards","See the festival outfit and recipe",()->d.replace(b->Almanac.party(b,game)));
    }
    static void start(Desk d,Festival festival,boolean replace){
        String failure=FestivalGames.start(festival,d.player(),null,true);
        if(failure!=null){d.say(failure);return;}
        var table=FestivalGames.current(d.player()).table;
        if(replace)d.replace(table::page);
        else d.go(table::page);
    }
    public static boolean resume(Desk d){
        var game=FestivalGames.current(d.player());
        if(game==null || game.table==null)return false;
        d.replace(game.table::page);
        return true;
    }
    static void guests(Desk d,Festival game){
        d.page("Play in journals",game.art(),game.game,"Invite someone within six blocks. Share a board from your seats. Both of you can play any tile.","At the table");
        boolean empty=true;
        for(var person:d.player().level().players())if(Social.near(d.player(),person,6) && Social.invitable(d.player(),person)){
            var id=person.getUUID();
            String name=person.getPlainTextName();
            d.button("friends",name,"Invite to the journal",()->{
                var other=d.server().getPlayerList().getPlayer(id);
                if(!Social.near(d.player(),other,6)){d.say("Meet within six blocks");return;}
                Desk.Page waiting=a->{
                    a.page(game.game,game.icon(),"Waiting for "+name,"When they accept, this page becomes the board. If you close it, return through Calendar.","At the table");
                    a.link("friends","Invitations","Check or cancel your offer",Invitations::list);
                    a.link("date","Calendar","Return to a game",Almanac::open);
                };
                String result=Invitations.send(d.player(),other,game.title,"Play "+game.game+" in your journals? Share the six tiles until either of you leaves.",(a,b)->{
                    String error=FestivalGames.start(game,a,b,true);
                    if(error==null)d.answer(waiting,FestivalGames.current(a).table::page);
                    return error;
                });
                if(result==null)d.go(Invitations.watch(d,waiting,a->Almanac.party(a,game)));else d.say(result);
            });
            empty=false;
        }
        if(empty)d.note("flower","No guests nearby","Meet within six blocks");
        d.button("note","Refresh","Find nearby players",()->{});
    }
}
