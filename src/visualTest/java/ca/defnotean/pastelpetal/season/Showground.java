package ca.defnotean.pastelpetal.season;

import net.minecraft.server.level.ServerPlayer;

public class Showground {
    public static void show(ServerPlayer p,int n) {
        if(FestivalGames.playing(p))FestivalGames.cancel(p);
        String reason=FestivalGames.start(Festival.ALL.get(n),p,null);
        if(reason!=null)throw new AssertionError(reason);
    }
    public static void checkFlip(ServerPlayer p) {
        var game=FestivalGames.current(p);
        if(game==null || game.board.tile(4).glyph()==Board.Glyph.CARD)throw new AssertionError("Right click failed");
    }
    public static void setTime(ServerPlayer p,int day,int time) {
        var key=p.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
            .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        p.level().clockManager().setTotalTicks(key,day*24000L+time);
    }
}
