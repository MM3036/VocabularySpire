package vocabularyspire;

import basemod.BaseMod;
import basemod.eventUtil.AddEventParams.Builder;
import basemod.helpers.RelicType;
import basemod.interfaces.EditRelicsSubscriber;
import basemod.interfaces.EditStringsSubscriber;
import basemod.interfaces.OnCardUseSubscriber;
import basemod.interfaces.OnStartBattleSubscriber;
import basemod.interfaces.PostBattleSubscriber;
import basemod.interfaces.PostCampfireSubscriber;
import basemod.interfaces.PostCreateStartingRelicsSubscriber;
import basemod.interfaces.PostInitializeSubscriber;
import basemod.interfaces.PostUpdateSubscriber;
import basemod.interfaces.PreStartGameSubscriber;
import basemod.patches.com.megacrit.cardcrawl.saveAndContinue.SaveFile.ModSaves;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireInitializer;
import com.google.gson.JsonElement;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.RelicStrings;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

@SpireInitializer
public final class VocabularySpire
   implements PostInitializeSubscriber,
   PostUpdateSubscriber,
   OnCardUseSubscriber,
   EditStringsSubscriber,
   EditRelicsSubscriber,
   PostBattleSubscriber,
   PreStartGameSubscriber,
   PostCreateStartingRelicsSubscriber,
   OnStartBattleSubscriber,
   PostCampfireSubscriber {
   private static VocabularySpire instance;
   private Overlay overlay;
   private Method getNode;
   private Method getRoom;
   private Method inputFirst;
   private Method inputLast;
   private Field gameMode;
   private Field player;
   private Object lastRoom;
   private boolean roomHookFailed;
   private boolean updateNoticeHookFailed;
   private boolean failed;
   private boolean approvalHookFailed;
   private boolean starEyeDescriptionHookFailed;
   private final ApprovalRunSave approvalRun = new ApprovalRunSave();
   private final ExamRunSave examRun = new ExamRunSave();
   private ExamController exams;
   private NativeExamGame examGame;
   private final JourneyRunSave journeyRun = new JourneyRunSave();
   private JourneyController journey;
   private ChallengeController challenge;
   private LessonController lesson;
   private RoomStudyController rooms;
   private NotebookController notebook;
   private EnemyPressure enemyPressure;
   private AbstractRoom pendingBattle;
   private RiverRealmController riverRealm;
   private boolean realmSelection;
   private long scopeLoadGeneration;

   static boolean inRun() {
      if (instance == null || instance.gameMode == null) return false;
      try {
         String mode = String.valueOf(instance.gameMode.get(null));
         return "GAMEPLAY".equals(mode) || "DUNGEON_TRANSITION".equals(mode);
      } catch (IllegalAccessException error) {
         return false;
      }
   }

   static boolean gameplayExtrasEnabled() {
      return instance == null || instance.journeyRun.gameMode() != GameMode.VANILLA;
   }

   static void relicAcquired(String name) {
      if (instance != null && instance.overlay != null && !CardCrawlGame.loadingSave) {
         instance.overlay.enqueueRelicNotice(name);
      }
   }

   private GameMode startingMode() {
      if (this.overlay == null) return GameMode.LEARNING;
      if (!CardCrawlGame.loadingSave) return this.overlay.storage.gameMode();
      if (CardCrawlGame.saveFile != null) {
         Map<String, JsonElement> saves = ModSaves.modSaves.get(CardCrawlGame.saveFile);
         JsonElement saved = saves == null ? null : saves.get(JourneyRunSave.SAVE_KEY);
         if (saved != null && saved.isJsonObject()) {
            JsonElement mode = saved.getAsJsonObject().get("gameMode");
            if (mode != null && mode.isJsonPrimitive()) {
               for (GameMode value : GameMode.values()) {
                  if (value.name().equals(mode.getAsString())) return value;
               }
            }
         }
      }
      return this.overlay.storage.legacyGameMode();
   }

   public static void initialize() throws Exception {
      if (instance == null) {
         instance = new VocabularySpire();
         BaseMod.subscribe(instance);
         BaseMod.addSaveField("VocabularySpire:approval_earned", instance.approvalRun);
         BaseMod.addSaveField("VocabularySpire:exam_run", instance.examRun);
         BaseMod.addSaveField("VocabularySpire:journey", instance.journeyRun);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   @Override
   public void receiveEditStrings() {
      try {
         Throwable var1 = null;
         Object var2 = null;

         try {
            InputStream var3 = VocabularySpire.class.getResourceAsStream("/vocabularyspire/relic-strings.json");

            try {
               if (var3 == null) {
                  throw new IllegalStateException("Missing relic strings");
               }

               BaseMod.loadCustomStrings(RelicStrings.class, WordLists.read(var3));
            } finally {
               if (var3 != null) {
                  var3.close();
               }
            }
         } catch (Throwable var11) {
            throw var11;
         }
      } catch (LinkageError | Exception var12) {
         this.approvalHookFailed = true;
         log("relic strings", var12);
      }
   }

   @Override
   public void receiveEditRelics() {
      if (!this.approvalHookFailed) {
         try {
            BaseMod.addRelic(new CET4ApprovalRelic(), RelicType.SHARED);
            BaseMod.addRelic(new StarterExamRelic(), RelicType.SHARED);
            BaseMod.addRelic(new NotebookRelic(), RelicType.SHARED);
            BaseMod.addRelic(new RiverRelic(), RelicType.SHARED);
            BaseMod.addRelic(new RealmRelic(), RelicType.SHARED);
            BaseMod.addRelic(new StarEyeRelic(), RelicType.SHARED);

            for (int var1 : ChapterMilestones.STAGES) {
               BaseMod.addRelic(new MilestoneRelic(var1), RelicType.SHARED);
            }

            BaseMod.addRelic(new ChallengeRelic("PIG"), RelicType.SHARED);
            BaseMod.addRelic(new ChallengeRelic("SCROLL"), RelicType.SHARED);
            BaseMod.addRelic(new LessonRelic("SPA"), RelicType.SHARED);
            BaseMod.addRelic(new LessonRelic("GUIDE"), RelicType.SHARED);
         } catch (LinkageError | Exception var5) {
            this.approvalHookFailed = true;
            log("relic registration", var5);
         }
      }
   }

   @Override
   public void receivePostInitialize() {
      if (!this.failed) {
         try {
            this.start();
         } catch (LinkageError | Exception var2) {
            this.fail("post initialize", var2);
         }
      }
   }

   public static void renderBeforeCursor(SpriteBatch var0) {
      if (instance != null && !instance.failed && instance.overlay != null) {
         try {
            instance.overlay.render(var0);
         } catch (LinkageError | Exception var2) {
            instance.fail("overlay render", var2);
         }
      }
   }

   @Override
   public void receiveCardUsed(AbstractCard var1) {
      if (!this.failed && this.overlay != null && this.overlay.storage.cards) {
         try {
            this.overlay.enqueue("出牌复习");
         } catch (LinkageError | Exception var3) {
            this.fail("card use", var3);
         }
      }
   }

   @Override
   public void receivePostUpdate() {
      if (!this.failed) {
         if (this.journey == null || !this.journey.terminal()) {
            try {
               this.checkRoom();
            } catch (LinkageError | Exception var2) {
               this.roomHookFailed = true;
               if (this.overlay != null) {
                  this.overlay.notice = "进房查词接口异常；出牌查词仍可用";
               }

               log("room hook disabled", var2);
            }

            this.showUpdateNoticeIfNeeded();

            if (!gameplayExtrasEnabled()) return;

            if (this.notebook != null) {
               this.notebook.tick();
            }

            if (this.enemyPressure != null) {
               this.enemyPressure.tick();
            }

            this.refreshStarEyeDescription();

            tryAwardApproval();
         }
      }
   }

   private void refreshStarEyeDescription() {
      if (this.overlay == null || this.player == null || this.starEyeDescriptionHookFailed) return;
      try {
         Object currentPlayer = this.player.get(null);
         if (currentPlayer == null) return;
         Object relics = currentPlayer.getClass().getField("relics").get(currentPlayer);
         if (!(relics instanceof Iterable<?>)) return;
         for (Object relic : (Iterable<?>) relics) {
            if (relic instanceof StarEyeRelic) ((StarEyeRelic) relic).refreshDescription();
         }
      } catch (LinkageError | Exception error) {
         this.starEyeDescriptionHookFailed = true;
         log("star-eye description refresh", error);
      }
   }

   private void showUpdateNoticeIfNeeded() {
      if (this.overlay == null || this.journey == null || this.roomHookFailed || this.updateNoticeHookFailed
            || this.gameMode == null || this.player == null || this.getNode == null || this.overlay.selectingScope()) return;
      try {
         if ("GAMEPLAY".equals(String.valueOf(this.gameMode.get(null)))
               && this.player.get(null) != null
               && this.getNode.invoke(null) != null
               && this.journey.run.state().initialized) {
            this.overlay.showUpdateNotice();
         }
      } catch (LinkageError | Exception error) {
         this.updateNoticeHookFailed = true;
         log("update notice hook disabled", error);
      }
   }

   @Override
   public void receivePreStartGame() {
      if (this.overlay != null) this.overlay.clearRelicNotices();
      this.lastRoom = null;
      this.pendingBattle = null;
      this.realmSelection = false;
      this.scopeLoadGeneration = this.journeyRun.loadGeneration();
      this.approvalRun.reset();
      if (this.riverRealm != null) {
         this.riverRealm.reset();
      }

      if (this.notebook != null) {
         this.notebook.reset();
      }

      if (this.enemyPressure != null) {
         this.enemyPressure.reset();
      }

      if (this.exams != null) {
         this.exams.reset();
      } else {
         this.examRun.newCharacter();
      }

      if (this.journey != null) {
         this.journey.reset();
      } else {
         this.journeyRun.reset();
      }
      this.journeyRun.state().gameMode = this.startingMode();

      if (this.challenge != null) {
         this.challenge.reset();
      }

      if (this.lesson != null) {
         this.lesson.reset();
      }

      if (this.rooms != null) {
         this.rooms.reset();
      }

      if (this.overlay != null) {
         this.overlay.newRun();
      }
   }

   @Override
   public void receivePostCreateStartingRelics(PlayerClass var1, ArrayList<String> var2) {
      if (!gameplayExtrasEnabled()) return;
      boolean hasLearningRelic = false;
      boolean hasStarEye = false;
      for (String var3 : var2) {
         if (LearningRelics.stage(var3) >= 0) {
            hasLearningRelic = true;
         }
         if (StarEyeRelic.ID.equals(var3)) {
            hasStarEye = true;
         }
      }
      if (!hasStarEye) var2.add(StarEyeRelic.ID);
      if (!hasLearningRelic) var2.add(StarterExamRelic.ID);
   }

   static String starEyeDescription() {
      if (instance == null || instance.overlay == null) {
         return "当前错词压力合计：0 NL 本幕敌方增益将在对局中显示。";
      }
      EnemyPressure.Snapshot snapshot = instance.enemyPressure == null ? null : instance.enemyPressure.snapshot();
      return instance.overlay.starEyeDescription(snapshot);
   }

   @Override
   public void receiveOnBattleStart(AbstractRoom room) {
      if (!this.failed && this.enemyPressure != null && room != null) {
         this.pendingBattle = room;
         if (room == EnemyPressure.activeRoom()) this.prepareBattle(room);
      }
   }

   private void prepareBattle(AbstractRoom room) {
      if (!gameplayExtrasEnabled()) {
         this.pendingBattle = null;
         return;
      }
      if (room == null || this.enemyPressure.tracks(room) || this.overlay.selectingScope()
            || this.journey.terminal() || this.journey.ownsFlow() || this.challenge.ownsFlow()
            || this.riverRealm.ownsFlow()) return;
      try {
         if (!this.journey.prepareAct()) return;
         String key = RoomStudyController.roomKey(this.examGame.battleKey());
         RoomChallenge review = this.journeyRun.state().roomReview;
         if (this.overlay.storage.rooms && this.overlay.course().totalWords > 0
               && (review == null || !key.equals(review.roomKey))) this.rooms.enter();
         if (this.rooms.ownsFlow()) return;
         this.enemyPressure.start(room);
         this.pendingBattle = null;
         this.riverRealm.beginBattle(room);
      } catch (LinkageError | Exception error) {
         this.journey.uiFailure(error);
      }
   }
   @Override
   public boolean receivePostCampfire() {
      if (!this.realmSelection) {
         return true;
      } else {
         this.realmSelection = false;
         return false;
      }
   }

   public static void enterRealm() {
      if (gameplayExtrasEnabled() && instance != null && !instance.failed && instance.riverRealm != null) {
         instance.realmSelection = true;
         instance.riverRealm.enterRealm();
      }
   }

   static void clearRealmSelection() {
      if (instance != null) {
         instance.realmSelection = false;
      }
   }

   public static RootTenEvent scheduledNotebookEvent() {
      return gameplayExtrasEnabled() && instance != null && !instance.failed && instance.notebook != null
         ? instance.notebook.scheduledEvent() : null;
   }

   public static void attachNotebookEvent(RootTenEvent var0) {
      if (instance != null && instance.notebook != null && !instance.failed) {
         instance.notebook.attach(var0);
      }
   }

   public static void takeNotebook(RootTenEvent var0) {
      if (instance != null && instance.notebook != null && !instance.failed) {
         instance.notebook.take(var0);
      } else {
         var0.failed();
      }
   }

   @Override
   public void receivePostBattle(AbstractRoom var1) {
      if (!this.failed && this.exams != null) {
         if (!gameplayExtrasEnabled()) {
            this.journey.heartVictory();
            return;
         }
         if (this.notebook != null) {
            this.notebook.postBattle(var1);
         }

         try {
            this.journey.heartVictory();
            if (this.journey.terminal()) {
               return;
            }

            this.challenge.postBattle(var1);
            if (!this.examGame.approved()) {
               return;
            }

            String var2 = this.examGame.battleKey();
            List var3 = (List)var1.getClass().getField("rewards").get(var1);

            for (Object var4 : var3) {
               if (var4 instanceof ExamReward && var2.equals(((ExamReward)var4).battleKey)) {
                  return;
               }
            }

            if (!this.examRun.state().completed.contains(var2)) {
               var3.add(new ExamReward(var2));
            }
         } catch (LinkageError | Exception var6) {
            log("exam reward", var6);
            this.overlay.notice = "考试奖励接口异常，请提供日志";
         }
      }
   }

   static boolean beginExam(String var0) {
      return gameplayExtrasEnabled() && instance != null
         && instance.exams != null
         && !instance.journey.terminal()
         && (instance.challenge == null || !instance.challenge.ownsFlow())
         && (instance.lesson == null || !instance.lesson.ownsFlow())
         && (instance.rooms == null || !instance.rooms.ownsFlow())
         && instance.exams.begin(var0);
   }

   public static void attachLesson(VocabularyLessonEvent var0) {
      if (instance != null && instance.lesson != null) {
         instance.lesson.attach(var0);
      }
   }

   public static void beginLesson(VocabularyLessonEvent var0, String var1) {
      if (instance != null && instance.lesson != null && !instance.failed) {
         instance.lesson.begin(var0, var1);
      }
   }

   public static void resumeLesson(VocabularyLessonEvent var0) {
      if (instance != null && instance.lesson != null && !instance.failed) {
         instance.lesson.resume(var0);
      }
   }

   public static void afterCampfireSleep(Object var0) {
      // ScoreGuide used to open a protected 15-word review after sleeping at a
      // campfire. It is now a continuous battle modifier, so resting has no
      // vocabulary side effect. The entry point remains for old integrations.
   }

   public static boolean interceptPlayerDeath(Object var0) {
      if (gameplayExtrasEnabled() && instance != null && instance.journey != null && !instance.failed) {
         try {
            return instance.player.get(null) == var0 && instance.journey.interceptDeath();
         } catch (Exception var2) {
            log("death intercept", var2);
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean holdPlayerDamage(Object var0) {
      if (gameplayExtrasEnabled() && instance != null && instance.journey != null && instance.journey.death() != null) {
         try {
            return instance.player.get(null) == var0 && instance.journey.death().active();
         } catch (Exception var1) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void runEnded(String var0) {
      if (instance != null && instance.journey != null && !instance.failed) {
         instance.journey.endRun(var0);
      }
   }

   static void abandonSavedRun(JourneyRunSave.State var0) {
      if (instance != null && instance.journey != null && !instance.failed) {
         instance.journey.abandonSavedRun(var0);
      }
   }

   public static void heartVictory() {
      if (instance != null && instance.journey != null) {
         instance.journey.heartVictory();
      }
   }

   public static boolean cardLimitReached(Object var0) {
      return gameplayExtrasEnabled() && instance != null && !instance.failed && instance.enemyPressure != null
         && instance.enemyPressure.cardLimitReached(var0);
   }

   private void fail(String var1, Throwable var2) {
      if (this.journey != null && this.journey.ownsFlow() && !this.journey.terminal()) {
         this.journey.uiFailure(var2);
      } else if (this.challenge != null && this.challenge.ownsFlow()) {
         this.challenge.uiFailure(var2);
      } else if (this.lesson != null && this.lesson.ownsFlow()) {
         this.lesson.uiFailure(var2);
      } else if (this.rooms != null && this.rooms.ownsFlow()) {
         this.rooms.uiFailure(var2);
      } else if (this.riverRealm != null && this.riverRealm.ownsFlow()) {
         this.riverRealm.uiFailure(var2);
      } else {
         log(var1, var2);
         if (this.overlay != null) {
            this.overlay.recover("查词已暂停：" + var2.getClass().getSimpleName());
         }

         this.failed = true;
      }
   }

   private void start() throws Exception {
      if (this.overlay == null) {
         File var1 = new File(System.getProperty("user.dir", "."), "VocabularySpire");
         Storage var2 = new Storage(var1);
         this.overlay = new Overlay(var2, var2.loadCourse());
         ExamReward.register();
         this.examGame = new NativeExamGame();
         this.exams = new ExamController(this.overlay, this.examRun, this.examGame, new Random());
         NativeJourneyGame var3 = new NativeJourneyGame(this.examGame);
         this.journey = new JourneyController(this.overlay, this.journeyRun, var3, new Random(), true, this.approvalRun);
         this.riverRealm = new RiverRealmController(this.overlay, this.journeyRun, new NativeRiverRealmGame(var3), new Random());
         this.rooms = new RoomStudyController(this.overlay, this.journeyRun, this.journey, var3, new Random());
         this.challenge = new ChallengeController(this.overlay, this.journeyRun, new NativeChallengeGame(var3), new Random());
         this.lesson = new LessonController(this.overlay, this.journeyRun, new NativeLessonGame(var3), new Random(), false);
         this.notebook = new NotebookController(this.overlay, this.journeyRun, var3, new Random());
         this.enemyPressure = new EnemyPressure(this.overlay);
         BaseMod.addEvent(new Builder("VocabularySpire:CrazyLesson", VocabularyLessonEvent.class)
            .spawnCondition(VocabularySpire::gameplayExtrasEnabled).create());
         Class var4 = Class.forName("com.megacrit.cardcrawl.helpers.input.InputHelper");
         this.inputFirst = var4.getMethod("updateFirst");
         this.inputLast = var4.getMethod("updateLast");

         try {
            Class var5 = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
            this.getNode = var5.getMethod("getCurrMapNode");
            this.getRoom = var5.getMethod("getCurrRoom");
            this.player = var5.getField("player");
            this.gameMode = Class.forName("com.megacrit.cardcrawl.core.CardCrawlGame").getField("mode");
         } catch (ReflectiveOperationException var6) {
            this.roomHookFailed = true;
            this.overlay.notice = "进房接口不可用，请把日志发给作者";
            log("room hook", var6);
         }

         System.out.println("[VocabularySpire] ready; config=" + var1.getAbsolutePath());
      }
   }

   private void checkRoom() throws Exception {
      if (this.overlay != null && !this.roomHookFailed) {
         if ("GAMEPLAY".equals(String.valueOf(this.gameMode.get(null))) && this.player.get(null) != null) {
            if (this.getNode.invoke(null) != null) {
               Object var1 = this.getRoom.invoke(null);
               if (var1 != null && var1 != this.lastRoom) {
                  if (!this.journey.prepareAct() || this.challenge.ownsFlow() || this.riverRealm.ownsFlow()) {
                     return;
                  }

                  this.lastRoom = var1;
                  if (this.overlay.storage.rooms
                     && !this.exams.ownsFlow()
                     && !this.journey.ownsFlow()
                     && !this.journey.terminal()
                     && !this.challenge.ownsFlow()
                     && !this.lesson.ownsFlow()) {
                     this.overlay.enterRoom();
                  }
               }
            }
         } else {
            this.lastRoom = null;
         }
      }
   }

   static boolean tryAwardApproval() {
      if (instance == null
         || instance.failed
         || instance.overlay == null
         || instance.overlay.selectingScope()
         || instance.approvalHookFailed
         || instance.roomHookFailed) {
         return false;
      } else if (instance.journey != null && instance.journey.terminal()) {
         return false;
      } else {
         try {
            return instance.journey != null && instance.journey.updateRelic();
         } catch (LinkageError | Exception var1) {
            instance.approvalHookFailed = true;
            instance.overlay.notice = "遗物发放接口异常，请提供本次日志";
            log("approval relic award", var1);
            return false;
         }
      }
   }

   public static boolean beforeUpdate() {
      if (instance != null && instance.overlay != null && !instance.failed) {
         try {
            if (instance.overlay.guiding()) {
               boolean var4 = instance.overlay.tick();
               if (var4) {
                  instance.inputFirst.invoke(null);
                  instance.inputLast.invoke(null);
               }

               return var4;
            } else {
               if (instance.overlay.selectingScope()) {
                  if (instance.examGame.player() == null || instance.getNode.invoke(null) == null || instance.getRoom.invoke(null) == null) {
                     return false;
                  }

                  if (instance.journeyRun.loadGeneration() != instance.scopeLoadGeneration) {
                     instance.journeyRun.bind(instance.examGame.player(), instance.examGame.signature());
                     instance.scopeLoadGeneration = instance.journeyRun.loadGeneration();
                     JourneyRunSave.State var0 = instance.journeyRun.state();
                     if (var0.initialized || var0.selectedChapters != null || var0.scopeResetToken != null || !var0.challengeEnabled) {
                        instance.overlay.resumeRun();
                     }
                  }

                  if (instance.overlay.selectingScope()) {
                     boolean var3 = instance.overlay.tick();
                     if (var3) {
                        instance.inputFirst.invoke(null);
                        instance.inputLast.invoke(null);
                     }

                     return var3;
                  }
               }

               instance.journey.tick();

               if (!gameplayExtrasEnabled()) {
                  instance.checkRoom();
                  instance.rooms.tick();
                  boolean consumed = instance.overlay.tick();
                  if (consumed) {
                     instance.inputFirst.invoke(null);
                     instance.inputLast.invoke(null);
                  }
                  return consumed;
               }

               if (!instance.journey.ownsFlow() && !instance.journey.terminal()) {
                  instance.riverRealm.tick();
               }

               if (!instance.journey.ownsFlow() && !instance.journey.terminal() && !instance.riverRealm.ownsFlow()) {
                  instance.challenge.tick();
                  // Let BaseMod deliver the normal callback before trying an untracked combat.
                  AbstractRoom activeBattle = EnemyPressure.activeRoom();
                  if (activeBattle == instance.pendingBattle || AbstractRoom.waitTimer <= 0f) {
                     instance.prepareBattle(activeBattle);
                  }
                  if (!instance.challenge.ownsFlow()) {
                     instance.rooms.tick();
                     if (!instance.rooms.ownsFlow()) {
                        instance.lesson.tick();
                        if (!instance.lesson.ownsFlow()) {
                           instance.exams.tick();
                        }
                     }
                  }
               }

               boolean var2 = instance.overlay.tick();
               if (var2) instance.refreshStarEyeDescription();
               if (var2) {
                  instance.inputFirst.invoke(null);
                  instance.inputLast.invoke(null);
               }

               return var2;
            }
         } catch (LinkageError | Exception var1) {
            if (instance.journey != null && instance.journey.ownsFlow() && !instance.journey.terminal()) {
               instance.journey.uiFailure(var1);
               return true;
            } else if (instance.challenge != null && instance.challenge.ownsFlow()) {
               instance.challenge.uiFailure(var1);
               return true;
            } else if (instance.lesson != null && instance.lesson.ownsFlow()) {
               instance.lesson.uiFailure(var1);
               return true;
            } else if (instance.rooms != null && instance.rooms.ownsFlow()) {
               instance.rooms.uiFailure(var1);
               return true;
            } else if (instance.riverRealm != null && instance.riverRealm.ownsFlow()) {
               instance.riverRealm.uiFailure(var1);
               return true;
            } else {
               log("overlay update", var1);
               instance.overlay.recover("查词界面出错，已暂停自动查词");
               instance.failed = true;
               return false;
            }
         }
      } else {
         return false;
      }
   }

   static void log(String var0, Throwable var1) {
      System.err.println("[VocabularySpire] " + var0 + ": " + var1);
      var1.printStackTrace();
   }

   static void log(String var0) {
      System.err.println("[VocabularySpire] " + var0);
   }
}
