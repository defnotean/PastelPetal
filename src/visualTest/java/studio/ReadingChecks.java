package studio;

import ca.defnotean.pastelpetal.journal.Desk;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.EditBox;
import static studio.VisualChecks.*;

final class ReadingChecks {
    private static final String DRAFT="Keep this unfinished reply";
    private static final String BODY="""
        The kitten stopped at each lantern all the way down the hill. We were late for tea, so we ate the little cakes on the steps.
        You should have seen her go after those fireflies!

        I put the last seashell in your pocket. When you get back from the lake, meet us at the greenhouse. Bring your camera and a sleepy friend.
        The first rose opened this morning.
        """;
    private static String voice(ClientGameTestContext ctx){
        return ctx.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString());
    }
    private static void key(ClientGameTestContext ctx,int key){ctx.getInput().pressKey(key);ctx.waitTicks(4);}
    private static void draft(ClientGameTestContext ctx){
        if(!ctx.computeOnClient(mc->mc.gui.screen().children().stream().anyMatch(
            child->child instanceof EditBox b && b.getValue().equals(DRAFT))))throw new AssertionError("Draft lost");
    }
    static void read(ClientGameTestContext ctx,TestSingleplayerContext game){
        key(ctx,InputConstants.KEY_R);
        if(!voice(ctx).contains("Cozy Journal"))throw new AssertionError("No large text");
        ctx.takeScreenshot("largecover");
        key(ctx,InputConstants.KEY_ESCAPE);
        if(!has(ctx,"Day trips"))throw new AssertionError("Closed the journal while leaving large text");
        game.getServer().runOnServer(s->Desk.open(game.getConnection().getServerPlayer(),d->{
            d.page("One rainy afternoon","note","A letter from Fern",BODY,"In the envelope");
            d.field("Reply",120,"");
            for(int i=1;i<=12;i++)d.note("flower","Bunch "+i,"Tied with ribbon from the old greenhouse.");
        }));
        ctx.waitTicks(6);
        ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(4);
        click(ctx,">");
        caption(ctx,DRAFT);
        ctx.runOnClient(mc->{
            var screen=mc.gui.screen();
            screen.setFocused(screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow());
        });
        key(ctx,InputConstants.KEY_R);
        if(!has(ctx,"Read more"))throw new AssertionError("Typing opened large text");
        ctx.takeScreenshot("compactletter");
        click(ctx,"Read more");
        if(!voice(ctx).startsWith("Large text, page 1 of "))throw new AssertionError(voice(ctx));
        ctx.takeScreenshot("firstleaf");
        key(ctx,InputConstants.KEY_PAGEDOWN);
        var second=voice(ctx);
        if(!second.startsWith("Large text, page 2"))throw new AssertionError("Skipped the next page");
        click(ctx,"Choices");
        String choices=voice(ctx);
        for(int i=0;i<20 && has(ctx,"Next");i++){click(ctx,"Next");choices+=voice(ctx);}
        if(!choices.contains("Bunch 4") || !choices.contains("Bunch 6") || choices.contains("Bunch 1"))
            throw new AssertionError("Read the wrong choices: "+choices);
        ctx.takeScreenshot("readchoices");
        click(ctx,"Page text");
        if(!voice(ctx).equals(second))throw new AssertionError("Lost the page");
        key(ctx,InputConstants.KEY_LEFT);
        StringBuilder output=new StringBuilder(voice(ctx).split("\\. ",2)[1]);
        for(int i=0;i<20 && has(ctx,"Next");i++){
            click(ctx,"Next");output.append(voice(ctx).split("\\. ",2)[1]);
        }
        if(!output.toString().replaceAll("\\s+"," ").contains(BODY.trim().replaceAll("\\s+"," ")))
            throw new AssertionError("Incomplete letter " + output);
        ctx.takeScreenshot("lastleaf");
        ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
        ctx.waitTicks(5);
        ctx.takeScreenshot("readingwide");
        click(ctx,"Done");
        draft(ctx);
        if(!has(ctx,"Bunch 4"))throw new AssertionError("Lost the bookmark");
        key(ctx,InputConstants.KEY_R);
        if(!has(ctx,"Done"))throw new AssertionError("Missing reader after resize");
        key(ctx,InputConstants.KEY_R);
        draft(ctx);
        ctx.takeScreenshot("replyintact");
    }
}
