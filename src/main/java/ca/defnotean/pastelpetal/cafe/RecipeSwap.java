package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Diary;
import ca.defnotean.pastelpetal.social.Mail;
import java.util.LinkedHashSet;
import net.minecraft.server.level.ServerPlayer;

/** Learn the public ingredients, proportions and presentation. Dedications and private names stay private. */
public final class RecipeSwap {
    private RecipeSwap(){}
    static String name(Diary diary,Design recipe){
        return diary.recipeNames.getOrDefault(recipe.code(),recipe.name());
    }
    static String description(Diary diary,Design recipe){
        return (diary.recipeNames.containsKey(recipe.code())?recipe.name()+" · ":"")+recipe.detail();
    }
    static boolean save(Diary diary,Design recipe,String nickname){
        String title=Desk.clean(nickname,30);
        String code=recipe.code();
        if(!diary.recipes.contains(code)){
            if(diary.recipes.size()>=32)return false;
            diary.recipes.add(code);
        }
        if(title.isEmpty() || title.equals(recipe.name()))diary.recipeNames.remove(code);
        else diary.recipeNames.put(code,title);
        return true;
    }
    static void forget(Diary diary,Design recipe){
        diary.recipes.remove(recipe.code());
        diary.recipeNames.remove(recipe.code());
    }
    static void favorite(Desk d,Design recipe){
        var diary=d.diary();
        boolean saved=diary.recipes.contains(recipe.code());
        boolean named=diary.recipeNames.containsKey(recipe.code());
        if(!saved)d.button("star","Save favorite",recipe.name(),()->{
            if(!save(diary,recipe,"")){d.say("All 32 recipe cards are full");return;}
            d.changed();d.say("Saved to the cookbook");
        });
        d.link("note",named?"Rename favorite":"Name recipe","Private cookbook name",a->label(a,recipe));
        if(saved)d.button("star","Remove favorite",name(diary,recipe),()->{
            if(named)d.confirm(recipe.icon(),"Remove favorite","Forget this recipe and its private name? Your treats stay in your bag.",
                "Remove recipe",()->{forget(diary,recipe);d.changed();d.say("Removed from favorites");});
            else {forget(diary,recipe);d.changed();d.say("Removed from favorites");}
        });
    }
    private static void label(Desk d,Design recipe){
        String before=d.diary().recipeNames.getOrDefault(recipe.code(),"");
        d.page("Recipe card",recipe.icon(),recipe.name(),
            "Give this favorite a private name. It stays in your cookbook, even when you give away the treat.","My name");
        d.field("My recipe name",30,before);
        d.submitOnEnter();
        d.button("note","Save name","Add to my favorites",()->{
            if(d.input().isBlank()){d.say("Write a name first");return;}
            if(!save(d.diary(),recipe,d.input())){d.say("All 32 recipe cards are full");return;}
            d.changed();d.back();d.say("Recipe card saved");
        });
        if(!before.isEmpty())d.button("star","Use original name",recipe.name(),()->{
            d.diary().recipeNames.remove(recipe.code());
            d.changed();d.back();d.say("Original name restored");
        });
    }

    static LinkedHashSet<Design> bag(ServerPlayer p){
        var seen=new LinkedHashSet<Design>();
        for(var stack:p.getInventory().getNonEquipmentItems()){
            if(stack.isEmpty())continue;
            Design design=Design.read(stack);
            if(design!=null)seen.add(design);
        }
        return seen;
    }
    public static void open(Desk d){
        var samples=bag(d.player());
        d.page("Recipe swap","coffee","From my bag",
            "Study a custom drink or cake from a friend or café. Unwrap boxed treats first. You keep the original.","Recipes");
        for(var recipe:samples){
            boolean known=d.diary().recipes.contains(recipe.code());
            d.link(recipe.icon(),name(d.diary(),recipe),(known?"★  ":"")+
                (recipe.blend()!=null?recipe.cardHint():description(d.diary(),recipe)),a->sample(a,recipe));
        }
        if(samples.isEmpty())d.note("bag","No custom treats","Check your main bag and hotbar");
        d.link("star","My favorites","Find my recipe cards",Cookbook::favorites);
        d.link("friends","Share a special","Send a real treat by mail",a->{
            a.page("Share a special","gift","A recipe to take home",
                "Hold a custom drink or cake in your main hand. Mail one as a gift. Your friend can keep the recipe from Recipe swap.","Send a treat");
            a.link("note","Mailbox","Write a letter and add a gift",Mail::open);
            a.link("coffee","Drink studio","Make a drink",b->Cookbook.studio(b,new Design(true)));
            a.link("flower","Cake studio","Decorate a cake",b->Cookbook.studio(b,new Design(false)));
        });
    }
    private static void sample(Desk d,Design recipe){
        if(!bag(d.player()).contains(recipe)){
            d.page("Recipe swap","bag","Treat moved","Put the original back in your main inventory to study it.","Back to my bag");
            d.button("bag","Check again","Look for the same design",()->{});
            return;
        }
        d.page(name(d.diary(),recipe),recipe.icon(),"Recipe swap",description(d.diary(),recipe),"My copy");
        boolean known=d.diary().recipes.contains(recipe.code());
        if(!known)d.button("star","Keep recipe","Save without eating it",()->{
            if(!bag(d.player()).contains(recipe)){d.say("The treat moved");return;}
            if(!save(d.diary(),recipe,"")){d.say("All 32 recipe cards are full");return;}
            d.changed();d.say("Recipe saved · Treat kept");
        });
        else d.note("star","Saved to favorites","The original is still yours");
        d.link(recipe.icon(),"Try a variation",recipe.name(),a->Cookbook.studio(a,recipe));
        if(known)d.link("note","Name recipe","Private cookbook name",a->label(a,recipe));
        d.link("star","My favorites","All my recipes",Cookbook::favorites);
    }
}
