package studio;

import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.client.petalborn.PoolLight;
import ca.defnotean.pastelpetal.client.petalborn.GuideChecks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.effect.MobEffects;
import ca.defnotean.pastelpetal.client.journal.TableChecks;
import ca.defnotean.pastelpetal.social.Invitations;
import ca.defnotean.pastelpetal.social.Gestures;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.season.*;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.maps.MapId;
import static studio.VisualChecks.*;

/** A two-process, local-only check with the real network codecs and two independently rendered journals. */
final class PairedChecks {
    private final ClientGameTestContext ctx;
    private final Path root;
    private final int port;
    private final boolean station="yes".equals(System.getenv("PETAL_QA_STATION_PAIR"));
    private PairedChecks(ClientGameTestContext ctx) throws IOException {
        this.ctx=ctx;
        var folder=Path.of("").toRealPath();
        root=folder.getParent();
        if(!folder.getFileName().toString().equals(System.getProperty("petal.test"))
            || !root.getFileName().toString().startsWith("duet-") || System.getenv("PETAL_QA_DESKTOP")==null
            || System.getProperty("petal.archive")==null || Files.exists(folder.resolve("world")))
            throw new IllegalStateException("Requires a new, isolated client pair");
        port=Integer.parseInt(Files.readString(root.resolve("port"),StandardCharsets.US_ASCII));
        if(port<1024 || port>65535)throw new IllegalArgumentException("Expected a temporary local port");
    }
    static void run(ClientGameTestContext ctx) {
        try {
            var pair=new PairedChecks(ctx);
            try {
                if("pairhost".equals(System.getProperty("petal.test")))pair.host();
                else pair.guest();
                System.out.println("Duet complete");
            } finally {
                pair.signal("ended-"+System.getProperty("petal.test"));
            }
        } catch(IOException e) { throw new AssertionError(e); }
    }
    private void signal(String step){
        System.out.println("Duet: "+step);
        try {Files.createFile(root.resolve(step));} catch(IOException e){throw new AssertionError(e);}
    }
    private void await(String step){
        System.out.println("Duet: waiting for "+step);
        String partner=System.getProperty("petal.test").equals("pairhost")?"pairguest":"pairhost";
        ctx.waitFor(mc->{
            if(Files.exists(root.resolve(step)))return true;
            if(Files.exists(root.resolve("failed")) || Files.exists(root.resolve("ended-"+partner)))
                throw new AssertionError("Partner stopped before "+step);
            if(mc.gui.screen() instanceof DisconnectedScreen)throw new AssertionError("Disconnected before "+step);
            return false;
        },2400);
    }
    private void index() {
        if(ctx.computeOnClient(mc->mc.gui.screen() instanceof JournalScreen)){
            click(ctx,"Index");
        } else {
            ctx.getInput().pressKey(InputConstants.KEY_J);
            ctx.waitForScreen(JournalScreen.class);
            ctx.waitTicks(7);
        }
    }
    private void journal() {
        index();
        click(ctx,"Friends");
    }
    private void card(String name) {
        journal();
        choose(ctx,"Players here");
        choose(ctx,name);
    }
    private void invitation(String name) {
        journal();
        choose(ctx,"Invitations");
        choose(ctx,name);
    }
    private void host() throws IOException {
        try (var game=station?StationTour.fresh(ctx).open():ctx.worldBuilder().create()) {
            game.getConnection().waitForChunksDownload();
            var server=game.getServer();
            server.runOnServer(s->{
                if(!s.isSingleplayer() || s.isPublished() || s.getPlayerList().getPlayerCount()!=1 ||
                        s.getPlayerList().getPlayerByName("Fern")==null)
                    throw new AssertionError("Requires an isolated test world");
                // Synthetic Fabric profiles on this machine only. Do not publish or advertise a LAN world.
                var local=java.net.InetAddress.getByName("127.0.0.1");
                if(!local.isLoopbackAddress())throw new AssertionError("Local clients only");
                s.getPlayerList().getWhiteList().add(new UserWhiteListEntry(NameAndId.createOffline("Poppy")));
                s.setUsingWhitelist(true);
                s.setUsesAuthentication(false);
                s.getConnection().startTcpServerListener(local,port);
            });
            signal("ready");
            await("second");
            server.waitFor(s->s.getPlayerList().getPlayerCount()==2,600);
            if(station){
                server.runOnServer(s->{
                    var a=Objects.requireNonNull(s.getPlayerList().getPlayerByName("Fern"));
                    var b=Objects.requireNonNull(s.getPlayerList().getPlayerByName("Poppy"));
                    if(!a.getInventory().isEmpty() || !b.getInventory().isEmpty())throw new AssertionError("New station guests");
                    new Starling(a).verify();
                    SampleLot.move(a,-5,8,2,0,12);SampleLot.move(b,1,8,2,0,12);
                });
                signal("twocounters");
                StationTour.prepareForTwo(ctx,true);
                await("twoready");
                shareDrinks(server);
                StationTour.verifyTwo(server);
                signal("verified");
                server.waitFor(s->s.getPlayerList().getPlayerCount()==1,600);
                System.out.println("Both players mixed at Starling Station");
                return;
            }
            server.runOnServer(s->{
                var a=s.getPlayerList().getPlayerByName("Fern");
                var b=s.getPlayerList().getPlayerByName("Poppy");
                if(a==null || b==null || Social.mutual(a,b))throw new AssertionError("Fresh players");
                var origin=a.blockPosition();
                a.setGameMode(GameType.SURVIVAL);b.setGameMode(GameType.SURVIVAL);
                gallery(a,0);
                b.teleportTo(a.level(),origin.getX()+.5,origin.getY(),origin.getZ()+2.5,Set.of(),180,0,false);
                a.getInventory().setItem(0,new ItemStack(Items.APPLE,3));
                var recipe=ca.defnotean.pastelpetal.cafe.Recipes.Design.parse("c/velvet/cream/petals/flags");
                a.getInventory().setItem(1,recipe.create("One slice for each of us"));
                Social.diary(a).recipes.add(recipe.code());
                Social.diary(a).recipeNames.put(recipe.code(),"Fern's private recipe");
                a.getInventory().setItem(2,new ItemStack(Items.INK_SAC));
                a.getInventory().setItem(3,new ItemStack(Items.PAPER));
                var bag=new ItemStack(ModItems.BEAR_BACKPACK);
                bag.set(DataComponents.CUSTOM_NAME,Component.literal("Secret picnic"));
                bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.CAKE))));
                ModAttachments.setBackpack(a,bag);
            });
            ctx.waitTicks(18);
            card("Poppy");
            choose(ctx,"Add friend");
            server.waitFor(s->Invitations.waiting(s.getPlayerList().getPlayerByName("Poppy"))==1,240);
            signal("invited");
            await("accepted");
            server.waitFor(s->Social.mutual(s.getPlayerList().getPlayerByName("Fern"),
                s.getPlayerList().getPlayerByName("Poppy")),240);
            card("Poppy");ctx.takeScreenshot("paircard");
            choose(ctx,"Give a gift");
            choose(ctx,"Give gift");
            ctx.waitFor(mc->mc.player.getInventory().countItem(Items.APPLE)==2,200);
            signal("gift");
            await("received");
            ctx.runOnClient(mc->{if(mc.gui.screen()!=null)mc.gui.screen().onClose();});
            ctx.waitTicks(4);
            ctx.getInput().pressKey(InputConstants.KEY_2);
            ctx.waitFor(mc->mc.player.getMainHandItem().is(ca.defnotean.pastelpetal.cafe.Recipes.CAKE),160);
            card("Poppy");
            choose(ctx,"Write a letter");
            ctx.runOnClient(mc->mc.gui.screen().children().stream().filter(c->c instanceof EditBox)
                .map(c->(EditBox)c).findFirst().orElseThrow().setValue("For our picnic by the old oak."));
            choose(ctx,"Add one gift");
            choose(ctx,"Bloom");
            ctx.takeScreenshot("pairwrite");
            choose(ctx,"Send");
            ctx.waitFor(mc->mc.player.getInventory().countItem(ca.defnotean.pastelpetal.cafe.Recipes.CAKE)==0,200);
            signal("mailed");
            await("opened");
            server.runOnServer(s->{
                var a=s.getPlayerList().getPlayerByName("Fern");
                var b=s.getPlayerList().getPlayerByName("Poppy");
                var cakes=ca.defnotean.pastelpetal.cafe.Recipes.CAKE;
                String code="c/velvet/cream/petals/flags";
                if(!"Fern's private recipe".equals(Social.diary(a).recipeNames.get(code)) ||
                    !"Under the oak".equals(Social.diary(b).recipeNames.get(code)))throw new AssertionError("Recipe name leak");
                if(a.getInventory().countItem(Items.APPLE)!=2 || b.getInventory().countItem(Items.APPLE)!=1 ||
                    a.getInventory().countItem(cakes)!=0 || b.getInventory().countItem(cakes)!=1)
                    throw new AssertionError("Items were lost or duplicated during delivery");
            });
            ctx.runOnClient(mc->mc.gui.screen().onClose());
            ctx.waitTicks(8);
            sendPhoto(server);
            await("hands");
            invitation("Poppy");
            if(ctx.computeOnClient(mc->Gestures.pose(mc.player).active()))
                throw new AssertionError("A request must not start a gesture");
            choose(ctx,"Accept");
            checkPose();
            signal("joinedhands");
            await("letgo");
            ctx.waitFor(mc->!Gestures.pose(mc.player).active(),180);
            hostFestival(server);
            journalDuet(true);
            checkQuilt(true);await("quiltguest");
            server.runOnServer(s->{
                for(String player:List.of("Fern","Poppy")){
                    var p=s.getPlayerList().getPlayerByName(player);
                    var quilt=Social.book(p).friends.values().iterator().next().firsts;
                    if(!quilt.keySet().containsAll(List.of("festival","photo","gift","mail")))throw new AssertionError("Missing stitches "+quilt);
                    if(FestivalGames.playing(p) || !Social.diary(p).discoveries.contains(Festival.HEARTS.stamp())
                        || Social.diary(p).count("festival_games")!=2 || Social.diary(p).discoveries.contains(Festival.WINTER.stamp()))
                        throw new AssertionError("Wrong journal win or cancellation for "+player);
                }
            });
            meetAtPond(server);
            pondDance(server);
            await("pondseen");
            sharedWishes(server);
            sleepover(server);
            shareDrinks(server);
            signal("verified");
            server.waitFor(s->s.getPlayerList().getPlayerCount()==1,600);
        }
    }

    private static List<PlayPiece> tiles(net.minecraft.client.Minecraft mc) {
        return mc.level.getEntitiesOfClass(PlayPiece.class,mc.player.getBoundingBox().inflate(12));
    }
    private void hostFestival(TestServerContext server) {
        int[] initial=new int[2];
        server.runOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            var b=s.getPlayerList().getPlayerByName("Poppy");
            gallery(a,0);
            b.teleportTo(a.level(),a.getX()+1,a.getY(),a.getZ(),Set.of(),0,14,false);
            initial[0]=CozyProfileManager.get(a).petals;
            initial[1]=CozyProfileManager.get(b).petals;
        });
        ctx.waitTicks(9);
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);
        choose(ctx,"Calendar");choose(ctx,"All festivals");choose(ctx,"Harvest Moon");
        choose(ctx,"Play together");choose(ctx,"Poppy");
        if(!ctx.computeOnClient(mc->mc.gui.screen()==null && tiles(mc).isEmpty()))
            throw new AssertionError("Started without an acceptance");
        signal("festival");await("playing");
        ctx.waitFor(mc->tiles(mc).size()==6,200);ctx.waitTicks(4);
        ctx.takeScreenshot("pairlanterns");
        server.runOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            var b=s.getPlayerList().getPlayerByName("Poppy");
            var pieces=a.level().getEntitiesOfClass(PlayPiece.class,a.getBoundingBox().inflate(12));
            if(pieces.size()!=6)throw new AssertionError("Expected six tiles");
            // Stand in the central aisle so both players can reach every tile in Survival.
            double x=pieces.stream().mapToDouble(PlayPiece::getX).average().orElseThrow();
            double z=pieces.stream().mapToDouble(PlayPiece::getZ).average().orElseThrow();
            a.teleportTo(a.level(),x-.37,a.getY(),z,Set.of(),0,40,false);
            b.teleportTo(a.level(),x+.37,a.getY(),z,Set.of(),0,40,false);
        });
        ctx.waitTicks(12);signal("aisle");play(true);
        await("finished");
        server.runOnServer(s->{
            int i=0;
            for(String who:List.of("Fern","Poppy")){
                var p=s.getPlayerList().getPlayerByName(who);
                var book=CozyProfileManager.get(p);
                if(FestivalGames.playing(p) || !book.diary.discoveries.contains(Festival.LANTERNS.stamp()) ||
                        !book.diary.discoveries.contains("perfect:"+Festival.LANTERNS.ordinal()) || book.diary.count("festival_games")!=1
                        || book.petals!=initial[i++]+12+20)
                    throw new AssertionError("Incorrect duet rewards for "+who+" ("+book.petals+")");
            }
        });
    }
    private void checkQuilt(boolean host){
        card(host?"Poppy":"Fern");
        choose(ctx,"Our quilt");
        ctx.takeScreenshot("pairquilt");
        choose(ctx,"Our firsts");
        ctx.takeScreenshot("pairpatches");
        choose(ctx,"Off to the fair");
        ctx.takeScreenshot("pairfair");
        if(!host)signal("quiltguest");
    }
    private void journalDuet(boolean host){
        String partner=host?"Poppy":"Fern";
        if(host){
            ctx.getInput().pressKey(InputConstants.KEY_J);
            ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(8);
            choose(ctx,"Calendar");choose(ctx,"All festivals");choose(ctx,"Heart Festival");
            choose(ctx,"Invite to journal");choose(ctx,partner);
            if(!has(ctx,"Invitations"))throw new AssertionError("No waiting page");
            ctx.takeScreenshot("pairwaiting");
            signal("journalinvite");await("acceptedjournal");
        }else{
            await("journalinvite");
            invitation(partner);ctx.takeScreenshot("pairjournaloffer");
            choose(ctx,"Accept");
            signal("acceptedjournal");
        }
        ctx.waitTicks(9);
        if(!partner.equals(TableChecks.board(ctx).companion()) || !ctx.computeOnClient(mc->tiles(mc).isEmpty()))
            throw new AssertionError("Expected a journal-only game with "+partner);
        for(int i=0;i<6;i++){
            if(host==(i%2==0)){
                ctx.waitTicks(7);
                TableChecks.letter(ctx,i);
                signal("letter"+i);
            }else await("letter"+i);
            ctx.waitTicks(5);
            var visible=TableChecks.board(ctx);
            if(i==0)ctx.takeScreenshot("pairtable");
            if(i<5 && !visible.prompt().startsWith((i+1)/2+"/3"))throw new AssertionError("Opponent missed a move "+visible);
        }
        var score=TableChecks.board(ctx);
        if(score.result()!=1 || !score.first() || !score.perfect() || score.petals()!=12)
            throw new AssertionError("Incorrect reward "+score);
        ctx.takeScreenshot("pairtablestamp");
        if(host){
            click(ctx,"All festivals");choose(ctx,"Winter Market");
            choose(ctx,"Invite to journal");choose(ctx,partner);
            if(!has(ctx,"Invitations"))throw new AssertionError("Cannot play again");
            ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(7);
            signal("waitclosed");await("waitaccepted");ctx.waitTicks(10);
            if(ctx.computeOnClient(mc->mc.gui.screen()!=null))throw new AssertionError("Waiting page stole focus");
            ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);
            choose(ctx,"Calendar");choose(ctx,"Open game board");
            if(TableChecks.board(ctx).game()!=Festival.WINTER.ordinal())throw new AssertionError("Failed to reopen");
            signal("resumed");await("gueststopped");ctx.waitTicks(8);
            if(TableChecks.board(ctx).result()!=2)throw new AssertionError("Guest could not end the game");
            ctx.takeScreenshot("pairended");
            click(ctx,"All festivals");choose(ctx,"Cherry Picnic");
            choose(ctx,"Invite to journal");choose(ctx,partner);
            if(!has(ctx,"Invitations"))throw new AssertionError("Invitation did not open");
            signal("thirdwait");await("declined");
            ctx.waitTicks(32);
            if(!has(ctx,"Play in journal"))throw new AssertionError("Left in a waiting room");
            ctx.takeScreenshot("pairdeclined");
        }else{
            click(ctx,"x");await("waitclosed");
            invitation(partner);choose(ctx,"Accept");
            signal("waitaccepted");await("resumed");
            click(ctx,"End");ctx.takeScreenshot("pairendconfirm");
            click(ctx,"End game");signal("gueststopped");
            await("thirdwait");
            invitation(partner);choose(ctx,"Decline");
            signal("declined");
        }
    }

    private void play(boolean host) {
        var sequence=List.of(Board.Glyph.ONE,Board.Glyph.TWO,Board.Glyph.THREE,Board.Glyph.FOUR,Board.Glyph.FIVE,Board.Glyph.SIX);
        for(int i=0;i<6;i++) {
            int step=i;
            boolean mine=host==(step%2==0);
            var mark=sequence.get(i);
            if(mine) {
                ctx.waitTicks(6);
                ctx.runOnClient(mc->{
                    var tile=tiles(mc).stream().filter(e->e.face().glyph()==mark).findFirst().orElseThrow();
                    var hit=new net.minecraft.world.phys.EntityHitResult(tile,tile.getBoundingBox().getCenter());
                    mc.gameMode.interact(mc.player,tile,hit,net.minecraft.world.InteractionHand.MAIN_HAND);
                });
                signal("tile"+step);
            } else await("tile"+step);
            ctx.waitFor(mc->step==5?tiles(mc).isEmpty():
                tiles(mc).stream().filter(t->t.face().glyph()==Board.Glyph.CHECK).count()>=step+1,200);
        }
        ctx.waitTicks(6);
        if(!ctx.computeOnClient(mc->tiles(mc).isEmpty()))throw new AssertionError("Remaining tiles");
    }
    private void checkPose() {
        ctx.waitFor(mc->Gestures.pose(mc.player).name().equals("HANDS"),180);
        ctx.waitTicks(5);
        ctx.runOnClient(mc->{
            var pose=Gestures.pose(mc.player);
            var partner=mc.level.players().stream().filter(p->p.getId()==pose.partner()).findFirst().orElseThrow();
            var mirrored=Gestures.pose(partner);
            if(!mirrored.name().equals("HANDS") || mirrored.partner()!=mc.player.getId() || mirrored.role()==pose.role())
                throw new AssertionError("Gesture did not reach both players");
        });
    }
    private void sendPhoto(TestServerContext server) throws IOException {
        ctx.getInput().pressKey(ca.defnotean.pastelpetal.client.journal.ControlChecks.cameraKey());
        ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.CameraScreen.class);
        click(ctx,"Take photo");ctx.waitTicks(25);
        ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.CameraScreen.class);
        click(ctx,"Frame  ·  Bare");click(ctx,"Instant");
        click(ctx,"Sticker  ·  None");click(ctx,"Daisy");
        ctx.runOnClient(mc->mc.gui.screen().children().stream().filter(c->c instanceof EditBox)
            .map(c->(EditBox)c).findFirst().orElseThrow().setValue("Under the canopy"));
        click(ctx,"Keep privately");click(ctx,"Private album");click(ctx,"Print a postcard");
        server.runOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            if(!Social.diary(a).prints.isEmpty() || a.getInventory().countItem(Items.FILLED_MAP)!=0)
                throw new AssertionError("Local save should not create a world print");
        });
        click(ctx,"Share & print");
        ctx.waitFor(mc->mc.player.getInventory().countItem(Items.FILLED_MAP)==1,200);
        ctx.waitTicks(9);click(ctx,"Close");
        var signature=server.computeOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            var b=s.getPlayerList().getPlayerByName("Poppy");
            if(!Social.book(b).friends.get(a.getStringUUID()).album.isEmpty() ||
                  a.getInventory().countItem(Items.PAPER)+a.getInventory().countItem(Items.INK_SAC)!=0)
                throw new AssertionError("Print cost and sharing");
            int id=Social.diary(a).prints.getFirst().id();
            return id+" "+Arrays.hashCode(a.level().getMapData(new MapId(id)).colors);
        });
        Files.writeString(root.resolve("print"),signature,StandardCharsets.US_ASCII);
        ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
        choose(ctx,"Memories");choose(ctx,"My prints");choose(ctx,"Under the canopy");
        ctx.takeScreenshot("pairprint");
        choose(ctx,"Share it");choose(ctx,"Poppy");
        signal("offered");
        await("viewed");
        server.runOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            var b=s.getPlayerList().getPlayerByName("Poppy");
            if(Social.book(a).friends.get(b.getStringUUID()).album.size()!=1 ||
                  Social.book(b).friends.get(a.getStringUUID()).album.size()!=1)
                throw new AssertionError("One shared page per friend");
        });
        signal("remove");
        await("removed");
        server.runOnServer(s->{
            var a=s.getPlayerList().getPlayerByName("Fern");
            var b=s.getPlayerList().getPlayerByName("Poppy");
            if(!Social.book(a).friends.get(b.getStringUUID()).album.isEmpty() ||
                    !Social.book(b).friends.get(a.getStringUUID()).album.isEmpty() ||
                    a.getInventory().countItem(Items.FILLED_MAP)!=1)
                throw new AssertionError("Shared page removal must keep the physical copy");
        });
        signal("kept");
    }

    private void meetAtPond(TestServerContext server){
        server.runOnServer(s->{
            var fairy=s.getPlayerList().getPlayerByName("Fern");
            var siren=s.getPlayerList().getPlayerByName("Poppy");
            var center=fairy.blockPosition().east(16);
            var w=fairy.level();
            // A small pool in a flower bed. Both players can reach all three turns from the shore.
            for(int x=-8;x<=8;x++)for(int z=-5;z<=11;z++){
                var pos=center.offset(x,0,z);
                boolean pool=Math.abs(x)<=2 && z>=1 && z<=3;
                for(int y=0;y<6;y++)w.setBlock(pos.above(y),Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
                w.setBlock(pos.below(2),Blocks.CLAY.defaultBlockState(),Block.UPDATE_CLIENTS);
                w.setBlock(pos.below(),(pool?Blocks.WATER:Blocks.GRASS_BLOCK).defaultBlockState(),Block.UPDATE_CLIENTS);
                if(!pool && (Math.abs(x)==3 || z==4) && z>=1 && Math.floorMod(2*x+z,3)!=0)
                    w.setBlockAndUpdate(pos,(Math.floorMod(x-z,3)==0?Blocks.PINK_TULIP:Blocks.AZURE_BLUET).defaultBlockState());
                if((Math.abs(x)==4 || z==6) && z>0 && z%3==0 && x%2==0)
                    w.setBlockAndUpdate(pos,Blocks.LANTERN.defaultBlockState());
            }
            // Leave all three turns accessible while framing both views of the water.
            var petals=Blocks.CHERRY_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT,true);
            for(int side:new int[]{-1,1}){
                for(int z:new int[]{-5,1,5}){
                    var trunk=center.offset(5*side,0,z);
                    for(int y=0;y<5;y++)w.setBlock(trunk.above(y),Blocks.CHERRY_LOG.defaultBlockState(),Block.UPDATE_CLIENTS);
                    for(int x=-2;x<=2;x++)for(int dz=-2;dz<=2;dz++){
                        int edge=Math.abs(x)+Math.abs(dz);
                        if(edge>3)continue;
                        for(int y=edge==3?4:3;y<=5;y++)
                            if(x!=0 || dz!=0 || y==5)w.setBlock(trunk.offset(x,y,dz),petals,Block.UPDATE_CLIENTS);
                    }
                    w.setBlockAndUpdate(trunk.offset(-side,2,0),Blocks.SHROOMLIGHT.defaultBlockState());
                }
                for(int z=-4;z<=4;z++)if(z!=0 && z%3!=0)
                    w.setBlockAndUpdate(center.offset(4*side,0,z),Blocks.FLOWERING_AZALEA.defaultBlockState());
            }
            for(int x=-4;x<=4;x++){
                w.setBlockAndUpdate(center.offset(x,0,-5),(x%3==0?Blocks.LANTERN:Blocks.FLOWERING_AZALEA).defaultBlockState());
                w.setBlockAndUpdate(center.offset(x,0,5),(x%3==0?Blocks.LANTERN:Blocks.FLOWERING_AZALEA).defaultBlockState());
            }
            Showground.setTime(fairy,8,13400);
            fairy.teleportTo(w,center.getX()-.5,center.getY(),center.getZ()+.25,Set.of(),-20,31,false);
            siren.teleportTo(w,center.getX()+1.5,center.getY(),center.getZ()+.25,Set.of(),20,31,false);
            AtPool.awaken(fairy,Origin.FAIRY);
            AtPool.awaken(siren,Origin.SIREN);
        });
        signal("pondready");
    }
    private void shut(){
        ctx.runOnClient(mc->{if(mc.gui.screen()!=null)mc.gui.screen().onClose();});
        ctx.waitFor(mc->mc.gui.screen()==null,100);ctx.waitTicks(6);
    }
    private void poolBook(){
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);
        choose(ctx,"Petalborn");
    }
    private void pondDance(TestServerContext server){
        boolean fairy=server!=null;
        var mine=fairy?Origin.FAIRY:Origin.SIREN;
        var friend=fairy?Origin.SIREN:Origin.FAIRY;
        if(!fairy)await("pondready");
        shut();
        ctx.runOnClient(mc->{
            var inv=mc.player.getInventory();
            for(int i=8;i>=0;i--)if(inv.getItem(i).isEmpty()){inv.setSelectedSlot(i);return;}
            throw new AssertionError("Need an empty hand by the pond");
        });
        ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty(),90);
        ctx.waitFor(mc->Spirit.origin(Spirit.of(mc.player))==mine && mc.level.players().stream()
            .anyMatch(other->other!=mc.player && Spirit.origin(Spirit.of(other))==friend),240);
        if(fairy){
            // The preceding decline gives both players a longer break than an accepted offer.
            var wait=server.computeOnServer(s->Invitations.waitTicks(s.getPlayerList().getPlayerByName("Fern")));
            if(wait<0 || wait>400)throw new AssertionError("Unexpected post-decline timer "+wait);
            server.waitFor(s->Invitations.waitTicks(s.getPlayerList().getPlayerByName("Fern"))==0,wait+60);
            poolBook();choose(ctx,"Origin duets");choose(ctx,"Poppy");ctx.takeScreenshot("pairpowers");
            choose(ctx,"Invite to the pond");
            ctx.takeScreenshot("pondsent");
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayerByName("Poppy");
                if(Invitations.incoming(p).size()!=1)throw new AssertionError("Invitation not created");
            });
            shut();signal("pondasked");await("pondbegin");
        }else{
            await("pondasked");journal();choose(ctx,"Invitations");ctx.waitTicks(8);
            ctx.takeScreenshot("pondreceived");choose(ctx,"Fern");ctx.takeScreenshot("pairrequest");
            choose(ctx,"Accept");shut();signal("pondbegin");
        }
        for(int index=0;index<6;index++){
            var turn="lily"+index;
            if(fairy==(index%2==0)){
                ctx.waitTicks(11);
                ctx.getInput().pressKey(InputConstants.KEY_V);
                ctx.waitTicks(5);
                ctx.takeScreenshot(turn);
                signal(turn);
            }else await(turn);
        }
        ctx.waitFor(mc->mc.player.getInventory().countItem(OriginItems.LILY)==1 && Spirit.has(Spirit.of(mc.player),Spirit.CHORUS),140);
        ctx.waitTicks(9);ctx.takeScreenshot("pairpond");
        ctx.runOnClient(mc->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        ctx.waitTicks(5);ctx.takeScreenshot("pairgarden");
        ctx.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        poolBook();choose(ctx,"My traits");choose(ctx,"Friendship bands");choose(ctx,friend.title);
        ctx.waitFor(mc->Spirit.band(Spirit.of(mc.player))==friend,140);
        ctx.takeScreenshot("pairband");shut();
        signal("worn"+mine.id);await("worn"+friend.id);
        ctx.waitFor(mc->mc.level.players().stream().anyMatch(other->other!=mc.player && Spirit.band(Spirit.of(other))==mine),180);
        ctx.runOnClient(mc->{
            if(mc.player.getInventory().countItem(OriginItems.LILY)!=1)throw new AssertionError("Wrong number of lilies");
        });
        ctx.takeScreenshot("pairflowers");
    }

    private void sharedWishes(TestServerContext server){
        boolean host=server!=null;
        if(host){
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayerByName("Fern");
                var pos=p.blockPosition().north(3).east();
                p.level().setBlockAndUpdate(pos,Workshop.get("wishing_pool").block().defaultBlockState());
                p.level().setBlockAndUpdate(pos.east(),Blocks.FLOWERING_AZALEA.defaultBlockState());
                p.level().setBlockAndUpdate(pos.west(),Blocks.FLOWERING_AZALEA.defaultBlockState());
            });
            signal("wishplaced");
        }else await("wishplaced");
        var pos=ctx.computeOnClient(mc->mc.player.blockPosition().north(3).offset(host?1:-1,0,0));
        ctx.waitFor(mc->mc.level.getBlockEntity(pos) instanceof FurnitureEntity,160);
        ctx.runOnClient(mc->{
            var diff=net.minecraft.world.phys.Vec3.atCenterOf(pos).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-diff.x,diff.z)));
            mc.player.setXRot((float)-Math.toDegrees(Math.atan2(diff.y,diff.horizontalDistance())));
            for(int n=0;n<9;n++)if(mc.player.getInventory().getItem(n).isEmpty()){
                mc.player.getInventory().setSelectedSlot(n);break;
            }
        });
        ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty() && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos),150);
        if(host){
            await("wishready");
            poolBook();choose(ctx,"My gifts");choose(ctx,"On-screen guide");choose(ctx,"Gift keys");shut();
            ctx.waitFor(mc->GuideChecks.showing(Origin.FAIRY,1,0),100);
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(7);
            for(var label:List.of("Wish lanterns","Heart","Star","Butterfly","Blossom","Release lanterns"))choose(ctx,label);
        }else signal("wishready");
        ctx.waitFor(mc->mc.level.getBlockEntity(pos) instanceof FurnitureEntity f && f.selection()==27,340);
        ctx.runOnClient(mc->{mc.player.setXRot(5);if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        ctx.waitFor(mc->mc.level.getGameTime()-((FurnitureEntity)mc.level.getBlockEntity(pos)).started()>=84,160);
        ctx.runOnClient(mc->{
            var f=(FurnitureEntity)mc.level.getBlockEntity(pos);
            var image=PoolLight.read(f,0);
            if(host?!GuideChecks.showing(Origin.FAIRY,1,0):!GuideChecks.off())
                throw new AssertionError("Only the host should see a pinned guide");
            if(image==null || image.song()!=27 || image.tint()!=Traits.Slot.COLOR.index(Spirit.traits(Spirit.of(mc.player))))
                throw new AssertionError("Each visitor gets a personal reflection below the same lanterns");
        });
        ctx.takeScreenshot("pairwishes");
        ctx.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        if(host){
            await("wishseen");
            server.runOnServer(s->{
                if(Petalborn.book(s.getPlayerList().getPlayerByName("Fern")).lanternSong!=27
                    || Petalborn.book(s.getPlayerList().getPlayerByName("Poppy")).lanternSong!=-1)
                    throw new AssertionError("A shared performance should only save the author's song");
            });
        }else signal("wishseen");
    }
    private void sleepover(TestServerContext server){
        boolean host=server!=null;
        int[] before={0,0};
        if(host){
            server.runOnServer(s->{
                var fern=s.getPlayerList().getPlayerByName("Fern");
                var poppy=s.getPlayerList().getPlayerByName("Poppy");
                var origin=fern.blockPosition().south(7);
                var level=fern.level();
                for(int i=0;i<2;i++){
                    var p=i==0?fern:poppy;
                    var feet=origin.east(i*2);
                    var bed=feet.south(2);
                    var state=Blocks.BED.pink().defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH);
                    level.setBlock(bed,state.setValue(BedBlock.PART,BedPart.FOOT),Block.UPDATE_CLIENTS);
                    level.setBlock(bed.south(),state.setValue(BedBlock.PART,BedPart.HEAD),Block.UPDATE_CLIENTS);
                    p.teleportTo(level,feet.getX()+.5,feet.getY(),feet.getZ()+.5,Set.of(),0,30,false);
                    AtPool.awaken(p,i==0?Origin.DREAM:Origin.FELINE);
                }
                level.setBlockAndUpdate(origin.south(3).east(),Blocks.LANTERN.defaultBlockState());
                Showground.setTime(fern,12,17600);
                before[0]=CozyProfileManager.get(fern).petals;
                before[1]=CozyProfileManager.get(poppy).petals;
            });
            signal("pillow");
        }else await("pillow");
        var mine=host?Origin.DREAM:Origin.FELINE;
        ctx.waitFor(mc->Spirit.origin(Spirit.of(mc.player))==mine && mc.hitResult instanceof BlockHitResult hit
            && mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof BedBlock,200);
        if(!host)await("firstnap");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitFor(mc->mc.player.isSleeping(),100);
        if(host){
            server.runOnServer(s->{
                var c=Petalborn.book(s.getPlayerList().getPlayerByName("Fern"));
                if(c.dream!=1 || c.sleepoverDay>=0)throw new AssertionError("No shared bonus before second sleeper");
            });
            signal("firstnap");
            server.waitFor(s->Petalborn.book(s.getPlayerList().getPlayerByName("Fern")).sleepoverDay>=0,140);
            server.runOnServer(s->{
                for(int i=0;i<2;i++){
                    var p=s.getPlayerList().getPlayerByName(i==0?"Fern":"Poppy");
                    if(Petalborn.book(p).sleepoverDay!=Social.day(p) || CozyProfileManager.get(p).petals<before[i]+4
                            || !p.hasEffect(MobEffects.REGENERATION))throw new AssertionError("Missed sleepover gift "+i);
                }
            });
        }
        ctx.waitTicks(9);
        ctx.takeScreenshot("bothinbed");
        ctx.waitFor(mc->!mc.player.isSleeping() && mc.gui.screen()==null,300);
        ctx.waitTicks(12);ctx.takeScreenshot("butterflymorning");
        if(host){
            poolBook();choose(ctx,"Last dream");ctx.takeScreenshot("sharedmorning");shut();
            await("guestawake");
        }else signal("guestawake");
    }
    private void shareDrinks(TestServerContext server){
        boolean host=server!=null;
        var fern=Design.parse("d/honey/tea/starlight/leaf");
        var poppy=Design.parse("d/mocha/coffee/plain/moon");
        var first=Design.parse("d/honey/tea/starlight/leaf/mocha/swirl2");
        var second=Design.parse("d/mocha/coffee/plain/moon/honey/swirl2");
        if(host){
            server.runOnServer(s->{
                var a=s.getPlayerList().getPlayerByName("Fern");
                var b=s.getPlayerList().getPlayerByName("Poppy");
                if(!Social.near(a,b,6))throw new AssertionError("Expected a shared breakfast");
                if(!station){
                    a.getInventory().setSelectedItem(fern.create(""));
                    b.getInventory().setSelectedItem(poppy.create(""));
                }
                a.inventoryMenu.broadcastChanges();
                b.inventoryMenu.broadcastChanges();
            });
            signal("breakfast");
        }else await("breakfast");
        ctx.waitFor(mc->(host?fern:poppy).equals(Design.read(mc.player.getMainHandItem())),120);
        if(host){
            index();choose(ctx,"Cookbook");choose(ctx,"Mix together");choose(ctx,"Poppy");
            choose(ctx,"Swirl");ctx.takeScreenshot("halfpreview");
            choose(ctx,"Ask to mix");ctx.takeScreenshot("halfwait");
            signal("halfinvite");
            await("halfaccept");
            ctx.waitFor(mc->hasCurrent(mc.gui.screen(),"Save favorite"),160);
            ctx.takeScreenshot("halfresult");
            choose(ctx,"Save favorite");
        }else{
            await("halfinvite");
            invitation("Fern");ctx.takeScreenshot("halfoffer");
            choose(ctx,"Accept");signal("halfaccept");
        }
        var result=host?first:second;
        ctx.waitFor(mc->ItemStack.isSameItemSameComponents(mc.player.getMainHandItem(),result.create("")),140);
        index();choose(ctx,"Cookbook");choose(ctx,"Tasting book");choose(ctx,"★ Dog-Eared Page");
        choose(ctx,"My first glass");ctx.takeScreenshot("halfcard");shut();
        if(host){
            await("halfguest");
            server.runOnServer(s->{
                var a=s.getPlayerList().getPlayerByName("Fern");
                var b=s.getPlayerList().getPlayerByName("Poppy");
                if(!first.equals(Design.read(a.getMainHandItem())) || !second.equals(Design.read(b.getMainHandItem())) ||
                    !Social.diary(a).recipes.contains(first.code()) || Social.diary(b).recipes.contains(first.code()) ||
                    Social.diary(a).count("shared_blends")!=1 || Social.diary(b).count("shared_blends")!=1)
                    throw new AssertionError("Shared drinks and personal recipe cards");
            });
        }else signal("halfguest");
        System.out.println("Both halves served with their own toppings");
    }
    private static boolean hasCurrent(net.minecraft.client.gui.screens.Screen screen,String label){
        return screen!=null && screen.children().stream().anyMatch(child->child instanceof
            net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(label));
    }
    private void guest() throws IOException {
        await("ready");
        String endpoint="127.0.0.1:"+port;
        ctx.runOnClient(mc->ConnectScreen.startConnecting(new TitleScreen(),mc,ServerAddress.parseString(endpoint),
            new ServerData("Petal local check",endpoint,ServerData.Type.OTHER),false,null));
        ctx.waitFor(mc->{
            if(mc.gui.screen() instanceof DisconnectedScreen)throw new AssertionError("Guest connection failed");
            return mc.player!=null && mc.level!=null && mc.gui.screen()==null;
        },1600);
        ctx.waitTicks(12);
        signal("second");
        if(station){
            await("twocounters");
            StationTour.prepareForTwo(ctx,false);
            signal("twoready");
            shareDrinks(null);
            await("verified");
            ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
            ctx.waitTicks(12);
            System.out.println("Both players mixed at Starling Station");
            return;
        }
        await("invited");
        ctx.waitTicks(9);
        ctx.runOnClient(mc->{
            var other=mc.level.players().stream().filter(p->p!=mc.player).findFirst().orElseThrow();
            var display=ModAttachments.appearance(other);
            if(!display.is(ModItems.BEAR_BACKPACK) || display.has(DataComponents.CUSTOM_NAME) ||
                    display.has(DataComponents.CONTAINER) || !ModAttachments.getBackpack(other).isEmpty())
                throw new AssertionError("Wrong or private backpack data received over the wire");
        });
        invitation("Fern");
        ctx.takeScreenshot("pairinvite");
        choose(ctx,"Accept");
        signal("accepted");
        await("gift");
        ctx.waitFor(mc->mc.player.getInventory().countItem(Items.APPLE)==1,200);
        signal("received");
        await("mailed");
        journal();choose(ctx,"Mailbox");choose(ctx,"Fern");
        ctx.takeScreenshot("pairletter");
        choose(ctx,"Open gift");
        ctx.waitFor(mc->mc.player.getInventory().countItem(ca.defnotean.pastelpetal.cafe.Recipes.CAKE)==1,200);
        if(has(ctx,"Open gift"))throw new AssertionError("Parcel stayed claimable");
        ctx.takeScreenshot("pairclaimed");
        click(ctx,"Index");click(ctx,"Cookbook");choose(ctx,"Recipe swap");choose(ctx,"Red Velvet Cake");
        if(ctx.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString().contains("private recipe")))
            throw new AssertionError("Private recipe label was copied");
        ctx.takeScreenshot("pairrecipe");
        choose(ctx,"Keep recipe");choose(ctx,"Name recipe");
        ctx.runOnClient(mc->mc.gui.screen().children().stream().filter(c->c instanceof EditBox)
            .map(c->(EditBox)c).findFirst().orElseThrow().setValue("Under the oak"));
        choose(ctx,"Save name");choose(ctx,"My favorites");choose(ctx,"Under the oak");
        ctx.takeScreenshot("pairfavorite");
        signal("opened");
        await("offered");
        invitation("Fern");ctx.takeScreenshot("pairchoice");choose(ctx,"Accept");
        click(ctx,"Index");choose(ctx,"Memories");choose(ctx,"Shared albums");choose(ctx,"Fern");
        choose(ctx,"Under the canopy");ctx.waitTicks(12);
        var print=Files.readString(root.resolve("print"),StandardCharsets.US_ASCII).split(" ");
        var id=new MapId(Integer.parseInt(print[0]));
        int expected=Integer.parseInt(print[1]);
        ctx.runOnClient(mc->{
            var item=mc.level.getMapData(id);
            if(item==null || Arrays.hashCode(item.colors)!=expected)
                throw new AssertionError("Guest print changed in transit");
        });
        ctx.takeScreenshot("pairalbum");
        signal("viewed");await("remove");
        choose(ctx,"Remove page");choose(ctx,"Remove");
        signal("removed");await("kept");
        card("Fern");choose(ctx,"Together");choose(ctx,"Hold hands");
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        signal("hands");await("joinedhands");
        checkPose();
        ctx.takeScreenshot("pairhands");
        journal();choose(ctx,"Stop gesture");
        ctx.waitFor(mc->!Gestures.pose(mc.player).active(),180);
        signal("letgo");
        await("festival");invitation("Fern");ctx.takeScreenshot("pairfestival");
        choose(ctx,"Accept");
        ctx.waitFor(mc->mc.gui.screen()==null && tiles(mc).size()==6,200);
        signal("playing");await("aisle");play(false);ctx.takeScreenshot("pairedwin");signal("finished");
        journalDuet(false);
        checkQuilt(false);
        pondDance(null);
        signal("pondseen");
        sharedWishes(null);
        sleepover(null);
        shareDrinks(null);
        await("verified");
        ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        ctx.waitTicks(12);
    }
}
