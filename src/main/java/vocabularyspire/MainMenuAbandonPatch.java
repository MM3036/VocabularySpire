package vocabularyspire;

import basemod.patches.com.megacrit.cardcrawl.saveAndContinue.SaveFile.ModSaves;
import com.evacipated.cardcrawl.modthespire.lib.LineFinder;
import com.evacipated.cardcrawl.modthespire.lib.SpireInsertLocator;
import com.evacipated.cardcrawl.modthespire.lib.SpireInsertPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.Matcher.MethodCallMatcher;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.saveAndContinue.SaveFile;
import java.util.Map;
import javassist.CtBehavior;

@SpirePatch(
   cls = "com.megacrit.cardcrawl.screens.options.ConfirmPopup",
   method = "abandonRunFromMainMenu",
   paramtypes = "com.megacrit.cardcrawl.characters.AbstractPlayer"
)
public final class MainMenuAbandonPatch {
   @SpireInsertPatch(locator = MainMenuAbandonPatch.BeforeDelete.class, localvars = "file")
   public static void Insert(Object var0, AbstractPlayer var1, SaveFile var2) {
      if (var2 != null) {
         try {
            Map var3 = ModSaves.modSaves.get(var2);
            JsonElement var4 = var3 == null ? null : (JsonElement)var3.get("VocabularySpire:journey");
            if (var4 != null && !var4.isJsonNull()) {
               VocabularySpire.abandonSavedRun(new Gson().fromJson(var4, JourneyRunSave.State.class));
            }
         } catch (LinkageError | Exception var5) {
            VocabularySpire.log("main-menu abandonment", var5);
         }
      }
   }

   public static final class BeforeDelete extends SpireInsertLocator {
      @Override
      public int[] Locate(CtBehavior var1) throws Exception {
         return LineFinder.findInOrder(var1, new MethodCallMatcher("com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue", "deleteSave"));
      }
   }
}
