package ca.defnotean.pastelpetal.journal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.List;

/** The client gets a view of the current spread. Action implementations stay on the server. */
public final class Spread {
    public static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    public static final int HOME = -1, BACK = -2, REFRESH = -3, CLOSE = -4, TRIPS = -5, FIND = -6, ORIGINS = -7;
    public static final int MIXING_ACTIVE = -8;
    /** Zero for a newly opened journal, otherwise the exact spread this answer replaces. */
    public int replyTo;
    public int id, petals, theme;
    public boolean simple, contrast, silent, home, stay, finder;
    public String title = "", heading = "", art = "meadow", sub = "", body = "", notice = "", prompt = "", preview = "", initial = "";
    public int limit;
    public long reflection;
    public int bookmark=-1,submit=-1;
    public int frame=-1;
    public int camera=-1,sketch=-1,scrapbook=-1,quilt=-1,controls=-1,gifts=-1;
    public int audition=-1;
    public int alerts;
    public Table table;
    public Mixer mixer;
    /** Inventory counts are a preview. The server checks the actual stacks again on Make. */
    public record Mixer(String code,java.util.Map<String,Integer> stock,boolean equipped,
                        boolean creative,int guest,int cards,int review) {}
    /** Only the visible faces go to a player. Answers and shuffles stay with the round. */
    public record Table(int game,List<Integer> faces,String prompt,String tip,String companion,int result,
                        int petals,boolean first,boolean perfect) {}
    public List<Entry> entries = new ArrayList<>();
    public List<Cell> grid = List.of();
    public record Cell(String item,boolean missing) {}
    public record Entry(String icon, String label, String hint, int meter, boolean enabled) {}
}
