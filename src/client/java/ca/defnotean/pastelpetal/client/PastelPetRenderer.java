package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.entity.PetLife;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.client.studio.Settings;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Generic renderer for all PastelPetal companion pets, resolving textures by mob name and pastel color.
 */
public class PastelPetRenderer<T extends AbstractPastelPetEntity, M extends EntityModel<PastelPetRenderState>>
    extends MobRenderer<T, PastelPetRenderState, M> {
    private final Identifier[][] expressions=new Identifier[PastelColor.values().length][3];

    public PastelPetRenderer(EntityRendererProvider.Context context, M model, float shadowRadius, String mobName) {
        super(context, model, shadowRadius);
        for(var color:PastelColor.values()){
            String path=mobName+"_"+color.getSerializedName();
            var set=expressions[color.ordinal()];
            set[0]=Identifier.fromNamespaceAndPath("pastelpetal","textures/entity/"+path+".png");
            set[1]=Identifier.fromNamespaceAndPath("pastelpetal","textures/entity/expressions/"+path+"_sleep.png");
            set[2]=Identifier.fromNamespaceAndPath("pastelpetal","textures/entity/expressions/"+path+"_happy.png");
        }
        this.addLayer(new PetDetailLayer<>(this,mobName));
    }

    @Override
    public PastelPetRenderState createRenderState() {
        return new PastelPetRenderState();
    }

    @Override
    public void extractRenderState(T entity, PastelPetRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.color = entity.getPastelColor();
        state.activity=entity.activity();
        state.accessory=entity.accessory();
        state.coat=entity.life.coat();
        state.trait=entity.life.trait();
        state.isSitting = entity.isInSittingPose() || entity.isPassenger() || state.activity==ca.defnotean.pastelpetal.entity.PetLife.PERCH;
        state.isTamed = entity.isTame();
        state.flapTime = (entity.tickCount + partialTick) * 0.55f;
        int seed=entity.getId();
        state.reduced=(Settings.preferences.style()&32)!=0;
        boolean blink=!state.reduced && Math.floorMod(entity.tickCount+seed*29,87+Math.floorMod(seed,46))<3;
        state.expression=state.activity==PetLife.PETTED?2:state.activity==PetLife.NAP || blink?1:0;
        if(state.reduced){state.ageInTicks=0;state.flapTime=0;}
    }

    @Override
    public Identifier getTextureLocation(PastelPetRenderState state) {
        return expressions[state.color.ordinal()][state.expression];
    }
}
