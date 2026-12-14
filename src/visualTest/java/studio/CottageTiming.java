package studio;

import ca.defnotean.pastelpetal.fashion.Look;
import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.petalborn.AtPool;
import ca.defnotean.pastelpetal.petalborn.Origin;
import ca.defnotean.pastelpetal.petalborn.Spirit;
import ca.defnotean.pastelpetal.season.Showground;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.GameType;

/** Separate work inside the tick events from time between events in the synchronized test harness.
 * No timing threshold is a gameplay assertion. The server, renderer and test driver share one host. */
final class CottageTiming {
    private static final int N=200;
    private static final ThreadMXBean CPU=ManagementFactory.getThreadMXBean();
    private static final boolean CLOCK=CPU.isCurrentThreadCpuTimeSupported() && CPU.isThreadCpuTimeEnabled();
    private final long[] inside=new long[N],cpu=new long[N],between=new long[N];
    private long end,start,began;
    private int count;
    private boolean measuring;
    private volatile boolean ready;
    private void begin(){
        if(!measuring)return;
        start=System.nanoTime();
        if(end!=0)between[count]=start-end;
        if(CLOCK)began=CPU.getCurrentThreadCpuTime();
    }
    private void finish(){
        if(!measuring)return;
        long elapsed=CLOCK?CPU.getCurrentThreadCpuTime()-began:0;
        end=System.nanoTime();
        if(start==0)return;
        // Drop the first sample. Its preceding gap includes setup.
        if(count==0 && between[0]==0)return;
        cpu[count]=elapsed;
        inside[count++]=end-start;
        if(count==N){
            measuring=false;
            ready=true;
        }
    }
    private void reset(){
        count=0;end=0;start=0;between[0]=0;ready=false;measuring=true;
    }
    private static void stats(String scene,String metric,long[] times){
        long[] sorted=times.clone();
        Arrays.sort(sorted);
        if(sorted[0]<0 || sorted[N-1]<=0)throw new AssertionError("Invalid tick clock");
        int late=0;
        for(long duration:times)if(duration>50_000_000L)late++;
        System.out.println("COTTAGE_SAMPLE scene="+scene+" mode="+metric+" samples="+N+" median_ns="
            +sorted[N/2-1]+" p95_ns="+sorted[95*N/100-1]+" max_ns="+sorted[N-1]+" over50ms="+late);
    }
    private void scene(ClientGameTestContext ctx,TestSingleplayerContext game,boolean magic){
        String name=magic?"butterfly":"arrival";
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            if(!p.isCreative())p.setGameMode(GameType.CREATIVE);
            p.level().resetWeatherCycle();
            Showground.setTime(p,8,12100);
            Honeybell.move(p,-1.8,-5.3,0,177,-5);
            Salon.wear(p,Look.SETS.get(5));
            if(magic)AtPool.wear(p,Origin.DREAM,5,true);
        });
        ctx.waitFor(mc->mc.player.onGround() && !Salon.worn(mc.player).isEmpty()
            && Spirit.origin(Spirit.of(mc.player))==(magic?Origin.DREAM:null),100);
        if(magic){
            ctx.getInput().pressKey(InputConstants.KEY_V);
            ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.BUDDY),100);
        }
        game.getConnection().waitForChunksRender();
        ctx.waitTicks(60);
        ctx.takeScreenshot("sample"+name);
        // Do not take screenshots, open menus or change the world while sampling.
        game.getServer().runOnServer(s->reset());
        ctx.waitFor(mc->ready,600);
        if(!ctx.computeOnClient(mc->{
            var bits=Spirit.of(mc.player);
            return magic?Spirit.has(bits,Spirit.BUDDY) && Spirit.has(bits,Spirit.FORM) && Spirit.stage(bits)==5:bits==0;
        }))throw new AssertionError("Unexpected appearance during "+name);
        stats(name,"inside",inside);
        stats(name,"between",between);
        if(CLOCK)stats(name,"cpu",cpu);
    }
    static void run(ClientGameTestContext ctx){
        var test=new CottageTiming();
        ServerTickEvents.START_SERVER_TICK.register(s->test.begin());
        ServerTickEvents.END_SERVER_TICK.register(s->test.finish());
        var view=ctx.computeOnClient(mc->mc.options.getCameraType());
        try(var world=CottageTour.freshSave(ctx).open()){
            world.getConnection().waitForChunksDownload();
            ctx.waitTicks(30);
            ctx.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            test.scene(ctx,world,false);
            test.scene(ctx,world,true);
        }finally{
            ctx.runOnClient(mc->mc.options.setCameraType(view));
        }
    }
}
