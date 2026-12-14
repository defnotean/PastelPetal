package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.client.Minecraft;

public final class PreviewChecks {
    public static void check(Minecraft mc){
        int count=0;
        for(var piece:Workshop.all()){
            var view=ModelPreview.forArt(Desk.icon(piece.item()));
            if(view==null || view.canDye()==piece.kind().equals("bed") || view.canSwitch()!=piece.active())
                throw new AssertionError("Bad preview "+piece.id());
            for(int i=0;i<(view.canDye()?6:1);i++)for(int j=0;j<(view.canSwitch()?2:1);j++){
                view.recolor(i);
                if(j==1)view.toggle();
                var state=view.state(mc);
                var box=state.item.getModelBoundingBox();
                if(state.item.isEmpty() || box.hasNaN() || box.getSize()<=0)
                    throw new AssertionError("No model "+piece.id()+" "+i+" "+j);
                if(j==1)view.toggle();
                count++;
            }
        }
        if(count!=603)throw new AssertionError("Unexpected preview count "+count);
        System.out.println("Verified "+count+" furniture previews.");
    }
}
