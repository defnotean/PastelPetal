package studio;

import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.petalborn.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.function.Consumer;
import static studio.VisualChecks.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;

final class OriginScenes {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    OriginScenes(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private static void need(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private void server(Consumer<ServerPlayer> task){
        game.getServer().runOnServer(s->task.accept(game.getConnection().getServerPlayer()));
    }
    private void close(){
        ctx.runOnClient(mc->{if(mc.gui.screen()!=null)mc.gui.screen().onClose();});
        ctx.waitFor(mc->mc.gui.screen()==null,80);ctx.waitTicks(5);
    }
    private void button(String text){choose(ctx,text);}
    private void shot(String name){ctx.takeScreenshot(name);}
    private void gift(){
        ctx.getInput().pressKey(InputConstants.KEY_V);
        ctx.waitTicks(6);
    }
    private void waitLook(Origin o,int n){
        ctx.waitFor(mc->{
            long bits=Spirit.of(mc.player);
            return Spirit.origin(bits)==o && Spirit.stage(bits)==n;
        },90);
        server(p->need(Petalborn.current(p)==o,"Client and server disagree about origin"));
    }
    private void journal(){
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(8);
        button("Petalborn");
    }
    void run(String name){
        switch(name){
            case "origins" -> ritual();
            case "originforms" -> forms();
            case "originanimals" -> animals();
            case "originfitting" -> fitting();
            default -> new OriginTrips(ctx,game).run(name);
        }
    }
    private void fitting(){
        waitLook(null,0);
        button("Petalborn");button("Choose an origin");button(KITSUNE.title);button("Try in mirror");
        shot("fittingfox");button("Fox form");button("Mirror");shot("trialfox");button("Done");
        waitLook(null,0);
        server(p->need(Petalborn.book(p).paths.isEmpty(),"Trying on a form must not start the story"));
        close();
        pose(FAIRY,4,true);
        long before=ctx.computeOnClient(mc->Spirit.of(mc.player));
        journal();button("Change origin");button(CELESTIAL.title);button("Try in mirror");
        button("Twilight");button("Special form");shot("fittingstar");
        button("Mirror");shot("trialgalaxy");button("Turn");shot("trialgalaxyback");button("Done");close();
        waitLook(FAIRY,4);
        need(ctx.computeOnClient(mc->Spirit.of(mc.player)==before),"Try-on must not alter client attachments");
        server(p->need(Petalborn.book(p).path(KITSUNE)==null && Petalborn.book(p).path(CELESTIAL)==null && Spirit.of(p)==before,
            "No trial data saved or shared"));
        mirror();shot("aftertrial");close();
    }

    private void ritual(){
        waitLook(null,0);
        button("Petalborn");shot("pool");
        button("Hidden paths");shot("hiddenpaths");
        button("On quiet wings");shot("hiddenwings");
        ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(4);
        shot("tinyclues");
        ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
        ctx.waitTicks(5);button("< Back");
        button("Under the river");shot("hiddenriver");button("< Back");
        button("Northern lights");shot("hiddenlights");button("Check again");
        close();gift();ctx.waitForScreen(JournalScreen.class);
        button("Choose an origin");shot("reflections");
        button(FAIRY.title);shot("blossompreview");
        button("Begin ritual");shot("choosecolor");
        button("Twilight");shot("oath");
        button("Not yet");waitLook(null,0);
        button("Sunrise");button("Awaken as "+FAIRY.title);
        waitLook(FAIRY,1);ctx.waitTicks(23);shot("awakening");
        button("Step through");shot("firstleaf");
        button("My gifts");shot("gifts");
        button("Garden colors");button("Poppy");
        close();journal();button("My story");shot("fairystory");
        button("Lift the seed");shot("chapterhint");
        close();journal();button("My traits");shot("traitstudio");
        button("Wings");button("Butterfly");shot("butterflywings");
        ctx.waitFor(mc->Traits.Slot.WINGS.index(Spirit.traits(Spirit.of(mc.player)))==3,80);
        button("Mirror");shot("fairymirror");button("Turn");shot("fairyback");button("Done");
        close();journal();button("Origin settings");button("Optional weakness");
        ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.WEAK),60);
        close();journal();button("Change origin");button(HUMAN.title);
        button("Begin ritual");button("Twilight");button("Awaken as "+HUMAN.title);
        waitLook(HUMAN,1);
        button("Step through");button("Change origin");button(FAIRY.title);button("Return to this path");
        button("Awaken as "+FAIRY.title);
        waitLook(FAIRY,1);
        server(p->{
            var path=Petalborn.book(p).path();
            need(path.weakness && Traits.Slot.WINGS.index(path.traits)==3,"Returning lost saved appearance");
        });
        button("Step through");button("Origin settings");button("Rest my gifts");button("Rest now");
        waitLook(null,0);shot("restinggifts");
        close();
    }

    private void pose(Origin o,int stage,boolean active){
        server(p->AtPool.wear(p,o,stage,active));
        waitLook(o,stage);ctx.waitTicks(3);
    }
    private void mirror(){
        server(AtPool::traits);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);button("Mirror");
    }
    private void forms(){
        close();
        pose(FAIRY,5,true);
        mirror();
        for(var o:ALL){
            pose(o,5,true);
            need(ctx.computeOnClient(mc->Spirit.has(Spirit.of(mc.player),Spirit.FORM)),"Missing form "+o);
            shot("radiant"+o.id);
            if(o==FAIRY || o==SIREN || o==STAG || o==KITSUNE || o==CRYSTAL){
                click(ctx,"Turn");shot("reverse"+o.id);click(ctx,"Turn");
            }
        }
        for(int i=0;i<16;i++){
            int n=i;server(p->AtPool.dress(p,n));
            ctx.waitFor(mc->Traits.Slot.COLOR.index(Spirit.traits(Spirit.of(mc.player)))==n,60);
            ctx.waitTicks(3);shot("traitcombo"+i);
        }
        close();mirror();click(ctx,"Done");button("Special form");ctx.waitTicks(6);
        ctx.waitFor(mc->!Spirit.has(Spirit.of(mc.player),Spirit.FORM),60);
        button("Hide all traits");ctx.waitFor(mc->(Spirit.traits(Spirit.of(mc.player))&32767)==0,60);
        shot("hiddenall");
        button("Restore traits");
        ctx.waitFor(mc->Spirit.traits(Spirit.of(mc.player))==Traits.preset(STAG,false),60);
        close();
    }
    private void animals(){
        close();
        ctx.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        pose(KITSUNE,1,false);gift();
        ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.FOX),90);
        ctx.waitTicks(13);shot("foxfire");
        mirror();shot("foxmirror");button("Turn");shot("foxtails");close();
        gift();ctx.waitFor(mc->!Spirit.has(Spirit.of(mc.player),Spirit.FOX),90);shot("twopaws");
        pose(FELINE,1,false);gift();
        ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.CURL),90);
        ctx.waitTicks(65);waitLook(FELINE,2);shot("catnap");
        mirror();shot("catmirror");close();
        ctx.getInput().holdKey(o->o.keyJump);
        try{ctx.waitTicks(5);}finally{ctx.getInput().releaseKey(o->o.keyJump);}
        ctx.waitTicks(15);
        ctx.waitFor(mc->!Spirit.has(Spirit.of(mc.player),Spirit.CURL),90);
        pose(null,0,false);shot("humanagain");
        ctx.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
    }
}
