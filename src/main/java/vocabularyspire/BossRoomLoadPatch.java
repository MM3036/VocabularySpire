package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.megacrit.cardcrawl.saveAndContinue.SaveFile;
import java.util.ArrayList;

@SpirePatch(cls = "com.megacrit.cardcrawl.dungeons.AbstractDungeon", method = "loadSave", paramtypez = {SaveFile.class})
public final class BossRoomLoadPatch {
    @SpirePrefixPatch
    public static void Prefix(Object dungeon, SaveFile save) {
        if (save == null || !save.post_combat || save.boss == null || save.boss.isEmpty()
                || !"com.megacrit.cardcrawl.rooms.MonsterRoomBoss".equals(save.current_room)) return;

        ArrayList<String> bosses = new ArrayList<>();
        bosses.add(save.boss);
        if (save.boss_list != null) bosses.addAll(save.boss_list);
        save.boss_list = bosses;
    }
}
