package vocabularyspire;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

final class EnemyPressure {
   private final Overlay ui;
   private final IdentityHashMap<Object, Integer> applied = new IdentityHashMap<>();
   private final Set<String> reported = new HashSet<>();
   private Object room;
   private EnemyPressure.Snapshot snapshot;

   EnemyPressure(Overlay var1) {
      this.ui = var1;
   }

   void reset() {
      this.room = null;
      this.snapshot = null;
      this.applied.clear();
      this.reported.clear();
   }

   EnemyPressure.Snapshot snapshot() {
      return this.snapshot;
   }

   boolean start(Object var1) {
      if (var1 == null) {
         return false;
      } else {
         if (this.room != var1 || this.snapshot == null) {
            this.room = var1;
            JourneyRunSave.State var2 = this.ui.journey.run.state();
            RoomChallenge var3 = var2.roomReview;
            boolean var4 = false;
            int var5 = 0;

            try {
               Class var6 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
               var5 = var6.getField("actNum").getInt(null);
               String var7 = var5 + ":" + var6.getField("floorNum").get(null);
               var4 = this.ui.storage.rooms && var3 != null && var7.equals(var3.roomKey) && var3.finished();
            } catch (Exception var11) {
               this.report("battle identity", var11);
            }

            try {
               Class var12 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
               String var13 = var5 + ":" + var12.getField("floorNum").get(null);
               if (var13.equals(var2.pressureBattle) && var2.battlePressure != null) {
                  this.snapshot = var2.battlePressure;
               } else {
                  EnemyPressure.Snapshot var8 = new EnemyPressure.Snapshot(
                     this.ui.course(), var2.pressure, var5, var4 ? var3.correct() : 0, var4 && var3.mistakes() == 0
                  );
                  JourneyRunSave.State var9 = this.ui.journey.run.copy();
                  var9.pressureBattle = var13;
                  var9.battlePressure = var8;
                  this.ui.journey.run.commit(var9);
                  this.snapshot = var8;
               }
            } catch (LinkageError | Exception var10) {
               this.room = null;
               this.snapshot = null;
               this.ui.journey.uiFailure(var10);
               return false;
            }

            this.applied.clear();
            this.reported.clear();
         }

         this.applyToCurrentMonsters();
         return true;
      }
   }

   private boolean inTrackedCombat(Class<?> var1) throws ReflectiveOperationException {
      Class var2 = Class.forName("com.megacrit.cardcrawl.core.CardCrawlGame");
      if ("GAMEPLAY".equals(String.valueOf(var2.getField("mode").get(null)))
         && var1.getField("player").get(null) != null
         && var1.getMethod("getCurrMapNode").invoke(null) != null) {
         Object var3;
         try {
            var3 = var1.getMethod("getCurrRoom").invoke(null);
         } catch (InvocationTargetException var5) {
            if (var5.getCause() instanceof NullPointerException) {
               return false;
            }

            throw var5;
         }

         return var3 != null && var3 == this.room && "COMBAT".equals(String.valueOf(this.room.getClass().getField("phase").get(this.room)));
      } else {
         return false;
      }
   }

   void tick() {
      if (this.snapshot != null) {
         try {
            Class var1 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
            if (!this.inTrackedCombat(var1)) {
               return;
            }

            this.applyToCurrentMonsters();
         } catch (LinkageError | Exception var2) {
            this.report("battle polling", var2);
         }
      }
   }

   boolean cardLimitReached(Object var1) {
      if (this.snapshot != null && this.snapshot.cardLimit > 0 && !this.ui.learningEnded()) {
         try {
            Class var2 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
            if (!this.inTrackedCombat(var2)) {
               return false;
            } else {
               Object var3 = var2.getField("actionManager").get(null);
               if (var3 == null) {
                  return false;
               } else {
                  Collection var4 = (Collection)var3.getClass().getField("cardsPlayedThisTurn").get(var3);
                  if (var4.size() < this.snapshot.cardLimit) {
                     return false;
                  } else {
                     var1.getClass().getField("cantUseMessage").set(var1, "第四幕挑战：本回合最多打出" + this.snapshot.cardLimit + "张牌");
                     return true;
                  }
               }
            }
         } catch (LinkageError | Exception var5) {
            this.report("turn card limit", var5);
            return false;
         }
      } else {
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

   static final class Snapshot {
      final int atTwo;
      final int atThree;
      final int atFour;
      final int plated;
      final int metallicize;
      final int regeneration;
      final int strength;
      final int cardLimit;

      Snapshot(Course var1, Map<String, Integer> var2, int var3, int var4, boolean var5) {
         int var6 = 0;
         int var7 = 0;
         int var8 = 0;

         for (Chapter var9 : var1.chapters) {
            for (int var11 = 0; var11 < var9.words.size(); var11++) {
               Integer var12 = (Integer)var2.get(var9.wordKey(var11));
               int var13 = var12 == null ? 0 : var12;
               if (var13 >= 2) {
                  var6++;
               }

               if (var13 >= 3) {
                  var7++;
               }

               if (var13 >= 4) {
                  var8++;
               }
            }
         }

         this.atTwo = var6;
         this.atThree = var7;
         this.atFour = var8;
         int var14 = var3 == 1 ? 2 : (var3 == 2 ? 4 : (var3 == 3 ? 5 : (var3 == 4 ? 6 : 0)));
         int var15 = var4 / 5;
         this.plated = Math.max(0, var14 + Math.min(8, 2 * (var6 / 6)) - var15);
         this.metallicize = Math.max(0, var14 + Math.min(8, 2 * (var7 / 6)) - var15);
         this.regeneration = Math.max(0, var14 - var15);
         this.strength = Math.max(0, (var3 != 3 && var3 != 4 ? 0 : 1) + Math.min(2, var8 / 6) - (var5 ? 1 : 0));
         this.cardLimit = var3 == 4 ? 5 + var15 : 0;
      }
   }
}
