package ca.defnotean.pastelpetal.photo;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.photo.Prints.Photo;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.maps.MapId;

public final class Albums {
    private Albums() {}
    public static void sketchpad(Desk d){
        d.page("Pocket Sketchpad",icon(Workshop.get("drawing_tablet").item()),"Pixel art",
            "Sketch a picture or start with a pattern. Finish to add a frame, save privately or share a map.","Studio");
        d.sketch();
        d.link("note","Drawing tools","Mouse and keyboard",a->{
            a.page("Drawing tools","note","16 by 16","Use the arrows and Space on the canvas or drag to draw. Right-click or Delete erases.","Shortcuts");
            a.note("star","Mirror","Draw both sides at once");
            a.note("flower","Fill","Paint one connected area");
            a.note("swatch3","Pick","Middle-click to copy an ink");
            a.note("note","Undo and redo","Ctrl + Z and Ctrl + Y");
            a.note("house","Keyboard controls","Tab to tools, Home to grid");
            a.note("gift","Patterns","Undo restores your sketch");
            a.note("camera","Sketch a copy","Available in your private album");
        });
        d.camera();
        d.link("house","Memories","Albums, prints and more",Albums::open);
    }

    public static void scraps(Desk d) {
        d.page("Scrapbook","note","On this device","Write a little story. Add two photos or drawings and choose a sticker for the page.","Your memories");
        d.scrapbook();
        d.camera();
        d.link("note","Pocket Sketchpad","Draw a picture",Albums::sketchpad);
        d.note("lock","Local pages","No pages are shared");
        d.note("star","Keep original photos","Pages remember their files");
    }
    public static void walks(Desk d) {
        d.page("Photo walks","pets","18 portraits","Open the camera and pick Photo walks. Center any animal in the viewfinder, then keep the photo to pin it.","Nature album");
        d.camera();
        d.note("star","A collage to keep","Fill any set of six portraits");
        d.link("field/rose","Insect guide","Invite a butterfly",ca.defnotean.pastelpetal.nature.FieldGuide::bugs);
        d.link("field/mouse","Woodland friends","Meet the night visitors",ca.defnotean.pastelpetal.nature.FieldGuide::woods);
        d.link("pets","Companions","Take a pet portrait",ca.defnotean.pastelpetal.entity.PetJournal::open);
        d.note("lock","Private collection","Only on this device");
        d.note("camera","Take another","Old photos stay in your album");
    }
    public static void open(Desk d) {
        d.page("Memories","camera","Your keepsakes","Open the camera for your private roll. Printing shares a map with this world. You choose who receives it.", "Photo desk");
        d.camera();
        d.link("star","My prints",d.diary().prints.size()+" recent photographs",Albums::prints);
        d.link("friends","Shared albums","One album per friendship",Albums::friends);
        d.link("note","Pocket Sketchpad","Draw your own pixel art",Albums::sketchpad);
        d.scrapbook();
        d.link("note","Send a postcard","Hold a print to include it",Mail::open);
        d.link("flower","Milestones","Your little moments",Journal::milestones);
        d.link("field/azure","Photo walks","Collect animal portraits",Albums::walks);
        var console=Workshop.get("movie_projector");
        d.link(icon(console.item()),"Movie night","Pick a film at the console",a->ca.defnotean.pastelpetal.studio.Catalogue.detail(a,console));
        d.link(icon(Workshop.get("photo_frame").item()),"Display prints","Frames and hanging strings",a -> {
            a.page("On the wall",icon(Workshop.get("photo_string").item()),"Photo gallery",
                "Use a print on a frame or string. Take it back with an empty hand. Other players can see it here.", "Designs");
            for(String id:List.of("photo_frame","photo_string")) {
                var piece=Workshop.get(id);
                a.link(icon(piece.item()),piece.name(),piece.cost()+" Petals",b -> ca.defnotean.pastelpetal.studio.Catalogue.detail(b,piece));
            }
        });
    }
    private static void prints(Desk d) {
        d.page("My prints","camera","Printed in this world","Your most recent 40 prints. Keep physical copies in a chest or frame to save them for later.", "Choose a print");
        if(d.diary().prints.isEmpty())d.camera();
        for(Photo p:d.diary().prints)d.link("camera",p.title(),"Day "+(p.day()%32+1),a -> show(a,p,null));
    }
    private static void friends(Desk d) {
        d.page("Shared albums","friends","A book for two","Choose a friend. They can accept or decline each print. Removing the friendship removes your shared pages.", "With friends");
        if(d.diary().social.friends.isEmpty())d.link("friends","Find a friend","Meet someone here",Friends::open);
        d.diary().social.friends.forEach((id,b)->{
            var person=CozyProfileManager.existing(id);
            if(person!=null)d.link("friends",person.name,b.album.size()+" photos",a -> shared(a,id));
        });
    }
    public static void shared(Desk d,String peer) {
        var person=CozyProfileManager.existing(peer);
        if(!Social.mutual(d.profile(),person)){d.page("Shared album","friends","No album","This friendship has ended.","Friends");return;}
        var pages=d.diary().social.friends.get(peer).album;
        d.page("Our album","friends",person.name,"Up to 24 prints. Each friend can remove a page. Physical prints stay in the world.", "Photographs");
        d.link("camera","Add a print","Ask before sharing",a -> pick(a,peer));
        for(Photo p:pages)d.link("camera",p.title(),p.by(),a -> show(a,p,peer));
    }
    private static void pick(Desk d,String peer) {
        d.page("Add a print","camera","Choose a photograph","Select a photograph to review it before inviting your friend.", "My prints");
        if(d.diary().prints.isEmpty())d.camera();
        for(Photo p:d.diary().prints)d.link("camera",p.title(),p.by(),a -> {
            if(!view(a,p))return;
            a.button("friends","Ask to share","Add to your shared album",() -> offer(a,peer,p));
        });
    }
    private static void offer(Desk d,String peer,Photo p) {
        var to=d.server().getPlayerList().getPlayer(UUID.fromString(peer));
        if(!Social.mutual(d.player(),to)){d.say("Invite your friend when online");return;}
        String issue=Invitations.send(d.player(),to,"Share a photo","Add “"+p.title()+"” to your shared album? You can remove it later.",
            (a,b)->add(a,b,p));
        d.say(issue==null?"Invitation sent":issue);
    }
    public static String add(ServerPlayer a,ServerPlayer b,Photo photo) {
        if(!Social.mutual(a,b) || !Social.diary(a).prints.contains(photo))return "Print unavailable";
        var x=Social.book(a).friends.get(b.getStringUUID()).album;
        var y=Social.book(b).friends.get(a.getStringUUID()).album;
        if(x.contains(photo)||y.contains(photo))return "Already in your album";
        if(x.size()>=24 || y.size()>=24)return "Album full";
        x.addFirst(photo);y.addFirst(photo);
        Social.diary(a).increment("shared_photos");Social.diary(b).increment("shared_photos");
        Social.activity(a,b,"photo");
        return null;
    }
    private static void show(Desk d,Photo photo,String peer) {
        if(peer!=null) {
            var friend=CozyProfileManager.existing(peer);
            if(!Social.mutual(d.profile(),friend) || !d.diary().social.friends.get(peer).album.contains(photo)) {
                d.page("Photograph","note","Unavailable","This page is no longer shared.","Our album");return;
            }
        }
        if(!view(d,photo))return;
        if(peer==null) {
            d.link("friends","Share it","Invite a friend",a -> {
                a.page("Share print","friends",photo.title(),"Your friend will be asked to accept this photograph.", "Invite");
                d.diary().social.friends.forEach((id,bond)->{
                    var friend=CozyProfileManager.existing(id);
                    if(friend!=null)a.button("friends",friend.name,"Send an invitation",()->offer(a,id,photo));
                });
            });
            d.link("note","Mail a print","Hold it in your hand",Mail::open);
        } else {
            d.button("home","Remove page","Remove from both albums",() -> d.confirm("note","Remove page?",
                "Both of you will lose this shared page. Physical copies remain.","Remove",() -> {
                    var friend=CozyProfileManager.existing(peer);
                    if(Social.mutual(d.profile(),friend)) {
                        d.diary().social.friends.get(peer).album.remove(photo);
                        friend.diary.social.friends.get(d.player().getStringUUID()).album.remove(photo);
                        d.changed();
                    }
                    d.back();
                }));
        }
    }
    private static boolean view(Desk d,Photo p) {
        if(!Prints.show(d.player(),new MapId(p.id()))) {
            d.page("Faded print","camera","Map unavailable","The map is missing from this world.","Albums");return false;
        }
        d.page("Photograph","print",p.by()+"  ·  Day "+(p.day()%32+1),p.title(),"Keepsake");
        d.preview(Integer.toString(p.id()));
        return true;
    }
}
