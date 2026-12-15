package vocabularyspire;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

final class EnemyPressure {
   private final Overlay ui;
   private final IdentityHashMap<Object, Integer> applied = new IdentityHashMap<>();
   private final Set<String> reported = new HashSet<>();
   private AbstractRoom room;
   private EnemyPressure.Snapshot snapshot;

   EnemyPressure(Overlay var1) {
      this.ui = var1;
   }

   static boolean scoreGuideEquipped() {
      try {
         Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
         Object player = dungeon.getField("player").get(null);
         if (player == null) return false;
         Object relics = player.getClass().getField("relics").get(player);
         if (!(relics instanceof Iterable<?>)) return false;
         for (Object relic : (Iterable<?>) relics) {
            Object id = relic.getClass().getField("relicId").get(relic);
            if (LessonRelic.GUIDE_ID.equals(String.valueOf(id))) return true;
         }
      } catch (LinkageError | Exception ignored) {
      }
      return false;
   }

   void reset() {
      this.room = null;
      this.snapshot = null;
      this.applied.clear();
      this.reported.clear();
   }

   static AbstractRoom activeRoom() {
      try {
         Class<?> game = Class.forName("com.megacrit.cardcrawl.core.CardCrawlGame");
         Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
         if (!"GAMEPLAY".equals(String.valueOf(game.getField("mode").get(null)))
            || dungeon.getField("player").get(null) == null || dungeon.getMethod("getCurrMapNode").invoke(null) == null) return null;
         Object current = dungeon.getMethod("getCurrRoom").invoke(null);
         if (current instanceof AbstractRoom) {
            AbstractRoom candidate = (AbstractRoom) current;
            if (candidate.phase == AbstractRoom.RoomPhase.COMBAT && !candidate.isBattleOver) return candidate;
         }
      } catch (ReflectiveOperationException | LinkageError ignored) {
         // The room may be missing during a run or screen transition.
      }
      return null;
   }

   boolean tracks(AbstractRoom current) {
      return current != null && this.room == current && this.snapshot != null;
   }

   Snapshot snapshot() {
      return this.tracks(activeRoom()) ? this.snapshot : null;
   }

   void start(AbstractRoom current) throws Exception {
      if (this.tracks(current)) return;
      JourneyRunSave.State state = this.ui.journey.run.state();
      Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
      int act = dungeon.getField("actNum").getInt(null);
      String battleKey = act + ":" + dungeon.getField("floorNum").getInt(null);
      Snapshot next = state.battlePressure;
      if (!battleKey.equals(state.pressureBattle) || next == null) {
         RoomChallenge review = state.roomReview;
         boolean reviewed = this.ui.storage.rooms && review != null && battleKey.equals(review.roomKey) && review.finished();
         int correct = reviewed ? review.correct() : 0;
         next = new Snapshot(this.ui.course(), state.pressure, act, correct, reviewed && review.mistakes() == 0, scoreGuideEquipped());
         JourneyRunSave.State update = this.ui.journey.run.copy();
         update.pressureBattle = battleKey;
         update.battlePressure = next;
         this.ui.journey.run.commit(update);
      }
      this.room = current;
      this.snapshot = next;
      this.applied.clear();
      this.reported.clear();
      if (next.atTwo > 0) this.ui.firstPressureNotice();
      this.applyToCurrentMonsters();
   }

   void tick() {
      if (this.room == null) return;
      if (!this.tracks(activeRoom())) {
         this.reset();
         return;
      }
      this.applyToCurrentMonsters();
   }

   boolean cardLimitReached(Object card) {
      Snapshot current = this.snapshot();
      if (current == null || current.cardLimit == 0 || this.ui.learningEnded()) return false;
      try {
         Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
         Object actions = dungeon.getField("actionManager").get(null);
         if (actions == null) return false;
         Collection<?> played = (Collection<?>) actions.getClass().getField("cardsPlayedThisTurn").get(actions);
         if (played.size() < current.cardLimit) return false;
         card.getClass().getField("cantUseMessage").set(card, "第四幕挑战：本回合最多打出" + current.cardLimit + "张牌");
         return true;
      } catch (LinkageError | Exception error) {
         this.report("turn card limit", error);
         return false;
      }
   }

   private void applyToCurrentMonsters() {
      try {
         Class var1 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
         Object var2 = var1.getMethod("getMonsters").invoke(null);
         if (var2 == null) {
            return;
         }

         Object var3 = var1.getField("player").get(null);
         if (var3 == null) {
            return;
         }

         for (Object var4 : (Iterable)var2.getClass().getField("monsters").get(var2)) {
            if (!flag(var4, "isDead") && !flag(var4, "isDying") && !flag(var4, "isEscaping")) {
               this.grant(var4, var3, "PlatedArmorPower", this.snapshot.plated, 1);
               this.grant(var4, var3, "MetallicizePower", this.snapshot.metallicize, 2);
               this.grant(var4, var3, "StrengthPower", this.snapshot.strength, 4);
               this.grant(var4, var3, "RegenerateMonsterPower", this.snapshot.regeneration, 8);
            }
         }
      } catch (LinkageError | Exception var6) {
         this.report("battle powers", var6);
      }
   }

