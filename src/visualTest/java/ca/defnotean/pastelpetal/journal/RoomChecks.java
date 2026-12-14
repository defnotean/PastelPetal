package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Check the list players see against the actual furnished photo set. */
public final class RoomChecks {
    private RoomChecks() {}
    public static void check(int id,ServerLevel level,Set<BlockPos> furniture) {
        Set<String> actual=new TreeSet<>();
        for(var pos:furniture) {
            var piece=Workshop.piece(level.getBlockState(pos).getBlock());
            if(piece!=null)actual.add(piece.id());
        }
        var scene=RoomIdeas.ALL.get(id);
        Set<String> listed=new TreeSet<>(scene.pieces());
        if(listed.size()!=scene.pieces().size())throw new AssertionError("Repeated piece in "+scene.title());
        if(!listed.equals(actual)) {
            var missing=new TreeSet<>(actual);
            missing.removeAll(listed);
            listed.removeAll(actual);
            throw new AssertionError(scene.title()+": missing "+missing+", extra "+listed);
        }
    }
}
