package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;

final class NativeJourneyGame implements JourneyGame {
   private final NativeExamGame common;
   private final Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");

   NativeJourneyGame(NativeExamGame var1) throws ClassNotFoundException {
      this.common = var1;
   }

   @Override
   public Object player() throws Exception {
      Object var1 = this.common.player();
      if (var1 != null && this.dungeon.getMethod("getCurrMapNode").invoke(null) != null) {
         return this.room() == null ? null : var1;
      } else {
         return null;
      }
   }

   @Override
   public String signature() throws Exception {
      return this.common.signature();
   }

   @Override
   public String battleKey() throws Exception {
      return this.common.battleKey();
   }

   private Object room() throws Exception {
      return this.dungeon.getMethod("getCurrRoom").invoke(null);
   }

   @Override
   public boolean roomChallengeAllowed() throws Exception {
      Object var1 = this.room();
      if (var1 == null) {
         return false;
      } else {
         for (Class var2 = var1.getClass(); var2 != null; var2 = var2.getSuperclass()) {
            String var3 = var2.getName();
            if (var3.equals("com.megacrit.cardcrawl.rooms.TreasureRoomBoss") || var3.equals("com.megacrit.cardcrawl.rooms.EmptyRoom")) {
               return false;
            }
         }

         return true;
      }
   }

   @Override
   public boolean hasRelic(String var1) throws Exception {
      Object var2 = this.player();
      return var2 != null && Boolean.TRUE.equals(var2.getClass().getMethod("hasRelic", String.class).invoke(var2, var1));
   }

   @Override
   public int learningRelicStage() throws Exception {
      return LearningRelics.stage(this.player());
   }

