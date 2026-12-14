package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.social.Social;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Seed and verify the same actor as the backpack and recipe lifecycle tests. */
public final class OriginStorage {
    private OriginStorage() {}
    private static final BlockPos HOME = new BlockPos(-179,87,202);
    private static final int STYLE = Traits.Slot.COLOR.with(
        Traits.Slot.WINGS.with(Traits.preset(FELINE,true),6),14);

    public static void seed(GameTestHelper h, ServerPlayer p) {
        var ledger=book(p);
        h.assertTrue(ledger.paths.isEmpty() && ledger.current()==null && Spirit.of(p)==0,"Optional origins on a new character");
        ledger.aurora=ledger.butterflies=ledger.river=true;
        ledger.markHome("minecraft:overworld",HOME);
        ledger.pollen.add("minecraft:cornflower");ledger.nectar=1;
        ledger.guidance=3;
        ledger.lanternSong=228;ledger.lanternAfter=1467;
        ledger.dream=3;ledger.blooms=129;ledger.signs=39;
        Social.diary(p).collect("duet:"+MOTH.id);
        for(var origin:ALL){
            awaken(p,origin,false);
            var record=ledger.path(origin);
            record.leaves=origin.ordinal()&15;
            record.epilogue=origin==FAIRY?129:origin==STAG?1:0;
            record.traits=Traits.preset(origin,false);
        }
        awaken(p,FELINE,false);
        var path=ledger.path();
        path.leaves=13;path.bookmark=2;path.traits=STYLE;path.weakness=path.radiant=true;
        path.nextExtra=1027;
        h.assertTrue(Harmony.band(p,FELINE,MOTH),"Put on the earned friendship band");
        var temp=active(p);
        temp.set(CURL,true);refresh(p);
        h.assertTrue(Spirit.has(Spirit.of(p),CURL),"Sleeping state before reconnect");
    }
    public static void check(GameTestHelper h, ServerPlayer p, String when) {
        var ledger=book(p);
        var look=Spirit.of(p);
        h.assertTrue(ledger.valid() && ledger.secretCount()==3 && ledger.paths.size()==ALL.size() && ledger.current()==FELINE,
            "All origin paths after "+when);
        h.assertTrue(ledger.home().equals(HOME) && ledger.homeWorld.equals("minecraft:overworld") && ledger.nectar==1 &&
            ledger.pollen.contains("minecraft:cornflower") && ledger.dream==3 && ledger.blooms==129 && ledger.signs==39,
            "Unfinished activities after "+when);
        for(var origin:ALL){
            var entry=ledger.path(origin);
            h.assertTrue(entry.epilogue==(origin==FAIRY?129:origin==STAG?1:0),"Saved frame goal "+origin+" after "+when);
            if(origin!=FELINE)h.assertTrue(entry.leaves==(origin.ordinal()&15) && entry.traits==Traits.preset(origin,false),
                "Separate story and appearance for "+origin+" on "+when);
        }
        h.assertTrue(ledger.guidance==3 && ledger.path().bookmark==2 && ledger.path().tracked()==1,"Keep the pinned guide on "+when);
        h.assertTrue(ledger.lanternSong==228 && ledger.lanternAfter==1467,"Save the wish on "+when);
        h.assertTrue(ledger.path().leaves==13 && ledger.path().nextExtra==1027 && active(p).secondAt==1027 &&
            Spirit.origin(look)==FELINE && stage(look)==4 && traits(look)==STYLE && band(look)==MOTH &&
            has(look,FORM) && has(look,WEAK) && !has(look,CURL) && !has(look,CEREMONY),
            "Selected form, settings, cooldown and band without stale transient effects after "+when+" "+look);
        h.assertTrue(Epilogue.frames(Social.diary(p))==(1<<STAG.ordinal()),"Only finished frame after "+when);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==13,"One graceful landing modifier after "+when);
    }
}
