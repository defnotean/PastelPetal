package ca.defnotean.pastelpetal.petalborn;

import java.util.*;

/**
 * Stable identifiers live in the profile. Only the matching client and server use
 * the compact ordinal for drawing. Each chapter is earned with a real action.
 */
public enum Origin {
    FAIRY("blossom","Blossom Fairy","The garden in the air",
        "A dandelion seed lands in your palm. It wants a garden high enough to see the sunrise.",
        "Flutter in the air","Grow a wildflower","Your wings scatter petals as you travel.",
        "Wet wings cannot flutter","Slow falls and luck",
        leaf("Lift the seed","Flutter after jumping","Jump, then use Flutter before you land.","Your feet leave the path. The seed is much braver than you expected."),
        leaf("Make a landing","Plant a wildflower","Grow a flower on an open block of grass or moss.","One small flower opens like an umbrella. The seed takes shelter."),
        leaf("Ride the wind","Glide four blocks","Glide four blocks from a flutter before touching down.","Over the fence, the first ray of daylight finds you."),
        leaf("Three colors","Grow three flower types","Grow three different flowers. Choose them under Garden colors.","Three flowers face the sunrise. Between them, a tiny dandelion has come up.")),
    FELINE("feline","Moonlit Feline","Where the roof tiles end",
        "A chalk pawprint on the windowsill points straight up. There is room on the roof for two.",
        "Curl up or stretch","Sing to the moon","Climb against a wall by holding Jump. See in the dark and land softly.",
        "Wet paws cannot climb","Night vision and speed",
        leaf("Up the wall","Climb two blocks","Hold Jump while walking into a wall. Climb two blocks.","There’s another pawprint beneath the eaves. Then a little chalk arrow."),
        leaf("Four paws","Fall three blocks","Land on dry ground after falling at least three blocks.","You make less sound than a leaf. A bell answers from the roof."),
        leaf("A round cushion","Nap for three seconds","On firm ground, curl up. Stay still for three seconds.","Something warm leans against your back. The bell goes quiet."),
        leaf("Duet","Sing under the stars","Sing outdoors at night, under open sky.","A second voice joins yours. In the morning there are two sets of prints.")),
    SIREN("siren","Pearl Siren","The listening shell",
        "A shell holds a single note. Follow it under the surface to find the rest of the song.",
        "Sing a ripple","Ride a current","Breathe underwater. Your fin follows each swimming stroke.",
        "Songs need deep water","Breathe and swim swiftly",
        leaf("Below the mirror","Dive for four seconds","Keep your head underwater for four seconds.","The note splits into two. One is your heartbeat."),
        leaf("Call and answer","Sing in water","Sing in water. Listen to the returning ripple.","A circle widens across the surface. A smaller one is coming back."),
        leaf("In the current","Ride a current","Face an open stretch of water and ride a current.","The river bends. For a moment your shadow has a tail of its own."),
        leaf("A pearl of song","Sing over sand or clay","Sing underwater above sand, clay or gravel.","A pearl settles into the shell. Now it hums wherever you take it.")),
    SPRITE("sprite","Woodland Sprite","Under the roots",
        "A tiny door is hiding in a tree root. Beside it, someone has set out four acorn cups.",
        "Listen for mushrooms","Tend a growing plant","Feed a woodland visitor to earn a friend you can call back.",
        "Bare stone muffles the forest","Haste and a little healing",
        leaf("Knock twice","Listen by a tree","Listen on soil beneath a tree or beside a log.","Someone knocks back. Little caps tremble in the leaf litter."),
        leaf("The missing stool","Find a golden morel","Find the glimmer among the mushrooms and use Listen beside it.","A speckled cap unfolds into a stool. It is just your size."),
        leaf("Garden guest","Tend a young crop","Tend an immature crop or a window box.","The stems lean toward the door. One has a note tied to it."),
        leaf("One more cup","Feed a woodland friend","Feed a woodland friend its favorite snack. Check the field guide.","The fourth cup is yours. Someone remembered exactly how you take your tea.")),
    CELESTIAL("celestial","Celestial","A letter from the sky",
        "Starlight spells a name on the ground, one letter short. A tiny envelope waits between the lines.",
        "Trace the sky","Make a falling-star wish","Moonlight slowly restores your health under a clear sky.",
        "Clouds interrupt moonlight","Regeneration and luck",
        leaf("Silver ink","Bask for five seconds","Stand outdoors under a clear night sky for five seconds.","The ground shines like paper. Your shadow is full of stars."),
        leaf("Follow the line","Trace a constellation","Look up at night and trace a constellation.","The first sign folds itself into the envelope."),
        leaf("Write a wish","Wish on a star","Choose a wish in your origin book, then call a falling star at night.","The letter takes flight. Its tail of light hangs in the air."),
        leaf("Three signatures","Trace three bearings","Trace three different bearings with your star magic.","Three signs crowd around the last letter. The name is yours.")),
    DREAM("dream","Dreamweaver","The butterfly post",
        "A butterfly slips out of the seam of your pillow. A folded dream hangs from its feet.",
        "Call a butterfly","Weave a dream by a bed","Sleep for a dream. Friends who sleep nearby share a morning blessing.",
        "Dreams need a quiet roof","Slow falls and golden hearts",
        leaf("Open the window","Call a butterfly","Call a butterfly companion.","A tiny courier lands on your shoulder. Its bag is heavy with dreams."),
        leaf("Make a nest","Weave a dream","Weave near a bed. A daytime nap works too.","The bedsheet becomes a sea. The pillow is an island."),
        leaf("A fork in the dream","Open a dream door","Choose a route in Last dream after sleeping or weaving.","You follow the courier through a door that looks like a moon."),
        leaf("A waking delivery","Deliver the letter","Call your butterfly near the place your dream describes.","By daylight the letter is blank. Your butterfly is sleeping in the fold.")),
    SUGAR("sugar","Sugarwitch","A recipe in invisible ink",
        "The last page of the cookbook smells of toasted sugar. Four rings mark where a teacup used to sit.",
        "Open the sugar kitchen","Enchant a baked treat","Prepare sweets, sparkling brews and a signature dessert only a Sugarwitch can make.",
        "Hot ovens need cooling","A snack and higher jumps",
        leaf("A spoonful","Bake a Cloud Meringue","Bake a Cloud Meringue at a Sugar Oven.","Powdered sugar catches in the letters of a forgotten recipe."),
        leaf("Bubbles","Brew a Moon Soda","Brew a Moon Soda at the Little Espresso Bar.","The drink fizzes in time with the kettle. A second line appears."),
        leaf("Last touch","Enchant a pastry","Hold a plain baked pastry from the Cookbook and enchant it.","The crumbs spell out a name you recognize."),
        leaf("The final line","Make a Starlace Parfait","Prepare a Starlace Parfait at an Icing Turntable.","The recipe ends with your own handwriting. You leave the next page blank.")),
    KITSUNE("kitsune","Kitsune","Nine lights at the gate",
        "There is a fox on the other side of your reflection. It has borrowed your scarf.",
        "Take fox form or turn back","Send out playful doubles","Float lantern flames around a fox. Use your gift in midair to pounce.",
        "Water scatters your doubles","Speed and luck",
        leaf("Swap places","Become a fox","Take fox form while standing on the ground.","In the glass, someone with your face waves a paw."),
        leaf("Over the hedge","Pounce in midair","Jump as a fox and pounce forward.","The scarf streams out behind you. So do several tails."),
        leaf("Who’s who?","Call your doubles","Make two fox doubles while in fox form.","Three foxes dash through the gate. Even the lanterns look confused."),
        leaf("Back through the gate","Run out and back","Run four blocks from your doubles, then return to their starting spot before they fade.","The other fox returns your scarf. It has stitched nine little lights along the hem.")),
    HONEY("honey","Honeykeeper","A route through the roses",
        "One bee has missed the morning flight. Show her a path she can follow home.",
        "Call a bee or collect pollen","Pollinate or harvest","Visit different flowers. Your bee carries pollen and fills a tiny honeycomb.",
        "Your bee shelters in rain","A snack and golden hearts",
        leaf("Say hello","Call a bee","Call a bee while looking away from a flower.","A tiny pair of wings makes a surprisingly loud hello."),
        leaf("The first stop","Collect pollen","Face a flower and gather its pollen.","Golden socks! She lifts one foot for you to admire."),
        leaf("Pass it on","Pollinate a plant","Use pollen to help another flower or an unripe crop.","A blossom opens. A second bee peeks out."),
        leaf("Bring a bottle","Bottle some honey","Harvest honey with a bottle at a full hive or after three kinds of flower.","The first bee knows her way home now. Sometimes she takes the long way round.")),
    CRYSTAL("crystal","Crystalborn","The singing geode",
        "Put your ear to the cave wall. Far below, a crystal sings one note out of tune.",
        "Listen for gemstones","Cut a crystal","See clearly underground. Follow a chime to an exposed vein and shape glowing ornaments.",
        "Chime only in shade or at night","Night vision and haste",
        leaf("Sound the stone","Listen underground","Listen underground, below sea level or under a stone roof.","The note travels through the stone and up into the soles of your feet."),
        leaf("A second voice","Find an exposed vein","Listen near an exposed ore or amethyst block.","A little choir answers. The high voice needs a place to sing."),
        leaf("Take a facet","Cut with glass","Face the vein at close range and cut a crystal with a piece of glass.","You catch the note inside the glass. It keeps the color of the stone."),
        leaf("Light in the dark","Place an ornament","Place a crystal ornament from your lapidary page.","The singing geode falls into tune. Your little lamp keeps the high part.")),
    CLOUD("cloud","Cloudkin","A pocketful of weather",
        "A cloud no bigger than a lamb has fallen into the yard. It cannot remember how it got up there.",
        "Make a cloud step","Call the chosen weather","Hold Jump while falling to drift. Choose a little shower, sunbreak or flurry.",
        "Cloud steps need space","Slow falls and higher jumps",
        leaf("A step of air","Make a cloud step","Make a miniature cloud under your feet.","Your cloud grows a curly tail. It might have been a lamb after all."),
        leaf("A slow descent","Drift for a second","Hold Jump and drift down for a full second.","You float like two dandelion seeds. The ground takes its time."),
        leaf("Water the garden","Shower a crop","Choose a Shower, then call it over a young crop or window box.","The cloud gives up a little rain. A green shoot waves back."),
        leaf("A break in the clouds","Call a Sunbreak","Choose Sunbreak and call it outside.","The cloud rises, very slowly. It has left you a piece of the sky.")),
    WITCH("cottage","Cottage Witch","The house that sneezed",
        "The floorboards creak. The kettle whistles. Then the whole house gives a tremendous sneeze.",
        "Open the herb basket","Bless a garden","Brew remedies, coax a crop through several stages and weave a protective hearth charm.",
        "Charms like a roof overhead","Resistance and a poison cure",
        leaf("A little medicine","Brew a Meadow Tonic","Prepare a Meadow Tonic from the herb basket.","The house drinks through its roots. The floorboards stop shivering."),
        leaf("Fresh ingredients","Bless a garden","Bless an unripe crop or window box.","The windows fill with leaves. Something in the attic sighs."),
        leaf("Tie the knot","Weave a Hearth Knot","Weave a Hearth Knot with the herb basket.","You tie up three good things. Light, warmth and a familiar smell."),
        leaf("Hang it at home","Wake your charm","Place the Hearth Knot and wake it with an empty hand.","The house lets out one last breath. At last it sounds like someone asleep.")),
    HUMAN("human","Human","The open door",
        "You have a pencil, a pocket full of odds and ends and a good idea for a place to spend the afternoon.",
        "Use a traveling workbench","Open your sewing basket","Craft on the road. Each new friendship activity earns an extra point for both of you.",
        "Craft on steady ground","Haste and speed",
        leaf("On the road","Open your workbench","Open your traveling workbench.","The table unfolds. A small drawing is tucked between the hinges."),
        leaf("Use what you have","Sew a cushion","Make a cushion from any wool in your sewing basket.","The sketch is of a room with a cushion by the fire."),
        leaf("Make a place","Place furniture","Place your new cushion or any piece from Interiors.","The room in the sketch begins to look familiar."),
        leaf("Someone to welcome","Show a little affection","Hug a plushie, pet a companion or share an activity with a friend.","There is still a place by the fire. You leave the door open.")),
    MOTH("moth","Lantern Moth","The way home",
        "The old lantern only lights up for people who have been lost. Tonight it shines for you.",
        "Mark a trailhead","Light the way back","Your antennae remember a home light. Glide gently while the trail is lit.",
        "Rain dims the trail","Night vision and slow falls",
        leaf("Set a light","Mark a trailhead","Mark a spot on solid ground.","The first lantern lifts its head. A little strand of light stays behind."),
        leaf("Out of sight","Walk twelve blocks","Walk at least twelve blocks from your trailhead.","The light slips behind a tree. The strand stretches and stretches."),
        leaf("On the thread","Light the trail","Call a trail from at least twelve blocks away.","Dots of honey-colored light appear along the thread."),
        leaf("Safe return","Follow the trail home","Return to within two blocks on the lit trail.","Someone has hung a new lantern beside yours. A small moth sleeps inside.")),
    OTTER("otter","River Otter","Three skips and a splash",
        "A flat stone in your pocket has a drawing of a river on it. It would like to go back.",
        "Slide or dive for shells","Skip a river stone","Skim water, find shells on the bottom and see how far a pebble will go.",
        "Slides start in water","Swift swimming and speed",
        leaf("Take a running start","Slide across water","Slide across open water.","Your whiskers part the river. The flat stone rattles in your pocket."),
        leaf("Under the surface","Dive for a shell","Dive and search near a riverbed for a shell.","An empty shell holds the sound of a stone landing."),
        leaf("First bounce","Skip a stone","Aim across open water and skip a stone.","One small ring spreads the width of the river."),
        leaf("Three rings","Skip three times","Skip a stone three times in one throw. Aim almost level over a long pool.","Three rings meet on the other shore. An otter waves a flat stone at you.")),
    STAG("stag","Aurora Stag","The orchard of stars",
        "A tiny star hangs from a branch. Each time the wind moves it, an orchard appears in the sky.",
        "Bound through the air","Raise an aurora arch","Spring into a luminous stride. Your arch blesses nearby saplings and seedlings.",
        "Daylight softens the arch","Speed and higher jumps",
        leaf("The first bound","Leap forward","Bound forward from the ground.","A silver print appears under each hoof. The first tree wakes."),
        leaf("Make an arch","Raise an arch","Raise a ribbon of light under open sky.","The wind threads a ribbon through your antlers."),
        leaf("Light the leaves","Grow under the arch","Raise an arch over a sapling, an unripe crop or a window box.","The smallest leaf catches a little piece of sky."),
        leaf("A midnight crossing","Leap through at night","Bound through your arch at night.","On the far side, a star falls into your hands. It is warm and smells of apples."));

