package ca.defnotean.pastelpetal.petalborn;

import java.util.List;

/** The appearance bits are separate from the outfit, equipment and progression. */
public final class Traits {
    private Traits(){}
    public enum Slot {
        WINGS("Wings","None","Petals","Dragonfly","Butterfly","Moon moth","Little clouds","Crystal fan","Star feathers"),
        EARS("Ears","None","Cat","Fox","Fawn","Otter","Petal","Fin","Bee feelers"),
        TAIL("Tail","None","Cat","Fox","Three tails","River","Siren","Fawn","Ribbon"),
        ANTLERS("Antlers","None","Sprouts","Flowering","Fine branches","Crystal","Moon","Mushroom","Aurora"),
        MARKS("Glow marks","None","Freckles","Star dust","Ripples","Whiskers","Vines","Honeycomb","Facets"),
        COLOR("Color","Rose","Moonlit","Pearl","Clover","Star blue","Lilac","Jam","Foxfire",
            "Honey","Quartz","Cloud","Sage","Chestnut","Mothlight","Lagoon","Northern sky");
        public final String title;
        public final List<String> choices;
        Slot(String title,String...choices){this.title=title;this.choices=List.of(choices);}
        public int index(int style){return (style>>>(3*ordinal()))&(choices.size()-1);}
        public String worn(int style){return choices.get(index(style));}
        public String icon(int id){
            if(this==COLOR)return "origins/tint_"+id;
            if(id==0)return "origins/traits/none";
            return "origins/traits/"+name().toLowerCase(java.util.Locale.ROOT)+"_"+id;
        }
        public String sample(int style){
            int id=index(style);
            return icon(this==COLOR?id:Math.max(1,id));
        }
        public int with(int style,int id) {
            if(id<0 || id>=choices.size())throw new IllegalArgumentException(title);
            int bit=ordinal()*3,mask=(choices.size()-1)<<bit;
            return (style&~mask)|(id<<bit);
        }
    }
    public static final int MASK=(1<<19)-1;
    public static boolean valid(int style){return style>=0 && style<=MASK;}
    private static int design(int wings,int ears,int tail,int antlers,int marks){
        return wings|(ears<<3)|(tail<<6)|(antlers<<9)|(marks<<12);
    }
    public static int preset(Origin o,boolean moon){
        int style=switch(o){
            case FAIRY->design(1,5,0,1,1);
            case FELINE->design(0,1,1,0,4);
            case SIREN->design(0,6,5,0,3);
            case SPRITE->design(2,5,6,6,5);
            case CELESTIAL->design(7,0,0,5,2);
            case DREAM->design(3,0,7,0,2);
            case SUGAR->design(0,0,7,0,1);
            case KITSUNE->design(0,2,3,0,4);
            case HONEY->design(2,7,0,0,6);
            case CRYSTAL->design(6,0,0,4,7);
            case CLOUD->design(5,0,0,0,3);
            case WITCH->design(0,0,0,2,5);
            case HUMAN->0;
            case MOTH->design(4,7,7,0,2);
            case OTTER->design(0,4,4,0,4);
            case STAG->design(0,3,6,7,2);
        };
        return Slot.COLOR.with(style,(o.ordinal()+(moon?5:0))%16);
    }
    private static final int[] DEEP={0xb43f69,0x4a3865,0x11667f,0x326441,0x383e89,0x653582,0x9a324e,0xad3c22,
        0x824627,0x604290,0x4772a5,0x35514c,0x803e2c,0x82426b,0x246c69,0x3a4279};
    private static final int[] MAIN={0xfc839d,0x9074ba,0x40c6c5,0x85bc58,0x6c83ee,0xb88df9,0xeb6487,0xf28042,
        0xffb62f,0xba82f7,0xb3daff,0x71b392,0xc07a4d,0xe793a0,0x53b9ad,0x4dccbb};
    private static final int[] LIGHT={0xffedcf,0xffdf98,0xc0fff2,0xffeaad,0xffed94,0xffd7e9,0xfff2c3,0xffedca,
        0xffeda4,0xe7faff,0xfff9e4,0xfde5bc,0xffe2ba,0xffdf81,0xf9d29b,0xf6beff};
    public static int color(int style,int shade){
        return 0xff000000|(shade<0?DEEP:shade>0?LIGHT:MAIN)[Slot.COLOR.index(style)];
    }
}
