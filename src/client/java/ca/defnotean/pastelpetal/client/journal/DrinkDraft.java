package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.cafe.Blend.Finish;
import ca.defnotean.pastelpetal.cafe.Blend.Flavor;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import java.util.ArrayList;
import java.util.List;

/** Local, reversible measures. Only a complete recipe code can leave the counter. */
final class DrinkDraft {
    private final List<Flavor> pours=new ArrayList<>(Blend.MEASURES);
    private boolean flipped;
    private Design options;
    private Finish technique=Finish.LAYER;
    private Design recipe;
    DrinkDraft(String code){
        var initial=Design.parse(code);
        options=initial==null || !initial.drink()?new Design(true):initial;
        var blend=options.blend();
        if(blend!=null){
            for(int i=0;i<Blend.MEASURES;i++)pours.add(i<blend.parts()?blend.first():blend.second());
            technique=blend.finish();
        }
        update();
    }

    int size(){return pours.size();}
    boolean full(){return size()==Blend.MEASURES;}
    Flavor measure(int i){return pours.get(i);}
    Flavor first(){
        if(pours.isEmpty())return null;
        return flipped?other():pours.getFirst();
    }
    Flavor second(){return flipped?pours.getFirst():other();}
    private Flavor other(){
        for(Flavor f:pours)if(f!=pours.getFirst())return f;
        return null;
    }
    int amount(Flavor flavor){
        int n=0;
        for(var poured:pours)if(poured==flavor)n++;
        return n;
    }
    String blocked(Flavor f){
        if(full())return "Glass full · Undo to change";
        if(other()!=null && amount(f)==0)return "Two flavors per drink";
        if(amount(f)==Blend.MEASURES-1)return "Choose a second flavor";
        return "";
    }
    boolean pour(Flavor f){
        if(!blocked(f).isEmpty())return false;
        pours.add(f);
        update();
        return true;
    }
    void undo(){
        if(!pours.isEmpty())pours.removeLast();
        flipped=false;
        update();
    }
    void clear(){
        pours.clear();
        flipped=false;
        update();
    }
    void flip(){
        if(!full())return;
        flipped=!flipped;
        update();
    }
    void select(int layer,String key){
        if(layer<1 || layer>3)throw new IllegalArgumentException("Not a glass option");
        options=options.change(layer,key);
        update();
    }
    void blend(Finish finish){technique=finish;update();}
    Finish finish(){return technique;}
    Recipes.Choice option(int i){return options.choice(i);}
    String base(){return options.keys().get(1);}
    String top(){return options.keys().get(2);}
    String cup(){return options.keys().get(3);}
    Design recipe(){return recipe;}
    private void update(){
        recipe=full()?new Blend(first(),second(),amount(first()),technique).design(base(),top(),cup()):null;
    }
    String measures(){
        if(pours.isEmpty())return "Choose two syrups";
        String a=amount(first())+" "+first().label();
        return second()==null?a:a+" + "+amount(second())+" "+second().label();
    }
}
