package studio;

import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.client.petalborn.GuideChecks;
import ca.defnotean.pastelpetal.fashion.Look;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Journal;
import ca.defnotean.pastelpetal.petalborn.Origin;
import ca.defnotean.pastelpetal.petalborn.Petalborn;
import ca.defnotean.pastelpetal.petalborn.Spirit;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static studio.VisualChecks.*;

/** Same player, same running client, two independent profiles. The first visit ends mid-transformation. */
final class HomecomingChecks {
    private final ClientGameTestContext ctx;
    private UUID who;
    private static final String LOOK = Look.SETS.get(4).encode();
    private HomecomingChecks(ClientGameTestContext context){ctx=context;}
    static void run(ClientGameTestContext ctx){new HomecomingChecks(ctx).visit();}
    private static void check(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
    private void arrive(TestSingleplayerContext game,boolean fresh){
        game.getConnection().waitForChunksDownload();
        ctx.waitTicks(30);
        var id=ctx.computeOnClient(mc->mc.player.getUUID());
        if(who==null)who=id;
        check(who.equals(id),"Test did not return as the same player");
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            check(p.getUUID().equals(who),"Server identity differs from client");
            if(fresh){
                check(!CozyProfileManager.get(p).kitClaimed && Salon.worn(p).isEmpty(),"Welcome basket or outfit crossed worlds");
                var c=Petalborn.book(p);
                check(c.current()==null && c.paths.isEmpty() && c.guidance==0,"A new world inherited a story");
            }
        });
        if(fresh)check(ctx.computeOnClient(mc->Spirit.of(mc.player)==0 && Salon.worn(mc.player).isEmpty()
            && GuideChecks.off()),"A previous world left a guide, outfit or animation on the client");
    }
    private void journal(String... labels){
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);
        ctx.waitTicks(7);
        for(var label:labels)choose(ctx,label);
    }
    private void awaken(Origin origin,String light){
        for(var label:new String[]{"Petalborn","Choose an origin",origin.title,"Begin ritual",light,"Awaken as "+origin.title})
            choose(ctx,label);
        ctx.waitFor(mc->Spirit.origin(Spirit.of(mc.player))==origin,80);
        choose(ctx,"Step through");
    }
    private void close(){
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitFor(mc->mc.gui.screen()==null,80);
        ctx.waitTicks(6);
    }
    private void transform(){
        ctx.waitFor(mc->mc.player.onGround(),80);
        ctx.getInput().pressKey(InputConstants.KEY_V);
        ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.FOX),80);
    }
    private void story(TestSingleplayerContext game,boolean fox){
        ctx.waitFor(mc->GuideChecks.showing(KITSUNE,2,2) && LOOK.equals(Salon.worn(mc.player))
            && Spirit.origin(Spirit.of(mc.player))==KITSUNE && Spirit.stage(Spirit.of(mc.player))==2,100);
        check(ctx.computeOnClient(mc->Spirit.has(Spirit.of(mc.player),Spirit.FOX)==fox),"Unexpected fox after world change");
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            var c=Petalborn.book(p);
            check(CozyProfileManager.get(p).kitClaimed && LOOK.equals(Salon.worn(p)),"Welcome basket or outfit lost");
            check(c.current()==KITSUNE && c.path(CLOUD)==null && c.paths.size()==1,"Two worlds shared a journey");
            check(c.path().leaves==1 && c.path().twilight && c.guidance==2 && c.path().bookmark==2,"Lost or changed a story detail");
            check(Spirit.has(Spirit.of(p),Spirit.FOX)==fox,"Temporary form persisted on server");
        });
    }
    private void visit(){
        var save=CottageTour.freshSave(ctx);
        try(var cottage=save.open()){
            arrive(cottage,true);
            journal("Wardrobe","Collections",Journal.THEMES[4],"Index","Profile","Starter Basket","Claim my basket","Index");
            awaken(KITSUNE,"Twilight");
            choose(ctx,"My story");choose(ctx,"Over the hedge");choose(ctx,"Pin this chapter");
            ctx.waitFor(mc->GuideChecks.showing(KITSUNE,2,2),60);
            close();
            transform();
            story(cottage,true);
            ctx.takeScreenshot("homefirst");
        }
        try(var other=ctx.worldBuilder().create()){
            arrive(other,true);
            journal();
            awaken(CLOUD,"Sunrise");
            close();
            check(ctx.computeOnClient(mc->GuideChecks.off() && Spirit.stage(Spirit.of(mc.player))==1),
                "The Kitsune guide followed us to a new world");
            other.getServer().runOnServer(s->{
                var c=Petalborn.book(other.getConnection().getServerPlayer());
                check(c.current()==CLOUD && !c.path().twilight && c.paths.size()==1,"Expected an independent Cloudkin");
            });
            ctx.takeScreenshot("homeaway");
        }
        try(var cottage=save.open()){
            arrive(cottage,false);
            story(cottage,false);
            ctx.takeScreenshot("homeagain");
            journal("Petalborn","My story","Over the hedge");
            check(has(ctx,"Unpin chapter"),"Bookmark missing from reopened journal");
            ctx.takeScreenshot("homestory");
            close();
            transform();
            story(cottage,true);
        }
        System.out.println("Returned to an independent Kitsune story after visiting a second world as Cloudkin");
    }
}