    public record Leaf(String title,String summary,String hint,String story) {}
    public static final List<Origin> ALL=List.of(values());
    public static final int OPEN=13;
    public static final List<String> STAGES=List.of("Awake","Rooted","In bloom","Flourishing","Radiant");
    public final String id,title,book,prologue,main,second,passive,weakness,duet;
    public final List<Leaf> leaves;
    Origin(String id,String title,String book,String prologue,String main,String second,String passive,
           String weakness,String duet,Leaf...leaves) {
        this.id=id;this.title=title;this.book=book;this.prologue=prologue;
        this.main=main;this.second=second;this.passive=passive;this.weakness=weakness;this.duet=duet;
        this.leaves=List.of(leaves);
        if(this.leaves.size()!=4)throw new IllegalArgumentException(id);
    }
    public static Origin find(String key){
        for(var type:ALL)if(type.id.equals(key))return type;
        return null;
    }
    public static Origin at(int index){return index<0 || index>=ALL.size()?null:ALL.get(index);}
    public boolean secret(){return ordinal()>=OPEN;}
    public String art(){return "origins/"+id;}
    public String seal(){return "origins/"+id+"_seal";}
    public String form(){
        return switch(this){
            case FAIRY -> "Rosebell";
            case FELINE -> "Moon shawl";
            case SIREN -> "Tide dancer";
            case SPRITE -> "Acorn keeper";
            case CELESTIAL -> "Little galaxy";
            case DREAM -> "Silk monarch";
            case SUGAR -> "Sugar plum";
            case KITSUNE -> "Firelight";
            case HONEY -> "Queen bee";
            case CRYSTAL -> "Prism choir";
            case CLOUD -> "Rainmaker";
            case WITCH -> "Hedgerow";
            case HUMAN -> "Wayfarer";
            case MOTH -> "Beacon";
            case OTTER -> "River runner";
            case STAG -> "Dancing lights";
        };
    }
    private static Leaf leaf(String title,String summary,String hint,String story){return new Leaf(title,summary,hint,story);}
}