   private static boolean flag(Object var0, String var1) {
      try {
         return var0.getClass().getField(var1).getBoolean(var0);
      } catch (Exception var2) {
         return false;
      }
   }

   private void grant(Object var1, Object var2, String var3, int var4, int var5) {
      int var6 = this.applied.containsKey(var1) ? this.applied.get(var1) : 0;
      if (var4 > 0 && (var6 & var5) == 0) {
         try {
            Object var7 = construct("com.megacrit.cardcrawl.powers." + var3, var1, var4);
            Object var8 = construct("com.megacrit.cardcrawl.actions.common.ApplyPowerAction", var1, var2, var7, var4);
            Object var9 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon").getField("actionManager").get(null);
            var9.getClass().getMethod("addToBottom", Class.forName("com.megacrit.cardcrawl.actions.AbstractGameAction")).invoke(var9, var8);
            this.applied.put(var1, var6 | var5);
         } catch (LinkageError | Exception var10) {
            this.report(var3, var10);
         }
      }
   }

   private void report(String var1, Throwable var2) {
      if (this.reported.add(var1)) {
         this.ui.notice = "敌方错误词增益接口异常，请提供日志。";
         VocabularySpire.log("enemy pressure " + var1, var2);
      }
   }

   private static Object construct(String var0, Object... var1) throws Exception {
      Constructor[] var5;
      for (Constructor var2 : var5 = Class.forName(var0).getConstructors()) {
         Class[] var6 = var2.getParameterTypes();
         boolean var7 = var6.length == var1.length;
         if (var7) {
            for (int var8 = 0; var8 < var6.length; var8++) {
               if (var6[var8] == int.class ? !(var1[var8] instanceof Integer) : !var6[var8].isInstance(var1[var8])) {
                  var7 = false;
               }
            }

            if (var7) {
               return var2.newInstance(var1);
            }
         }
      }

      throw new NoSuchMethodException(var0);
   }

   static final class WordPressure {
      final long total;
      final int atTwo;
      final int atThree;
      final int atFour;

      WordPressure(Course course, Map<String, Integer> pressure) {
         long total = 0;
         int two = 0;
         int three = 0;
         int four = 0;
         for (Map.Entry<String, Integer> word : pressure.entrySet()) {
            Integer misses = word.getValue();
            if (misses == null || misses <= 0 || !course.containsWord(word.getKey())) continue;
            total += misses;
            if (misses >= 2) two++;
            if (misses >= 3) three++;
            if (misses >= 4) four++;
         }
         this.total = total;
         this.atTwo = two;
         this.atThree = three;
         this.atFour = four;
      }

      int plated() { return Math.min(8, 2 * (this.atTwo / 6)); }
      int metallicize() { return Math.min(8, 2 * (this.atThree / 6)); }
      int strength() { return Math.min(2, this.atFour / 6); }
   }

   static final class Snapshot {
      final int atTwo;
      final int atThree;
      final int atFour;
      final int plated;
      final int metallicize;
      final int regeneration;
      final int strength;
      final int cardLimit;
      // Older saved snapshots have act == 0 and already contain the final values.
      final int act;
      final int roomReduction;
      final boolean perfectRoom;
      final boolean scoreGuide;

      Snapshot(Course course, Map<String, Integer> pressure, int act, int correct, boolean perfectRoom) {
         this(course, pressure, act, correct, perfectRoom, false);
      }

      Snapshot(Course course, Map<String, Integer> pressure, int act, int correct, boolean perfectRoom, boolean scoreGuide) {
         this(new WordPressure(course, pressure), act, correct, perfectRoom, scoreGuide);
      }

      Snapshot(WordPressure words, int act, int correct, boolean perfectRoom, boolean scoreGuide) {
         this.atTwo = words.atTwo;
         this.atThree = words.atThree;
         this.atFour = words.atFour;
         this.act = act;
         this.roomReduction = correct / 5;
         this.perfectRoom = perfectRoom;
         this.scoreGuide = scoreGuide;
         int base = baseLayers(act);
         int reduction = this.roomReduction + (scoreGuide ? 1 : 0);
         this.plated = Math.max(0, base + words.plated() - reduction);
         this.metallicize = Math.max(0, base + words.metallicize() - reduction);
         this.regeneration = Math.max(0, base - reduction);
         this.strength = Math.max(0, baseStrength(act) + words.strength() - (perfectRoom ? 1 : 0));
         this.cardLimit = act == 4 ? 5 + this.roomReduction : 0;
      }

      static int baseLayers(int act) {
         switch (act) {
            case 1: return 2;
            case 2: return 4;
            case 3: return 5;
            case 4: return 6;
            default: return 0;
         }
      }

      static int baseStrength(int act) {
         return act == 3 || act == 4 ? 1 : 0;
      }
   }
}