   @Override
   public void replaceLearningRelic(int var1, boolean var2) throws Exception {
      Object var3 = this.player();
      if (var3 != null) {
         List var4 = (List)var3.getClass().getField("relics").get(var3);
         int var5 = LearningRelics.stage(var3);
         AbstractRelic var6 = null;
         int var7 = -1;
         AbstractRelic var8 = null;
         boolean var9 = false;

         for (int var10 = 0; var10 < var4.size(); var10++) {
            AbstractRelic var11 = (AbstractRelic)var4.get(var10);
            if (LearningRelics.stage(var11.relicId) >= 0) {
               if (var7 < 0) {
                  var7 = var10;
                  var8 = var11;
               } else {
                  var11.getClass().getMethod("onUnequip").invoke(var11);
                  var4.remove(var10--);
                  var9 = true;
               }
            }
         }

         if (var8 == null || !LearningRelics.id(var1).equals(var8.relicId)) {
            if (var8 != null) {
               var8.getClass().getMethod("onUnequip").invoke(var8);
            }

            AbstractRelic var13 = LearningRelics.create(var1);
            var13.getClass()
               .getMethod("instantObtain", Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"), int.class, boolean.class)
               .invoke(var13, var3, var7 < 0 ? var4.size() : var7, true);
            if (var1 > var5 && var5 >= 0) {
               var6 = var13;
            }

            var9 = true;
         }

         if (var9) {
            var3.getClass().getMethod("reorganizeRelics").invoke(var3);
         }

         this.blessingUsed(var2);
         if (var6 != null) {
            try {
               var6.getClass().getMethod("flash").invoke(var6);
            } catch (LinkageError | Exception var12) {
               VocabularySpire.log("learning relic promotion flash", var12);
            }
         }
      }
   }

   @Override
   public void blessingUsed(boolean var1) throws Exception {
      Object var2 = this.player();
      if (var2 != null) {
         for (Object var3 : (Iterable)var2.getClass().getField("relics").get(var2)) {
            if (var3 instanceof AbstractRelic && LearningRelics.stage(((AbstractRelic)var3).relicId) >= 4) {
               ((AbstractRelic)var3).counter = var1 ? 0 : 1;
            }
         }
      }
   }

   @Override
   public int maxHp() throws Exception {
      Object var1 = this.player();
      return var1.getClass().getField("maxHealth").getInt(var1);
   }

   @Override
   public int hp() throws Exception {
      Object var1 = this.player();
      return var1.getClass().getField("currentHealth").getInt(var1);
   }

   @Override
   public void hp(int var1) throws Exception {
      Object var2 = this.player();
      var2.getClass().getField("currentHealth").setInt(var2, Math.max(0, Math.min(this.maxHp(), var1)));

      try {
         var2.getClass().getMethod("healthBarUpdatedEvent").invoke(var2);
      } catch (NoSuchMethodException var3) {
      }
   }

   @Override
   public void maxHp(int var1) throws Exception {
      Object var2 = this.player();
      int var3 = this.maxHp();
      if (var1 > 0 && var1 < var3) {
         var2.getClass().getMethod("decreaseMaxHealth", int.class).invoke(var2, var3 - var1);
      }

      var2.getClass().getField("maxHealth").setInt(var2, Math.max(0, var1));
      if (this.hp() > var1) {
         var2.getClass().getField("currentHealth").setInt(var2, Math.max(0, var1));
      }

      try {
         var2.getClass().getMethod("healthBarUpdatedEvent").invoke(var2);
      } catch (NoSuchMethodException var4) {
      }
   }

   private void living(int var1) throws Exception {
      Object var2 = this.player();
      var2.getClass().getField("currentHealth").setInt(var2, var1);
      var2.getClass().getField("isDead").setBoolean(var2, false);

      try {
         var2.getClass().getField("isDying").setBoolean(var2, false);
      } catch (NoSuchFieldException var4) {
      }

      try {
         var2.getClass().getMethod("healthBarUpdatedEvent").invoke(var2);
      } catch (NoSuchMethodException var3) {
      }
   }

   @Override
   public void holdDeath() throws Exception {
      this.living(1);
   }

   @Override
   public void revive(int var1) throws Exception {
      this.living(Math.min(this.maxHp(), var1));
   }

   private Object endScreen(String var1) throws Exception {
      Object var2 = this.dungeon.getMethod("getMonsters").invoke(null);

      Constructor[] var6;
      for (Constructor var3 : var6 = Class.forName("com.megacrit.cardcrawl.screens." + var1).getConstructors()) {
         Class[] var7 = var3.getParameterTypes();
         if (var7.length == 1 && var7[0].getName().endsWith("MonsterGroup")) {
            return var3.newInstance(var2);
         }
      }

      throw new NoSuchMethodException(var1 + "(MonsterGroup)");
   }

   @Override
   public void defeat() throws Exception {
      Object var1 = this.player();
      var1.getClass().getField("currentHealth").setInt(var1, 0);
      var1.getClass().getField("isDead").setBoolean(var1, true);
      this.dungeon.getField("deathScreen").set(null, this.endScreen("DeathScreen"));
      if (var1.getClass().getField("currentBlock").getInt(var1) > 0) {
         var1.getClass().getMethod("loseBlock").invoke(var1);
      }
   }

   @Override
   public void victory() throws Exception {
      this.living(Math.max(1, this.hp()));
      this.dungeon.getField("victoryScreen").set(null, this.endScreen("VictoryScreen"));
      Field var1 = this.dungeon.getField("screen");
      var1.set(null, Enum.valueOf(var1.getType().asSubclass(Enum.class), "VICTORY"));
      this.dungeon.getField("isScreenUp").setBoolean(null, true);
   }

   @Override
   public boolean heartRoom() throws Exception {
      if (this.dungeon.getField("actNum").getInt(null) < 4) {
         return false;
      } else {
         Object var1 = this.dungeon.getMethod("getMonsters").invoke(null);
         if (var1 == null) {
            return false;
         } else {
            for (Object var2 : (List)var1.getClass().getField("monsters").get(var1)) {
               boolean var4 = "com.megacrit.cardcrawl.monsters.ending.CorruptHeart".equals(var2.getClass().getName());

               try {
                  var4 |= "CorruptHeart".equals(var2.getClass().getField("id").get(var2));
               } catch (NoSuchFieldException var5) {
               }

               if (var4) {
                  if (!var2.getClass().getField("isDead").getBoolean(var2) && !var2.getClass().getField("isDying").getBoolean(var2)) {
                     return false;
                  }

                  return true;
               }
            }

            return false;
         }
      }
   }
}
