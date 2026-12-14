package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.item.VisitChecks;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

public final class RegressionChecks {
    private static CozyProfile player() {
        CozyProfile p = new CozyProfile();
        p.uuid = UUID.randomUUID().toString();
        return p;
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        if (!RegressionChecks.class.desiredAssertionStatus()) throw new AssertionError("Enable assertions");
        VisitChecks.run();
        ca.defnotean.pastelpetal.season.BoardChecks.run();
        CozyProfile a = player(), b = player();
        assert CozyProfile.rewardGift(a, b, 10);
        assert !CozyProfile.rewardGift(b, a, 10);
        for (int i = 0; i < 4; i++) assert CozyProfile.rewardGift(a, player(), 10);
        assert !CozyProfile.rewardGift(player(), a, 10);
        assert CozyProfile.rewardGift(a, b, 11);

        var manager = CozyProfileManager.class;
        var path = manager.getDeclaredField("savePath");
        path.setAccessible(true);
        var field = manager.getDeclaredField("PROFILES");
        field.setAccessible(true);
        Map<String, CozyProfile> profiles = (Map<String, CozyProfile>) field.get(null);
        var load = manager.getDeclaredMethod("loadFromDisk");
        load.setAccessible(true);
        Path dir = Files.createTempDirectory(Path.of("build"), "profiles-");
        Path file = dir.resolve("profiles.json");
        Path backup = dir.resolve("profiles.json.bak");
        path.set(null, file);
        load.invoke(null);
        String old = "{\"" + a.uuid + "\":{\"petals\":234}}";
        for (String broken : new String[]{"", "null", old.substring(0, old.length()-1), "{\"missing\":null}", "[]" + "x"}) {
            Files.writeString(file, broken);
            try {
                load.invoke(null);
                throw new AssertionError("Invalid profile accepted");
            } catch (InvocationTargetException e) {
                assert e.getCause() instanceof IllegalStateException;
            }
            CozyProfileManager.markDirty();
            assert !CozyProfileManager.saveDirty();
            assert Files.readString(file).equals(broken);
            assert profiles.isEmpty();
        }
        Files.writeString(file, old);
        load.invoke(null);
        assert profiles.get(a.uuid).petals == 234;
        assert !profiles.get(a.uuid).kitClaimed;
        a.kitClaimed = true;
        a.petals = 234;
        profiles.put(a.uuid, a);
        profiles.put(b.uuid, b);
        CozyProfileManager.markDirty();
        assert CozyProfileManager.saveDirty();
        assert Files.readString(backup).equals(old);
        profiles.clear();
        load.invoke(null);
        assert profiles.size() == 2 && profiles.get(a.uuid).kitClaimed;
        assert profiles.get(a.uuid).petals == 234;
        assert !CozyProfile.rewardGift(profiles.get(b.uuid), profiles.get(a.uuid), 11);
        String good=Files.readString(file);
        String newer=old.replace("234","842");
        Files.writeString(file,newer);
        profiles.get(a.uuid).petals=537;
        CozyProfileManager.markDirty();
        System.out.println("Expect a simulated save conflict and a recovery snapshot.");
        CozyProfileManager.checkpoint();
        assert Files.readString(file).equals(newer) && Files.readString(backup).equals(old);
        Path recovery;
        try(var snapshots=Files.list(dir)) {
            recovery=snapshots.filter(f->f.getFileName().toString().startsWith("pastelpetal-recovery-")).findFirst().orElseThrow();
        }
        var parse=manager.getDeclaredMethod("validate",String.class);
        parse.setAccessible(true);
        var recovered=(Map<String, CozyProfile>)parse.invoke(null,Files.readString(recovery));
        assert recovered.get(a.uuid).petals==537;
        Files.writeString(file,good);
        assert CozyProfileManager.saveDirty();
        assert Files.readString(backup).equals(good);
        profiles.clear();
        load.invoke(null);
        assert profiles.get(a.uuid).petals==537;
        assert Files.readString(file).contains(a.uuid);
        JournalLoadChecks.run(profiles,load,file,backup);
        System.out.println("Passed profile recovery, external edit, migration, kit, gift and visit checks.");
    }
}
