package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.block.PastelColor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Shared render state for all PastelPetal companion pets.
 */
public class PastelPetRenderState extends LivingEntityRenderState {
    public int activity, accessory, coat, expression;
    public boolean reduced;
    public ca.defnotean.pastelpetal.entity.PetLife.Trait trait;
    public PastelColor color = PastelColor.SAKURA;
    public boolean isSitting = false;
    public boolean isTamed = false;
    public float flapTime = 0.0f;
}
