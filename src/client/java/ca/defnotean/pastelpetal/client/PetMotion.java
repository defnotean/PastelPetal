package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.entity.PetLife;
import net.minecraft.client.model.geom.ModelPart;

/** Small, layered motions on top of each species' walking and sitting animation. */
final class PetMotion {
    static void apply(ModelPart root,PastelPetRenderState s) {
        ModelPart body=root.getChild("body"), head=root.getChild("head");
        float t=s.ageInTicks;
        if(body.hasChild("collar"))body.getChild("collar").visible=s.accessory==0;
        if(body.hasChild("bandana"))body.getChild("bandana").visible=s.accessory==0;
        if(body.hasChild("scarf"))body.getChild("scarf").visible=s.accessory==0;
        if(body.hasChild("ribbon"))body.getChild("ribbon").visible=s.accessory==0;
        if(head.hasChild("ear_left") && head.hasChild("ear_right")) {
            var left=head.getChild("ear_left");
            var right=head.getChild("ear_right");
            if(s.activity==PetLife.NAP) {
                left.zRot+=.55f;right.zRot-=.55f;
            }else if(s.activity==PetLife.PETTED){
                left.zRot+=.28f;right.zRot-=.28f;
            }else if(!s.reduced){
                float cycle=(t+s.coat*22)%157;
                if(cycle<10)left.zRot+=.15f*(float)Math.sin(cycle*.624f);
                if(cycle>89 && cycle<100)right.zRot-=.17f*(float)Math.sin((cycle-89)*.57f);
            }
        }
        switch(s.activity) {
            case PetLife.SNIFF -> {
                head.xRot=.64f;
                head.yRot*=.35f;
                body.xRot=.13f;
                head.zRot=(float)Math.sin(t*.65f)*.09f;
            }
            case PetLife.TWIG -> {
                head.xRot=-.18f+(float)Math.sin(t*.42f)*.06f;
                head.zRot=.1f+(float)Math.sin(t*.25f)*.075f;
                if(body.hasChild("tail"))body.getChild("tail").yRot=(float)Math.sin(t*.84f)*.74f;
            }
            case PetLife.NAP -> {
                float breath=(float)Math.sin(t*.105f)*.14f;
                boolean moose=head.hasChild("muzzle"),fairy=body.hasChild("wing_left");
                body.y=(fairy?17.78f:moose?20.71f:21.05f)+breath;
                body.xRot=0;
                body.yScale=1+breath*.25f;
                head.y=(fairy?18:moose?20.54f:head.hasChild("snout")?21.76f:22.01f)+breath;
                head.yRot=.22f;
                head.xRot=.06f;
                head.zRot=.085f;
                if(fairy) {
                    body.getChild("wing_left").yRot=-1.06f;
                    body.getChild("wing_right").yRot=1.06f;
                }
                if(body.hasChild("tail")) {
                    var tail=body.getChild("tail");
                    tail.yRot=tail.hasChild("tail_tip")?1.41f:.74f;
                    tail.xRot=.14f;
                    if(tail.hasChild("tail_tip"))tail.getChild("tail_tip").yRot=1.31f;
                }
                for (String leg:LEGS) if(root.hasChild(leg)) {
                    var part=root.getChild(leg);
                    boolean front=leg.startsWith("leg_f") || leg.startsWith("front");
                    part.xRot=front?-1.43f:-1.52f;
                    part.y=moose?21.93f:22.35f;
                    if(!front)part.x*=1.28f;
                }
            }
            case PetLife.PETTED -> {
                head.zRot=.31f+(float)Math.sin(t*.31f)*.08f;
                head.xRot=-.42f;
                body.y+=(float)Math.sin(t*.4f)*.19f;
            }
            case PetLife.PLAY -> {
                head.xRot+=(float)Math.sin(t*.41f)*.22f;
                head.zRot=(float)Math.cos(t*.29f)*.18f;
                if(body.hasChild("tail"))body.getChild("tail").yRot=(float)Math.sin(t*.81f)*.68f;
            }
            case PetLife.STRETCH -> {
                body.xRot=.27f;
                head.y+=1.06f;
                head.xRot=-.43f;
                for (String leg:FRONT) if (root.hasChild(leg))root.getChild(leg).xRot=-1.02f;
            }
            case PetLife.SCRATCH -> {
                body.xRot=-.44f;
                for (String leg:FRONT) if (root.hasChild(leg))
                    root.getChild(leg).xRot=-1.44f+(float)Math.sin(t*.8f+(leg.endsWith("l")?0:3.14))*.45f;
            }
            default -> {
                if (s.trait==PetLife.Trait.SHY)head.xRot+=.13f;
                if (s.trait==PetLife.Trait.CLINGY)head.zRot=(float)Math.sin(t*.07f)*.12f;
                if (s.trait==PetLife.Trait.MISCHIEF && body.hasChild("tail"))body.getChild("tail").yRot+=(float)Math.sin(t*.33f)*.22f;
            }
        }
    }
    static final String[] FRONT={"leg_fl","leg_fr","front_leg_l","front_leg_r"};
    static final String[] LEGS={"leg_fl","leg_fr","front_leg_l","front_leg_r","leg_bl","leg_br","back_leg_l","back_leg_r"};
}
