package vocabularyspire;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Pixmap.Format;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.megacrit.cardcrawl.cards.AbstractCard;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.function.IntConsumer;

public final class Overlay {
   private static final Overlay.Palette DAY = new Overlay.Palette(
      15984848,
      16445401,
      15325624,
      2439986,
      4020554,
      12176311,
      13022094,
      10979424,
      14134646,
      2440753,
      3222563,
      6707784,
      3561793,
      8928819,
      15719373,
      15984848,
      6707784,
      new Color(0.04F, 0.08F, 0.06F, 0.76F),
      new Color(0.09F, 0.11F, 0.08F, 0.42F)
   );
   private static final Overlay.Palette NIGHT = new Overlay.Palette(
      2107956,
      2635073,
      3227981,
      1319981,
      3427664,
      12242384,
      4610408,
      5729398,
      15252609,
      15781271,
      15854560,
      12240590,
      11460809,
      16758956,
      4862007,
      16183008,
      5991030,
      new Color(0.02F, 0.03F, 0.06F, 0.82F),
      new Color(0.0F, 0.0F, 0.0F, 0.48F)
   );
   private Overlay.Palette palette = DAY;
   private static final float HUD_W = 160.0F;
   private static final float HUD_H = 64.0F;
   private static final float HUD_MARGIN_X = 14.0F;
   private static final float HUD_MARGIN_Y = 16.0F;
   private static final float RULES_CONTENT_SHIFT = 90.0F;
   private static final float RULES_TITLE_Y = 442.0F;
   private static final float RULES_FRAME_WIDTH = 1280.0F;
   private static final float RULES_FRAME_HEIGHT = 910.0F;
   private static final float PARCHMENT_BODY_TOP = 250.0F;
   private static final float PARCHMENT_BODY_BOTTOM = -270.0F;
   private static final float PARCHMENT_LINE_HEIGHT = 40.0F;
   private static final int PARCHMENT_LINE_CODEPOINTS = 32;
   private static final float PARCHMENT_TEXT_SCALE = 1.08F;
   static final float ANSWER_CAP = 36.0F;
   static final float ANSWER_WIDTH = 1088.0F;
   static final float ANSWER_HEIGHT = 98.0F;
   private List<String> answerPages = Collections.singletonList("");
   private String answerPagesText;
   private BitmapFont answerPagesFont;
   private float answerPagesScale = -1.0F;
   final Storage storage;
   ExamController exams;
   JourneyController journey;
   ChallengeController challenge;
   LessonController lesson;
   RoomStudyController rooms;
   NotebookController notebook;
   RiverRealmController riverRealm;
   private Overlay.Mode riverReturnMode = Overlay.Mode.HIDDEN;
   private final Set<String> pendingNotebookChapters = new LinkedHashSet<>();
   private Overlay.Mode lessonReturnMode = Overlay.Mode.HIDDEN;
   private Overlay.Mode challengeReturnMode = Overlay.Mode.HIDDEN;
   private boolean challengeRevealed;
   private int challengeMeaningPage;
   private String challengeMeaning = "";
   private Overlay.Mode journeyReturnMode = Overlay.Mode.HIDDEN;
   private int examPage;
   private MasterySession session;
   private Course catalog;
   private Set<String> scope;
   private Course warehouse;
   private int warehousePage, warehouseSelection, dragonPage;
   private boolean warehouseRenamePending;
   private List<BoneDragonStore.Entry> dragonEntries = Collections.emptyList();
   private Texture dragonTexture;
   private Overlay.Mode warehouseBack = Overlay.Mode.PARTS;
   private CoursePart nextRunBook;
   private int pendingBatchSize;
   private Overlay.Mode screeningMethodBack;
   private Overlay.Mode exportReturn = Overlay.Mode.SETTINGS;
   private final Set<String> selectedWordbooks = new HashSet<>();
   private List<WordbookExport> exportedWordbooks = Collections.emptyList();
   private WordbookExport wordbookExport;
   private int wordbookExportPage;
   private Overlay.Mode examLibraryBack = Overlay.Mode.PARTS;
   private boolean selectingScope;
   private final Set<String> selectedScope = new LinkedHashSet<>();
   private final Set<String> lastScope = new LinkedHashSet<>();
   private final Map<String, Integer> scopeProgress = new HashMap<>();
   private CoursePart scopePart;
   private int scopePage;
   private int scopeChapterPage;
   private MasteryProgress progress;
   private MasterySession.Review review;
   private final RoomChallenge roomChallenge = new RoomChallenge();
   private final CompletedCourseReview completedReviews = new CompletedCourseReview(new Random());
   private boolean completedBookReview;
   private boolean recognitionThisRoom;
   private final ReviewQueue queue = new ReviewQueue();
   private Overlay.Mode mode = Overlay.Mode.HIDDEN;
   boolean suspended;
   String notice = "";
   private final java.util.ArrayDeque<String> relicNotices = new java.util.ArrayDeque<>();
   private String activeRelicNotice;
   private long relicNoticeUntil;

   void enqueueRelicNotice(String name) {
      relicNotices.addLast(name);
   }

   void clearRelicNotices() {
      relicNotices.clear();
      activeRelicNotice = null;
      relicNoticeUntil = 0;
   }

   private void drawRelicNotice(SpriteBatch batch) {
      if (!VocabularySpire.inRun()) return;
      long now = System.nanoTime();
      if (now >= relicNoticeUntil) {
         activeRelicNotice = relicNotices.pollFirst();
         if (activeRelicNotice != null) relicNoticeUntil = now + 3_500_000_000L;
      }
      if (activeRelicNotice == null) return;
      float w = 600.0F * scale, h = 58.0F * scale;
      float x = (width - w) / 2.0F, y = height - 84.0F * scale;
      rounded(batch, x, y, w, h, 12.0F * scale, palette.BRASS);
      rounded(batch, x + 2.0F * scale, y + 2.0F * scale, w - 4.0F * scale, h - 4.0F * scale,
         10.0F * scale, palette.COVER);
      centered(batch, "获得遗物 · " + activeRelicNotice, x + 12.0F * scale, y + h / 2.0F,
         w - 24.0F * scale, 0.96F, palette.ON_COVER);
   }
   private Word current;
   private String reason = "";
   private String message = "";
   private String messageTitle = "学习提示";
   private int messagePage;
   private boolean updateNoticeOpen;
   private int guidePage;
   private float parchmentScroll;
   private boolean parchmentDragging;
   private float parchmentDragY;
   private boolean parchmentVisible;
   private int parchmentWheelDelta;
   private InputProcessor parchmentWheelProcessor;
   private InputProcessor parchmentPreviousProcessor;
   private InputProcessor parchmentInstalledProcessor;
   private int realmCardPage;
   private Overlay.Mode guideReturn = Overlay.Mode.SETTINGS;
   private boolean revealed;
   private int meaningPage;
   private String meaningDisplay = "";
   private boolean wasDown;
   private boolean armed;
   private boolean hudCaptured;
   private boolean hudDragging;
   private boolean hudInterrupted;
   private int dragHudX;
   private int dragHudY;
   private float hudStartX;
   private float hudStartY;
   private Overlay.Button hudButton;
   private boolean playGuideCaptured;
   private boolean playGuideDragging;
   private float playGuideStartX;
   private float playGuideStartY;
   private float playGuidePressX;
   private float playGuidePressY;
   private float playGuideDrawX;
   private float playGuideDrawY;
   static final long NOTEBOOK_HOLD_NANOS = 650000000L;
   private long pressAt;
   private float pressX;
   private float pressY;
   private boolean holdCancelled;
   private NotebookCatalog.Entry notebookSelected;
   private int notebookMeaningPage;
   private int pressed = -1;
   private Texture pixel;
   private Texture circle;
   private Texture speakerIcon;
   private Texture sprig;
   private Texture realmBackgroundTexture;
   private BitmapFont font;
   private final BitmapFont baseFont;
   private final OverlayFonts overlayFonts;
   private float unscaledCapHeight;
   private Field widthField;
   private Field heightField;
   private float width = 1920.0F;
   private float height = 1080.0F;
   private float scale = 1.0F;
   private File folder;
   private List<File> entries = new ArrayList<>();
   private int page;
   private int chapterPage;
   private int wordPage;
   private int selectedChapter;
   private int partPage;
   private int selectedPart;
   private Overlay.Mode pickerReturnMode = Overlay.Mode.SETTINGS;
   private Course totalsCourse;
   private MasteryProgress totalsProgress;
   private long totalsRevision = -1L;
   private int totalsMastered;
   private Runnable messageAction;
   private File exportedFile;
   private File desktopSavedFile;
   private final DesktopFiles desktopFiles;
   private final boolean desktopHost;
   private StudyExport.Snapshot exportSnapshot;
   private StudyExportDownload exportDownload;
   private String exportStatus = "";
   private String reportStatus = "";
   private boolean reportExport;
   private boolean reviewExport;
   private boolean reviewCompletionPrompt;
   private StudyHealthRules quizRules;
   private ScreeningLibrary.Group screeningGroup;
   private ScreeningLibrary.Source screeningSource;
   private ScreeningBatch screeningBatch;
   private Overlay.Mode screeningGroupBack = Overlay.Mode.EXAM_LIBRARY;
   private String screeningNumber = "";
   private boolean nextScreeningBatch;
   private boolean screeningExport;
   private boolean lastImportAppliedToRun;
   private int screeningPage;
   private String screeningFeedback = "";
   final Pronunciation pronunciation;
   private final AmethystFilePicker systemPicker = AmethystFilePicker.fromRuntime();
   private final List<Overlay.Button> buttons = new ArrayList<>();
   private Course endedCourse022;
   private String endedRun022;
   private ReviewIndex022 reviewIndex022;

   private static Color tone(int var0) {
      return new Color((var0 >> 16 & 0xFF) / 255.0F, (var0 >> 8 & 0xFF) / 255.0F, (var0 & 0xFF) / 255.0F, 1.0F);
   }

   Overlay(Storage var1, List<Word> var2) throws Exception {
      this(var1, Course.single("原词表", var2));
   }

   Overlay(Storage var1, Course var2) throws Exception {
      this(var1, var2, DesktopFiles.fromRuntime(), DesktopFiles.desktopHost());
   }

   Overlay(Storage var1, Course var2, DesktopFiles var3) throws Exception {
      this(var1, var2, var3, var3 != null);
   }

   Overlay(Storage var1, Course var2, DesktopFiles var3, boolean var4) throws Exception {
      this.desktopFiles = var3;
      this.desktopHost = var4;
      this.storage = var1;
      this.catalog = var2;
      this.pronunciation = new Pronunciation(var1.directory);
      this.progress = var1.loadProgress();
      this.progress.reviewMode(var1.gameMode() == GameMode.REVIEW);
      this.session = new MasterySession(var2, this.progress, new Random());
      Class var5 = Class.forName("com.megacrit.cardcrawl.helpers.FontHelper");
      this.font = (BitmapFont)var5.getField("tipBodyFont").get(null);
      if (this.font == null) {
         throw new IllegalStateException("tipBodyFont unavailable");
      } else {
         this.baseFont = this.font;
         this.overlayFonts = new OverlayFonts(this.baseFont);
         this.unscaledCapHeight = Math.max(1.0F, this.font.getCapHeight() / this.font.getData().scaleY);
         Class var6 = Class.forName("com.megacrit.cardcrawl.core.Settings");
         this.widthField = var6.getField("WIDTH");
         this.heightField = var6.getField("HEIGHT");
         Pixmap var7 = new Pixmap(1, 1, Format.RGBA8888);
         var7.setColor(Color.WHITE);
         var7.fill();
         this.pixel = new Texture(var7);
         var7.dispose();
         if (var1.gameMode() == GameMode.REVIEW && !var1.reviewGuideSeen) {
            this.change(Overlay.Mode.REVIEW_GUIDE);
         }
      }
   }

   void enqueue(String var1) {
      if (this.riverRealm == null || !this.riverRealm.ownsFlow()) {
         if (this.rooms == null || !this.rooms.ownsFlow()) {
            if (this.lesson == null || !this.lesson.ownsFlow()) {
               if (this.challenge == null || !this.challenge.ownsFlow()) {
                  if ((this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal())
                     && this.mode != Overlay.Mode.EXAM
                     && !this.suspended
                     && !this.session.finished()
                     && !this.roomChallenge.active()
                     && this.mode != Overlay.Mode.ROOM_CHOICE) {
                     this.queue.add(var1);
                     if (this.mode == Overlay.Mode.HIDDEN) {
                        this.nextQuiz();
                     }
                  }
               }
            }
         }
      }
   }

   boolean learningEnded() {
      return this.journey != null && this.journey.terminal();
   }

   private void nextQuiz() {
      if (this.learningEnded()) {
         this.queue.clear();
         this.current = null;
         this.roomChallenge.clear();
         this.change(Overlay.Mode.HIDDEN);
      } else {
         this.quizRules = this.storage.healthRules.copy();
         if (this.roomChallenge.active()) {
            this.reason = "房间挑战 " + (this.roomChallenge.answered() + 1) + "/" + this.roomChallenge.target();
            this.completedBookReview = this.session.finished() && !this.progress.reviewMode();
            this.review = this.completedBookReview ? this.completedReviews.next(this.session.course) : this.session.select();
         } else {
            if (this.session.finished()) {
               this.queue.clear();
               this.current = null;
               this.change(Overlay.Mode.HIDDEN);
               return;
            }

            this.reason = this.queue.take();
            if (this.reason == null) {
               this.current = null;
               this.change(Overlay.Mode.HIDDEN);
               return;
            }

            this.completedBookReview = false;
            this.review = this.session.select();
         }

         this.current = this.review.word;
         this.meaningDisplay = this.current.meaning.replaceAll("\\s+", " ");
         this.revealed = false;
         this.meaningPage = 0;
         this.change(Overlay.Mode.QUIZ);
      }
   }

   private void completeQuiz(boolean var1) {
      long started022 = System.nanoTime();
      if (this.review != null && this.revealed) {
         if (this.rooms != null && this.rooms.ownsFlow()) {
            this.rooms.answer(var1);
         } else {
            this.completeQuizSaved(var1);
         }
      }

      Object var8 = null;
      Patch022.slow("quiz answer", started022);
   }

   private void completeQuizSaved(boolean var1) {
      if (this.review != null && this.revealed) {
         MasteryProgress.Record var2 = this.progress.get(this.review.key);
         this.progress.answer(this.review.key, var1);

         try {
            this.storage.saveProgress(this.progress);
         } catch (IOException var4) {
            this.progress.restore(this.review.key, var2);
            this.showMessage("进度没有保存成功，本次选择尚未记入。\n请返回后重试，或暂停查词。\n" + var4.getMessage(), () -> this.change(Overlay.Mode.QUIZ));
            return;
         }

         int var3 = this.review.chapterIndex;
         if (!this.afterGrade(this.review.key, var2, this.progress.get(this.review.key))) return;
         if (this.completedBookReview) {
            this.refreshLearning();
         } else {
            this.session.answerSaved();
         }

         this.recognitionThisRoom = this.recognitionThisRoom | VocabularySpire.tryAwardApproval();
         if (!this.roomChallenge.active()
            && !this.completedBookReview
            && this.session.chapterIndex() != var3
            && this.chapterMastered(this.session.course.chapters.get(var3))) {
            this.pendingNotebookChapters.add("chapter:" + this.session.course.chapters.get(var3).id);
            this.retryNotebookChapter();
         }

         if (this.roomChallenge.active()) {
            this.roomChallenge.answerSaved(var1);
            if (this.progress.reviewMode() && this.session.finished()) {
               this.roomChallenge.limitTo(this.roomChallenge.answered());
            }

            if (this.roomChallenge.finished()) {
               this.current = null;
               this.showMessage("挑战完成 " + this.roomChallenge.target() + "/" + this.roomChallenge.target(), this::closeRoomReview);
            } else {
               this.nextQuiz();
            }
         } else {
            if (this.session.finished()) {
               this.queue.clear();
               this.current = null;
               if (this.progress.reviewMode()) {
                  this.showReviewCompletion();
               } else {
                  this.showMessage("全部 " + this.session.course.chapters.size() + " 章已掌握。", () -> this.change(Overlay.Mode.HIDDEN));
               }
            } else if (this.session.chapterIndex() != var3) {
               this.current = null;
               this.showMessage(this.session.course.position(var3) + (this.progress.reviewMode() ? "已检测。" : "已掌握。"), this::nextQuiz);
            } else {
               this.nextQuiz();
            }
         }
      }
   }

   private void pauseReviews() {
      if (this.setReviewPause(true)) {
         this.change(Overlay.Mode.HIDDEN);
      }
   }

   private void toggleReviewPause() {
      this.setReviewPause(!this.suspended);
   }

   private boolean setReviewPause(boolean var1) {
      if (this.journey != null && !this.journey.setReviewPause(var1)) {
         return false;
      } else {
         this.restoreReviewPause(var1);
         this.notice = var1 ? "本局自动查词已暂停 · 可在难度设置恢复" : "自动查词已恢复 · 下次出牌或进房时继续";
         return true;
      }
   }

   void restoreReviewPause(boolean var1) {
      this.suspended = var1;
      this.queue.clear();
      this.current = null;
      this.review = null;
      this.quizRules = null;
      this.roomChallenge.clear();
   }

   void recover(String var1) {
      this.suspended = true;
      this.queue.clear();
      this.current = null;
      this.notice = var1;
      this.roomChallenge.clear();
      this.change(Overlay.Mode.HIDDEN);
   }

   private boolean learningMode(Overlay.Mode var1) {
      return var1 == Overlay.Mode.SCOPE
         || var1 == Overlay.Mode.ACT_REVIEW
         || var1 == Overlay.Mode.QUIZ
         || var1 == Overlay.Mode.ROOM_CHOICE
         || var1 == Overlay.Mode.ROOM_ERROR
         || var1 == Overlay.Mode.EXAM
         || var1 == Overlay.Mode.DEATH_CHECK
         || var1 == Overlay.Mode.CHALLENGE
         || var1 == Overlay.Mode.LESSON
         || var1 == Overlay.Mode.RIVER_CHECK
         || var1 == Overlay.Mode.REALM;
   }

   private void change(Overlay.Mode var1) {
      if (this.learningEnded() && this.learningMode(var1)) {
         this.queue.clear();
         this.current = null;
         this.roomChallenge.clear();
         var1 = Overlay.Mode.HIDDEN;
      }

      this.pronunciation.clear();
      if (var1 == Overlay.Mode.HIDDEN && !this.learningEnded() && !this.suspended && !this.session.finished() && this.queue.size() > 0) {
         this.nextQuiz();
      } else {
         if (this.hudCaptured && var1 != Overlay.Mode.HIDDEN) {
            this.hudInterrupted = true;
         }

         this.mode = var1;
         this.armed = false;
         this.pressed = -1;
      }
   }

   void enterRoom() {
      if (!this.suspended) {
         if (this.riverRealm == null || !this.riverRealm.ownsFlow()) {
            if (this.session.course.totalWords != 0 && (!this.progress.reviewMode() || !this.session.finished())) {
               if (this.lesson == null || !this.lesson.ownsFlow()) {
                  if (this.challenge == null || !this.challenge.ownsFlow()) {
                     if (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) {
                        if (this.exams == null || !this.exams.ownsFlow()) {
                           if (this.rooms != null) {
                              this.rooms.enter();
                           } else {
                              this.queue.clear();
                              this.current = null;
                              this.roomChallenge.clear();
                              this.recognitionThisRoom = false;
                              this.change(Overlay.Mode.ROOM_CHOICE);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void startRoomChallenge(int var1) {
      if (this.rooms != null) {
         this.rooms.start(var1);
      } else {
         this.roomChallenge.start(var1);
         if (this.progress.reviewMode()) {
            this.roomChallenge.limitTo(this.studyRemaining());
         }

         this.queue.clear();
         this.nextQuiz();
      }
   }

   void showRoomReview(RoomChallenge var1) {
      this.roomChallenge.copyFrom(var1);
      this.queue.clear();
      this.current = null;
      if ("CHOICE".equals(var1.stage)) {
         this.change(Overlay.Mode.ROOM_CHOICE);
      } else if ("RESULT".equals(var1.stage)) {
         this.showMessage(
            "挑战完成 " + var1.target() + "/" + var1.target() + "\n错误 " + var1.mistakes() + " 个"
               + (this.vanilla() ? "" : " · 扣除 " + var1.hpLoss() + " 点生命"),
            Patch022.action(this, "closeRoomResult022")
         );
      } else if ("QUESTIONS".equals(var1.stage) && var1.current != null) {
         if (this.reviewIndex022 == null) {
            this.reviewIndex022 = new ReviewIndex022();
         }

         this.review = this.reviewIndex022.find(this.course(), var1.current.key);
         if (this.review == null) {
            throw new IllegalStateException("当前挑战词条不在词库中");
         } else {
            this.current = this.review.word;
            this.reason = "房间挑战 " + (var1.answered() + 1) + "/" + var1.target();
            this.meaningDisplay = this.current.meaning.replaceAll("\\s+", " ");
            this.revealed = false;
            this.meaningPage = 0;
            this.change(Overlay.Mode.QUIZ);
         }
      }
   }

   void closeRoomReview() {
      this.queue.clear();
      this.current = null;
      this.roomChallenge.clear();
      if (!this.learningEnded() && this.progress.reviewMode() && this.session.finished() && this.session.course.totalWords > 0) {
         this.showReviewCompletion();
      } else {
         this.change(Overlay.Mode.HIDDEN);
      }
   }

   void openRoomError() {
      this.change(Overlay.Mode.ROOM_ERROR);
   }

   boolean approvalGoalComplete() {
      return ChapterMilestones.completed(this.session.course, this::runMastered, 1);
   }

   void approvalGranted() {
      this.recognitionThisRoom = true;
   }

   Course course() {
      return this.session.course;
   }

   Course notebookCourse() {
      return this.catalog;
   }

   boolean selectingScope() {
      return this.selectingScope;
   }

   void applyScope(Set<String> var1) {
      if (this.journey != null && this.journey.run.state().endReason != null) {
         this.releaseScope022();
      } else if (!Objects.equals(this.scope, var1)) {
         this.scope = var1 == null ? null : new HashSet<>(var1);
         this.session = this.studySession(this.catalog.selected(this.scope), new Random());
         this.completedReviews.clear();
      }
   }

   void scopeConfirmed() {
      this.nextRunBook = null;
      this.selectingScope = false;
      this.queue.clear();
      this.current = null;
      this.refreshLearning();
      this.change(Overlay.Mode.HIDDEN);
   }

   void openActReview() {
      if (this.mode != Overlay.Mode.ACT_REVIEW) {
         this.queue.clear();
         this.current = null;
         this.actChanged();
         ActReview review = this.journey == null ? null : this.journey.run.state().actReview;
         if (review != null && !review.questions.isEmpty()) {
            this.showFirstTriggerNotice(
               "act",
               "跨幕考试首次触发\n本幕错误压力达到 2 次的单词会各考一次。\n答对清除该词压力；答错保留压力，不改普通学习记录。",
               () -> this.change(Overlay.Mode.ACT_REVIEW)
            );
         }
      }
   }

   void actChanged() {
      this.revealed = false;
      this.meaningPage = 0;
      ActReview var1 = this.journey.run.state().actReview;
      if (var1 != null && !var1.finished()) {
         this.meaningDisplay = var1.current().meaning.replaceAll("\\s+", " ");
      }

      this.change(Overlay.Mode.ACT_REVIEW);
   }

   void closeActReview() {
      if (this.mode == Overlay.Mode.ACT_REVIEW) {
         this.change(Overlay.Mode.HIDDEN);
      }
   }

   MasteryProgress progress() {
      return this.progress;
   }

   void refreshLearning() {
      this.session = this.studySession(this.session.course, new Random());
   }

   boolean isolatedStudy() {
      return this.journey != null && !this.journey.terminal() && this.journey.run.state().isolatedStudy;
   }

   boolean runMastered(String key) {
      return this.journey == null ? this.progress.mastered(key) : this.journey.run.state().mastered(key, this.progress);
   }

   private boolean chapterMastered(Chapter chapter) {
      for (int i = 0; i < chapter.words.size(); i++) if (!this.runMastered(chapter.wordKey(i))) return false;
      return true;
   }

   MasterySession studySession(Course course, Random random) {
      return new MasterySession(course, this.progress, random, false, this.isolatedStudy()
         ? key -> this.journey.run.state().completed(key, this.progress) : null);
   }

   int studyRemaining() {
      return this.isolatedStudy() ? this.session.remaining() : this.progress.remaining(this.course());
   }

   void examInfo(String var1) {
      this.showMessage(var1, () -> this.change(Overlay.Mode.HIDDEN));
   }

   void openExam() {
      if (this.riverRealm == null || !this.riverRealm.ownsFlow()) {
         if (this.rooms == null || !this.rooms.ownsFlow()) {
            if (this.lesson == null || !this.lesson.ownsFlow()) {
               if (this.challenge == null || !this.challenge.ownsFlow()) {
                  if (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) {
                     if (this.mode != Overlay.Mode.EXAM) {
                        this.queue.clear();
                        this.current = null;
                        this.roomChallenge.clear();
                        this.examPage = 0;
                        this.examChanged();
                        this.showFirstTriggerNotice(
                           "cet4",
                           "战后四级首次触发\n先选要强化的卡牌和数值，再完成 20 词考试。\n答对题数只影响本次强化成功率，不改变本局压力。",
                           () -> this.change(Overlay.Mode.EXAM)
                        );
                     }
                  }
               }
            }
         }
      }
   }

   void examChanged() {
      if (this.lesson == null || !this.lesson.ownsFlow()) {
         if (this.challenge == null || !this.challenge.ownsFlow()) {
            if (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) {
               if (this.exams != null && this.exams.ownsFlow()) {
                  this.revealed = false;
                  this.meaningPage = 0;
                  ExamSession var1 = this.exams.exam();
                  if (var1 != null && "QUESTIONS".equals(var1.stage) && !var1.questionsDone()) {
                     this.meaningDisplay = var1.current().meaning.replaceAll("\\s+", " ");
                  }

                  this.change(Overlay.Mode.EXAM);
               }
            }
         }
      }
   }

   void endExam() {
      if (this.mode == Overlay.Mode.EXAM) {
         this.refreshLearning();
         this.current = null;
         this.queue.clear();
         this.change(Overlay.Mode.HIDDEN);
      }
   }

   void creditNotebook(JourneyRunSave.State var1, String var2) throws Exception {
      if (!this.vanilla() && this.notebook != null) {
         this.notebook.credit(var1, var2);
      }
   }

   private void retryNotebookChapter() {
      if (this.notebook != null && !this.pendingNotebookChapters.isEmpty() && this.notebook.journalAvailable()) {
         try {
            Iterator var1 = this.pendingNotebookChapters.iterator();

            while (var1.hasNext()) {
               this.notebook.group((String)var1.next());
               var1.remove();
            }
         } catch (Exception var2) {
            this.notice = "整章充能尚未保存，将重试。";
         }
      }
   }

   StudyHealthRules activeRules() {
      if (this.journey != null && this.journey.death() != null && this.journey.death().active() && this.journey.death().healthRules != null) {
         return this.journey.death().healthRules;
      } else if (this.rooms != null
         && this.rooms.review() != null
         && ("QUESTIONS".equals(this.rooms.review().stage) || "GRADING".equals(this.rooms.review().stage))
         && this.rooms.review().healthRules != null) {
         return this.rooms.review().healthRules;
      } else if (this.exams != null && this.exams.exam() != null && "QUESTIONS".equals(this.exams.exam().stage) && this.exams.exam().healthRules != null) {
         return this.exams.exam().healthRules;
      } else if (this.lesson != null && this.lesson.session() != null && this.lesson.session().active() && this.lesson.session().healthRules != null) {
         return this.lesson.session().healthRules;
      } else if (this.challenge != null && this.challenge.review() != null && this.challenge.review().active() && this.challenge.review().healthRules != null) {
         return this.challenge.review().healthRules;
      } else {
         return this.mode == Overlay.Mode.QUIZ && this.quizRules != null ? this.quizRules : this.storage.healthRules;
      }
   }

   void openReport() {
      if (this.mode != Overlay.Mode.REPORT) {
         this.queue.clear();
         this.current = null;
         this.reportStatus = "";
         this.change(Overlay.Mode.REPORT);
      }
   }

   void reportDecided(boolean var1) {
      this.change(Overlay.Mode.HIDDEN);
      if (var1) {
         this.exportRunReport(Overlay.Mode.HIDDEN);
      }
   }

   private void exportRunReport(Overlay.Mode returnMode) {
      if (!this.hasRunSummary()) {
         this.showMessage("请先开启一局并确定本局词表。", () -> this.change(returnMode));
         return;
      }
      this.exportReturn = returnMode;
      this.reportExport = true;
      this.wordbookExport = null;
      this.screeningExport = this.reviewExport = false;
      GameMode reportMode = this.journey.run.gameMode();
      this.beginExport(StudyExport.report(this.runCourse022(), this.progress, this.journey.run.state(),
         reportMode == null ? this.progress.reviewMode() : reportMode == GameMode.REVIEW), null);
      this.retryReportExport();
   }

   private void beginExport(StudyExport.Snapshot snapshot, File file) {
      if (this.exportDownload != null) this.exportDownload.close();
      this.exportDownload = null;
      this.exportSnapshot = snapshot;
      this.exportedFile = file;
      this.desktopSavedFile = null;
      this.exportStatus = "";
   }

   private void retryReportExport() {
      try {
         this.exportedFile = this.exportSnapshot.ensureFile(this.storage.directory, this.exportedFile);
         this.change(Overlay.Mode.EXPORT);
         this.offerExport();
      } catch (SecurityException | IOException var2) {
         this.exportStatus = "报告生成失败，可重试或返回，仍可开启新局。\n" + var2.getMessage();
         this.change(Overlay.Mode.EXPORT);
      }
   }

   boolean afterGrade() {
      return this.journey == null || this.journey.afterGrade();
   }

   boolean afterGrade(String var1, MasteryProgress.Record var2, MasteryProgress.Record var3) {
      return this.journey == null || this.journey.afterGrade(var1, var2, var3);
   }

   void cancelCardExamForDeath() {
      if (this.exams != null) {
         this.exams.stopForDeath();
      }
   }

   void cancelForDeath() {
      if (this.lesson != null) {
         this.lesson.stopForDeath();
      }

      this.cancelCardExamForDeath();
      this.queue.clear();
      this.current = null;
      this.roomChallenge.clear();
      this.change(Overlay.Mode.HIDDEN);
   }

   void openDeathCheck() {
      if (this.mode != Overlay.Mode.DEATH_CHECK) {
         this.queue.clear();
         this.current = null;
         this.roomChallenge.clear();
         this.deathChanged();
         DeathReview review = this.journey == null ? null : this.journey.death();
         if (review != null && "CHOICE".equals(review.stage)) {
            this.showFirstTriggerNotice(
               "revival",
               "复活考首次触发\n先选择春秋蝉或三气归来。选择三气归来后参加复活考，按答对比例决定复活生命。\n未答的词不会计入错误。",
               () -> this.change(Overlay.Mode.DEATH_CHECK)
            );
         }
      }
   }

   void firstPressureNotice() {
      this.showFirstTriggerNotice(
         "pressure",
         "错词压力首次触发\n同一单词累计错误达到 2 次后，会被计入跨幕考试，并使敌方获得压力增益。\n进房挑战只能削减本房增益，跨幕考试答对才会清除该词压力。",
         () -> this.change(Overlay.Mode.HIDDEN)
      );
   }

   private void showFirstTriggerNotice(String kind, String text, Runnable after) {
      boolean seen;
      if ("cet4".equals(kind)) seen = this.storage.firstCET4NoticeSeen;
      else if ("act".equals(kind)) seen = this.storage.firstActNoticeSeen;
      else if ("pressure".equals(kind)) seen = this.storage.firstPressureNoticeSeen;
      else if ("revival".equals(kind)) seen = this.storage.firstRevivalNoticeSeen;
      else return;
      if (seen) return;
      if ("cet4".equals(kind)) this.storage.firstCET4NoticeSeen = true;
      else if ("act".equals(kind)) this.storage.firstActNoticeSeen = true;
      else if ("pressure".equals(kind)) this.storage.firstPressureNoticeSeen = true;
      else this.storage.firstRevivalNoticeSeen = true;
      this.storage.save();
      this.showMessage(text, after);
   }

   void showUpdateNotice() {
      if (this.updateNoticeOpen || this.mode == Overlay.Mode.MESSAGE || !UpdateNotice.shouldShow(this.storage)) return;
      Overlay.Mode returnMode = this.mode;
      this.updateNoticeOpen = true;
      this.showMessage(UpdateNotice.CONTENT, () -> {
         UpdateNotice.acknowledge(this.storage);
         this.updateNoticeOpen = false;
         this.change(returnMode);
      });
      this.messageTitle = "版本更新 " + UpdateNotice.VERSION;
   }

   String starEyeDescription(EnemyPressure.Snapshot currentBattle) {
      if (this.journey == null) return "有意思...有意思 NL 记录本局错词提供的敌方增益。";
      JourneyRunSave.State state = this.journey.run.state();
      EnemyPressure.WordPressure words = new EnemyPressure.WordPressure(this.course(), state.pressure);
      boolean inBattle = currentBattle != null;
      EnemyPressure.Snapshot result = inBattle ? currentBattle : new EnemyPressure.Snapshot(
         words, Math.max(1, state.pressureAct), 0, false, EnemyPressure.scoreGuideEquipped());
      String text = "当前错词压力合计：" + words.total
         + " NL ≥2 次 " + words.atTwo + " 词 → 多层护甲 +" + words.plated()
         + " NL ≥3 次 " + words.atThree + " 词 → 金属化 +" + words.metallicize()
         + " NL ≥4 次 " + words.atFour + " 词 → 力量 +" + words.strength()
         + " NL 错词提供再生 +0"
         + (inBattle ? " NL 本场开战结算" : " NL 下场预估（未扣本房答题）")
         + " NL 护甲 " + result.plated + " · 金属化 " + result.metallicize
         + " NL 再生 " + result.regeneration + " · 力量 " + result.strength;
      if (result.act > 0) {
         text += " NL 第 " + result.act + " 幕前三项基础 " + EnemyPressure.Snapshot.baseLayers(result.act)
            + " · 力量 " + EnemyPressure.Snapshot.baseStrength(result.act);
         if (result.roomReduction > 0) text += " NL 本房答对减前三项各 " + result.roomReduction;
         if (result.perfectRoom) text += " NL 本房全对减力量 1";
         if (result.scoreGuide) text += " NL 提分秘籍减前三项各 1";
      }
      return text;
   }

   void deathChanged() {
      this.revealed = false;
      this.meaningPage = 0;
      DeathReview var1 = this.journey.death();
      if (var1 != null && "QUESTIONS".equals(var1.stage) && !var1.finished()) {
         this.meaningDisplay = var1.current().meaning.replaceAll("\\s+", " ");
      }

      this.change(Overlay.Mode.DEATH_CHECK);
   }

   void closeJourney() {
      if (this.mode == Overlay.Mode.DEATH_CHECK || this.mode == Overlay.Mode.JOURNEY_ERROR) {
         this.refreshLearning();
         this.change(Overlay.Mode.HIDDEN);
      }
   }

   void openJourneyError() {
      if (this.mode != Overlay.Mode.JOURNEY_ERROR) {
         this.journeyReturnMode = this.mode;
         this.change(Overlay.Mode.JOURNEY_ERROR);
      }
   }

   void journeyRetryFinished() {
      if (this.mode == Overlay.Mode.JOURNEY_ERROR) {
         this.change(this.isolatedStudy() && this.journeyReturnMode == Overlay.Mode.QUIZ && this.rooms != null && !this.rooms.ownsFlow()
            ? Overlay.Mode.HIDDEN : this.journeyReturnMode);
         if (this.mode == Overlay.Mode.EXAM && this.exams != null) {
            this.exams.resumeAfterJourney();
            this.examChanged();
         }

         if (this.mode == Overlay.Mode.CHALLENGE) {
            this.challengeChanged();
         }

         if (this.mode == Overlay.Mode.LESSON && this.lesson != null) {
            this.lesson.resumeAfterJourney();
            this.lessonChanged();
         }
      }
   }

   void showAchievement() {
      this.showMessage("最终胜利！\n\n成就已解锁：这就是四级吗\n已击败腐化之心。", () -> this.change(Overlay.Mode.HIDDEN));
   }

   void openChallenge() {
      if (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) {
         if (this.mode != Overlay.Mode.CHALLENGE) {
            this.challengeReturnMode = this.mode;
            this.challengeChanged();
         }
      }
   }

   void challengeChanged() {
      if (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) {
         if (this.challenge != null && this.challenge.ownsFlow()) {
            this.challengeRevealed = false;
            this.challengeMeaningPage = 0;
            ProtectedRestReview var1 = this.challenge.review();
            if (var1 != null && var1.current != null) {
               this.challengeMeaning = var1.current.meaning.replaceAll("\\s+", " ");
            }

            this.change(Overlay.Mode.CHALLENGE);
         }
      }
   }

   void closeChallenge() {
      if (this.mode == Overlay.Mode.CHALLENGE) {
         this.change(this.challengeReturnMode);
      }
   }

   void resumeRun() {
      this.selectingScope = false;
      this.queue.clear();
      this.current = null;
      this.change(Overlay.Mode.HIDDEN);
   }

   void newRun() {
      this.endedCourse022 = null;
      this.endedRun022 = null;
      this.queue.clear();
      this.current = null;
      this.roomChallenge.clear();
      this.suspended = false;
      this.pendingNotebookChapters.clear();
      this.recognitionThisRoom = false;
      this.challengeReturnMode = this.journeyReturnMode = this.lessonReturnMode = this.riverReturnMode = Overlay.Mode.HIDDEN;
      this.scope = null;
      this.syncGameMode(this.journey == null ? this.storage.gameMode() : this.journey.run.gameMode());
      this.session = new MasterySession(this.catalog, this.progress, new Random());
      this.selectedScope.clear();
      this.nextRunBook = null;

      try { this.storage.saveNextRunBook(null); }
      catch (IOException ignored) { }

      if (this.journey != null && this.journey.vanilla()) {
         this.resumeRun();
         return;
      }

      this.lastScope.clear();
      try {
         this.lastScope.addAll(this.storage.loadRunSelection(this.catalog));
      } catch (IOException e) {
         VocabularySpire.log("read last run selection", e);
         for (Chapter chapter : this.catalog.chapters) {
            this.lastScope.add(chapter.id);
         }
         this.notice = "无法读取上一局选词，已默认全选。";
      }

      this.selectedScope.addAll(this.lastScope);
      this.scopeProgress.clear();
      for (Chapter chapter : this.catalog.chapters) {
         this.scopeProgress.put(chapter.id, this.progress.chapterProgress(chapter, this.progress.reviewMode()));
      }

      this.scopePart = null;
      this.scopePage = 0;
      this.scopeChapterPage = 0;
      this.selectingScope = true;
      this.change(Overlay.Mode.SCOPE);
   }

   private void layoutRunScope() {
      if (this.scopePart == null) {
         for (int row = 0; row < 5 && this.scopePage * 5 + row < this.catalog.parts.size(); row++) {
            CoursePart book = this.catalog.parts.get(this.scopePage * 5 + row);
            long selected = book.chapters.stream().filter(chapter -> this.selectedScope.contains(chapter.id)).count();
            long finished = book.chapters.stream().filter(chapter -> this.scopeProgress.get(chapter.id) == chapter.words.size()).count();
            float y = 165 - row * 66;
            boolean allSelected = selected == book.chapters.size();
            this.button(allSelected ? "整组取消" : "整组选中", -500, y, 220, 56, () -> {
               for (Chapter chapter : book.chapters) {
                  if (allSelected) this.selectedScope.remove(chapter.id);
                  else this.selectedScope.add(chapter.id);
               }
            }).selected = allSelected;
            this.button(shorten(book.name, 24) + " · 已选 " + selected + "/" + book.chapters.size() + " 章 · 完成 " + finished + " 章 ›",
               -262, y, 762, 56, () -> {
                  this.scopePart = book;
                  this.scopeChapterPage = 0;
               });
         }
         this.button("上一页", -500, -181, 220, 54, () -> this.scopePage--).enabled = this.scopePage > 0;
         this.button("恢复上一局选择", -245, -181, 490, 54, () -> {
            this.selectedScope.clear();
            this.selectedScope.addAll(this.lastScope);
         }).enabled = !this.selectedScope.equals(this.lastScope);
         this.button("下一页", 280, -181, 220, 54, () -> this.scopePage++).enabled = (this.scopePage + 1) * 5 < this.catalog.parts.size();
         Overlay.Button confirm = this.button("确认 " + this.selectedScope.size() + " 章并开始", -360, -305, 720, 72,
            () -> this.journey.selectScope(this.selectedScope));
         confirm.primary = true;
         confirm.enabled = !this.selectedScope.isEmpty() || this.catalog.chapters.isEmpty();
      } else {
         for (int row = 0; row < 5 && this.scopeChapterPage * 5 + row < this.scopePart.chapters.size(); row++) {
            int index = this.scopeChapterPage * 5 + row;
            Chapter chapter = this.scopePart.chapters.get(index);
            int complete = this.scopeProgress.get(chapter.id);
            String status = complete < 0 ? "未开始" : complete == chapter.words.size() ? "已完成" : "进行中";
            boolean selected = this.selectedScope.contains(chapter.id);
            this.button((selected ? "[已选] " : "[未选] ") + "第 " + (index + 1) + " 章 · " + shorten(chapter.name, 23)
               + " · " + status + " " + Math.max(0, complete) + "/" + chapter.words.size(), -500, 165 - row * 66, 1000, 56, () -> {
                  if (!this.selectedScope.remove(chapter.id)) this.selectedScope.add(chapter.id);
               }).selected = selected;
         }
         this.button("上一页", -500, -181, 220, 54, () -> this.scopeChapterPage--).enabled = this.scopeChapterPage > 0;
         this.button("下一页", 280, -181, 220, 54, () -> this.scopeChapterPage++).enabled = (this.scopeChapterPage + 1) * 5 < this.scopePart.chapters.size();
         this.button("返回词表", -360, -305, 720, 72, () -> this.scopePart = null).primary = true;
      }
   }

   private void drawRunScope(SpriteBatch batch) {
      String description;
      if (this.scopePart != null) {
         description = shorten(this.scopePart.name, 38) + " · 点击章节切换是否加入本局";
      } else if (this.catalog.parts.isEmpty()) {
         description = "暂无词表，进入游戏后可在学习设置中导入。";
      } else {
         description = "沿用上一局选择和学习进度 · 新词表默认选中";
      }
      this.fitLabel(batch, description, 278, 1000, 48, 0.90F, this.palette.HEADING);
      if (this.scopePart == null && !this.catalog.chapters.isEmpty() && this.selectedScope.isEmpty()) {
         this.label(batch, "请选择至少一章", -210, 900, 0.78F, this.palette.MUTED);
      }
   }

   private GameMode gameMode() {
      if (!VocabularySpire.inRun() || this.journey == null) return this.storage.gameMode();
      GameMode mode = this.journey.run.gameMode();
      return mode == null ? this.storage.legacyGameMode() : mode;
   }

   private boolean vanilla() {
      return this.gameMode() == GameMode.VANILLA;
   }

   void syncGameMode(GameMode mode) {
      boolean review = (mode == null ? this.storage.legacyGameMode() : mode) == GameMode.REVIEW;
      if (review != this.progress.reviewMode()) {
         this.progress.reviewMode(review);
         this.refreshLearning();
      }
   }

   private void selectGameMode(GameMode next) {
      boolean inRun = VocabularySpire.inRun();
      GameMode currentMode = this.gameMode();
      if (currentMode == next || (inRun && (currentMode == GameMode.VANILLA || next == GameMode.VANILLA))) return;
      if (inRun && this.journey != null) {
         try {
            this.journey.gameMode(next);
         } catch (IOException error) {
            this.showMessage("游戏模式保存失败：" + error.getMessage(), () -> this.change(Overlay.Mode.SETTINGS));
            return;
         }
      }
      if (!inRun || this.storage.gameMode() != GameMode.VANILLA) {
         this.storage.gameMode(next);
         this.storage.save();
      }
      this.syncGameMode(next);
      this.queue.clear();
      this.current = null;
      this.roomChallenge.clear();
      this.completedReviews.clear();
      this.refreshLearning();
      if (inRun && this.journey != null) {
         this.journey.courseChanged();
      }

      this.notice = next.label;
      if (next == GameMode.VANILLA && !this.storage.vanillaGuideSeen) {
         this.storage.vanillaGuideSeen = true;
         this.storage.save();
         this.showMessage("原版模式使用《杀戮尖塔》的原版玩法，保留进房挑战、出牌查词和词表工具。\n答题只记录学习进度与错词，游戏数值按原版规则结算。",
            () -> this.change(Overlay.Mode.SETTINGS));
      } else if (next == GameMode.REVIEW && !this.storage.reviewGuideSeen) {
         this.change(Overlay.Mode.REVIEW_GUIDE);
      }
   }

   private void cycleEnglishTestFont() {
      this.selectEnglishTestFont(OverlayFonts.next(this.storage.englishTestFont));
   }

   private void selectEnglishTestFont(String face) {
      this.storage.englishTestFont = face;
      this.storage.save();
      this.notice = "英文题面字体已切换为「" + OverlayFonts.label(this.storage.englishTestFont) + "」";
   }

   private void finishReviewGuide() {
      this.storage.reviewGuideSeen = true;
      this.storage.save();
      this.change(Overlay.Mode.SETTINGS);
   }

   void openGuide() {
      if (this.journalSettings()) {
         this.guideReturn = this.mode;
         this.guidePage = 0;
         this.parchmentVisible = false;
         this.parchmentScroll = 0.0F;
         this.change(Overlay.Mode.GUIDE);
      }
   }

   boolean guiding() {
      return this.mode == Overlay.Mode.GUIDE;
   }

   private void finishGuide() {
      this.storage.guideSeen = true;
      this.storage.save();
      this.parchmentVisible = false;
      this.change(this.guideReturn);
   }

   private void minimizePlayGuide() {
      this.parchmentVisible = false;
      this.change(this.guideReturn);
   }

   private void closePlayGuide() {
      this.parchmentVisible = false;
      this.storage.playGuideFloatVisible = false;
      this.storage.save();
      this.change(this.guideReturn);
   }

   private void openPlayGuideFromFloat() {
      this.guideReturn = this.mode;
      this.guidePage = GuideContent025.TITLES.length - 1;
      this.parchmentVisible = true;
      this.parchmentScroll = 0.0F;
      this.change(Overlay.Mode.GUIDE);
   }

   private void nextGuidePage() {
      if (this.guidePage + 1 < FeatureGuide.PAGES.length) {
         this.guidePage++;
      } else {
         this.finishGuide();
      }
   }

   void openLesson() {
      if ((this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) && (this.challenge == null || !this.challenge.ownsFlow())) {
         if (this.mode != Overlay.Mode.LESSON) {
            this.lessonReturnMode = this.mode;
            this.lessonChanged();
         }
      }
   }

   void lessonChanged() {
      if ((this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal()) && (this.challenge == null || !this.challenge.ownsFlow())) {
         if (this.lesson != null && this.lesson.ownsFlow()) {
            this.revealed = false;
            this.meaningPage = 0;
            LessonSession var1 = this.lesson.session();
            if (var1 != null && "QUESTIONS".equals(var1.stage) && var1.index < 20) {
               this.meaningDisplay = var1.current().meaning.replaceAll("\\s+", " ");
            }

            this.change(Overlay.Mode.LESSON);
         }
      }
   }

   void closeLesson() {
      if (this.mode == Overlay.Mode.LESSON) {
         this.change(this.lessonReturnMode);
      }
   }

   boolean canEnterRealm() {
      return this.mode == Overlay.Mode.HIDDEN
         && (this.riverRealm == null || !this.riverRealm.ownsFlow())
         && (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal())
         && (this.rooms == null || !this.rooms.ownsFlow())
         && (this.lesson == null || !this.lesson.ownsFlow())
         && (this.challenge == null || !this.challenge.ownsFlow())
         && (this.exams == null || !this.exams.ownsFlow());
   }

   void openRealm() {
      if (this.mode != Overlay.Mode.REALM) {
         this.realmCardPage = 0;
         if (this.mode != Overlay.Mode.RIVER_CHECK) {
            this.riverReturnMode = this.mode;
         }

         this.change(Overlay.Mode.REALM);
      }
   }

   void openRiverCheck() {
      if (this.mode != Overlay.Mode.RIVER_CHECK) {
         if (this.mode != Overlay.Mode.REALM) {
            this.riverReturnMode = this.mode;
         }

         this.riverChanged();
      }
   }

   void riverChanged() {
      this.revealed = false;
      this.meaningPage = 0;
      RiverReview var1 = this.riverRealm.review();
      if (var1 != null && "QUESTIONS".equals(var1.stage) && !var1.finished()) {
         this.meaningDisplay = var1.current().meaning.replaceAll("\\s+", " ");
      }

      this.change(Overlay.Mode.RIVER_CHECK);
   }

   void closeRiverRealm() {
      if (this.mode == Overlay.Mode.RIVER_CHECK || this.mode == Overlay.Mode.REALM) {
         this.refreshLearning();
         this.change(this.riverReturnMode);
      }
   }

   boolean tick() {
      return this.tickAt(System.nanoTime());
   }

   boolean tickAt(long var1) {
      if (this.learningEnded()) {
         this.selectingScope = false;
         if (this.learningMode(this.mode)) {
            this.change(Overlay.Mode.HIDDEN);
         }
      }

      this.retryNotebookChapter();
      if (this.selectingScope && this.mode != Overlay.Mode.MESSAGE && this.mode != Overlay.Mode.JOURNEY_ERROR && this.mode != Overlay.Mode.REVIEW_GUIDE) {
         this.mode = Overlay.Mode.SCOPE;
      }

      boolean var3 = this.mode == Overlay.Mode.PICKER;
      if (this.desktopFiles != null) {
         DesktopFiles.Result var4 = this.desktopFiles.poll();
         if (var4 != null) {
            this.desktopResult(var4);
         }
      } else if (var3) {
         AmethystFilePicker.Result var12 = this.systemPicker.poll();
         if (var12 != null) {
            if (var12.status == AmethystFilePicker.Status.OK) {
               this.importFile(var12.file);
            } else if (var12.status == AmethystFilePicker.Status.CANCEL) {
               this.change(this.pickerReturnMode);
            } else {
               this.showMessage(var12.detail);
            }
         }
      }

      this.dimensions();
      this.layout();
      this.syncParchmentScrollInput();
      boolean var13 = var3 || this.mode != Overlay.Mode.HIDDEN;
      boolean var5 = Gdx.input.isButtonPressed(0) || Gdx.input.isTouched();
      boolean var6 = Gdx.input.justTouched();
      if (!var5 && !this.wasDown && !var6) {
         this.armed = true;
      }

      float var7 = Gdx.input.getX() * this.width / Math.max(1, Gdx.graphics.getWidth());
      float var8 = this.height - Gdx.input.getY() * this.height / Math.max(1, Gdx.graphics.getHeight());
      if (this.playGuideInput(var7, var8, var5)) {
         this.wasDown = var5;
         return true;
      }
      if (this.parchmentInput(var7, var8, var5, var6)) {
         this.wasDown = var5;
         return true;
      }
      if (!this.hudCaptured && var5 && !this.wasDown && this.armed && this.hudButton != null && this.hudButton.contains(var7, var8)) {
         this.hudCaptured = true;
         this.hudDragging = this.hudInterrupted = false;
         this.pressX = var7;
         this.pressY = var8;
         this.hudStartX = this.hudButton.x;
         this.hudStartY = this.hudButton.y;
      }

      if (this.hudCaptured) {
         if (this.mode != Overlay.Mode.HIDDEN) {
            this.hudInterrupted = true;
         }

         if (!this.hudInterrupted) {
            float var15 = var7 - this.pressX;
            float var18 = var8 - this.pressY;
            if (var15 * var15 + var18 * var18 >= 14.0F * this.scale * 14.0F * this.scale) {
               this.hudDragging = true;
            }

            if (this.hudDragging) {
               this.dragHudX = this.normalizeHud(this.hudStartX + var15, this.width, 160.0F, 14.0F);
               this.dragHudY = this.normalizeHud(this.hudStartY + var18, this.height, 64.0F, 16.0F);
            }
         }

         if (!var5) {
            this.hudCaptured = false;
            if (!this.hudInterrupted && this.hudDragging) {
               if (this.storage.hudX != this.dragHudX || this.storage.hudY != this.dragHudY) {
                  this.storage.hudX = this.dragHudX;
                  this.storage.hudY = this.dragHudY;
                  this.storage.save();
               }
            } else if (!this.hudInterrupted && this.hudButton != null && this.hudButton.contains(var7, var8)) {
               this.hudButton.run.run();
            }

            this.hudDragging = false;
         }

         this.wasDown = var5;
         return true;
      } else {
         if (var5 && !this.wasDown && this.armed) {
            this.pressed = this.hit(var7, var8);
            this.pressAt = var1;
            this.pressX = var7;
            this.pressY = var8;
            this.holdCancelled = false;
         }

         if (var5 && this.armed && this.pressed >= 0 && this.pressed < this.buttons.size() && this.buttons.get(this.pressed).hold != null) {
            Overlay.Button var9 = this.buttons.get(this.pressed);
            if (!var9.contains(var7, var8) || Math.abs(var7 - this.pressX) > 20.0F * this.scale || Math.abs(var8 - this.pressY) > 20.0F * this.scale) {
               this.holdCancelled = true;
            }

            if (!this.holdCancelled && var1 - this.pressAt >= 650000000L) {
               Runnable var10 = var9.hold;
               this.pressed = -1;
               var10.run();
            }
         }

         boolean var14 = this.mode == Overlay.Mode.HIDDEN && this.pressed >= 0;
         if (!var5 && this.wasDown && this.armed) {
            int var17 = this.hit(var7, var8);
            int var11 = this.pressed;
            this.pressed = -1;
            if (var11 >= 0 && var17 == var11 && var17 < this.buttons.size() && !this.holdCancelled) {
               this.buttons.get(var17).run.run();
            }
         } else if (!var5 && !this.wasDown && var6 && this.armed) {
            int var16 = this.hit(var7, var8);
            if (var16 >= 0) {
               var14 |= this.mode == Overlay.Mode.HIDDEN;
               this.buttons.get(var16).run.run();
            }
         }

         this.wasDown = var5;
         if (var13 && (Gdx.input.isKeyJustPressed(131) || Gdx.input.isKeyJustPressed(4))) {
            if (this.mode == Overlay.Mode.GUIDE) {
               this.finishGuide();
            } else if (this.mode != Overlay.Mode.REVIEW_GUIDE
               && this.mode != Overlay.Mode.SCOPE
               && this.mode != Overlay.Mode.ACT_REVIEW
               && (this.mode != Overlay.Mode.ROOM_SETTINGS || this.rooms == null || !this.rooms.ownsFlow())
               && this.mode != Overlay.Mode.RIVER_CHECK
               && (this.mode != Overlay.Mode.REALM || this.riverRealm.error() == null)
               && this.mode != Overlay.Mode.LESSON
               && this.mode != Overlay.Mode.CHALLENGE
               && this.mode != Overlay.Mode.DEATH_CHECK
               && this.mode != Overlay.Mode.JOURNEY_ERROR
               && this.mode != Overlay.Mode.ROOM_ERROR
               && this.mode != Overlay.Mode.EXAM
               && this.mode != Overlay.Mode.ROOM_CHOICE
               && (this.mode != Overlay.Mode.QUIZ || !this.roomChallenge.active())) {
               if (this.mode == Overlay.Mode.REALM) {
                  this.riverRealm.leaveRealm();
               } else if (this.mode == Overlay.Mode.NOTEBOOK_HIDE || this.mode == Overlay.Mode.NOTEBOOK_WORD) {
                  this.change(Overlay.Mode.NOTEBOOK);
               } else if (this.mode == Overlay.Mode.NOTEBOOK || this.mode == Overlay.Mode.NOTEBOOK_LOCKED) {
                  this.closeNotebook();
               } else if (this.mode == Overlay.Mode.QUIZ) {
                  this.pauseReviews();
               } else if (this.mode == Overlay.Mode.WORDS || this.mode == Overlay.Mode.RESET) {
                  this.change(Overlay.Mode.CHAPTERS);
               } else if (this.mode == Overlay.Mode.PART_REMOVE || this.mode == Overlay.Mode.ARCHIVE_PART) {
                  this.change(Overlay.Mode.CHAPTERS);
               } else if (this.mode == Overlay.Mode.WAREHOUSE_BOOK) {
                  this.change(Overlay.Mode.WAREHOUSE);
               } else if (this.mode == Overlay.Mode.WAREHOUSE_DELETE) {
                  this.change(Overlay.Mode.WAREHOUSE_BOOK);
               } else if (this.mode == Overlay.Mode.WAREHOUSE) {
                  this.change(this.warehouseBack);
               } else if (this.mode == Overlay.Mode.DRAGON) {
                  this.change(Overlay.Mode.SETTINGS);
               } else if (this.mode == Overlay.Mode.BROWSER || this.mode == Overlay.Mode.EXPORT_CHOICE) {
                  this.change(Overlay.Mode.TRANSFER);
               } else if (this.mode == Overlay.Mode.EXPORT_BOOKS || this.mode == Overlay.Mode.EXPORTED_BOOKS) {
                  this.leaveWordbookExport();
               } else if (this.mode == Overlay.Mode.ROOM_SETTINGS || this.mode == Overlay.Mode.EXAM_SETTINGS || this.mode == Overlay.Mode.RULES) {
                  this.change(Overlay.Mode.DIFFICULTY);
               } else if (this.mode == Overlay.Mode.CHAPTERS) {
                  this.change(Overlay.Mode.PARTS);
               } else if (this.mode == Overlay.Mode.PICKER) {
                  this.cancelPicker();
                  this.change(this.pickerReturnMode);
               } else if (this.mode == Overlay.Mode.MESSAGE) {
                  this.continueMessage();
               } else if (this.mode == Overlay.Mode.EXPORT) {
                  this.returnFromExport();
               } else if (this.mode == Overlay.Mode.REPORT && this.journey != null) {
                  this.journey.reportDecision(false);
               } else if (this.mode == Overlay.Mode.EXAM_LIBRARY) {
                  this.change(this.examLibraryBack);
               } else if (this.mode == Overlay.Mode.SCREEN_IMPORTS) {
                  this.change(Overlay.Mode.EXAM_LIBRARY);
               } else if (this.mode == Overlay.Mode.SCREEN_SECTIONS) {
                  this.screeningPage = 0;
                  this.change(this.screeningGroupBack);
               } else if (this.mode == Overlay.Mode.SCREEN_NUMBER) {
                  this.change(Overlay.Mode.SCREEN_BATCH);
               } else if (this.mode == Overlay.Mode.SCREEN_METHOD) {
                  this.change(this.screeningMethodBack);
               } else if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
                  this.pauseScreening();
               } else if (this.mode == Overlay.Mode.SCREEN_BATCH) {
                  this.leaveBatchSelection();
               } else if (this.mode == Overlay.Mode.SCREEN_CANCEL) {
                  this.change(Overlay.Mode.SCREEN_QUESTION);
               } else if (this.mode == Overlay.Mode.SCREEN_COMPLETE) {
                  this.screeningSections();
               } else {
                  this.change(this.mode == Overlay.Mode.SETTINGS ? Overlay.Mode.HIDDEN : Overlay.Mode.SETTINGS);
               }
            }
         }

         return var13 || this.mode != Overlay.Mode.HIDDEN || var14;
      }
   }

   private boolean showPlayGuideFloat() {
      return this.storage.playGuideFloatVisible
         && this.mode != Overlay.Mode.GUIDE
         && (this.mode == Overlay.Mode.HIDDEN || this.journalSettings());
   }

   private float[] playGuideRect() {
      float s = this.scale;
      float width = 228.0F * s;
      float height = 58.0F * s;
      float wordX = this.hudOffset(this.storage.hudX, this.width, 160.0F, 14.0F, 18.0F);
      float wordY = this.hudOffset(this.storage.hudY, this.height, 64.0F, 16.0F, 24.0F);
      float defaultX = wordX + 168.0F * s;
      if (defaultX + width > this.width - 14.0F * s) defaultX = wordX - (228.0F + 8.0F) * s;
      if (defaultX < 14.0F * s) defaultX = this.width - width - 14.0F * s;
      float defaultY = wordY;
      if (defaultY + height > this.height - 16.0F * s) defaultY = this.height - height - 16.0F * s;
      float x = this.hudOffset(this.storage.playGuideX, this.width, 228.0F, 14.0F, defaultX / Math.max(0.01F, s));
      float y = this.hudOffset(this.storage.playGuideY, this.height, 58.0F, 16.0F, defaultY / Math.max(0.01F, s));
      if (this.playGuideCaptured && this.playGuideDragging) {
         x = this.playGuideDrawX;
         y = this.playGuideDrawY;
      }
      return new float[]{x, y, width, height};
   }

   private boolean playGuideInput(float x, float y, boolean down) {
      if (!this.playGuideCaptured) {
         if (!this.showPlayGuideFloat() || !down || this.wasDown || !this.armed) return false;
         float[] rect = this.playGuideRect();
         if (x < rect[0] || x > rect[0] + rect[2] || y < rect[1] || y > rect[1] + rect[3]) return false;
         this.playGuideCaptured = true;
         this.playGuideDragging = false;
         this.playGuideStartX = rect[0];
         this.playGuideStartY = rect[1];
         this.playGuideDrawX = rect[0];
         this.playGuideDrawY = rect[1];
         this.playGuidePressX = x;
         this.playGuidePressY = y;
         this.pressed = -1;
         return true;
      }

      float dx = x - this.playGuidePressX;
      float dy = y - this.playGuidePressY;
      if (down) {
         if (dx * dx + dy * dy >= 14.0F * this.scale * 14.0F * this.scale) this.playGuideDragging = true;
         if (this.playGuideDragging) {
            float maxX = Math.max(0.0F, this.width - 228.0F * this.scale - 28.0F * this.scale);
            float maxY = Math.max(0.0F, this.height - 58.0F * this.scale - 32.0F * this.scale);
            this.playGuideDrawX = Math.max(14.0F * this.scale, Math.min(maxX + 14.0F * this.scale, this.playGuideStartX + dx));
            this.playGuideDrawY = Math.max(16.0F * this.scale, Math.min(maxY + 16.0F * this.scale, this.playGuideStartY + dy));
         }
         return true;
      }

      float[] rect = this.playGuideRect();
      boolean click = !this.playGuideDragging && x >= rect[0] && x <= rect[0] + rect[2] && y >= rect[1] && y <= rect[1] + rect[3];
      boolean close = click && x >= rect[0] + rect[2] - 36.0F * this.scale;
      if (this.playGuideDragging) {
         this.storage.playGuideX = this.normalizeHud(this.playGuideDrawX, this.width, 228.0F, 14.0F);
         this.storage.playGuideY = this.normalizeHud(this.playGuideDrawY, this.height, 58.0F, 16.0F);
         this.storage.save();
      } else if (close) {
         this.storage.playGuideFloatVisible = false;
         this.storage.save();
      } else if (click) {
         this.openPlayGuideFromFloat();
      }
      this.playGuideCaptured = false;
      this.playGuideDragging = false;
      return true;
   }

   private void drawPlayGuideFloat(SpriteBatch batch) {
      if (!this.showPlayGuideFloat()) return;
      float[] rect = this.playGuideRect();
      float x = rect[0], y = rect[1], s = this.scale;
      float closeWidth = 36.0F * s;
      this.rounded(batch, x, y - 3.0F * s, rect[2], rect[3], 12.0F * s, this.palette.SHADOW);
      this.rounded(batch, x, y, rect[2], rect[3], 12.0F * s, this.palette.BRASS);
      this.rounded(batch, x + 2.0F * s, y + 2.0F * s, rect[2] - 4.0F * s, rect[3] - 4.0F * s, 10.0F * s, this.palette.COVER);
      this.rect(batch, x + rect[2] - closeWidth, y + 5.0F * s, 1.0F * s, rect[3] - 10.0F * s, this.palette.EDGE);
      this.centered(batch, "游玩步骤", x, y + rect[3] / 2.0F, rect[2] - closeWidth, 0.76F, this.palette.ON_COVER);
      this.centered(batch, "×", x + rect[2] - closeWidth, y + rect[3] / 2.0F, closeWidth, 0.9F, this.palette.BRASS);
   }

   private boolean parchmentInput(float x, float y, boolean down, boolean justTouched) {
      if (this.mode != Overlay.Mode.GUIDE || this.guidePage != GuideContent025.TITLES.length - 1 || !this.parchmentVisible) return false;
      float s = this.scale;
      float left = this.width / 2.0F - 200.0F * s;
      float bottom = this.height / 2.0F - 270.0F * s;
      float right = this.width / 2.0F + 805.0F * s;
      float top = this.height / 2.0F + 250.0F * s;
      if (down && !this.wasDown && x >= left && x <= right && y >= bottom && y <= top) {
         this.parchmentDragging = true;
         this.parchmentDragY = y;
         this.pressed = -1;
         return true;
      }
      if (this.parchmentDragging) {
         if (down) {
            this.parchmentScroll = this.clampParchmentScroll(this.parchmentScroll + (y - this.parchmentDragY) / Math.max(0.01F, s));
            this.parchmentDragY = y;
            return true;
         }
         this.parchmentDragging = false;
         return true;
      }
      int wheel = this.parchmentWheelDelta;
      this.parchmentWheelDelta = 0;
      if (wheel != 0 && x >= left && x <= right && y >= bottom && y <= top) {
         this.parchmentScroll = this.clampParchmentScroll(this.parchmentScroll + wheel * 42.0F / Math.max(0.01F, s));
         return true;
      }
      return false;
   }

   private void syncParchmentScrollInput() {
      if (Gdx.input == null) return;
      boolean active = this.mode == Overlay.Mode.GUIDE
         && this.guidePage == GuideContent025.TITLES.length - 1
         && this.parchmentVisible;
      try {
         if (!active) {
            if (this.parchmentInstalledProcessor != null) {
               if (Gdx.input.getInputProcessor() == this.parchmentInstalledProcessor) {
                  Gdx.input.setInputProcessor(this.parchmentPreviousProcessor);
               }
               this.parchmentInstalledProcessor = null;
               this.parchmentPreviousProcessor = null;
               this.parchmentWheelDelta = 0;
            }
            return;
         }
         if (this.parchmentInstalledProcessor != null) return;
         if (this.parchmentWheelProcessor == null) {
            this.parchmentWheelProcessor = new InputAdapter() {
               @Override public boolean scrolled(int amount) {
                  parchmentWheelDelta += amount;
                  return false;
               }
            };
         }
         InputProcessor current = Gdx.input.getInputProcessor();
         this.parchmentPreviousProcessor = current;
         this.parchmentInstalledProcessor = current == null
            ? this.parchmentWheelProcessor
            : new InputMultiplexer(this.parchmentWheelProcessor, current);
         Gdx.input.setInputProcessor(this.parchmentInstalledProcessor);
      } catch (LinkageError | RuntimeException ignored) {
         this.parchmentInstalledProcessor = null;
         this.parchmentPreviousProcessor = null;
      }
   }

   private float clampParchmentScroll(float value) {
      float max = this.parchmentMaxScroll();
      return Math.max(0.0F, Math.min(max, value));
   }

   private float parchmentMaxScroll() {
      float contentHeight = this.parchmentLines().size() * PARCHMENT_LINE_HEIGHT;
      float viewportHeight = PARCHMENT_BODY_TOP - PARCHMENT_BODY_BOTTOM;
      return Math.max(0.0F, contentHeight - viewportHeight);
   }

   private List<String> parchmentLines() {
      ArrayList<String> lines = new ArrayList<String>();
      String body = GuideContent025.BODIES[GuideContent025.BODIES.length - 1];
      String[] paragraphs = body.split("\\n", -1);
      for (int paragraph = 0; paragraph < paragraphs.length; paragraph++) {
         String raw = paragraphs[paragraph];
         if (raw.isEmpty()) {
            lines.add("");
            continue;
         }
         int offset = 0;
         while (offset < raw.length()) {
            int count = Math.min(PARCHMENT_LINE_CODEPOINTS, raw.codePointCount(offset, raw.length()));
            int end = raw.offsetByCodePoints(offset, count);
            if (end < raw.length()) {
               int preferred = raw.offsetByCodePoints(end, -1);
               int floor = raw.offsetByCodePoints(offset, Math.max(1, count - 8));
               while (preferred > floor) {
                  char value = raw.charAt(preferred);
                  if ("，。；：、）》】！？".indexOf(value) >= 0) {
                     end = raw.offsetByCodePoints(preferred, 1);
                     break;
                  }
                  preferred = raw.offsetByCodePoints(preferred, -1);
               }
            }
            lines.add(raw.substring(offset, end).trim());
            offset = end;
         }
      }
      return lines;
   }

   private void dimensions() {
      try {
         this.width = this.widthField.getInt(null);
         this.height = this.heightField.getInt(null);
      } catch (IllegalAccessException var1) {
      }

      this.scale = Math.min(this.width / 1920.0F, this.height / 1080.0F);
   }

   private int hit(float var1, float var2) {
      for (int var3 = this.buttons.size() - 1; var3 >= 0; var3--) {
         if (this.buttons.get(var3).enabled && this.buttons.get(var3).contains(var1, var2)) {
            return var3;
         }
      }

      return -1;
   }

   private Overlay.Button button(String var1, float var2, float var3, float var4, float var5, Runnable var6) {
      float verticalOffset = this.mode == Overlay.Mode.RULES ? RULES_CONTENT_SHIFT : 0.0F;
      Overlay.Button var7 = new Overlay.Button(
         var1, this.width / 2.0F + var2 * this.scale, this.height / 2.0F + (var3 + verticalOffset) * this.scale, var4 * this.scale, var5 * this.scale, var6
      );
      this.buttons.add(var7);
      return var7;
   }

   private float hudTravel(float var1, float var2, float var3) {
      return Math.max(0.0F, var1 - (var2 + var3 * 2.0F) * this.scale);
   }

   private float hudOffset(int var1, float var2, float var3, float var4, float var5) {
      return var1 < 0 ? var5 * this.scale : var4 * this.scale + this.hudTravel(var2, var3, var4) * var1 / 10000.0F;
   }

   private int normalizeHud(float var1, float var2, float var3, float var4) {
      float var5 = this.hudTravel(var2, var3, var4);
      float var6 = var5 == 0.0F ? 0.0F : (var1 - var4 * this.scale) / var5;
      return Math.round(Math.max(0.0F, Math.min(1.0F, var6)) * 10000.0F);
   }

   private void layout() {
      this.buttons.clear();
      this.hudButton = null;
      if ((this.mode == Overlay.Mode.CHAPTERS || this.mode == Overlay.Mode.WORDS || this.mode == Overlay.Mode.RESET || this.mode == Overlay.Mode.PART_REMOVE || this.mode == Overlay.Mode.ARCHIVE_PART)
         && this.catalog.parts.isEmpty()) {
         this.change(Overlay.Mode.PARTS);
      }

      if (this.mode == Overlay.Mode.HIDDEN) {
         if (this.notebook != null && this.canOpenNotebook()) {
            float[] var1 = this.notebook.hitbox();
            if (var1 != null && var1[2] > 0.0F && var1[3] > 0.0F) {
               Overlay.Button var2 = new Overlay.Button("单词本遗物（左键）", var1[0], var1[1], var1[2], var1[3], this.notebook::open);
               var2.invisible = true;
               this.buttons.add(var2);
            }
         }

         boolean var40 = this.hudCaptured && this.hudDragging && !this.hudInterrupted;
         this.hudButton = new Overlay.Button(
            this.suspended ? "单词 · 暂停" : "单词",
            this.hudOffset(var40 ? this.dragHudX : this.storage.hudX, this.width, 160.0F, 14.0F, 18.0F),
            this.hudOffset(var40 ? this.dragHudY : this.storage.hudY, this.height, 64.0F, 16.0F, 24.0F),
            160.0F * this.scale,
            64.0F * this.scale,
            () -> this.change(Overlay.Mode.SETTINGS)
         );
         this.buttons.add(this.hudButton);
      } else if (this.mode == Overlay.Mode.EXAM_LIBRARY) {
         for (int var41 = 0; var41 < ScreeningLibrary.EXAMS.length; var41++) {
            int var42 = var41;
            this.button(ScreeningLibrary.EXAMS[var41][1], var41 % 2 == 0 ? -500 : 12, 180 - var41 / 2 * 90, 488.0F, 72.0F, () -> this.openExamLibrary(var42));
         }

         this.button("已导入词表 · 选词筛查", -500.0F, -247.0F, 1000.0F, 62.0F, () -> {
            this.screeningPage = 0;
            this.change(Overlay.Mode.SCREEN_IMPORTS);
         });
         this.button(
            this.examLibraryBack == Overlay.Mode.SETTINGS ? "返回学习设置" : "返回词表管理", -250.0F, -335.0F, 500.0F, 60.0F, () -> this.change(this.examLibraryBack)
         );
      } else if (this.mode == Overlay.Mode.SCREEN_IMPORTS) {
         this.layoutImportedSources();
      } else if (this.mode == Overlay.Mode.SCREEN_SECTIONS) {
         this.layoutScreeningSections();
      } else if (this.mode == Overlay.Mode.SCREEN_BATCH || this.mode == Overlay.Mode.SCREEN_NUMBER) {
         this.layoutScreeningBatch();
      } else if (this.mode == Overlay.Mode.SCREEN_METHOD) {
         this.settingRow("在当前界面刷词", 96.0F, this::startScreening);
         this.settingRow("边爬塔边刷词 · 当前局立即生效", -9.0F, this::scheduleTowerBatch);
         this.button("返回选词数", -250.0F, -335.0F, 500.0F, 64.0F, () -> this.change(this.screeningMethodBack));
      } else if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
         int var3 = this.screeningBatch.answered();
         this.questionButtons(() -> this.answerScreening(var3, false), () -> this.answerScreening(var3, true));
         this.button("取消刷词", -580.0F, -390.0F, 340.0F, 66.0F, () -> {
            this.screeningFeedback = "";
            this.change(Overlay.Mode.SCREEN_CANCEL);
         });
         this.button("保存并退出", -220.0F, -390.0F, 340.0F, 66.0F, this::pauseScreening);
         this.button("立即生成并导入词表", 140.0F, -390.0F, 440.0F, 66.0F, this::importScreeningBook).enabled = this.screeningBatch.missedCount() > 0;
      } else if (this.mode == Overlay.Mode.SCREEN_CANCEL) {
         this.button("继续刷词", -480.0F, -160.0F, 460.0F, 75.0F, () -> this.change(Overlay.Mode.SCREEN_QUESTION));
         this.button("确认取消刷词", 20.0F, -160.0F, 460.0F, 75.0F, this::cancelScreening);
      } else if (this.mode == Overlay.Mode.SCREEN_COMPLETE) {
         this.button("导出本轮错词 CSV", -500.0F, 37.0F, 490.0F, 72.0F, this::exportScreening);
         this.button("直接导入到词表", 10.0F, 37.0F, 490.0F, 72.0F, this::importScreeningBook).enabled = this.screeningBatch.missedCount() > 0;
         Overlay.Button var10000 = this.button("选择下一批", -500.0F, -165.0F, 490.0F, 68.0F, this::configureNextBatch);
         ScreeningBatch var37 = this.screeningBatch;
         int var38 = 0;
         var38 = this.screeningSource.words.size() - this.screeningAvailable();
         var10000.enabled = var38 < this.screeningSource.words.size();
         this.button("从本专项开头重刷", 10.0F, -165.0F, 490.0F, 68.0F, this::confirmScreeningRestart);
         this.button("返回专项", -250.0F, -335.0F, 500.0F, 60.0F, this::screeningSections);
      } else if (this.mode == Overlay.Mode.REVIEW_GUIDE) {
         this.button("开始刷词", -250.0F, -305.0F, 500.0F, 75.0F, this::finishReviewGuide);
      } else if (this.mode == Overlay.Mode.GUIDE) {
         this.button("上一页", -500.0F, -305.0F, 220.0F, 65.0F, () -> this.guidePage--).enabled = this.guidePage > 0;
         this.button(
            this.guideReturn == Overlay.Mode.DIFFICULTY ? "返回难度设置" : (this.guideReturn == Overlay.Mode.TRANSFER ? "返回导入与导出" : "返回学习设置"),
            -240.0F,
            -305.0F,
            480.0F,
            65.0F,
            this::finishGuide
         );
         this.button(this.guidePage + 1 == FeatureGuide.PAGES.length ? "完成引导" : "下一页", 280.0F, -305.0F, 220.0F, 65.0F, this::nextGuidePage);
      } else if (this.mode == Overlay.Mode.RIVER_CHECK || this.mode == Overlay.Mode.REALM) {
         this.riverButtons();
      } else if (this.notebookMode()) {
         this.notebookButtons();
      } else if (this.mode == Overlay.Mode.EXAM) {
         try {
            this.examButtons();
         } catch (LinkageError | Exception var39) {
            this.exams.uiFailure(var39);
         }
      } else if (this.mode == Overlay.Mode.CHALLENGE) {
         this.challengeButtons();
      } else if (this.mode == Overlay.Mode.LESSON) {
         this.lessonButtons();
      } else if (this.mode == Overlay.Mode.JOURNEY_ERROR) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.journey::retry);
      } else if (this.mode == Overlay.Mode.ROOM_ERROR) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.rooms::retry);
      } else if (this.mode == Overlay.Mode.DEATH_CHECK) {
         this.deathButtons();
      } else if (this.mode == Overlay.Mode.SCOPE) {
         this.layoutRunScope();
      } else if (this.mode == Overlay.Mode.ACT_REVIEW) {
         ActReview var43 = this.journey.run.state().actReview;
         if (this.journey.error() != null) {
            this.button("重试保存", -250.0F, -260.0F, 500.0F, 75.0F, this.journey::retry);
         } else if (var43 != null && var43.finished()) {
            this.button("确认结算 · 进入第" + var43.act + "幕", -360.0F, -350.0F, 720.0F, 82.0F, this.journey::closeActResult);
         } else {
            this.questionButtons(() -> this.journey.answerAct(false), () -> this.journey.answerAct(true));
         }
      } else if (this.mode == Overlay.Mode.QUIZ) {
         this.questionButtons(() -> this.completeQuiz(false), () -> this.completeQuiz(true));
         if (!this.roomChallenge.active()) {
            this.button("本局暂停查词", -205.0F, -416.0F, 410.0F, 54.0F, this::pauseReviews);
         }
      } else if (this.journalSettings()) {
         this.journalControls();
      } else if (this.mode == Overlay.Mode.EXPORT_CHOICE) {
         this.button("导出词表", -500, 148, 1000, 74, this::chooseWordbookExports).settingRow = true;
         this.button("导出本局报告", -500, 43, 1000, 74, () -> this.exportRunReport(Overlay.Mode.EXPORT_CHOICE)).settingRow = true;
         this.button("总结词组", -500, -62, 1000, 74, () -> this.showMessage(this.summarizeRunWords(), () -> this.change(Overlay.Mode.EXPORT_CHOICE))).settingRow = true;
         this.button("返回导入与导出", -260, -348, 520, 66, () -> this.change(Overlay.Mode.TRANSFER));
      } else if (this.mode == Overlay.Mode.EXPORT_BOOKS || this.mode == Overlay.Mode.EXPORTED_BOOKS) {
         this.layoutWordbookExports();
      } else if (this.mode == Overlay.Mode.ROOM_SETTINGS) {
         this.button("－1", -400.0F, 20.0F, 250.0F, 75.0F, () -> {
            this.storage.roomBaseQuestions = Math.max(1, this.storage.roomBaseQuestions - 1);
            this.storage.save();
         });
         this.button("＋1", 150.0F, 20.0F, 250.0F, 75.0F, () -> {
            this.storage.roomBaseQuestions = Math.min(100, this.storage.roomBaseQuestions + 1);
            this.storage.save();
         });
         this.button(
            "保存并返回",
            -250.0F,
            -300.0F,
            500.0F,
            65.0F,
            () -> this.change(this.rooms != null && this.rooms.ownsFlow() ? Overlay.Mode.ROOM_CHOICE : Overlay.Mode.DIFFICULTY)
         );
      } else if (this.mode == Overlay.Mode.EXAM_SETTINGS) {
         int var44 = this.storage.examInitialFailurePercent;
         this.button("－1%", -500.0F, 14.0F, 230.0F, 64.0F, () -> this.changeExamInitial(-1)).enabled = var44 > 0;
         this.button("－5%", -250.0F, 14.0F, 230.0F, 64.0F, () -> this.changeExamInitial(-5)).enabled = var44 > 0;
         this.button("＋5%", 20.0F, 14.0F, 230.0F, 64.0F, () -> this.changeExamInitial(5)).enabled = var44 < 100;
         this.button("＋1%", 270.0F, 14.0F, 230.0F, 64.0F, () -> this.changeExamInitial(1)).enabled = var44 < 100;

         for (int var17 = 0; var17 < 4; var17++) {
            int var18 = new int[]{0, 50, 90, 100}[var17];
            this.button(var18 + "%", -500 + var17 * 255, -68.0F, 235.0F, 56.0F, () -> this.setExamInitial(var18)).selected = var44 == var18;
         }

         this.button("恢复默认 90%", -500.0F, -146.0F, 488.0F, 56.0F, () -> this.setExamInitial(90));
         this.button(this.storage.warning.isEmpty() ? "已自动保存" : "重试保存", 12.0F, -146.0F, 488.0F, 56.0F, this.storage::save).enabled = !this.storage
            .warning
            .isEmpty();
         this.button("返回设置", -250.0F, -365.0F, 500.0F, 60.0F, () -> this.change(Overlay.Mode.DIFFICULTY));
      } else if (this.mode == Overlay.Mode.RULES) {
         StudyHealthRules var45 = this.storage.healthRules;
         float contentWidth = this.rulesContentWidth();
         float cardGap = 48.0F;
         float cardWidth = (contentWidth - cardGap) / 2.0F;
         float leftCard = -contentWidth / 2.0F;
         float rightCard = leftCard + cardWidth + cardGap;
         float optionLeft = rightCard + (cardWidth - 280.0F) / 2.0F;
         this.ruleCardNumber(leftCard + cardWidth - 208.0F, var45.rewardMaxErrors, 195.0F, 0, 1000, value -> var45.rewardMaxErrors = value);
         this.ruleCardNumber(leftCard + cardWidth - 208.0F, var45.rewardEvery, 115.0F, 1, 1000, value -> var45.rewardEvery = value);
         this.ruleCardNumber(leftCard + cardWidth - 208.0F, var45.rewardHp, 35.0F, 0, 1000, value -> var45.rewardHp = value);
         this.button("累计错误", optionLeft, 195.0F, 132.0F, 44.0F, () -> {
            var45.consecutive = false;
            this.saveRules();
         }).selected = !var45.consecutive;
         this.button("连续错误", optionLeft + 148.0F, 195.0F, 132.0F, 44.0F, () -> {
            var45.consecutive = true;
            this.saveRules();
         }).selected = var45.consecutive;
         this.button("逐次递增", optionLeft, 125.0F, 132.0F, 44.0F, () -> {
            var45.everyBlock = false;
            this.saveRules();
         }).selected = !var45.everyBlock;
         this.button("按组固定", optionLeft + 148.0F, 125.0F, 132.0F, 44.0F, () -> {
            var45.everyBlock = true;
            this.saveRules();
         }).selected = var45.everyBlock;
         this.ruleCardNumber(rightCard + cardWidth - 208.0F, var45.penaltyStart, 55.0F, 1, 1000, value -> var45.penaltyStart = value);
         this.ruleCardNumber(rightCard + cardWidth - 208.0F, var45.penaltyHp, -25.0F, 0, 1000, value -> var45.penaltyHp = value);
         this.button("返回设置", -280.0F, -543.0F, 560.0F, 60.0F, () -> this.change(Overlay.Mode.DIFFICULTY));
      } else if (this.mode == Overlay.Mode.REPORT) {
         this.button("总结词组", -480.0F, -110.0F, 460.0F, 86.0F, () -> this.reportStatus = this.summarizeRunWords()).primary = true;
         this.button("生成本局报告", 20.0F, -110.0F, 460.0F, 86.0F, () -> this.journey.reportDecision(true));
         this.button("不生成，继续", -250.0F, -312.0F, 500.0F, 67.0F, () -> this.journey.reportDecision(false));
      } else if (this.mode == Overlay.Mode.EXPORT) {
         String format = this.exportFormat();
         if (this.reportExport && this.exportedFile == null) {
            this.button("重试生成报告", -400.0F, 0.0F, 800.0F, 60.0F, this::retryReportExport);
         } else if (this.desktopFiles != null) {
            this.button("另存为" + format + "（选择位置）", -400.0F, 0.0F, 800.0F, 60.0F, this::openExport).enabled = !this.desktopFiles.pending();
         } else {
            this.button("浏览器下载" + format + "（推荐）", -400.0F, 0.0F, 800.0F, 60.0F, this::downloadExport);
         }

         if (this.desktopFiles == null) {
            this.button("系统另存为" + format + "（备用）", -400.0F, -80.0F, 800.0F, 60.0F, this::openExport);
         } else {
            this.button("打开导出文件夹", -400.0F, -80.0F, 800.0F, 60.0F, this::openExportFolder).enabled = !this.desktopFiles.pending() && this.exportedFile != null;
         }

         if (!"ZIP".equals(format)) {
            this.button("复制完整" + format + "表格", -400.0F, -160.0F, 800.0F, 60.0F, this::copyExport);
         }
         this.button(
            this.wordbookExport != null ? "返回已导出词表"
               : this.reportExport ? (this.exportReturn == Overlay.Mode.HIDDEN ? "关闭报告 / 返回游戏" : "返回导出菜单")
               : (!this.screeningExport && !this.reviewExport ? (this.exportReturn == Overlay.Mode.TRANSFER ? "返回导入与导出" : "返回设置") : "返回刷词完成提示"),
            -250.0F,
            -335.0F,
            500.0F,
            60.0F,
            this::returnFromExport
         );
      } else if (this.mode == Overlay.Mode.BROWSER) {
         this.button("游戏目录", -500.0F, 220.0F, 220.0F, 55.0F, () -> this.openFolder(new File(System.getProperty("user.dir", "."))));
         this.button("系统选文件", -255.0F, 220.0F, 220.0F, 55.0F, this::beginSystemImport);
         this.button("上级目录", -10.0F, 220.0F, 220.0F, 55.0F, () -> {
            File var1x = this.folder.getParentFile();
            if (var1x != null) {
               this.openFolder(var1x);
            }
         });
         this.button("返回导入与导出", 235.0F, 220.0F, 265.0F, 55.0F, () -> this.change(Overlay.Mode.TRANSFER));

         for (int var24 = 0; var24 < 6; var24++) {
            int var25 = this.page * 6 + var24;
            if (var25 >= this.entries.size()) {
               break;
            }

            File var26 = this.entries.get(var25);
            String var27 = (var26.isDirectory() ? "[目录] " : "") + var26.getName();
            var27 = shorten(var27, 48);
            this.button(var27, -500.0F, 130 - var24 * 66, 1000.0F, 56.0F, () -> {
               if (var26.isDirectory()) {
                  this.openFolder(var26);
               } else {
                  this.importFile(var26);
               }
            });
         }

         this.button("上一页", -500.0F, -335.0F, 200.0F, 60.0F, () -> {
            if (this.page > 0) {
               this.page--;
            }
         }).enabled = this.page > 0;
         this.button("导入当前文件夹的全部章节", -280.0F, -335.0F, 560.0F, 60.0F, () -> this.importFile(this.folder));
         this.button("下一页", 300.0F, -335.0F, 200.0F, 60.0F, () -> {
            if ((this.page + 1) * 6 < this.entries.size()) {
               this.page++;
            }
         }).enabled = (this.page + 1) * 6 < this.entries.size();
      } else if (this.mode == Overlay.Mode.MESSAGE) {
         if (this.updateNoticeOpen) {
            this.button("继续", -250.0F, -420.0F, 500.0F, 75.0F, this::continueMessage);
            return;
         }
         if (textPages(this.message, 420) > 1) {
            this.button("上一段", -500.0F, -135.0F, 210.0F, 55.0F, () -> {
               if (this.messagePage > 0) {
                  this.messagePage--;
               }
            }).enabled = this.messagePage > 0;
            this.button("下一段", 290.0F, -135.0F, 210.0F, 55.0F, () -> {
               if (this.messagePage + 1 < textPages(this.message, 420)) {
                  this.messagePage++;
               }
            }).enabled = this.messagePage + 1 < textPages(this.message, 420);
         }

         if (this.reviewCompletionMessage()) {
            this.button("重新开始刷词", -420.0F, -205.0F, 400.0F, 65.0F, this::restartReviewSweep);
            this.button("导出错词记录（CSV）", 20.0F, -205.0F, 400.0F, 65.0F, this::exportStudy);
            if (this.hasRunSummary()) {
               this.button("总结词组", -480.0F, -305.0F, 460.0F, 75.0F, () -> this.showMessage(this.summarizeRunWords(), this::showReviewCompletion));
            }

            this.button(
               "暂不重新开始，返回游戏", this.hasRunSummary() ? 20 : -250, -305.0F, this.hasRunSummary() ? 460 : 500, 75.0F, () -> this.change(Overlay.Mode.HIDDEN)
            );
         } else {
            if (this.session.finished() && this.session.course.totalWords > 0) {
               this.button(this.progress.reviewMode() ? "导出错词记录（CSV）" : "导出完整学习记录（错误最多在前）", -400.0F, -205.0F, 800.0F, 65.0F, this::exportStudy);
            }

            this.button("继续", -250.0F, -305.0F, 500.0F, 75.0F, this::continueMessage);
         }
      } else if (this.mode == Overlay.Mode.PICKER) {
         this.button("返回", -250.0F, -305.0F, 500.0F, 75.0F, () -> {
            this.cancelPicker();
            this.change(this.pickerReturnMode);
         });
      } else if (this.mode == Overlay.Mode.ROOM_CHOICE) {
         RoomChallenge var28 = this.rooms == null ? this.roomChallenge : this.rooms.review();
         boolean var29 = var28 != null && var28.extraSelected && (this.rooms == null || this.rooms.canAdd());
         int var30 = (this.rooms == null ? this.storage.roomBaseQuestions : this.rooms.baseQuestions()) + (var29 ? 5 : 0);
         int var31 = this.progress.reviewMode() ? Math.min(var30, this.studyRemaining()) : var30;
         this.button("开始 " + var31 + " 题", -420.0F, -130.0F, 840.0F, 100.0F, () -> this.startRoomChallenge(this.storage.roomBaseQuestions)).enabled = var31 > 0;
         if (this.rooms != null && this.rooms.canAdd()) {
            String extra = var29 ? "已主动追加 +5" : "主动追加 +5";
            if (!this.vanilla()) extra += " · 本局已完成 " + this.rooms.extraReviews() + " 次";
            this.button(extra, -420.0F, 10.0F, 840.0F, 80.0F, this.rooms::addFive).enabled = !var29;
         } else if (this.rooms != null && this.journey != null && this.journey.run.state().wristBladeDone) {
            this.button("－1", -420.0F, 10.0F, 250.0F, 75.0F, () -> {
               this.storage.roomBaseQuestions = Math.max(1, this.storage.roomBaseQuestions - 1);
               this.storage.save();
            }).enabled = this.storage.roomBaseQuestions > 1;
            this.button("袖剑 +5 · 基础 " + this.storage.roomBaseQuestions + " 题", -145.0F, 10.0F, 290.0F, 75.0F, () -> {}).enabled = false;
            this.button("＋1", 170.0F, 10.0F, 250.0F, 75.0F, () -> {
               this.storage.roomBaseQuestions = Math.min(100, this.storage.roomBaseQuestions + 1);
               this.storage.save();
            }).enabled = this.storage.roomBaseQuestions < 100;
         }

         this.button("调整基础题量", -300.0F, -260.0F, 600.0F, 65.0F, () -> this.change(Overlay.Mode.ROOM_SETTINGS));
      } else if (this.mode == Overlay.Mode.PARTS) {
         this.partPage = Math.min(this.partPage, Math.max(0, (this.catalog.parts.size() - 1) / 6));

         for (int var47 = 0; var47 < 6; var47++) {
            int var48 = this.partPage * 6 + var47;
            if (var48 >= this.catalog.parts.size()) {
               break;
            }

            CoursePart var51 = this.catalog.parts.get(var48);
            int var54 = 0;

            for (Chapter var32 : var51.chapters) {
               var54 += this.progress.masteredCount(var32);
            }

            String var57 = !this.session.finished() && var51.chapters.contains(this.session.course.chapters.get(this.session.chapterIndex())) ? " · 当前" : "";
            this.button(
               "第" + (var48 + 1) + "部分 · " + shorten(var51.name, 20) + " · " + var51.chapters.size() + "章 · 掌握 " + var54 + "/" + var51.totalWords + var57,
               -500.0F,
               205 - var47 * 70,
               1000.0F,
               60.0F,
               () -> {
                  this.selectedPart = var48;
                  this.chapterPage = 0;
                  this.change(Overlay.Mode.CHAPTERS);
               }
            );
         }

         this.button("上一页", -500.0F, -260.0F, 220.0F, 55.0F, () -> {
            if (this.partPage > 0) {
               this.partPage--;
            }
         }).enabled = this.partPage > 0;
         this.button("返回设置", -240.0F, -260.0F, 480.0F, 55.0F, () -> this.change(Overlay.Mode.SETTINGS));
         this.button("下一页", 280.0F, -260.0F, 220.0F, 55.0F, () -> {
            if ((this.partPage + 1) * 6 < this.catalog.parts.size()) {
               this.partPage++;
            }
         }).enabled = (this.partPage + 1) * 6 < this.catalog.parts.size();
         this.button("添加词表（系统）", -500.0F, -340.0F, 320.0F, 55.0F, this::beginSystemImport);
         this.button("私人仓库", -160.0F, -340.0F, 320.0F, 55.0F, this::openWarehouse);
         this.button("考试词库-刷词", 180.0F, -340.0F, 320.0F, 55.0F, () -> {
            this.examLibraryBack = Overlay.Mode.PARTS;
            this.change(Overlay.Mode.EXAM_LIBRARY);
         });
      } else if (this.mode == Overlay.Mode.CHAPTERS) {
         this.selectedPart = Math.min(this.selectedPart, this.catalog.parts.size() - 1);
         CoursePart var49 = this.catalog.parts.get(this.selectedPart);
         this.chapterPage = Math.min(this.chapterPage, Math.max(0, (var49.chapters.size() - 1) / 6));

         for (int var52 = 0; var52 < 6; var52++) {
            int var55 = this.chapterPage * 6 + var52;
            if (var55 >= var49.chapters.size()) {
               break;
            }

            int var58 = this.catalog.partStart(this.selectedPart) + var55;
            Chapter var60 = this.catalog.chapters.get(var58);
            String var34 = this.scope != null && !this.scope.contains(var60.id)
               ? " · 本局未选"
               : (
                  this.progress.masteredCount(var60) == var60.words.size()
                     ? " · 完成"
                     : (!this.session.finished() && var60 == this.session.course.chapters.get(this.session.chapterIndex()) ? " · 当前" : " · 待学习")
               );
            this.button(
               "第" + (var55 + 1) + "章 · " + shorten(var60.name, 20) + " · 掌握 " + this.progress.masteredCount(var60) + "/" + var60.words.size() + var34,
               -500.0F,
               205 - var52 * 70,
               1000.0F,
               60.0F,
               () -> {
                  this.selectedChapter = var58;
                  this.wordPage = 0;
                  this.change(Overlay.Mode.WORDS);
               }
            );
         }

         this.button("上一页", -500.0F, -260.0F, 220.0F, 55.0F, () -> {
            if (this.chapterPage > 0) {
               this.chapterPage--;
            }
         }).enabled = this.chapterPage > 0;
         this.button("返回词表", -240.0F, -260.0F, 480.0F, 55.0F, () -> {
            this.partPage = this.selectedPart / 6;
            this.change(Overlay.Mode.PARTS);
         });
         this.button("下一页", 280.0F, -260.0F, 220.0F, 55.0F, () -> {
            if ((this.chapterPage + 1) * 6 < var49.chapters.size()) {
               this.chapterPage++;
            }
         }).enabled = (this.chapterPage + 1) * 6 < var49.chapters.size();
         this.button("上移部分", -500.0F, -340.0F, 190.0F, 55.0F, () -> this.movePart(-1)).enabled = this.selectedPart > 0;
         this.button("下移部分", -300.0F, -340.0F, 190.0F, 55.0F, () -> this.movePart(1)).enabled = this.selectedPart + 1 < this.catalog.parts.size();
         this.button("移除部分", -100.0F, -340.0F, 190.0F, 55.0F, () -> this.change(Overlay.Mode.PART_REMOVE));
         this.button("重学本部分", 100.0F, -340.0F, 190.0F, 55.0F, () -> this.change(Overlay.Mode.RESET));
         this.button("加入仓库", 300.0F, -340.0F, 200.0F, 55.0F, () -> this.change(Overlay.Mode.ARCHIVE_PART));
      } else if (this.mode == Overlay.Mode.ARCHIVE_PART || this.mode == Overlay.Mode.WAREHOUSE || this.mode == Overlay.Mode.WAREHOUSE_BOOK || this.mode == Overlay.Mode.WAREHOUSE_DELETE || this.mode == Overlay.Mode.DRAGON) {
         this.layoutCollections();
      } else if (this.mode == Overlay.Mode.WORDS) {
         Chapter var50 = this.catalog.chapters.get(this.selectedChapter);

         for (int var53 = 0; var53 < 6; var53++) {
            int var56 = this.wordPage * 6 + var53;
            if (var56 >= var50.words.size()) {
               break;
            }

            Word var59 = var50.words.get(var56);
            MasteryProgress.Record var61 = this.progress.get(var50.wordKey(var56));
            String var62 = this.progress.reviewMode()
               ? (var61.reviewSeen ? "已检测" : "待检测") + (this.progress.mastered(var50.wordKey(var56)) ? " · 记住" : "")
               : (var61.streak >= 3 ? "已掌握" : "连续 " + var61.streak + "/3");
            this.button(
               shorten(var59.english, 22) + " · " + var62 + " · 记住 " + var61.remembered + " / 未记住 " + var61.forgotten,
               -500.0F,
               205 - var53 * 70,
               1000.0F,
               60.0F,
               () -> this.showMessage(var59.english + "\n\n" + var59.meaning, () -> this.change(Overlay.Mode.WORDS))
            );
         }

         this.button("上一页", -500.0F, -285.0F, 220.0F, 60.0F, () -> {
            if (this.wordPage > 0) {
               this.wordPage--;
            }
         }).enabled = this.wordPage > 0;
         this.button("返回章节", -240.0F, -285.0F, 480.0F, 60.0F, () -> this.change(Overlay.Mode.CHAPTERS));
         this.button("下一页", 280.0F, -285.0F, 220.0F, 60.0F, () -> {
            if ((this.wordPage + 1) * 6 < var50.words.size()) {
               this.wordPage++;
            }
         }).enabled = (this.wordPage + 1) * 6 < var50.words.size();
      } else if (this.mode == Overlay.Mode.RESET) {
         this.button("取消", -420.0F, -275.0F, 400.0F, 75.0F, () -> this.change(Overlay.Mode.CHAPTERS));
         this.button("确认重新学习", 20.0F, -275.0F, 400.0F, 75.0F, this::resetCourse);
      } else if (this.mode == Overlay.Mode.PART_REMOVE) {
         this.button("取消", -420.0F, -275.0F, 400.0F, 75.0F, () -> this.change(Overlay.Mode.CHAPTERS));
         this.button("确认移除", 20.0F, -275.0F, 400.0F, 75.0F, this::removePart);
      }

      Object var36 = null;
      if (this.mode == Overlay.Mode.GUIDE) {
         this.layoutGuide025();
      }
   }

   boolean canOpenNotebook() {
      return (this.mode == Overlay.Mode.HIDDEN || this.mode == Overlay.Mode.NOTEBOOK_LOCKED)
         && (this.riverRealm == null || !this.riverRealm.ownsFlow())
         && (this.journey == null || !this.journey.ownsFlow() && !this.journey.terminal())
         && (this.rooms == null || !this.rooms.ownsFlow())
         && (this.lesson == null || !this.lesson.ownsFlow())
         && (this.challenge == null || !this.challenge.ownsFlow())
         && (this.exams == null || !this.exams.ownsFlow());
   }

   void showNotebook() {
      this.notebookSelected = null;
      this.notebookMeaningPage = 0;
      this.change(Overlay.Mode.NOTEBOOK);
   }

   void notebookLocked() {
      this.change(Overlay.Mode.NOTEBOOK_LOCKED);
   }

   private void closeNotebook() {
      this.notebookSelected = null;
      this.change(Overlay.Mode.HIDDEN);
   }

   private boolean notebookMode() {
      return this.mode == Overlay.Mode.NOTEBOOK
         || this.mode == Overlay.Mode.NOTEBOOK_HIDE
         || this.mode == Overlay.Mode.NOTEBOOK_WORD
         || this.mode == Overlay.Mode.NOTEBOOK_LOCKED;
   }

   private void notebookButtons() {
      if (this.notebook == null) {
         this.closeNotebook();
      } else {
         if (this.mode == Overlay.Mode.NOTEBOOK) {
            List var1 = this.notebook.entries();

            for (int var2 = 0; var2 < 16; var2++) {
               NotebookCatalog.Entry var3 = var2 < var1.size() ? (NotebookCatalog.Entry)var1.get(var2) : null;
               Overlay.Button var5 = this.button(var3 == null ? "空白词条" : var3.word.english, var2 < 8 ? -690 : 30, 224 - var2 % 8 * 66, 660.0F, 60.0F, () -> {
                  this.notebookSelected = var3;
                  this.notebookMeaningPage = 0;
                  this.change(Overlay.Mode.NOTEBOOK_WORD);
               });
               var5.notebookRow = true;
               var5.notebookIndex = var2;
               var5.notebookEntry = var3;
               var5.enabled = var3 != null;
               if (var3 != null) {
                  var5.hold = () -> {
                     this.notebookSelected = var3;
                     this.notebook.status = "";
                     this.change(Overlay.Mode.NOTEBOOK_HIDE);
                  };
               }
            }

            this.button("合上单词本", -240.0F, -408.0F, 480.0F, 60.0F, this::closeNotebook);
         } else if (this.mode == Overlay.Mode.NOTEBOOK_HIDE) {
            this.button("取消，保留在本上", -510.0F, -260.0F, 480.0F, 70.0F, () -> this.change(Overlay.Mode.NOTEBOOK));
            this.button("确认仅从本上隐藏", 30.0F, -260.0F, 480.0F, 70.0F, () -> {
               if (this.notebook.hide(this.notebookSelected)) {
                  this.change(Overlay.Mode.NOTEBOOK);
               }
            });
         } else if (this.mode == Overlay.Mode.NOTEBOOK_WORD) {
            int var6 = textPages(this.notebookSelected.word.meaning, 120);
            this.button("上一段", -500.0F, -220.0F, 230.0F, 55.0F, () -> this.notebookMeaningPage--).enabled = this.notebookMeaningPage > 0;
            this.button("下一段", 270.0F, -220.0F, 230.0F, 55.0F, () -> this.notebookMeaningPage++).enabled = this.notebookMeaningPage + 1 < var6;
            this.button("返回单词本", -240.0F, -380.0F, 480.0F, 60.0F, () -> this.change(Overlay.Mode.NOTEBOOK));
         } else {
            this.button("重试打开（消耗1充能）", -350.0F, -210.0F, 700.0F, 66.0F, this.notebook::open);
            this.button("返回游戏", -240.0F, -330.0F, 480.0F, 60.0F, this::closeNotebook);
         }
      }
   }

   private void notebookPaper(SpriteBatch var1) {
      float var2 = this.height / 2.0F - 440.0F * this.scale;
      this.panel(var1, -750.0F, -440.0F, 1500.0F, 880.0F);
      if (this.mode == Overlay.Mode.NOTEBOOK) {
         this.rect(var1, this.width / 2.0F - 3.0F * this.scale, var2 + 20.0F * this.scale, 6.0F * this.scale, 840.0F * this.scale, this.palette.INSET);
      }

      for (int var3 = 0; this.mode == Overlay.Mode.NOTEBOOK && var3 < 8; var3++) {
         float var4 = this.height / 2.0F + (220 - var3 * 66) * this.scale;
         this.rect(var1, this.width / 2.0F - 704.0F * this.scale, var4, 674.0F * this.scale, this.scale, this.palette.LINE);
         this.rect(var1, this.width / 2.0F + 30.0F * this.scale, var4, 674.0F * this.scale, this.scale, this.palette.LINE);
      }

      if (this.mode == Overlay.Mode.NOTEBOOK) {
         this.rect(var1, this.width / 2.0F - 657.0F * this.scale, var2 + 185.0F * this.scale, this.scale, 510.0F * this.scale, this.palette.LINE);
         this.rect(var1, this.width / 2.0F + 63.0F * this.scale, var2 + 185.0F * this.scale, this.scale, 510.0F * this.scale, this.palette.LINE);
      }

      this.label(
         var1,
         this.mode == Overlay.Mode.NOTEBOOK_HIDE ? "仅从本上隐藏？" : (this.mode == Overlay.Mode.NOTEBOOK_WORD ? "单词详情" : "单词本"),
         382.0F,
         1300.0F,
         1.25F,
         this.palette.HEADING
      );
   }

   private void notebookText(SpriteBatch var1) {
      Color var2 = this.palette.TEXT;
      Color var3 = this.palette.MUTED;
      if (this.mode == Overlay.Mode.NOTEBOOK) {
         this.fitLabel(var1, (this.notebook.examContents() ? "本次跨幕未通过词优先" : "错误次数从多到少") + " · 轻点看释义 · 长按0.65秒后确认隐藏", 324.0F, 1320.0F, 32.0F, 0.88F, var2);
         int var4 = this.notebook.entries().size();
         this.fitLabel(
            var1,
            "已列出 " + var4 + "/" + 16 + " 词 · 剩余充能 " + this.notebook.charges() + "/5 · 已隐藏 " + this.notebook.hiddenCount() + " 词条",
            -266.0F,
            1320.0F,
            32.0F,
            0.84F,
            var2
         );
         this.fitLabel(
            var1,
            this.notebook.examContents()
               ? "跨幕错词优先，可重新收录已隐藏词；不足16词自动补齐，补词排除隐藏名单。"
               : (var4 < 16 ? "可用词条不足16个，其余横格留空。补词排除隐藏名单。" : "隐藏后按当前错误次数补词，排除隐藏名单；错误词不足时随机补齐。"),
            -308.0F,
            1320.0F,
            32.0F,
            0.76F,
            var3
         );
      } else if (this.mode == Overlay.Mode.NOTEBOOK_HIDE) {
         this.fitLabel(var1, this.notebookSelected.word.english, 260.0F, 1200.0F, 70.0F, 1.2F, var2);
         this.fitLabel(var1, "确认后将该词加入单词本隐藏名单。\n跨幕考试再次答错时仍可重新收录。\n\n学习和错误记录保留，仍计入敌方增益。\n按当前错误次数补词，排除隐藏词，不额外消耗充能。", 145.0F, 1180.0F, 160.0F, 0.92F, var2);
         this.fitLabel(var1, this.notebook.status, -75.0F, 1200.0F, 70.0F, 0.82F, this.palette.ROSE);
      } else if (this.mode == Overlay.Mode.NOTEBOOK_WORD) {
         this.fitLabel(var1, this.notebookSelected.word.english, 260.0F, 1200.0F, 65.0F, 1.2F, var2);
         this.fitLabel(var1, textPage(this.notebookSelected.word.meaning, this.notebookMeaningPage, 120), 160.0F, 1180.0F, 230.0F, 0.95F, var2);
         this.fitLabel(
            var1,
            "累计错误 " + this.notebookSelected.errors + " 次 · 释义 " + (this.notebookMeaningPage + 1) + "/" + textPages(this.notebookSelected.word.meaning, 120),
            -145.0F,
            1100.0F,
            30.0F,
            0.78F,
            var3
         );
      } else {
         this.fitLabel(var1, this.notebook.status.isEmpty() ? "需要1点充能才能打开。" : this.notebook.status, 190.0F, 1180.0F, 170.0F, 0.98F, var2);
         this.fitLabel(var1, "每完整背完一组+1；Boss或精英胜利+1；普通战斗每赢2场+1。\n最多5点，首次获得为0点。打开后可查看及隐藏，不再重复扣费。", -30.0F, 1200.0F, 80.0F, 0.78F, var3);
      }
   }

   private void notebookRow(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      if (var3) {
         this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 5.0F * this.scale, this.palette.INSET);
      }

      Color var4 = this.palette.TEXT;
      Color var5 = this.palette.MUTED;
      float var6 = var2.y + var2.h / 2.0F;
      this.centered(var1, Integer.toString(var2.notebookIndex + 1), var2.x, var6, 28.0F * this.scale, 0.78F, var5);
      NotebookCatalog.Entry var7 = var2.notebookEntry;
      if (var7 == null) {
         this.centered(var1, "—", var2.x + 36.0F * this.scale, var6, 616.0F * this.scale, 0.93F, var5);
      } else {
         this.centered(var1, shorten(var7.word.english, 30), var2.x + 36.0F * this.scale, var6 + 14.0F * this.scale, 508.0F * this.scale, 1.1F, var4);
         this.centered(
            var1,
            shorten(var7.word.meaning.replaceAll("\\s+", " "), 23),
            var2.x + 36.0F * this.scale,
            var6 - 15.0F * this.scale,
            616.0F * this.scale,
            0.93F,
            var5
         );
         this.centered(
            var1,
            var7.errors > 0 ? "错" + var7.errors : "随机",
            var2.x + 554.0F * this.scale,
            var6 + 14.0F * this.scale,
            98.0F * this.scale,
            0.8F,
            var7.errors > 0 ? this.palette.ROSE : var5
         );
      }
   }

   private void riverButtons() {
      if (this.riverRealm.error() != null) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.riverRealm::retry);
      } else if (this.mode == Overlay.Mode.REALM) {
         List<AbstractCard> cards = this.riverRealm.realmCards();
         int pages = Math.max(1, (cards.size() + 7) / 8);
         this.realmCardPage = Math.max(0, Math.min(this.realmCardPage, pages - 1));
         int first = this.realmCardPage * 8;
         for (int i = 0; i < 8 && first + i < cards.size(); i++) {
            AbstractCard card = cards.get(first + i);
            int column = i % 4;
            int row = i / 4;
            int index = first + i;
            Overlay.Button button = this.button(this.realmCardLabel(card), -690.0F + column * 350.0F, 25.0F - row * 325.0F,
               330.0F, 300.0F, () -> this.riverRealm.chooseRealmCard(index));
            button.realmCard025 = card;
         }
         if (!cards.isEmpty()) {
            this.button("上一页", -520.0F, -390.0F, 240.0F, 52.0F, () -> this.realmCardPage--).enabled = this.realmCardPage > 0;
            this.button("随机职业牌 " + (this.realmCardPage + 1) + "/" + pages + " · 共 " + cards.size() + " 张", -265.0F, -390.0F, 530.0F, 52.0F, () -> { });
            this.button("下一页", 280.0F, -390.0F, 240.0F, 52.0F, () -> this.realmCardPage++).enabled = this.realmCardPage + 1 < pages;
         }
         this.button("返回火堆（不消耗行动）", -350.0F, -463.0F, 700.0F, 60.0F, this.riverRealm::leaveRealm);
      } else {
         RiverReview var3 = this.riverRealm.review();
         if (var3 != null) {
            if ("RESULT".equals(var3.stage)) {
               this.button("结算完毕，开始战斗", -350.0F, -270.0F, 700.0F, 85.0F, this.riverRealm::finish);
            } else {
               if ("QUESTIONS".equals(var3.stage) && !var3.finished()) {
                  this.questionButtons(() -> this.riverRealm.answer(false), () -> this.riverRealm.answer(true));
               }
            }
         }
      }
   }

   private void riverText(SpriteBatch var1) {
      if (this.riverRealm.error() != null) {
         this.fitLabel(var1, this.riverRealm.error(), 160.0F, 1000.0F, 170.0F, 1.0F, this.palette.ROSE);
      } else {
         RiverState var2 = this.riverRealm.river();
         if (this.mode == Overlay.Mode.REALM) {
            this.drawRealmBackground(var1);
            this.fitLabel(var1, "元境 · 从所有角色职业牌中选择一张", 410.0F, 1000.0F, 46.0F, 1.05F, Color.WHITE);

            if (this.riverRealm.realmCardChosen()) {
               this.fitLabel(var1, "本局已领取卡牌", 55.0F, 1000.0F, 50.0F, 0.94F, Color.WHITE);
            } else if (this.riverRealm.realmCards().isEmpty()) {
               this.fitLabel(var1, "没有读取到可选的职业牌。", 55.0F, 1000.0F, 50.0F, 0.94F, Color.WHITE);
            }
            this.fitLabel(
               var1,
               "当前完整掌握 " + this.riverRealm.completedGroups() + " 组 · " + (var2.owned ? "持有逆流河" : "未持有逆流河") + "\n进入与返回均不消耗火堆行动。",
               364.0F,
               1000.0F,
               64.0F,
               0.82F,
               Color.WHITE
            );
         } else {
            RiverReview var3 = this.riverRealm.review();
            if (var3 != null) {
               if ("RESULT".equals(var3.stage)) {
                  this.fitLabel(var1, "记住 " + var3.correct + "/" + var3.questions.size() + " 个词", 240.0F, 1000.0F, 60.0F, 1.2F, this.palette.HEADING);
                  int mistakes = var3.questions.size() - var3.correct;
                  String var4 = !var2.owned ? "充能低于0，失去“逆流河”。"
                     : mistakes == 0 ? "本场全对，充能+1（上限3）。"
                     : mistakes <= 3 ? "本场错" + mistakes + "词，充能不变。"
                     : "本场错" + mistakes + "词，失去1充能。";
                  this.fitLabel(
                     var1,
                     var4 + "\n\n" + (var2.owned ? "剩余 " + var2.charges + "/3 充能，本场获得 " + var2.charges + " 点敏捷。" : "本场不获得逆流河敏捷。"),
                     130.0F,
                     1000.0F,
                     150.0F,
                     1.0F,
                     this.palette.TEXT
                  );
                  this.fitLabel(var1, "学习结果已保存；本次抽查不触发生命及生命上限奖惩。", -105.0F, 1000.0F, 50.0F, 0.8F, this.palette.MUTED);
               } else if (!var3.finished()) {
                  this.questionHeader(
                     var1,
                     "战前抽查 " + (var3.index + 1) + "/" + var3.questions.size() + " · 当前充能 " + var2.charges + "/3",
                     this.session.course.positionForKey(var3.current().key)
                  );
                  this.english(var1, var3.current().english);
                  this.wordStats(var1, var3.current().key, false);
                  this.definition(var1);
               }
            }
         }
      }
   }

   private void drawRealmBackground(SpriteBatch batch) {
      if (this.realmBackgroundTexture == null && Gdx.files != null) {
         try {
            this.realmBackgroundTexture = new Texture(Gdx.files.internal("vocabularyspire/images/realm-background.jpg"));
            this.realmBackgroundTexture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
         } catch (RuntimeException ignored) {
            this.realmBackgroundTexture = null;
         }
      }
      if (this.realmBackgroundTexture != null) {
         batch.setColor(Color.WHITE);
         batch.draw(this.realmBackgroundTexture, this.width / 2.0F - 820.0F * this.scale, this.height / 2.0F - 480.0F * this.scale,
            1640.0F * this.scale, 960.0F * this.scale);
         batch.setColor(Color.WHITE);
      }
   }

   private void drawDragonIcon(SpriteBatch batch, Overlay.Button button, boolean pressed) {
      if (this.dragonTexture == null && Gdx.files != null) {
         try {
            this.dragonTexture = new Texture(Gdx.files.internal("vocabularyspire/images/bone-dragon.png"));
            this.dragonTexture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
         } catch (RuntimeException ignored) { }
      }
      if (this.dragonTexture == null) {
         this.themedButton(batch, button, pressed);
         return;
      }
      batch.setColor(Color.WHITE);
      batch.draw(this.dragonTexture, button.x, button.y, button.w, button.h);
   }

   private String realmCardLabel(AbstractCard card) {
      try {
         Object name = card.getClass().getField("name").get(card);
         Object type = card.getClass().getField("type").get(card);
         return String.valueOf(name) + " · " + String.valueOf(type);
      } catch (LinkageError | Exception ignored) {
         return "选择卡牌";
      }
   }

   private void drawRealmCard(SpriteBatch batch, Overlay.Button button, boolean pressed) {
      if (button.realmCard025 == null) return;
      AbstractCard card = button.realmCard025;
      float x = button.x + button.w / 2.0F;
      float y = button.y + button.h / 2.0F;
      setCardFloat(card, "current_x", x);
      setCardFloat(card, "target_x", x);
      setCardFloat(card, "current_y", y);
      setCardFloat(card, "target_y", y);
      setCardFloat(card, "angle", 0.0F);
      float cardScale = 0.56F * this.scale / com.megacrit.cardcrawl.core.Settings.scale * (pressed ? 0.96F : 1.0F);
      setCardFloat(card, "drawScale", cardScale);
      setCardFloat(card, "targetDrawScale", cardScale);
      boolean hideCards = com.megacrit.cardcrawl.core.Settings.hideCards;
      try {
         // Campfire and mobile screens can hide native cards globally.
         com.megacrit.cardcrawl.core.Settings.hideCards = false;
         card.unfadeOut();
         batch.setColor(Color.WHITE);
         card.render(batch);
      } catch (LinkageError | Exception error) {
         this.themedButton(batch, button, pressed);
      } finally {
         com.megacrit.cardcrawl.core.Settings.hideCards = hideCards;
      }
   }

   private static void setCardFloat(Object card, String name, float value) {
      try { card.getClass().getField(name).setFloat(card, value); }
      catch (LinkageError | Exception ignored) { }
   }

   private void lessonButtons() {
      if (this.lesson.error() != null) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.lesson::retry);
      } else {
         LessonSession var2 = this.lesson.session();
         if (var2 != null) {
            if ("BREAK".equals(var2.stage)) {
               this.button("开始第二场10词考试", -350.0F, -220.0F, 700.0F, 85.0F, this.lesson::secondRound);
            } else if ("RESULT".equals(var2.stage)) {
               this.button("结算，返回事件", -350.0F, -270.0F, 700.0F, 85.0F, this.lesson::finish);
            } else {
               if ("QUESTIONS".equals(var2.stage) && var2.index < 20) {
                  this.questionButtons(() -> this.lesson.answer(false), () -> this.lesson.answer(true));
               }
            }
         }
      }
   }

   private void lessonText(SpriteBatch var1) {
      if (this.lesson.error() != null) {
         this.label(var1, this.lesson.error(), 160.0F, 1000.0F, 1.0F, this.palette.ROSE);
      } else {
         LessonSession var2 = this.lesson.session();
         if (var2 != null) {
            if ("BREAK".equals(var2.stage)) {
               this.label(var1, "第一场结束：记住 " + var2.firstCorrect + "/10 个词", 230.0F, 1040.0F, 1.2F, this.palette.HEADING);
            } else if ("RESULT".equals(var2.stage)) {
               this.label(var1, "两场考试结束", 245.0F, 1040.0F, 1.2F, this.palette.HEADING);
               this.label(var1, var2.resultText(), 130.0F, 1040.0F, 1.0F, this.palette.TEXT);
            } else if ("QUESTIONS".equals(var2.stage) && var2.index < 20) {
               this.questionHeader(
                  var1,
                  "第" + (var2.index / 10 + 1) + "场 · 第" + (var2.index % 10 + 1) + "/10词 · 合计记住 " + var2.correct + "/20",
                  this.session.course.positionForKey(var2.current().key)
               );
               this.english(var1, var2.current().english);
               this.wordStats(var1, var2.current().key, false);
               this.definition(var1);
            }
         }
      }
   }

   private void challengeButtons() {
      if (this.challenge != null && this.challenge.error() == null && this.challenge.opening()) {
         Overlay.Button var1 = this.button(
            ChallengeRelic.PIG_OPTION,
            -500.0F,
            this.height * 0.115F / this.scale - 44.0F,
            1000.0F,
            88.0F,
            Patch022.action(this, "choosePig024")
         );
         var1.openingOption025 = true;
         var1.subtitle024 = ChallengeRelic.PIG_HINT;
         Overlay.Button var3 = this.button(
            ChallengeRelic.SCROLL_OPTION, -500.0F, -this.height * 0.005F / this.scale - 44.0F, 1000.0F, 88.0F, Patch022.action(this, "chooseCrane024")
         );
         var3.openingOption025 = true;
         var3.subtitle024 = ChallengeRelic.SCROLL_HINT;
      } else if (this.challenge.error() != null) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.challenge::retry);
      } else if (this.challenge.opening()) {
         this.button(ChallengeRelic.PIG_OPTION, -500.0F, 80.0F, 1000.0F, 90.0F, () -> this.challenge.choose("PIG")).subtitle024 = ChallengeRelic.PIG_HINT;
         this.button(ChallengeRelic.SCROLL_OPTION, -500.0F, -50.0F, 1000.0F, 90.0F, () -> this.challenge.choose("SCROLL")).subtitle024 = ChallengeRelic.SCROLL_HINT;
      } else {
         ProtectedRestReview var2 = this.challenge.review();
         if (var2 != null) {
            if ("PROMPT".equals(var2.stage)) {
               this.button("背15个词", -420.0F, -200.0F, 400.0F, 90.0F, this.challenge::startReview);
               this.button("跳过", 20.0F, -200.0F, 400.0F, 90.0F, this.challenge::declineReview);
            } else if ("RESULT".equals(var2.stage)) {
               this.button("完成加练，继续冒险", -350.0F, -270.0F, 700.0F, 85.0F, this.challenge::closeResult);
            } else if ("QUESTIONS".equals(var2.stage)) {
               this.questionButtons(() -> this.challenge.answer(false), () -> this.challenge.answer(true));
            }
         }
      }
   }

   private void challengeText(SpriteBatch var1) {
      if (this.challenge == null || this.challenge.error() != null || !this.challenge.opening()) {
         if (this.challenge.error() != null) {
            this.label(var1, this.challenge.error(), 160.0F, 1000.0F, 1.0F, this.palette.ROSE);
         } else if (this.challenge.opening()) {
            this.label(var1, "怎么办？怎么办？怎么办？明天怎么办？", 285.0F, 1040.0F, 1.15F, this.palette.HEADING);
         } else {
            ProtectedRestReview var2 = this.challenge.review();
            if (var2 != null) {
               if (!"PROMPT".equals(var2.stage)) {
                  if ("QUESTIONS".equals(var2.stage) && var2.current != null) {
                     this.questionHeader(
                        var1, "额外复习 " + (var2.answered + 1) + "/15 · 已记住 " + var2.correct + " 个", this.session.course.positionForKey(var2.current.key)
                     );
                     this.english(var1, var2.current.english);
                     this.wordStats(var1, var2.current.key, true);
                     this.definition(var1);
                  } else if ("RESULT".equals(var2.stage)) {
                     this.label(var1, "本次加练完成", 245.0F, 1040.0F, 1.2F, this.palette.HEADING);
                     this.label(var1, "记住 " + var2.correct + "/15", 130.0F, 1040.0F, 1.0F, this.palette.TEXT);
                  }
               }
            }
         }
      }
   }

   private void deathButtons() {
      if (this.journey.error() != null) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, Patch022.action(this, "retryDeath024"));
      } else {
         DeathReview var1 = this.journey.death();
         if (var1 != null && var1.active()) {
            if ("CHOICE".equals(var1.stage)) {
               this.deathChoiceButton024("春秋蝉...\n若是刚炼成的春秋蝉有效，\n来生还是要做邪魔！", "自爆回到塔底", -498.0F, 50.0F, 510.0F, 150.0F, Patch022.action(this, "declineDeath024"));
               this.deathChoiceButton024("三气归来...\n我还不能死，\n我要再战", "复活赛", -498.0F, -150.0F, 510.0F, 150.0F, Patch022.action(this, "enterDeath024"));
            } else if ("RESULT".equals(var1.stage)) {
               if (var1.revivalPercent > 0) {
                  this.button("考试通过，返回战斗", -500.0F, -150.0F, 1000.0F, 90.0F, Patch022.action(this, "reviveDeath024")).primary = true;
               }

               this.button("我是佩奇 明年再战", -500.0F, -380.0F, 1000.0F, 60.0F, Patch022.action(this, "declineDeath024"));
            } else {
               if ("QUESTIONS".equals(var1.stage) && !var1.finished()) {
                  this.questionButtons(Patch022.action(this, "missDeath024"), Patch022.action(this, "rememberDeath024"));
                  this.button("我是佩奇 明年再战", -500.0F, -424.0F, 1000.0F, 66.0F, Patch022.action(this, "declineDeath024"));
               }
            }
         }
      }
   }

   private void deathText(SpriteBatch var1) {
      if (this.journey == null || this.journey.error() != null || this.journey.death() == null || !"CHOICE".equals(this.journey.death().stage)) {
         if (this.journey.error() != null) {
            this.label(var1, this.journey.error(), 160.0F, 1000.0F, 1.0F, this.palette.ROSE);
         } else {
            DeathReview var2 = this.journey.death();
            if (var2 != null) {
               if ("RESULT".equals(var2.stage)) {
                  long var3 = var2.questions.isEmpty() ? 0L : var2.correct * 10000L / var2.questions.size();
                  String var5 = String.format(Locale.ROOT, "%d.%02d", var3 / 100L, var3 % 100L);
                  this.label(var1, "“" + var2.dialogue() + "”", 245.0F, 1040.0F, 1.2F, this.palette.HEADING);
                  this.label(
                     var1,
                     "记住 "
                        + var2.correct
                        + "/"
                        + var2.questions.size()
                        + " · 正确率 "
                        + var5
                        + "%\n\n"
                        + (var2.revivalPercent > 0 ? "复活生命：" + var2.revivalPercent + "%" : "未通过"),
                     130.0F,
                     1000.0F,
                     1.0F,
                     this.palette.TEXT
                  );
               } else if (!var2.finished()) {
                  this.questionHeader(
                     var1,
                     "第 " + (var2.index + 1) + "/" + var2.questions.size() + " 词 · 已记住 " + var2.correct + " 个 · 每局一次",
                     this.session.course.positionForKey(var2.current().key)
                  );
                  this.english(var1, var2.current().english);
                  this.wordStats(var1, var2.current().key, false);
                  this.definition(var1);
               }
            }
         }
      }
   }

   private void examButtons() {
      if (this.exams.error() != null) {
         this.button("重试保存并继续", -240.0F, -260.0F, 480.0F, 85.0F, this.exams::retry);
      } else {
         ExamSession var2 = this.exams.exam();
         if ("CARD".equals(var2.stage)) {
            List var3 = this.exams.deck();
            ArrayList var4 = new ArrayList();

            for (int var5 = 0; var5 < var3.size(); var5++) {
               if (ExamCards.eligible((AbstractCard)var3.get(var5))) {
                  var4.add(var5);
               }
            }

            this.examPage = Math.min(this.examPage, Math.max(0, (var4.size() - 1) / 6));

            for (int var10 = 0; var10 < 6 && this.examPage * 6 + var10 < var4.size(); var10++) {
               int var6 = (Integer)var4.get(this.examPage * 6 + var10);
               AbstractCard var7 = (AbstractCard)var3.get(var6);
               this.button(
                  var6
                     + 1
                     + ". "
                     + shorten(var7.name, 18)
                     + (ExamCards.supports(var7, "DAMAGE") ? " · 攻击 " + ExamCards.value(var7, "DAMAGE") : "")
                     + (ExamCards.supports(var7, "BLOCK") ? " · 格挡 " + ExamCards.value(var7, "BLOCK") : "")
                     + " · 剩余成功 "
                     + (3 - ExamCards.successes(var7))
                     + "/3",
                  -500.0F,
                  190 - var10 * 70,
                  1000.0F,
                  60.0F,
                  () -> this.exams.selectCard(var6)
               );
            }

            this.button("上一页", -450.0F, -295.0F, 250.0F, 65.0F, () -> {
               if (this.examPage > 0) {
                  this.examPage--;
               }
            }).enabled = this.examPage > 0;
            this.button("取消（保留机会）", -190.0F, -295.0F, 380.0F, 65.0F, this.exams::cancel);
            this.button("下一页", 200.0F, -295.0F, 250.0F, 65.0F, () -> {
               if ((this.examPage + 1) * 6 < var4.size()) {
                  this.examPage++;
               }
            }).enabled = (this.examPage + 1) * 6 < var4.size();
         } else if ("STAT".equals(var2.stage)) {
            AbstractCard var8 = ExamCards.find(this.exams.deck(), var2);
            boolean var9 = ExamCards.supports(var8, "DAMAGE");
            boolean var11 = ExamCards.supports(var8, "BLOCK");
            if (var9) {
               this.button("攻击 " + ExamCards.value(var8, "DAMAGE"), var11 ? -460 : -220, -100.0F, 440.0F, 100.0F, () -> this.exams.selectStat("DAMAGE"));
            }

            if (var11) {
               this.button("格挡 " + ExamCards.value(var8, "BLOCK"), var9 ? 20 : -220, -100.0F, 440.0F, 100.0F, () -> this.exams.selectStat("BLOCK"));
            }

            this.button("重新选择卡牌", -480.0F, -270.0F, 460.0F, 70.0F, this.exams::chooseAgain);
            this.button("取消（保留机会）", 20.0F, -270.0F, 460.0F, 70.0F, this.exams::cancel);
         } else if ("QUESTIONS".equals(var2.stage) && !var2.questionsDone()) {
            this.questionButtons(() -> this.exams.answer(false), () -> this.exams.answer(true));
         } else if ("RESULT".equals(var2.stage)) {
            this.button("确认结果，返回战后奖励", -350.0F, -270.0F, 700.0F, 85.0F, this.exams::closeResult);
         }
      }
   }

   private void examText(SpriteBatch var1) {
      if (this.exams.error() != null) {
         this.label(var1, this.exams.error(), 160.0F, 1000.0F, 1.0F, this.palette.ROSE);
      } else {
         ExamSession var2 = this.exams.exam();
         if ("CARD".equals(var2.stage)) {
            this.label(var1, "选择本次强化的卡牌 · 第 " + (this.examPage + 1) + " 页", 290.0F, 1000.0F, 0.9F, this.palette.MUTED);
            this.fitLabel(
               var1,
               "固定20题，优先两池各10，不足互补 / 重复 · 初始失败率 " + var2.initialFailurePercent() + "% · 保底 +" + var2.pityBonus + "%",
               -197.0F,
               1000.0F,
               28.0F,
               0.76F,
               this.palette.HEADING
            );
         } else if ("STAT".equals(var2.stage)) {
            this.fitLabel(var1, var2.cardName, 245.0F, 1000.0F, 65.0F, 1.15F, this.palette.TEXT);
            this.label(var1, "选择要强化的数值 · 本场初始失败率 " + var2.initialFailurePercent() + "%", 135.0F, 1000.0F, 0.85F, this.palette.MUTED);
         } else if ("QUESTIONS".equals(var2.stage) && !var2.questionsDone()) {
            this.questionHeader(
               var1,
               "第 " + (var2.index + 1) + "/20 题 · 已记住 " + var2.correct + " 个 · 当前失败率 " + var2.failurePercent() + "%",
               this.session.course.positionForKey(var2.current().key)
            );
            this.english(var1, var2.current().english);
            this.wordStats(var1, var2.current().key, false);
            this.definition(var1);
            this.fitLabel(
               var1,
               var2.cardName + " · " + ("DAMAGE".equals(var2.stat) ? "攻击" : "格挡") + " · 本场初始 " + var2.initialFailurePercent() + "%",
               -376.0F,
               1150.0F,
               28.0F,
               0.76F,
               this.palette.MUTED
            );
         } else if ("RESULT".equals(var2.stage)) {
            String var3 = "DAMAGE".equals(var2.stat) ? "攻击" : "格挡";
            String var4 = var2.delta > 0 ? "抽奖成功：" + var3 + " +1" : (var2.delta < 0 ? "抽奖失败：" + var3 + " -1" : "抽奖失败，数值不变");
            this.label(var1, var4, 245.0F, 1020.0F, 1.2F, var2.delta > 0 ? this.palette.HEADING : this.palette.ROSE);
            this.fitLabel(
               var1,
               "记住 " + var2.correct + "/20 · 失败率 " + var2.failurePercent() + "% · 成功率 " + (100 - var2.failurePercent()) + "%",
               160.0F,
               1000.0F,
               36.0F,
               1.0F,
               this.palette.TEXT
            );
            this.fitLabel(var1, "本场初始失败率 " + var2.initialFailurePercent() + "%", 108.0F, 1000.0F, 30.0F, 0.85F, this.palette.MUTED);
            this.fitLabel(var1, var2.cardName, 59.0F, 1000.0F, 65.0F, 0.95F, this.palette.TEXT);

            try {
               if (this.notebook != null && this.notebook.held()) {
                  this.rounded(
                     var1,
                     this.width / 2.0F - 500.0F * this.scale,
                     this.height / 2.0F - 165.0F * this.scale,
                     1000.0F * this.scale,
                     137.0F * this.scale,
                     14.0F * this.scale,
                     this.palette.HEADING
                  );
                  this.rounded(
                     var1,
                     this.width / 2.0F - 497.5F * this.scale,
                     this.height / 2.0F - 162.5F * this.scale,
                     995.0F * this.scale,
                     132.0F * this.scale,
                     12.0F * this.scale,
                     this.palette.INSET
                  );
                  this.label(var1, "记得复习单词本", -51.0F, 950.0F, 1.7F, this.palette.HEADING);
                  this.fitLabel(var1, "返回奖励后，左键点击顶部“单词本”遗物复习", -113.0F, 950.0F, 28.0F, 0.88F, this.palette.TEXT);
               }
            } catch (LinkageError | Exception var5) {
            }
         }
      }
   }

   private File initialFolder() {
      return new File(System.getProperty("user.dir", "."));
   }

   private void beginSystemImport() {
      this.pickerReturnMode = this.mode == Overlay.Mode.PARTS ? Overlay.Mode.PARTS : Overlay.Mode.TRANSFER;

      try {
         if (this.desktopFiles != null) {
            this.desktopFiles.importFile(this.initialFolder());
         } else {
            if (this.desktopHost) {
               throw new IOException("电脑文件窗口未能初始化。\n" + DesktopFiles.startupError() + "\n请检查 ModTheSpire / Java 的启动日志；当前词表未更改。");
            }

            this.systemPicker.begin();
         }

         this.change(Overlay.Mode.PICKER);
      } catch (IOException var2) {
         this.showMessage(var2.getMessage(), () -> this.change(this.pickerReturnMode));
      }
   }

   private void cancelPicker() {
      if (this.desktopFiles != null) {
         this.desktopFiles.cancel();
      } else {
         this.systemPicker.cancel();
      }
   }

   private void desktopResult(DesktopFiles.Result var1) {
      if (var1.action == DesktopFiles.Action.IMPORT) {
         if (this.mode != Overlay.Mode.PICKER) {
            return;
         }

         if (var1.status == DesktopFiles.Status.OK) {
            this.importFile(var1.file);
         } else if (var1.status == DesktopFiles.Status.CANCEL) {
            this.change(this.pickerReturnMode);
         } else {
            this.showMessage("文件选择失败，原词表保留。\n" + var1.detail + "\n可改用“游戏目录 / 其他导入”。", () -> this.change(this.pickerReturnMode));
         }
      } else if (var1.status == DesktopFiles.Status.ERROR) {
         this.exportStatus = "操作未完成，可重试。\n" + var1.detail;
      } else if (var1.status == DesktopFiles.Status.CANCEL) {
         this.exportStatus = "已取消另存为，游戏目录中的副本仍可使用。";
      } else if (var1.action == DesktopFiles.Action.SAVE) {
         this.desktopSavedFile = var1.file;
         this.exportStatus = this.exportFormat() + " 已保存（" + this.exportSnapshot.byteCount() + " 字节）。";
      } else {
         this.exportStatus = "已请求打开导出文件夹。";
      }
   }

   private void openExamLibrary(int var1) {
      try {
         this.screeningGroup = ScreeningLibrary.exam(var1, this.storage);
         this.screeningGroupBack = Overlay.Mode.EXAM_LIBRARY;
         this.screeningSections();
      } catch (SecurityException | IOException var3) {
         this.showMessage("无法读取考试词库。\n" + var3.getMessage(), () -> this.change(Overlay.Mode.EXAM_LIBRARY));
      }
   }

   private void screeningSections() {
      this.screeningFeedback = "";
      this.screeningPage = 0;
      this.change(Overlay.Mode.SCREEN_SECTIONS);
   }

   private void screeningPageButtons(int var1, Runnable var2) {
      this.button("上一页", -500.0F, -260.0F, 220.0F, 55.0F, () -> this.screeningPage--).enabled = this.screeningPage > 0;
      this.button("返回", -240.0F, -260.0F, 480.0F, 55.0F, var2);
      this.button("下一页", 280.0F, -260.0F, 220.0F, 55.0F, () -> this.screeningPage++).enabled = (this.screeningPage + 1) * 6 < var1;
   }

   private void layoutImportedSources() {
      List var1 = this.catalog.parts;

      for (int var2 = 0; var2 < 6 && this.screeningPage * 6 + var2 < var1.size(); var2++) {
         CoursePart var3 = (CoursePart)var1.get(this.screeningPage * 6 + var2);
         this.button(shorten(var3.name, 35) + " · " + var3.totalWords + " 词", -500.0F, 205 - var2 * 70, 1000.0F, 60.0F, () -> {
            this.screeningGroup = ScreeningLibrary.installed(var3);
            this.screeningGroupBack = Overlay.Mode.SCREEN_IMPORTS;
            this.screeningSections();
         });
      }

      this.screeningPageButtons(var1.size(), () -> this.change(Overlay.Mode.EXAM_LIBRARY));
   }

   private void layoutScreeningSections() {
      int var1 = this.screeningGroup.sections.isEmpty() ? 0 : this.screeningGroup.sections.size() + 1;

      for (int var2 = 0; var2 < 6 && this.screeningPage * 6 + var2 < var1; var2++) {
         int var3 = this.screeningPage * 6 + var2 - 1;
         String var4;
         if (var3 < 0) {
            var4 = "整个词库 · 跨专项合并相同词条";
         } else {
            Chapter var5 = this.screeningGroup.sections.get(var3);
            var4 = shorten(var5.name, 35) + " · " + var5.words.size() + " 词";
         }

         this.button(var4, -500.0F, 205 - var2 * 70, 1000.0F, 60.0F, () -> this.chooseScreeningSource(var3));
      }

      this.screeningPageButtons(var1, () -> {
         this.screeningPage = 0;
         this.change(this.screeningGroupBack);
      });
   }

   private void chooseScreeningSource(int var1) {
      try {
         this.screeningSource = this.screeningGroup.source(var1);
         this.screeningBatch = ScreeningBatch.load(this.storage, this.screeningSource);
         this.nextScreeningBatch = this.screeningBatch != null && this.screeningBatch.cancelled();
         this.screeningFeedback = "";
         this.change(this.screeningBatch != null && this.screeningBatch.hasResult() ? Overlay.Mode.SCREEN_COMPLETE : Overlay.Mode.SCREEN_BATCH);
      } catch (IllegalArgumentException | SecurityException | IOException var3) {
         this.showMessage("无法打开筛词进度。\n" + var3.getMessage(), this::screeningSections);
      }
   }

   private void configureNextBatch() {
      this.nextScreeningBatch = true;
      this.screeningFeedback = "";
      this.change(Overlay.Mode.SCREEN_BATCH);
   }

   private int screeningAvailable() {
      return Patch022.remaining(this.storage, this.screeningSource);
   }

   private int requestedScreeningSize() {
      return this.screeningNumber.isEmpty() ? 0 : Integer.parseInt(this.screeningNumber);
   }

   private boolean journalSettings() {
      return this.mode == Overlay.Mode.SETTINGS || this.mode == Overlay.Mode.DIFFICULTY || this.mode == Overlay.Mode.TRANSFER;
   }

   private void journalControls() {
      this.sidebarTab("学习内容", 174.0F, Overlay.Mode.SETTINGS);
      this.sidebarTab("难度设置", 73.0F, Overlay.Mode.DIFFICULTY);
      this.sidebarTab("导入与导出", -28.0F, Overlay.Mode.TRANSFER);
      this.button("打开功能引导", -764.0F, -129.0F, 337.0F, 77.0F, this::openGuide).sidebar = true;
      this.button("外观：" + (this.storage.nightTheme ? "暗夜" : "日间"), -764.0F, -230.0F, 337.0F, 77.0F, () -> {
         this.storage.nightTheme = !this.storage.nightTheme;
         this.storage.save();
      }).sidebar = true;
      this.button("返回游戏", 545.0F, 315.0F, 204.0F, 58.0F, () -> this.change(Overlay.Mode.HIDDEN));
      if (this.mode == Overlay.Mode.SETTINGS) {
         GameMode currentMode = this.gameMode();
         boolean inRun = VocabularySpire.inRun();
         for (GameMode choice : GameMode.values()) {
            Overlay.Button modeButton = this.button(choice.label, -47.0F + 264.0F * choice.ordinal(),
               55.0F, 254.0F, 78.0F, () -> this.selectGameMode(choice));
            modeButton.selected = choice == currentMode;
            modeButton.enabled = modeButton.selected || !inRun || (currentMode != GameMode.VANILLA && choice != GameMode.VANILLA);
         }
         this.journalRow("考试词库-刷词", -35.0F, 78.0F, () -> {
            this.examLibraryBack = Overlay.Mode.SETTINGS;
            this.change(Overlay.Mode.EXAM_LIBRARY);
         });
         this.journalRow("词表管理", -125.0F, 78.0F, this::openLearningContent);
         this.journalRow("试题英文：" + OverlayFonts.label(this.storage.englishTestFont) + " · 点击切换", -215.0F, 78.0F, this::cycleEnglishTestFont);
         this.button("小骨龙", 596.0F, -380.0F, 146.0F, 110.0F, this::openDragon).dragonIcon = true;
         String[] faces = new String[]{"ROBOTO", "LATO", "LORA"};
            float[] faceX = new float[]{-305.0F, -5.0F, 295.0F};
         for (int i = 0; i < faces.length; i++) {
            final String face = faces[i];
            Overlay.Button preview = this.button(
               OverlayFonts.label(face).split(" · ")[0] + " · strategy",
               faceX[i],
                  -376.0F,
                  280.0F,
                  72.0F,
               () -> this.selectEnglishTestFont(face)
            );
            preview.fontPreview025 = face;
            preview.selected = face.equals(this.storage.englishTestFont);
         }
      } else if (this.mode == Overlay.Mode.DIFFICULTY) {
         this.journalRow("本局暂停查词：" + (this.suspended ? "开启" : "关闭"), 161.0F, 64.0F, this::toggleReviewPause);
         this.journalRow("出牌查词：" + (this.storage.cards ? "开启" : "关闭"), 79.0F, 64.0F, () -> {
            this.storage.cards = !this.storage.cards;
            this.storage.save();
         });
         this.journalRow("进房挑战：" + (this.storage.rooms ? "开启" : "关闭"), -3.0F, 64.0F, () -> {
            this.storage.rooms = !this.storage.rooms;
            this.storage.save();
         });
         if (!this.vanilla()) {
            this.journalRow("四级考试设置 · " + this.storage.examInitialFailurePercent + "%", -85.0F, 64.0F, () -> this.change(Overlay.Mode.EXAM_SETTINGS));
            this.journalRow("生命奖惩比例", -167.0F, 64.0F, () -> this.change(Overlay.Mode.RULES));
         }
         this.journalRow("房间基础题量：" + this.storage.roomBaseQuestions, this.vanilla() ? -85.0F : -249.0F, 64.0F,
            () -> this.change(Overlay.Mode.ROOM_SETTINGS));
      } else {
         this.journalRow("选择词表文件（系统）", 124.0F, 86.0F, this::beginSystemImport);
         this.journalRow("游戏目录 / 其他导入", 19.0F, 86.0F, () -> this.openFolder(this.initialFolder()));
         this.journalRow("导出词表与学习报告", -86.0F, 86.0F, () -> this.change(Overlay.Mode.EXPORT_CHOICE));
      }

      if (this.mode != Overlay.Mode.SETTINGS) {
         this.button("返回学习设置", 33.0F, -367.0F, 376.0F, 60.0F, () -> this.change(Overlay.Mode.SETTINGS));
      }
   }

   private void sidebarTab(String var1, float var2, Overlay.Mode var3) {
      Overlay.Button var4 = this.button(var1, -764.0F, var2, 337.0F, 77.0F, () -> this.change(var3));
      var4.sidebar = true;
      var4.selected = this.mode == var3;
   }

   private Overlay.Button journalRow(String var1, float var2, float var3, Runnable var4) {
      Overlay.Button row = this.button(var1, -299.0F, var2, 1048.0F, var3, var4);
      row.settingRow = true;
      return row;
   }

   private void settingRow(String var1, float var2, Runnable var3) {
      Overlay.Button var4 = this.button(var1, -570.0F, var2, 1140.0F, 82.0F, var3);
      var4.settingRow = true;
   }

   private void openLearningContent() {
      this.selectedPart = 0;
      if (!this.session.finished()) {
         int var1 = this.catalog.chapters.indexOf(this.session.course.chapters.get(this.session.chapterIndex()));
         if (var1 >= 0) {
            this.selectedPart = this.catalog.partIndex(var1);
         }
      }

      this.partPage = this.selectedPart / 6;
      this.change(Overlay.Mode.PARTS);
   }

   private void layoutScreeningBatch() {
      if (this.mode != Overlay.Mode.SCREEN_BATCH || this.screeningAvailable() != 0 || this.screeningBatch != null && !this.screeningBatch.finished()) {
         if (this.mode == Overlay.Mode.SCREEN_NUMBER) {
            for (int var1 = 0; var1 < 3; var1++) {
               for (int var2 = 0; var2 < 3; var2++) {
                  int var3 = var1 * 3 + var2 + 1;
                  this.button(
                     Integer.toString(var3),
                     -322.0F + var2 * 218.0F,
                     50.0F - var1 * 74.0F,
                     210.0F,
                     64.0F,
                     Patch022.action(this, "inputScreeningDigit", new Class[]{int.class}, new Object[]{var3})
                  );
               }
            }

            this.button("清空", -322.0F, -172.0F, 210.0F, 64.0F, Patch022.action(this, "clearScreeningNumber022"));
            this.button("0", -104.0F, -172.0F, 210.0F, 64.0F, Patch022.action(this, "inputScreeningDigit", new Class[]{int.class}, new Object[]{0}));
            this.button("退格", 114.0F, -172.0F, 210.0F, 64.0F, Patch022.action(this, "backspaceScreeningNumber022"));
            int var4 = Math.min(this.requestedScreeningSize(), this.screeningAvailable());
            this.button(
                  var4 > 0 ? "开始刷 " + var4 + " 词" : "输入词数后开始",
                  -500.0F,
                  -320.0F,
                  488.0F,
                  72.0F,
                  Patch022.action(this, "chooseScreeningMethod", new Class[]{int.class}, new Object[]{var4})
               )
               .enabled = var4 > 0;
            this.button("返回选择", 12.0F, -320.0F, 488.0F, 72.0F, Patch022.action(this, "backToScreeningBatch022"));
         } else {
            if (this.screeningBatch != null && !this.nextScreeningBatch && !this.screeningBatch.finished()) {
               this.button(
                  "继续本批 · " + this.screeningBatch.answered() + "/" + this.screeningBatch.size,
                  -500.0F,
                  52.0F,
                  1000.0F,
                  86.0F,
                  Patch022.action(this, "openScreeningQuestion")
               );
            } else {
               int var5 = this.screeningAvailable();
               this.button(
                     "开始刷 " + Math.min(200, var5) + " 词（200词一批）",
                     -500.0F,
                     93.0F,
                     1000.0F,
                     78.0F,
                     Patch022.action(this, "chooseScreeningMethod", new Class[]{int.class}, new Object[]{Math.min(200, var5)})
                  )
                  .enabled = var5 > 0;
               this.button(
                     "开始刷全部 " + var5 + " 词",
                     -500.0F,
                     -3.0F,
                     1000.0F,
                     78.0F,
                     Patch022.action(this, "chooseScreeningMethod", new Class[]{int.class}, new Object[]{var5})
                  )
                  .enabled = var5 > 0;
               this.button("自定义词数", -500.0F, -99.0F, 1000.0F, 78.0F, Patch022.action(this, "openCustomScreeningNumber022"));
            }

            this.button(
               this.screeningBatch != null && this.screeningBatch.hasResult() ? "返回本批结果" : "返回专项",
               -250.0F,
               -335.0F,
               500.0F,
               60.0F,
               Patch022.action(this, "leaveBatchSelection")
            );
         }
      } else {
         this.button("本专项已全部刷完 · 重新开始一轮", -500.0F, 52.0F, 1000.0F, 86.0F, Patch022.action(this, "confirmScreeningRestart"));
         this.button("返回专项", -250.0F, -335.0F, 500.0F, 60.0F, Patch022.action(this, "screeningSections"));
      }
   }

   private void leaveBatchSelection() {
      if (this.screeningBatch != null && this.screeningBatch.hasResult()) {
         this.nextScreeningBatch = false;
         this.screeningFeedback = "";
         this.change(Overlay.Mode.SCREEN_COMPLETE);
      } else {
         this.screeningSections();
      }
   }

   private void inputScreeningDigit(int var1) {
      if (this.screeningNumber.length() < 5 && (var1 != 0 || !this.screeningNumber.isEmpty())) {
         this.screeningNumber = this.screeningNumber + var1;
      }
   }

   private void chooseScreeningMethod(int var1) {
      this.pendingBatchSize = Math.min(var1, this.screeningAvailable());
      if (this.pendingBatchSize > 0) {
         this.screeningFeedback = "";
         this.screeningMethodBack = this.mode;
         this.change(Overlay.Mode.SCREEN_METHOD);
      }
   }

   private void pauseScreening() {
      this.screeningSections();
   }

   private void cancelScreening() {
      try {
         this.screeningBatch = this.screeningBatch.cancel(this.storage);
         this.screeningSections();
      } catch (SecurityException | IOException var2) {
         this.screeningFeedback = "取消失败，原进度已保留。" + var2.getMessage();
         this.change(Overlay.Mode.SCREEN_QUESTION);
      }
   }

   private void startScreening() {
      try {
         this.screeningBatch = ScreeningBatch.begin(
            this.storage, this.screeningSource, this.nextScreeningBatch ? this.screeningBatch : null, this.pendingBatchSize
         );
         this.nextScreeningBatch = false;
         this.openScreeningQuestion();
      } catch (IllegalArgumentException | SecurityException | IOException var2) {
         this.screeningFeedback = "无法开始，原进度已保留。" + var2.getMessage();
      }
   }

   private void confirmScreeningRestart() {
      try {
         ReviewHistory022.get(this.storage).reset(this.screeningSource);
         this.screeningBatch = null;
         this.nextScreeningBatch = false;
         this.screeningFeedback = "本专项已开始新一轮，请选择词数。";
         this.change(Overlay.Mode.SCREEN_BATCH);
      } catch (Exception var2) {
         this.screeningFeedback = "重新开始失败，原进度已保留。" + var2.getMessage();
         VocabularySpire.log("restart screening", var2);
      }
   }

   private void scheduleTowerBatch() {
      try {
         ScreeningBatch var1 = this.screeningBatch;
         if (var1 == null || var1.finished() || this.nextScreeningBatch) {
            var1 = ScreeningBatch.begin(this.storage, this.screeningSource, null, this.pendingBatchSize);
         }

         this.screeningBatch = var1;
         this.nextScreeningBatch = false;
         List var2 = var1.selectedWords();
         String var3 = "爬塔刷词 · " + this.screeningSource.title() + " · " + var2.size() + " 词";
         Course var4 = WordGroups.book(var3, "tower:" + this.screeningSource.id + ":" + var1.id, var2);
         this.applyCourse(this.catalog.append(var4, var3));
         CoursePart var5 = this.catalog.parts.get(this.catalog.findPart(CoursePart.fingerprint(var4.chapters)));
         this.includeExistingPartInCurrentRun(var5);
         this.storage.saveNextRunBook(null);
         this.showMessage(
            "已加入当前局词表，共 " + var5.totalWords + " 词 / " + var5.chapters.size() + " 组。\n后续题目会立即使用这些词组，爬塔答题后，刷词页面会同步已刷进度。",
            Patch022.action(this, "leaveBatchSelection")
         );
      } catch (Exception var7) {
         VocabularySpire.log("schedule tower batch", var7);
         this.screeningFeedback = "未能加入当前局，原进度已保留。" + var7.getMessage();
      }
   }

   private void openScreeningQuestion() {
      if (this.screeningBatch != null && this.screeningBatch.current() != null) {
         this.screeningFeedback = "";
         this.prepareScreeningQuestion(this.screeningBatch.current());
         this.change(Overlay.Mode.SCREEN_QUESTION);
      } else {
         this.change(Overlay.Mode.SCREEN_COMPLETE);
      }
   }

   private void prepareScreeningQuestion(Word var1) {
      this.revealed = false;
      this.meaningPage = 0;
      this.meaningDisplay = var1.meaning.replaceAll("\\s+", " ");
   }

   private void answerScreening(int var1, boolean var2) {
      long started022 = System.nanoTime();

      try {
         this.screeningBatch.answer(this.storage, var1, var2);
         if (this.screeningBatch.finished()) {
            this.screeningFeedback = "";
            this.change(Overlay.Mode.SCREEN_COMPLETE);
         } else {
            this.openScreeningQuestion();
         }
      } catch (SecurityException | IOException var8) {
         this.screeningFeedback = "保存失败，请重试。" + var8.getMessage();
      }

      Object var7 = null;
      Patch022.slow("screening answer", started022);
   }

   private void exportScreening() {
      try {
         StudyExport.Snapshot var1 = StudyExport.screeningSnapshot(this.screeningSource.title(), this.screeningBatch.missedWords());
         File var2 = var1.write(this.storage.directory);
         if (this.exportDownload != null) {
            this.exportDownload.close();
         }

         this.exportSnapshot = var1;
         this.exportedFile = var2;
         this.desktopSavedFile = null;
         this.exportDownload = null;
         this.reportExport = this.reviewExport = false;
         this.wordbookExport = null;
         this.screeningExport = true;
         this.change(Overlay.Mode.EXPORT);
         this.offerExport();
      } catch (SecurityException | IOException var3) {
         this.screeningFeedback = "导出失败，请重试。" + var3.getMessage();
      }
   }

   private void importScreeningBook() {
      ScreeningBatch.Saved var1;
      try {
         var1 = this.screeningBatch.saveWordbook(this.storage, this.catalog);
         this.acceptCatalog(var1.catalog);
         int partIndex = this.catalog.findPart(CoursePart.fingerprint(var1.book.chapters));
         if (partIndex >= 0) this.includeExistingPartInCurrentRun(this.catalog.parts.get(partIndex));
      } catch (IllegalArgumentException | SecurityException | IOException var4) {
         this.screeningFeedback = "导入失败，刷词进度已保留。" + var4.getMessage();
         return;
      }

      if (!this.screeningBatch.finished()) {
         try {
            this.screeningBatch = this.screeningBatch.finishEarly(this.storage);
         } catch (SecurityException | IOException var3) {
            this.screeningFeedback = "词表已导入，结束本批失败，请再点一次导入。";
            return;
         }
      }

      this.screeningFeedback = "已导入游戏词表 · " + var1.book.totalWords + " 词 · " + var1.book.chapters.size() + " 组"
         + (this.lastImportAppliedToRun ? " · 已加入本局" : "");
      this.change(Overlay.Mode.SCREEN_COMPLETE);
   }

   private void drawScreeningQuestion(SpriteBatch var1) {
      this.questionHeader(
         var1, "第 " + (this.screeningBatch.answered() + 1) + "/" + this.screeningBatch.size + " 词", Patch022.status(this.storage, this.screeningSource)
      );
      this.english(var1, this.screeningBatch.current().english);
      this.definition(var1);
      this.fitLabel(var1, this.screeningFeedback, -291.0F, 1150.0F, 24.0F, 0.76F, this.palette.ROSE);
   }

   private void drawScreeningStatus(SpriteBatch var1) {
      if (this.mode == Overlay.Mode.SCREEN_NUMBER) {
         String var2 = this.screeningNumber.isEmpty() ? "—" : this.screeningNumber + " 词";
         this.fitLabel(var1, this.screeningSource.title(), 282.0F, 1000.0F, 38.0F, 0.92F, this.palette.TEXT);
         this.fitLabel(var1, var2, 222.0F, 900.0F, 54.0F, 1.35F, this.palette.MINT);
         this.fitLabel(var1, "本专项剩余 " + this.screeningAvailable() + " 词", 165.0F, 900.0F, 30.0F, 0.92F, this.palette.TEXT);
         this.fitLabel(var1, this.screeningFeedback, -206.0F, 950.0F, 28.0F, 0.82F, this.palette.HEADING);
      } else if (this.mode == Overlay.Mode.SCREEN_BATCH) {
         this.fitLabel(var1, this.screeningSource.title(), 289.0F, 1010.0F, 38.0F, 0.92F, this.palette.TEXT);
         this.fitLabel(var1, Patch022.status(this.storage, this.screeningSource), 224.0F, 980.0F, 38.0F, 0.95F, this.palette.MINT);
         if (this.screeningBatch != null && !this.screeningBatch.finished()) {
            this.fitLabel(
               var1, "本批已刷 " + this.screeningBatch.answered() + " / " + this.screeningBatch.size + " · 进度已保存", 167.0F, 980.0F, 34.0F, 0.85F, this.palette.TEXT
            );
         }

         this.fitLabel(var1, this.screeningFeedback, -215.0F, 1010.0F, 44.0F, 0.81F, this.palette.HEADING);
      } else if (this.mode == Overlay.Mode.SCREEN_COMPLETE) {
         this.fitLabel(var1, this.screeningSource.title(), 282.0F, 1000.0F, 40.0F, 0.95F, this.palette.TEXT);
         this.fitLabel(var1, Patch022.status(this.storage, this.screeningSource), 208.0F, 1000.0F, 45.0F, 1.0F, this.palette.MINT);
         this.fitLabel(
            var1, "本批已检测 " + this.screeningBatch.size + " 词 · 未记住 " + this.screeningBatch.missedCount() + " 词", 143.0F, 1000.0F, 40.0F, 0.9F, this.palette.TEXT
         );
         this.fitLabel(var1, this.screeningFeedback, -188.0F, 1000.0F, 54.0F, 0.87F, this.palette.HEADING);
      }
   }

   private void openFolder(File var1) {
      File[] var2 = var1.listFiles();
      if (var2 == null) {
         this.showMessage("无法直接读取这个目录。\n请返回设置，用“选择词表文件（系统）”或在词表管理中添加词表。\n\n" + var1);
      } else {
         this.folder = var1;
         this.entries.clear();
         this.page = 0;

         for (File var3 : var2) {
            String var7 = var3.getName().toLowerCase(Locale.ROOT);
            if (!var7.startsWith(".")
               && (var3.isDirectory() || var7.endsWith(".zip") || var7.endsWith(".txt") || var7.endsWith(".tsv") || var7.endsWith(".csv"))) {
               this.entries.add(var3);
            }
         }

         Collections.sort(
            this.entries,
            (var0, var1x) -> var0.isDirectory() != var1x.isDirectory() ? (var0.isDirectory() ? -1 : 1) : CourseIO.natural(var0.getName(), var1x.getName())
         );
         this.change(Overlay.Mode.BROWSER);
      }
   }

   private void importFile(File var1) {
      try {
         String var2 = var1.getName();
         if (var2.startsWith(".")) {
            var2 = "导入词表";
         } else if (!var1.isDirectory() && var2.lastIndexOf(46) > 0) {
            var2 = var2.substring(0, var2.lastIndexOf(46));
         }

         this.appendCourse(CourseIO.read(var1), var2);
      } catch (Exception var3) {
         this.showMessage("导入失败，原章节和进度保留。\n" + var3.getMessage());
      }
   }

   private void importClipboard() {
      try {
         this.install(Gdx.app.getClipboard().getContents());
      } catch (LinkageError | Exception var2) {
         this.showMessage("无法导入剪贴板，原词表保留。\n可改用词表文件。\n" + var2.getMessage());
      }
   }

   private void install(String var1) throws IOException {
      this.appendCourse(Course.single("剪贴板词表", WordLists.parse(var1)), "剪贴板词表");
   }

   private void appendCourse(Course var1, String var2) throws IOException {
      if ("导入词表".equals(var2)) {
         var2 = "词表 · " + shorten(var1.chapters.get(0).words.get(0).english, 24);
      }

      Overlay.Mode var3 = this.mode == Overlay.Mode.PARTS
         ? Overlay.Mode.PARTS
         : (this.mode == Overlay.Mode.PICKER ? this.pickerReturnMode : (this.mode == Overlay.Mode.BROWSER ? Overlay.Mode.TRANSFER : Overlay.Mode.SETTINGS));
      int var5 = this.catalog.findPart(CoursePart.fingerprint(var1.chapters));

      Course var4;
      try {
         if (var5 < 0) {
            var1 = WordGroups.groupImported(var1);
         }

         var4 = var5 < 0 ? this.catalog.append(var1, var2) : this.catalog;
      } catch (IllegalArgumentException var7) {
         throw new IOException(var7.getMessage(), var7);
      }

      if (var4 == this.catalog) {
         if (var5 < 0) {
            var5 = this.catalog.findPart(CoursePart.fingerprint(var1.chapters));
         }

         if (var5 >= 0) this.includeExistingPartInCurrentRun(this.catalog.parts.get(var5));
         this.showMessage(
            "这份词表已在第" + (var5 + 1) + "部分。" + (this.lastImportAppliedToRun ? "本局已包含该词组，后续查词即可学习。" : "未重复添加。"),
            () -> this.change(var3)
         );
      } else {
         this.applyCourse(var4);
         this.selectedPart = var4.parts.size() - 1;
         this.partPage = this.selectedPart / 6;
         this.chapterPage = this.wordPage = 0;
         this.showMessage(
             "已添加第" + var4.parts.size() + "部分：" + var1.chapters.size() + "章，" + var1.totalWords + "词。\n合计" + var4.chapters.size() + "章。"
                + (this.lastImportAppliedToRun ? "\n新章节已加入本局，后续查词即可学习。" : "") + "\n" + this.courseStatus(),
            () -> this.change(var3)
         );
      }
   }

   private void includeExistingPartInCurrentRun(CoursePart part) {
      this.lastImportAppliedToRun = false;
      if (part == null || this.scope == null) return;
      Set<String> missing = new HashSet<String>();
      Set<String> updatedScope = new HashSet<String>(this.scope);
      for (Chapter chapter : part.chapters) {
         updatedScope.add(chapter.id);
         if (!this.scope.contains(chapter.id)) missing.add(chapter.id);
      }
      if (missing.isEmpty()) {
         this.lastImportAppliedToRun = true;
         return;
      }
      boolean extended = this.session.extendCourse(this.catalog.selected(updatedScope));
      if (!extended) {
         ArrayList<Chapter> appended = new ArrayList<Chapter>();
         for (Chapter chapter : part.chapters) if (missing.contains(chapter.id)) appended.add(chapter);
         String fingerprint = CoursePart.fingerprint(appended);
         String id = Chapter.hash("current-run-import:" + part.id + ":" + fingerprint);
         HashSet<String> partIds = new HashSet<String>();
         for (CoursePart existingPart : this.session.course.parts) partIds.add(existingPart.id);
         int collision = 0;
         while (partIds.contains(id)) id = Chapter.hash("current-run-import:" + part.id + ":" + fingerprint + ":" + (++collision));
         ArrayList<CoursePart> ordered = new ArrayList<CoursePart>(this.session.course.parts);
         ordered.add(new CoursePart(id, part.name, fingerprint, true, appended));
         Course extendedCourse = Course.fromParts(ordered, this.session.course.legacyFingerprint);
         extended = this.session.extendCourse(extendedCourse);
      }
      if (!extended) {
         this.notice = "词表已保存；本局章节进度暂未刷新。";
         return;
      }
      this.scope = updatedScope;
      this.lastImportAppliedToRun = this.journey == null || this.journey.includeChapters(missing);
      if (!this.lastImportAppliedToRun) this.notice = "词表已保存，但本局选词同步未完成；请先处理存档提示。";
   }

   private void applyCourse(Course var1) throws IOException {
      if (this.journey != null) {
         JourneyRunSave.State captured = this.journey.run.copy();
         captured.captureMissedWords(this.catalog);
         if (!Objects.equals(captured.missedWords, this.journey.run.state().missedWords)) this.journey.run.commit(captured);
      }
      this.storage.installCourse(var1);
      this.acceptCatalog(var1);
   }

   private void acceptCatalog(Course var1) {
      Course previous = this.catalog;
      this.lastImportAppliedToRun = false;
      this.catalog = var1;
      if (this.scope != null) {
         Set<String> available = new HashSet<>();
         for (Chapter chapter : var1.chapters) available.add(chapter.id);
         Set<String> retained = new HashSet<>(this.scope);
         retained.retainAll(available);
         if (!retained.equals(this.scope)) {
            this.scope = retained;
            this.session = this.studySession(var1.selected(retained), new Random());
            this.queue.clear();
            this.current = null;
            this.roomChallenge.clear();
            this.completedReviews.clear();
            if (this.journey != null && !this.journey.replaceScope(retained)) return;
         }
      }
      if (this.scope == null) {
         this.session = new MasterySession(this.catalog, this.progress, new Random());
         this.selectedChapter = 0;
         this.queue.clear();
         this.current = null;
         this.roomChallenge.clear();
         this.completedReviews.clear();
         if (this.journey != null) {
            this.journey.courseChanged();
         }
      } else {
         Set<String> existing = new HashSet<String>();
         Set<String> added = new HashSet<String>();
         for (Chapter chapter : previous.chapters) existing.add(chapter.id);
         for (Chapter chapter : var1.chapters) if (!existing.contains(chapter.id)) added.add(chapter.id);
         if (!added.isEmpty()) {
            Set<String> updatedScope = new HashSet<String>(this.scope);
            updatedScope.addAll(added);
            if (this.session.extendCourse(var1.selected(updatedScope))) {
               this.scope = updatedScope;
               this.lastImportAppliedToRun = this.journey == null || this.journey.includeChapters(added);
               if (!this.lastImportAppliedToRun) {
                  this.notice = "新词已保存，但本局选词同步未完成；请先处理存档提示。";
               }
            } else {
               this.scope = updatedScope;
               this.session = this.studySession(var1.selected(this.scope), new Random());
               this.lastImportAppliedToRun = this.journey == null || this.journey.includeChapters(added);
            }
         } else if (!this.session.course.chapters.equals(var1.selected(this.scope).chapters)) {
            this.session = this.studySession(var1.selected(this.scope), new Random());
            this.queue.clear();
            this.current = null;
            this.roomChallenge.clear();
            this.completedReviews.clear();
         }
      }
   }

   private void movePart(int var1) {
      int var2 = this.selectedPart + var1;
      if (var2 >= 0 && var2 < this.catalog.parts.size()) {
         Course var3 = this.catalog.move(this.selectedPart, var2);
         try {
            this.applyCourse(var3);
            this.selectedPart = var2;
            this.chapterPage = 0;
            this.change(Overlay.Mode.CHAPTERS);
         } catch (IOException var5) {
            this.showMessage("调整顺序失败，原词表保留。\n" + var5.getMessage(), () -> this.change(Overlay.Mode.CHAPTERS));
         }
      }
   }

   private void removePart() {
      this.releaseScope022();
      if (!this.catalog.parts.isEmpty()) {
         try {
            this.applyCourse(this.catalog.remove(this.selectedPart));
            this.selectedPart = Math.max(0, Math.min(this.selectedPart, this.catalog.parts.size() - 1));
            this.partPage = this.selectedPart / 6;
            if (this.journey != null && this.journey.error() != null) return;
            this.change(Overlay.Mode.PARTS);
         } catch (IOException var3) {
            this.showMessage("移除失败，原词表保留。\n" + var3.getMessage(), () -> this.change(Overlay.Mode.CHAPTERS));
            return;
         }
         try {
            this.storage.pruneRunSelection(this.catalog);
         } catch (IOException e) {
            VocabularySpire.log("prune last run selection", e);
         }
      }
   }

   private void openWarehouse() {
      this.warehouseBack = this.mode;
      try {
         this.warehouse = this.storage.loadWarehouse();
         this.warehousePage = 0;
         if (!this.storage.warehouseGuideSeen) {
            this.storage.warehouseGuideSeen = true;
            this.storage.save();
            this.showMessage("私人仓库\n在词表详情选择加入仓库，可以复制或移入词表。\n仓库内可重命名、删除、导出文件，或重新导入待学词表开始新一轮学习。历史错词记录会保留。", () -> this.change(Overlay.Mode.WAREHOUSE));
         } else this.change(Overlay.Mode.WAREHOUSE);
      } catch (IOException | RuntimeException error) {
         this.showMessage("无法读取私人仓库：" + error.getMessage(), () -> this.change(this.warehouseBack));
      }
   }

   private void archivePart(boolean move) {
      try {
         CoursePart part = this.catalog.parts.get(this.selectedPart);
         Course saved = this.storage.loadWarehouse();
         if (saved.parts.stream().noneMatch(book -> book.id.equals(part.id))) {
            ArrayList<CoursePart> parts = new ArrayList<>(saved.parts);
            parts.add(part);
            saved = Course.fromParts(parts, saved.legacyFingerprint);
            this.storage.saveWarehouse(saved);
         }
         if (move) this.removePart();
         else this.showMessage("已复制到私人仓库。", () -> this.change(Overlay.Mode.CHAPTERS));
      } catch (IOException | RuntimeException error) {
         this.showMessage("加入仓库失败：" + error.getMessage(), () -> this.change(Overlay.Mode.CHAPTERS));
      }
   }

   private void deleteWarehousePart() throws IOException {
      ArrayList<CoursePart> parts = new ArrayList<>(this.warehouse.parts);
      parts.remove(this.warehouseSelection);
      Course updated = Course.fromParts(parts, this.warehouse.legacyFingerprint);
      this.storage.saveWarehouse(updated);
      this.warehouse = updated;
   }

   private void renameWarehousePart() {
      if (this.warehouseRenamePending || Gdx.input == null) return;
      CoursePart part = this.warehouse.parts.get(this.warehouseSelection);
      this.warehouseRenamePending = true;
      com.badlogic.gdx.Input.TextInputListener listener = new com.badlogic.gdx.Input.TextInputListener() {
         public void input(String name) {
            finish(name);
         }
         public void canceled() { finish(null); }
         private void finish(String name) {
            Runnable apply = () -> {
               warehouseRenamePending = false;
               if (name != null) applyWarehouseRename(part.id, name);
            };
            if (Gdx.app == null) apply.run(); else Gdx.app.postRunnable(apply);
         }
      };
      try {
         if (this.desktopHost) {
            Class.forName("vocabularyspire.DesktopFileDialogs")
               .getMethod("editWarehouseName", String.class, com.badlogic.gdx.Input.TextInputListener.class)
               .invoke(null, part.name, listener);
         } else {
            Gdx.input.getTextInput(listener, "重命名词表", part.name, "请输入名称");
         }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
         this.warehouseRenamePending = false;
         VocabularySpire.log("warehouse name dialog", error);
         this.showMessage("无法打开重命名输入框。", () -> this.change(Overlay.Mode.WAREHOUSE_BOOK));
      }
   }

   private void applyWarehouseRename(String id, String name) {
      Overlay.Mode returnMode = this.mode;
      String selectedId = this.warehouseSelection < this.warehouse.parts.size()
         ? this.warehouse.parts.get(this.warehouseSelection).id : null;
      if (name.codePoints().allMatch(value -> Character.isWhitespace(value) || Character.isSpaceChar(value)
            || Character.isISOControl(value))) {
         this.showMessage("请输入非空白的词表名称。", () -> {
            this.change(returnMode);
            if (returnMode == Overlay.Mode.WAREHOUSE_BOOK && id.equals(selectedId)) this.renameWarehousePart();
         });
         return;
      }
      try {
         Course latest = this.storage.loadWarehouse();
         ArrayList<CoursePart> parts = new ArrayList<>(latest.parts);
         int target = warehouseIndex(parts, id);
         if (target < 0) throw new IOException("仓库中已无此词表");
         CoursePart part = parts.get(target);
         parts.set(target, new CoursePart(part.id, name, part.fingerprint, part.scoped, part.chapters));
         Course updated = Course.fromParts(parts, latest.legacyFingerprint);
         this.storage.saveWarehouse(updated);
         this.warehouse = updated;
         int selected = warehouseIndex(parts, selectedId);
         this.warehouseSelection = selected < 0 ? target : selected;
      } catch (IOException | RuntimeException error) {
         this.showMessage("重命名失败：" + error.getMessage(), () -> this.change(returnMode));
      }
   }

   private static int warehouseIndex(List<CoursePart> parts, String id) {
      for (int index = 0; index < parts.size(); index++) {
         if (parts.get(index).id.equals(id)) return index;
      }
      return -1;
   }

   private void restoreWarehousePart() {
      try {
         CoursePart saved = this.warehouse.parts.get(this.warehouseSelection);
         CoursePart active = this.catalog.parts.stream().filter(part -> part.id.equals(saved.id)).findFirst().orElse(null);
         Course target = Course.fromParts(Collections.singletonList(active == null ? saved : active), this.catalog.legacyFingerprint);
         Properties priorProgress = this.progress.properties();
         this.progress.resetStreaks(target);
         try {
            this.storage.saveProgress(this.progress);
         } catch (IOException error) {
            this.progress = MasteryProgress.from(priorProgress);
            this.progress.reviewMode(this.gameMode() == GameMode.REVIEW);
            this.refreshLearning();
            throw error;
         }
         if (this.isolatedStudy() && !this.journey.restartChapterStudy(target, false)) return;
         if (active == null) {
            ArrayList<CoursePart> parts = new ArrayList<>(this.catalog.parts);
            parts.add(saved);
            this.applyCourse(Course.fromParts(parts, this.catalog.legacyFingerprint));
         } else {
            this.includeExistingPartInCurrentRun(active);
            this.refreshLearning();
         }
         if (this.journey != null && this.journey.error() != null) return;
         this.showMessage("已导入待学词表，开始新一轮学习。历史记录已保留。", () -> this.change(Overlay.Mode.WAREHOUSE_BOOK));
      } catch (IOException | RuntimeException error) {
         this.showMessage("导入失败：" + error.getMessage(), () -> this.change(Overlay.Mode.WAREHOUSE_BOOK));
      }
   }

   private void exportCollection(Course course, CoursePart part, Overlay.Mode returnMode) {
      try {
         WordbookExport file = WordbookExport.write(this.storage.directory, course, Collections.singleton(part.id)).get(0);
         this.openWordbookExport(file);
         this.exportReturn = returnMode;
      } catch (IOException | RuntimeException error) {
         this.showMessage("导出失败：" + error.getMessage(), () -> this.change(returnMode));
      }
   }

   private void openDragon() {
      try {
         BoneDragonStore store = this.storage.boneDragon();
         if (this.journey != null) {
            JourneyRunSave.State state = this.journey.run.state();
            state.captureMissedWords(this.catalog);
            store.observe(state);
         }
         this.dragonEntries = store.entries();
         this.dragonPage = 0;
         this.change(Overlay.Mode.DRAGON);
      } catch (IOException | RuntimeException error) {
         this.showMessage("小骨龙收藏读取失败：" + error.getMessage());
      }
   }

   private void exportDragon(boolean toCourse) {
      try {
         List<Word> words = new ArrayList<>();
         for (BoneDragonStore.Entry entry : this.dragonEntries) words.add(entry.word());
         if (words.isEmpty()) return;
         Course book = WordGroups.book("小骨龙错词", "bone-dragon:" + Chapter.hash(WordLists.serialize(words)), words);
         if (toCourse) {
            this.applyCourse(this.catalog.append(book, "小骨龙错词"));
            this.showMessage("已导出 " + words.size() + " 词到待学词表，每20词一组。", () -> this.change(Overlay.Mode.DRAGON));
         } else this.exportCollection(book, book.parts.get(0), Overlay.Mode.DRAGON);
      } catch (IOException | RuntimeException error) {
         this.showMessage("导出失败：" + error.getMessage(), () -> this.change(Overlay.Mode.DRAGON));
      }
   }

   private void layoutCollections() {
      if (this.mode == Overlay.Mode.ARCHIVE_PART) {
         this.button("复制到仓库 · 保留待学词表", -500, 85, 1000, 85, () -> this.archivePart(false));
         this.button("移入仓库 · 从待学词表移除", -500, -25, 1000, 85, () -> this.archivePart(true));
         this.button("取消", -250, -315, 500, 65, () -> this.change(Overlay.Mode.CHAPTERS));
      } else if (this.mode == Overlay.Mode.WAREHOUSE) {
         this.warehousePage = Math.max(0, Math.min(this.warehousePage, (this.warehouse.parts.size() - 1) / 5));
         for (int row = 0; row < 5 && this.warehousePage * 5 + row < this.warehouse.parts.size(); row++) {
            int index = this.warehousePage * 5 + row;
            CoursePart part = this.warehouse.parts.get(index);
            this.button(shorten(part.name, 32) + " · " + part.chapters.size() + "章 · " + part.totalWords + "词", -500, 200 - row * 70, 1000, 60, () -> {
               this.warehouseSelection = index;
               this.change(Overlay.Mode.WAREHOUSE_BOOK);
            });
         }
         this.button("上一页", -500, -215, 220, 55, () -> this.warehousePage--).enabled = this.warehousePage > 0;
         this.button("下一页", 280, -215, 220, 55, () -> this.warehousePage++).enabled = (this.warehousePage + 1) * 5 < this.warehouse.parts.size();
         this.button("返回", -250, -325, 500, 65, () -> this.change(this.warehouseBack));
      } else if (this.mode == Overlay.Mode.WAREHOUSE_BOOK) {
         this.button("导入待学词表（新一轮）", -500, 85, 1000, 78, this::restoreWarehousePart);
         this.button("导出文件", -500, -5, 485, 78, () -> this.exportCollection(this.warehouse, this.warehouse.parts.get(this.warehouseSelection), Overlay.Mode.WAREHOUSE_BOOK));
         this.button("重命名", 15, -5, 485, 78, this::renameWarehousePart);
         this.button("删除仓库词表", -500, -95, 1000, 78, () -> this.change(Overlay.Mode.WAREHOUSE_DELETE));
         this.button("返回仓库", -250, -325, 500, 65, () -> this.change(Overlay.Mode.WAREHOUSE));
      } else if (this.mode == Overlay.Mode.WAREHOUSE_DELETE) {
         this.button("确认删除", 20, -260, 400, 80, () -> {
            try { this.deleteWarehousePart(); this.change(Overlay.Mode.WAREHOUSE); }
            catch (IOException | RuntimeException error) { this.showMessage("删除失败：" + error.getMessage(), () -> this.change(Overlay.Mode.WAREHOUSE_BOOK)); }
         });
         this.button("取消", -420, -260, 400, 80, () -> this.change(Overlay.Mode.WAREHOUSE_BOOK));
      } else {
         this.dragonPage = Math.max(0, Math.min(this.dragonPage, (this.dragonEntries.size() - 1) / 5));
         for (int row = 0; row < 5 && this.dragonPage * 5 + row < this.dragonEntries.size(); row++) {
            BoneDragonStore.Entry entry = this.dragonEntries.get(this.dragonPage * 5 + row);
            this.button(shorten(entry.english, 22) + " · " + shorten(entry.meaning, 18) + " · 错 " + entry.errors + " 次", -500, 200 - row * 70, 795, 60,
               () -> this.showMessage(entry.english + "\n\n" + entry.meaning, () -> this.change(Overlay.Mode.DRAGON)));
            this.button("删除", 310, 200 - row * 70, 190, 60, () -> {
               try { this.storage.boneDragon().remove(entry); this.dragonEntries = this.storage.boneDragon().entries(); }
               catch (IOException error) { this.showMessage("删除失败：" + error.getMessage(), () -> this.change(Overlay.Mode.DRAGON)); }
            });
         }
         this.button("上一页", -500, -187, 220, 55, () -> this.dragonPage--).enabled = this.dragonPage > 0;
         this.button("下一页", 280, -187, 220, 55, () -> this.dragonPage++).enabled = (this.dragonPage + 1) * 5 < this.dragonEntries.size();
         this.button("导出到待学词表", -500, -250, 490, 55, () -> this.exportDragon(true)).enabled = !this.dragonEntries.isEmpty();
         this.button("导出文件", 10, -250, 490, 55, () -> this.exportDragon(false)).enabled = !this.dragonEntries.isEmpty();
         this.button("返回学习设置", -250, -325, 500, 55, () -> this.change(Overlay.Mode.SETTINGS));
      }
   }

   private void showMessage(String var1) {
      this.showMessage(var1, () -> this.change(Overlay.Mode.SETTINGS));
   }

   private void showMessage(String var1, Runnable var2) {
      this.reviewCompletionPrompt = false;
      this.message = var1;
      this.messageTitle = "学习提示";
      this.messagePage = 0;
      this.messageAction = var2;
      this.change(Overlay.Mode.MESSAGE);
   }

   private void showReviewCompletion() {
      this.showMessage("本轮全部 " + this.session.course.totalWords + " 词已检测。要重新开始这一轮，或导出错词记录？", () -> this.change(Overlay.Mode.HIDDEN));
      this.reviewCompletionPrompt = true;
   }

   private void returnFromExport() {
      if (this.desktopFiles != null && this.desktopFiles.pending()) {
         this.desktopFiles.cancel();
      }

      if (this.screeningExport) {
         this.screeningExport = false;
         this.change(Overlay.Mode.SCREEN_COMPLETE);
      } else {
         if (this.wordbookExport != null) {
            this.wordbookExport = null;
            this.exportStatus = "";
         }
         if (!this.reportExport && this.reviewExport) {
            this.reviewExport = false;
            this.showReviewCompletion();
         } else {
            this.change(this.exportReturn);
         }
      }
   }

   private boolean reviewCompletionMessage() {
      return this.mode == Overlay.Mode.MESSAGE
         && this.progress.reviewMode()
         && this.session.finished()
         && this.session.course.totalWords > 0
         && this.reviewCompletionPrompt;
   }

   private void restartReviewSweep() {
      if (this.reviewCompletionMessage()) {
         if (this.isolatedStudy()) {
            Properties previous = this.progress.properties();
            this.progress.resetReviewSweep(this.session.course);
            try {
               this.storage.saveProgress(this.progress);
               if (!this.journey.restartChapterStudy(this.session.course, true)) return;
               this.refreshLearning();
               this.startReviewSweep();
            } catch (IOException error) {
               this.progress = MasteryProgress.from(previous);
               this.progress.reviewMode(this.gameMode() == GameMode.REVIEW);
               this.refreshLearning();
               this.showMessage("无法保存新一轮进度，请重试。", this::showReviewCompletion);
            }
            return;
         }
         Properties var1 = this.progress.properties();
         this.progress.resetReviewSweep(this.session.course);

         try {
            this.storage.saveProgress(this.progress);
         } catch (IOException var3) {
            this.progress = MasteryProgress.from(var1);
            this.progress.reviewMode(this.gameMode() == GameMode.REVIEW);
            this.session = new MasterySession(this.session.course, this.progress, new Random());
            this.showMessage("无法保存新一轮进度，原记录已保留。\n" + var3.getMessage(), this::showReviewCompletion);
            return;
         }

         this.startReviewSweep();
      }
   }

   private void startReviewSweep() {
      this.queue.clear();
      this.current = null;
      this.roomChallenge.clear();
      this.completedReviews.clear();
      this.refreshLearning();
      this.queue.add("复习刷词新一轮");
      this.nextQuiz();
   }

   private void continueMessage() {
      Runnable var1 = this.messageAction;
      if (var1 != null) {
         var1.run();
      } else {
         this.change(Overlay.Mode.SETTINGS);
      }
   }

   private void resetCourse() {
      Properties var1 = this.progress.properties();
      Course reset = new Course(this.catalog.parts.get(this.selectedPart).chapters);
      this.progress.resetStreaks(reset);

      try {
         this.storage.saveProgress(this.progress);
      } catch (IOException var3) {
         this.progress = MasteryProgress.from(var1);
         this.progress.reviewMode(this.gameMode() == GameMode.REVIEW);
         this.session = this.studySession(this.catalog.selected(this.scope), new Random());
         this.showMessage("无法保存，原进度已保留。\n" + var3.getMessage(), () -> this.change(Overlay.Mode.CHAPTERS));
         return;
      }

      if (this.isolatedStudy() && !this.journey.restartChapterStudy(reset, false)) return;
      this.session = this.studySession(this.catalog.selected(this.scope), new Random());
      this.queue.clear();
      this.current = null;
      this.chapterPage = 0;
      this.roomChallenge.clear();
      this.completedReviews.clear();
      this.showMessage("已重新开始学习第" + (this.selectedPart + 1) + "部分。", () -> this.change(Overlay.Mode.CHAPTERS));
   }

   private String courseStatus() {
      if (this.session.course.totalWords == 0) {
         return "尚未添加词表";
      } else if (this.session.finished() && this.progress.reviewMode()) {
         return "本轮已检测全部 " + this.session.course.totalWords + " 词 · 可导出错词";
      } else if (this.session.finished()) {
         return "全部" + this.session.course.parts.size() + "部分、" + this.session.course.chapters.size() + "章已掌握 · 共" + this.session.course.totalWords + "词";
      } else {
         Chapter var1 = this.session.course.chapters.get(this.session.chapterIndex());
         return this.session.course.position(this.session.chapterIndex())
            + " · 总第"
            + (this.session.chapterIndex() + 1)
            + "/"
            + this.session.course.chapters.size()
            + "章"
            + (this.isolatedStudy() ? (this.progress.reviewMode() ? " · 本局已检测 " : " · 本局掌握 ") + this.session.completedCount(this.session.chapterIndex())
               : this.progress.reviewMode() ? " · 已检测 " + this.progress.completedCount(var1) : " · 掌握 " + this.progress.masteredCount(var1))
            + "/"
            + var1.words.size();
      }
   }

   private void ruleCardNumber(float panelLeft, int value, float rowY, int minimum, int maximum, IntConsumer setter) {
      this.button("-", panelLeft, rowY, 46.0F, 44.0F, () -> {
         setter.accept(Math.max(minimum, value - 1));
         this.saveRules();
      }).enabled = value > minimum;
      Overlay.Button display = this.button(Integer.toString(value), panelLeft + 50.0F, rowY, 82.0F, 44.0F, () -> {});
      display.value = true;
      display.enabled = false;
      this.button("＋", panelLeft + 138.0F, rowY, 46.0F, 44.0F, () -> {
         setter.accept(Math.min(maximum, value + 1));
         this.saveRules();
      }).enabled = value < maximum;
   }

   private float rulesContentWidth() {
      return 1200.0F;
   }

   private float rulesFrameWidth() {
      return RULES_FRAME_WIDTH;
   }

   private float rulesFrameHeight() {
      return RULES_FRAME_HEIGHT;
   }

   private void changeExamInitial(int var1) {
      this.setExamInitial(this.storage.examInitialFailurePercent + var1);
   }

   private void setExamInitial(int var1) {
      this.storage.examInitialFailurePercent = ExamRules.clampInitial(var1);
      this.storage.save();
   }

   private void saveRules() {
      this.storage.save();
      if (this.journey != null) {
         this.journey.rulesChanged();
      }
   }

   String wordStatus(String var1, boolean var2) {
      MasteryProgress.Record var3 = this.progress.get(var1);
      StudyHealthRules var4 = this.activeRules();
      int var5 = var2 ? 0 : (this.journey != null ? this.journey.nextLoss(var1) : var4.nextLoss(var4.consecutive ? var3.failureStreak : var3.forgotten));
      boolean perRun = this.isolatedStudy();
      int streak = perRun ? Math.max(0, this.journey.run.state().streak(var1)) : var3.streak;
      int misses = perRun ? this.journey.localErrors(var1, false) : var3.forgotten;
      int consecutiveMisses = perRun ? this.journey.localErrors(var1, true) : var3.failureStreak;
      return "当前词连续记住 "
         + Math.min(streak, this.progress.target())
         + "/"
         + this.progress.target()
         + (perRun ? " · 本局错误 " : " · 累计错误 ")
         + misses
         + (var4.consecutive ? " · 连错 " + consecutiveMisses : "")
         + " · 下次错扣 "
         + var5
         + " 点生命上限"
         + "\n本局低错通关已增加最大生命：+"
         + (this.journey == null ? 0 : this.journey.rewardTotal())
         + " · 已凑通关词 "
         + (this.journey == null ? 0 : this.journey.rewardPendingWords())
         + "/"
         + var4.rewardEvery
         + " 词"
         + (var2 ? " · 本次不记错" : "");
   }

   private void questionHeader(SpriteBatch var1, String var2, String var3) {
      this.fitLabel(var1, var2, 329.0F, 1160.0F, 30.0F, 0.94F, this.palette.TEXT);
      this.fitLabel(var1, var3, 291.0F, 1160.0F, 24.0F, 0.74F, this.palette.MUTED);
   }

   private void wordStats(SpriteBatch var1, String var2, boolean var3) {
      MasteryProgress.Record var4 = this.progress.get(var2);
      boolean vanilla = this.vanilla();
      StudyHealthRules var5 = this.activeRules();
      boolean perRun = this.isolatedStudy();
      JourneyRunSave.State runState = perRun ? this.journey.run.state() : null;
      int streak = perRun ? Math.max(0, runState.streak(var2)) : var4.streak;
      boolean checked = perRun ? runState.rapidChecks.containsKey(var2) : var4.reviewSeen;
      int misses = perRun ? this.journey.localErrors(var2, false) : var4.forgotten;
      int consecutiveMisses = perRun ? this.journey.localErrors(var2, true) : var4.failureStreak;
      float var7 = this.width / 2.0F - 580.0F * this.scale;
      this.centered(
         var1,
         this.progress.reviewMode() ? "本轮检测 " + (checked ? "1/1" : "0/1") : "连续记住 " + streak + "/3",
         var7,
         this.height / 2.0F + 89.0F * this.scale,
         340.0F * this.scale,
         0.82F,
         this.palette.MINT
      );
      this.centered(
         var1,
         (perRun ? "本局错误 " : "累计错误 ") + misses + (!vanilla && var5.consecutive ? " / 连错 " + consecutiveMisses : ""),
         var7 + (vanilla ? 780.0F : 350.0F) * this.scale,
         this.height / 2.0F + 89.0F * this.scale,
         420.0F * this.scale,
         0.82F,
         this.palette.TEXT
      );
      if (vanilla) return;
      int var6 = var3 ? 0 : (this.journey != null ? this.journey.nextLoss(var2) : var5.nextLoss(var5.consecutive ? var4.failureStreak : var4.forgotten));
      this.centered(
         var1,
         this.mode == Overlay.Mode.RIVER_CHECK ? "本次无生命奖惩" : "下次错扣 " + var6 + " 点上限",
         var7 + 780.0F * this.scale,
         this.height / 2.0F + 89.0F * this.scale,
         380.0F * this.scale,
         0.82F,
         this.mode != Overlay.Mode.RIVER_CHECK && var6 > 0 ? this.palette.ROSE : this.palette.MUTED
      );
      if (this.mode != Overlay.Mode.RIVER_CHECK) {
         this.fitLabel(
            var1,
            "本局低错通关奖励 +"
               + (this.journey == null ? 0 : this.journey.rewardTotal())
               + " 上限  ·  通关词 "
               + (this.journey == null ? 0 : this.journey.rewardPendingWords())
               + "/"
               + var5.rewardEvery
               + " 词"
               + (var3 ? "  ·  本次不记错" : ""),
            -324.0F,
            1150.0F,
            26.0F,
            0.74F,
            this.palette.MUTED
         );
      } else {
         this.fitLabel(var1, "本次抽查保留学习记录，不触发生命及生命上限奖惩", -324.0F, 1150.0F, 26.0F, 0.74F, this.palette.MUTED);
      }
   }

   private boolean hasRunSummary() {
      return this.journey != null && this.journey.run.state().initialized && !this.selectingScope;
   }

   private String summarizeRunWords() {
      if (!this.hasRunSummary()) {
         return "进入一局爬塔并确定词表后可总结错词。";
      } else {
         try {
            JourneyRunSave.State var1 = this.journey.run.state();
            Storage var10000 = this.storage;
            Course var10001 = this.catalog;
            HashSet var4 = var1.selectedChapters;
            Course var3 = this.catalog;
            Object var5 = null;
            var5 = this.runCourse022();
            RunWordSummary.Saved var2 = RunWordSummary.save(var10000, var10001, (Course)var5, var1);
            if (var2 == null) {
               return "本局没有错词可导入。";
            } else {
               this.acceptCatalog(var2.catalog);
               return "已导入本局错词 · " + var2.count + " 词 · " + var2.groups + " 组。\nCSV 已保存到学习数据的 word-summaries 文件夹。";
            }
         } catch (IllegalArgumentException | SecurityException | IOException var6) {
            return "总结词组失败。\n" + var6.getMessage();
         }
      }
   }

   private void chooseWordbookExports() {
      this.selectedWordbooks.clear();
      this.exportedWordbooks = Collections.emptyList();
      this.wordbookExportPage = 0;
      this.change(Overlay.Mode.EXPORT_BOOKS);
   }

   private void layoutWordbookExports() {
      boolean ready = this.mode == Overlay.Mode.EXPORTED_BOOKS;
      int count = ready ? this.exportedWordbooks.size() : this.catalog.parts.size();
      boolean busy = this.desktopFiles != null && this.desktopFiles.pending();
      for (int row = 0; row < 5 && this.wordbookExportPage * 5 + row < count; row++) {
         int index = this.wordbookExportPage * 5 + row;
         int y = 162 - row * 63;
         if (ready) {
            WordbookExport file = this.exportedWordbooks.get(index);
            this.button((index + 1) + " · " + shorten(file.name, 27) + " · " + file.snapshot.wordCount() + " 词 · "
               + file.snapshot.extension().toUpperCase(Locale.ROOT) + " ›", -500, y, 1000, 54, () -> this.openWordbookExport(file)).enabled = !busy;
         } else {
            CoursePart book = this.catalog.parts.get(index);
            boolean selected = this.selectedWordbooks.contains(book.id);
            this.button((selected ? "[已选] " : "[未选] ") + shorten(book.name, 31) + " · " + book.chapters.size() + " 章 · " + book.totalWords + " 词",
               -500, y, 1000, 54, () -> {
                  if (!this.selectedWordbooks.remove(book.id)) this.selectedWordbooks.add(book.id);
               }).selected = selected;
         }
      }
      this.button("上一页", -500, -176, 220, 52, () -> this.wordbookExportPage--).enabled = this.wordbookExportPage > 0;
      this.button("下一页", 280, -176, 220, 52, () -> this.wordbookExportPage++).enabled = (this.wordbookExportPage + 1) * 5 < count;
      this.button("返回", -500, -325, 275, 66, this::leaveWordbookExport);
      if (!ready) {
         this.button("导出所选 " + this.selectedWordbooks.size() + " 份", -192, -325, 692, 66, this::writeWordbookExports).enabled = !this.selectedWordbooks.isEmpty();
      } else if (this.desktopFiles != null) {
         this.button("打开导出文件夹", -192, -325, 692, 66, this::openWordbookExportFolder).enabled = !busy;
      }
   }

   private void writeWordbookExports() {
      try {
         this.exportedWordbooks = WordbookExport.write(this.storage.directory, this.catalog, this.selectedWordbooks);
         this.wordbookExportPage = 0;
         this.exportStatus = "";
         this.change(Overlay.Mode.EXPORTED_BOOKS);
         if (this.exportedWordbooks.size() == 1) this.openWordbookExport(this.exportedWordbooks.get(0));
      } catch (IOException | RuntimeException e) {
         VocabularySpire.log("export wordbooks", e);
         this.showMessage("词表导出失败，请检查存储空间后重试。", () -> this.change(Overlay.Mode.EXPORT_BOOKS));
      }
   }

   private void openWordbookExport(WordbookExport file) {
      this.beginExport(file.snapshot, file.file);
      this.wordbookExport = file;
      this.reportExport = this.reviewExport = this.screeningExport = false;
      this.exportReturn = Overlay.Mode.EXPORTED_BOOKS;
      this.change(Overlay.Mode.EXPORT);
      this.offerExport();
   }

   private void openWordbookExportFolder() {
      try {
         this.desktopFiles.openFolder(this.exportedWordbooks.get(0).file.getParentFile());
      } catch (IOException | SecurityException e) {
         this.exportStatus = "无法打开导出文件夹。";
      }
   }

   private void leaveWordbookExport() {
      if (this.desktopFiles != null && this.desktopFiles.pending()) this.desktopFiles.cancel();
      this.wordbookExport = null;
      if (this.mode == Overlay.Mode.EXPORTED_BOOKS) {
         if (this.exportDownload != null) this.exportDownload.close();
         this.exportDownload = null;
         this.exportedWordbooks = Collections.emptyList();
         this.wordbookExportPage = 0;
         this.change(Overlay.Mode.EXPORT_BOOKS);
      } else {
         this.change(Overlay.Mode.EXPORT_CHOICE);
      }
   }

   private String exportFormat() {
      return this.exportSnapshot == null ? "CSV" : this.exportSnapshot.extension().toUpperCase(Locale.ROOT);
   }

   private void ensureExportFile() throws IOException {
      if (this.wordbookExport != null) {
         File file = this.wordbookExport.file;
         if (!this.exportSnapshot.matches(file)) this.exportSnapshot.saveAs(file, file.exists());
         this.exportedFile = file;
      } else {
         this.exportedFile = this.exportSnapshot.ensureFile(this.storage.directory, this.exportedFile);
      }
   }

   private void exportStudy() {
      this.exportReturn = Overlay.Mode.SETTINGS;
      this.screeningExport = false;
      this.reviewExport = this.reviewCompletionMessage();
      this.wordbookExport = null;

      try {
         this.reportExport = false;
         StudyExport.Snapshot var1 = this.progress.reviewMode()
            ? StudyExport.reviewSnapshot(this.catalog, this.progress)
            : StudyExport.snapshot(this.catalog, this.progress);
         File var2 = var1.write(this.storage.directory);
         if (this.exportDownload != null) {
            this.exportDownload.close();
         }

         this.exportSnapshot = var1;
         this.exportedFile = var2;
         this.desktopSavedFile = null;
         this.exportDownload = null;
         this.change(Overlay.Mode.EXPORT);
         this.offerExport();
      } catch (SecurityException | IOException var3) {
         VocabularySpire.log("create study CSV", var3);
         this.showMessage("导出失败，未请求系统保存。请检查可用空间后重试。\n" + var3.getMessage(), () -> {
            if (this.reviewExport) {
               this.showReviewCompletion();
            } else {
               this.change(this.exportReturn);
            }
         });
      }
   }

   private void offerExport() {
      if (this.desktopFiles == null && this.desktopHost) {
         this.exportStatus = "电脑文件窗口未能初始化，文件可在下方路径找到。\n" + DesktopFiles.startupError();
      } else if (this.desktopFiles == null) {
         this.downloadExport();
      } else {
         this.openExport();
      }
   }

   private void openExportFolder() {
      if (this.desktopFiles != null && !this.desktopFiles.pending() && this.exportSnapshot != null) {
         try {
            File var1 = this.desktopSavedFile;
            if (var1 == null || !var1.isFile()) {
               this.ensureExportFile();
               var1 = this.exportedFile;
            }

            File var2 = var1.getAbsoluteFile().getParentFile();
            if (var2 == null || !var2.isDirectory()) {
               throw new IOException("导出目录不存在");
            }

            this.desktopFiles.openFolder(var2);
            this.exportStatus = "正在打开导出文件夹……";
         } catch (SecurityException | IOException var3) {
            this.exportStatus = "无法打开导出文件夹。\n" + var3.getMessage();
         }
      }
   }

   private void downloadExport() {
      if (this.exportSnapshot != null && this.exportedFile != null) {
         try {
            if (this.exportDownload == null || !this.exportDownload.active()) {
               this.exportDownload = StudyExportDownload.start(this.exportSnapshot,
                  this.wordbookExport == null ? this.exportedFile.getName() : this.wordbookExport.downloadName);
            }

            if (StudyExportDownload.openBrowser(this.exportDownload.url())) {
               this.exportStatus = "已请求浏览器下载（仅本机，不上传网络）。\n通道5分钟内有效，请保持游戏运行并查看浏览器下载。";
            } else {
               this.exportDownload.close();
               this.exportStatus = "未能打开浏览器，可重试或使用系统另存为。";
            }
         } catch (SecurityException | IOException var2) {
            if (this.exportDownload != null) {
               this.exportDownload.close();
            }

            VocabularySpire.log("start local CSV download", var2);
            this.exportStatus = "本机下载通道不可用，可重试或使用系统另存为。";
         }
      } else {
         this.exportStatus = "请先生成导出文件。";
      }
   }

   private void openExport() {
      if (this.exportSnapshot == null) {
         this.exportStatus = "没有可保存的文件，请返回重新导出。";
      } else if (this.desktopFiles == null || !this.desktopFiles.pending()) {
         try {
            this.ensureExportFile();
            if (this.desktopFiles == null && this.desktopHost) {
               this.exportStatus = "电脑文件窗口未能初始化，文件可在下方路径找到。\n" + DesktopFiles.startupError();
               return;
            }

            if (this.desktopFiles != null) {
               this.desktopFiles.save(this.exportSnapshot, this.desktopSavedFile == null ? this.exportedFile : this.desktopSavedFile);
               this.exportStatus = "请选择" + this.exportFormat() + "保存位置。";
               return;
            }

            boolean var1 = StudyExportSave.request(this.exportSnapshot, this.exportedFile);
            this.exportStatus = var1 ? "已请求系统另存为，请确认目标文件已写入。" : "未能打开系统保存窗口，可重试浏览器下载。";
         } catch (SecurityException | IOException var2) {
            VocabularySpire.log("verify study CSV before save", var2);
            this.exportStatus = "文件校验或重建失败，请检查可用空间后重试。";
         }
      }
   }

   private void copyExport() {
      try {
         if (this.exportSnapshot == null || "ZIP".equals(this.exportFormat())) {
            throw new IOException("没有可复制的文本表格");
         }

         Gdx.app.getClipboard().setContents(this.exportSnapshot.text());
         this.exportStatus = "完整表格已复制（" + this.exportSnapshot.wordCount() + "词）。\n请以 UTF-8 编码另存为 ." + this.exportSnapshot.extension() + "。";
      } catch (LinkageError | Exception var1) {
         this.exportStatus = "复制失败；快照仍保留，可重试系统保存。";
      }
   }

   private static String shorten(String var0, int var1) {
      int var2 = var0.codePointCount(0, var0.length());
      return var2 > var1 ? var0.substring(0, var0.offsetByCodePoints(0, Math.max(0, var1 - 1))) + "…" : var0;
   }

   void render(SpriteBatch var1) {
      this.dimensions();
      this.layout();
      this.palette = this.storage.nightTheme ? NIGHT : DAY;
      BitmapFont var2 = this.font;
      float var3 = this.unscaledCapHeight;
      Color var4 = new Color(var1.getColor());
      Color var5 = new Color(this.font.getColor());
      float var6 = this.font.getData().scaleX;
      float var7 = this.font.getData().scaleY;

      try {
         if (this.mode != Overlay.Mode.HIDDEN) {
            Color var21 = this.palette.DIM;
            float var20 = this.height;
            float var19 = this.width;
            float var18 = 0.0F;
            float var17 = 0.0F;
            if (this.mode != Overlay.Mode.GUIDE
                  && (this.mode != Overlay.Mode.CHALLENGE || this.challenge == null || this.challenge.error() != null || !this.challenge.opening())
               || !(var19 <= 73.0F * this.scale)
               || !(var20 <= 3.0F * this.scale)) {
               this.rect(var1, var17, var18, var19, var20, var21);
               Object var10000 = null;
            }

            if (this.journalSettings()) {
               this.journalPaper(var1);
            } else if (this.mode == Overlay.Mode.ROOM_CHOICE) {
               this.roomChoicePanel(var1);
            } else if (this.notebookMode()) {
               this.notebookPaper(var1);
            } else {
               boolean var8 = this.restPrompt();
               boolean var9 = this.wordScreen();
               boolean var10 = this.wideSettings();
               boolean var11 = this.mode == Overlay.Mode.ACT_REVIEW;
               float var12 = !var9 && !var10 && !var11 ? 560 : 640;
               float var10002 = -var12;
               float var10003 = var8 ? -255 : (!var9 && !var10 && !var11 ? -390 : -455);
               float var10004 = var12 * 2.0F;
               var20 = var8 ? 510 : (!var9 && !var10 && !var11 ? 820 : 910);
               var19 = var10004;
               var18 = var10003;
               var17 = var10002;
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  this.drawDeathChoice024(var1);
               } else if (this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening()) {
                  this.drawOpeningScene025(var1);
               } else if (this.mode == Overlay.Mode.REALM && this.riverRealm.error() == null) {
                  // The realm background itself is drawn behind its controls.
               } else if (this.mode == Overlay.Mode.GUIDE) {
                  this.panel(var1, -870.0F, -500.0F, 1740.0F, 1000.0F);
               } else if (this.mode == Overlay.Mode.MESSAGE && this.updateNoticeOpen) {
                  this.panel(var1, -840.0F, -470.0F, 1680.0F, 940.0F);
                } else if (this.mode == Overlay.Mode.RULES) {
                   float frameWidth = this.rulesFrameWidth();
                   float frameHeight = this.rulesFrameHeight();
                   this.panel(var1, -frameWidth / 2.0F, -frameHeight / 2.0F, frameWidth, frameHeight);
               } else {
                  this.panel(var1, var17, var18, var19, var20);
                  Object var217 = null;
               }

                if (var9) {
                   this.questionTitle(var1, 402.0F);
               } else {
                  String var262 = this.screenTitle();
                  var10003 = var8 ? 185 : (var11 ? 412 : (this.mode == Overlay.Mode.RULES ? RULES_TITLE_Y : 365));
                  Color var22 = this.palette.HEADING;
                  float var135 = 1.28F;
                  var20 = 45.0F;
                  var19 = 1000.0F;
                  var18 = var10003;
                  String var43 = var262;
                  boolean var24 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
                  if (this.mode != Overlay.Mode.REALM && (this.mode != Overlay.Mode.GUIDE && !var24 || !var43.equals(this.screenTitle()))) {
                     if (this.mode == Overlay.Mode.DEATH_CHECK
                        && this.journey != null
                        && this.journey.error() == null
                        && this.journey.death() != null
                        && "CHOICE".equals(this.journey.death().stage)) {
                        var22 = this.palette.ON_COVER;
                     }

                     String var27 = var43.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
                     this.fitLabel(var1, var27, var18, var19, var20, var135, var22);
                     Object var218 = null;
                     var218 = null;
                  }
               }

               var10002 = this.width / 2.0F - 36.0F * this.scale;
               var10003 = this.height / 2.0F + (var9 ? 356 : (var8 ? 140 : (var11 ? 365 : 325))) * this.scale;
               var10004 = 72.0F * this.scale;
               float var10005 = 2.0F * this.scale;
               var21 = this.palette.EDGE;
               var20 = var10005;
               var19 = var10004;
               var18 = var10003;
               var17 = var10002;
               if (this.mode != Overlay.Mode.GUIDE
                     && (this.mode != Overlay.Mode.CHALLENGE || this.challenge == null || this.challenge.error() != null || !this.challenge.opening())
                  || !(var19 <= 73.0F * this.scale)
                  || !(var20 <= 3.0F * this.scale)) {
                  if (this.mode != Overlay.Mode.RULES) {
                     this.rect(var1, var17, var18, var19, var20, var21);
                  }
                  Object var220 = null;
               }

               if (var8) {
                  Texture var13 = RelicArt.texture("guide-large");
                  if (var13 != null) {
                     var1.setColor(Color.WHITE);
                     var1.draw(
                        var13, this.width / 2.0F - 128.0F * this.scale, this.height / 2.0F - 114.0F * this.scale, 256.0F * this.scale, 256.0F * this.scale
                     );
                  }
               }

               if (var9) {
                  this.rounded(
                     var1,
                     this.width / 2.0F - 608.0F * this.scale,
                     this.height / 2.0F - 168.0F * this.scale,
                     1216.0F * this.scale,
                     418.0F * this.scale,
                     14.0F * this.scale,
                     this.palette.PALE
                  );
                  this.progressBar(var1, this.studyFraction(), 264.0F);
               }
            }
         }

         if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
            this.drawScreeningQuestion(var1);
         } else if (this.mode == Overlay.Mode.SCREEN_CANCEL) {
            Color var176 = this.palette.TEXT;
            float var156 = 0.95F;
            float var134 = 115.0F;
            float var111 = 960.0F;
            float var87 = 190.0F;
            String var64 = "确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。";
            boolean var196 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var196 || !var64.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var176 = this.palette.ON_COVER;
               }

               String var216 = var64.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var216, var87, var111, var134, var156, var176);
               Object var259 = null;
               var259 = null;
            }
         } else if (this.mode == Overlay.Mode.EXAM_LIBRARY
            || this.mode == Overlay.Mode.SCREEN_IMPORTS
            || this.mode == Overlay.Mode.SCREEN_SECTIONS
            || this.mode == Overlay.Mode.SCREEN_BATCH
            || this.mode == Overlay.Mode.SCREEN_NUMBER
            || this.mode == Overlay.Mode.SCREEN_COMPLETE) {
            this.drawScreeningStatus(var1);
         } else if (this.mode == Overlay.Mode.REVIEW_GUIDE) {
            Color var174 = this.palette.MINT;
            float var154 = 1.08F;
            float var132 = 55.0F;
            float var109 = 940.0F;
            float var85 = 235.0F;
            String var62 = "每词一次，快速找出薄弱项";
            boolean var194 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var194 || !var62.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var174 = this.palette.ON_COVER;
               }

               String var214 = var62.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var214, var85, var109, var132, var154, var174);
               Object var255 = null;
               var255 = null;
            }

            var174 = this.palette.TEXT;
            var154 = 0.88F;
            var132 = 310.0F;
            var109 = 940.0F;
            var85 = 145.0F;
            var62 = "普通查词与进房挑战中，每词检测一次；答对或答错都会进入下一词。\n进度会保存，重进游戏继续本轮。全部检测后可选择重新开始或导出错词。\n本局报告仅列本局答错的词，设置中的CSV仅导出累计错词。\n四级、跨幕及事件考试仍按各自题量进行。";
            var194 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var194 || !var62.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var174 = this.palette.ON_COVER;
               }

               String var215 = var62.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var215, var85, var109, var132, var154, var174);
               Object var257 = null;
               var257 = null;
            }
         } else if (this.mode == Overlay.Mode.GUIDE) {
            this.drawGuide025(var1);
         } else if (this.mode == Overlay.Mode.SCOPE) {
            this.drawRunScope(var1);
         } else if (this.mode == Overlay.Mode.ROOM_SETTINGS) {
            this.label(var1, "基础题量：" + this.storage.roomBaseQuestions, 190.0F, 1000.0F, 1.4F, this.palette.HEADING);
            this.label(
               var1,
               this.rooms != null && this.journey.run.state().wristBladeDone
                  ? "袖剑：本局额外+5题，不可主动追加 · 实际" + this.rooms.baseQuestions() + "题"
                  : "仅影响尚未开始的房间轮次 · 初始10题",
               -100.0F,
               1000.0F,
               0.9F,
               this.palette.MUTED
            );
         } else if (this.mode == Overlay.Mode.ACT_REVIEW) {
            ActReview var39 = this.journey.run.state().actReview;
            if (this.journey.error() != null) {
               this.label(var1, this.journey.error(), 150.0F, 1000.0F, 0.9F, this.palette.ROSE);
            } else if (var39 != null && var39.finished()) {
               this.actResultText(var1, var39);
            } else if (var39 != null) {
               this.questionHeader(var1, "第 " + (var39.index + 1) + " / " + var39.questions.size() + " 词  ·  本幕试炼", "答对清除此词的错误压力；答错压力保留。考试不改学习记录，也不触发生命奖惩。");
               this.english(var1, var39.current().english);
               this.definition(var1);
            }
         } else if (this.mode == Overlay.Mode.QUIZ && this.current != null) {
            this.questionHeader(
               var1,
               this.courseStatus(),
               this.roomChallenge.active()
                  ? "本次错误 " + this.roomChallenge.mistakes()
                     + (this.vanilla() ? "" : " · 结算扣 " + this.roomChallenge.hpLoss() + " 点生命")
                  : "先回想词义，再揭晓核对" + (this.queue.size() > 0 ? " · 待复习 " + this.queue.size() : "")
            );
            this.english(var1, this.current.english);
            this.wordStats(var1, this.review.key, false);
            this.definition(var1);
         } else if (this.mode == Overlay.Mode.RIVER_CHECK || this.mode == Overlay.Mode.REALM) {
            this.riverText(var1);
         } else if (this.notebookMode()) {
            this.notebookText(var1);
         } else if (this.mode == Overlay.Mode.EXAM) {
            this.examText(var1);
         } else if (this.mode == Overlay.Mode.CHALLENGE) {
            this.challengeText(var1);
         } else if (this.mode == Overlay.Mode.LESSON) {
            this.lessonText(var1);
         } else if (this.mode == Overlay.Mode.DEATH_CHECK) {
            this.deathText(var1);
         } else if (this.mode == Overlay.Mode.JOURNEY_ERROR) {
            this.label(var1, this.journey.error(), 160.0F, 1000.0F, 1.0F, this.palette.TEXT);
         } else if (this.mode == Overlay.Mode.ROOM_ERROR) {
            this.label(var1, this.rooms.error(), 160.0F, 1000.0F, 1.0F, this.palette.TEXT);
         } else if (this.mode == Overlay.Mode.SCREEN_METHOD) {
            String var273 = this.screeningSource.title() + " · " + this.pendingBatchSize + " 词";
            Color var170 = this.palette.MINT;
            float var150 = 0.95F;
            float var128 = 55.0F;
            float var105 = 1060.0F;
            float var81 = 255.0F;
            String var58 = var273;
            boolean var190 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var190 || !var58.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var170 = this.palette.ON_COVER;
               }

               String var210 = var58.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var210, var81, var105, var128, var150, var170);
               Object var247 = null;
               var247 = null;
            }

            var170 = this.palette.ROSE;
            var150 = 0.85F;
            var128 = 95.0F;
            var105 = 1060.0F;
            var81 = -175.0F;
            var58 = this.screeningFeedback;
            var190 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var190 || !var58.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var170 = this.palette.ON_COVER;
               }

               String var211 = var58.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var211, var81, var105, var128, var150, var170);
               Object var249 = null;
               var249 = null;
            }
         } else if (this.mode == Overlay.Mode.EXPORT_CHOICE) {
            this.label(var1, "（总结词组中的错题并加入词表）", -94, 900, 0.76F, this.palette.MUTED);
         } else if (this.mode == Overlay.Mode.EXPORT_BOOKS) {
            this.label(var1, this.catalog.parts.isEmpty() ? "暂无可导出的词表" : "可多选 · 每个词表生成一份完整文件", 268, 980, 0.89F, this.palette.HEADING);
         } else if (this.mode == Overlay.Mode.EXPORTED_BOOKS) {
            this.label(var1, "已生成 " + this.exportedWordbooks.size() + " 份文件 · 点击文件可另存或下载", 268, 980, 0.89F, this.palette.HEADING);
            this.fitLabel(var1, this.exportStatus, -218, 950, 55, 0.82F, this.palette.MUTED);
         } else if (this.journalSettings()) {
            this.journalStatus(var1);
         } else if (this.mode == Overlay.Mode.EXAM_SETTINGS) {
            this.examSettingsText(var1);
         } else if (this.mode == Overlay.Mode.RULES) {
            this.drawRulesSummary(var1);
         } else if (this.mode == Overlay.Mode.REPORT) {
            Color var165 = this.palette.HEADING;
            float var145 = 1.2F;
            float var123 = 60.0F;
            float var100 = 1000.0F;
            float var76 = 245.0F;
            String var53 = "本局已结束";
            boolean var185 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var185 || !var53.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var165 = this.palette.ON_COVER;
               }

               String var205 = var53.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var205, var76, var100, var123, var145, var165);
               Object var237 = null;
               var237 = null;
            }

            var165 = this.palette.TEXT;
            var145 = 0.95F;
            var123 = 82.0F;
            var100 = 980.0F;
            var76 = 145.0F;
            var53 = "总结词组中的错题并加入词表。每 20 词一章，并保存 CSV。";
            var185 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var185 || !var53.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var165 = this.palette.ON_COVER;
               }

               String var206 = var53.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var206, var76, var100, var123, var145, var165);
               Object var239 = null;
               var239 = null;
            }

            var165 = this.palette.MINT;
            var145 = 0.87F;
            var123 = 110.0F;
            var100 = 980.0F;
            var76 = -145.0F;
            var53 = this.reportStatus;
            var185 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var185 || !var53.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var165 = this.palette.ON_COVER;
               }

               String var207 = var53.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var207, var76, var100, var123, var145, var165);
               Object var241 = null;
               var241 = null;
            }
         } else if (this.mode == Overlay.Mode.EXPORT) {
            this.label(
               var1,
               this.wordbookExport != null ? shorten(this.wordbookExport.name, 44)
                  : this.screeningExport ? "仅本轮点了没有记住的词" : (this.reportExport ? "本局学习报告（独立保存）" : (this.progress.reviewMode() ? "仅导出累计错误单词" : "错误最多的词排在前面")),
               285.0F,
               1040.0F,
               0.95F,
               this.palette.HEADING
            );
            String var270 = (this.exportSnapshot == null ? "" : "导出快照：" + this.exportSnapshot.wordCount() + " 词 · " + this.exportSnapshot.byteCount() + " 字节\n")
               + this.exportStatus;
            if (this.desktopFiles != null && this.desktopFiles.importMayBeBehind()) {
               var270 += "\n若文件窗口被游戏遮住，请按 Alt+Tab 切换。";
            }
            Color var163 = this.palette.TEXT;
            float var143 = 0.88F;
            float var121 = 100.0F;
            float var98 = 1000.0F;
            float var74 = 190.0F;
            String var51 = var270;
            boolean var183 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var183 || !var51.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var163 = this.palette.ON_COVER;
               }

               String var203 = var51.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var203, var74, var98, var121, var143, var163);
               Object var233 = null;
               var233 = null;
            }

            File var38 = this.desktopSavedFile == null ? this.exportedFile : this.desktopSavedFile;
            var270 = var38 == null ? "" : (this.desktopSavedFile == null ? "文件位置\n" : "另存位置\n") + var38.getAbsolutePath();
            var163 = this.palette.MUTED;
            var143 = 0.64F;
            var121 = 54.0F;
            var98 = 1000.0F;
            var74 = -208.0F;
            var51 = var270;
            var183 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var183 || !var51.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var163 = this.palette.ON_COVER;
               }

               String var204 = var51.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var204, var74, var98, var121, var143, var163);
               Object var235 = null;
               var235 = null;
            }
         } else if (this.mode == Overlay.Mode.BROWSER) {
            String var268 = this.folder.getAbsolutePath();
            Color var161 = this.palette.MUTED;
            float var141 = 0.7F;
            float var119 = 28.0F;
            float var96 = 1000.0F;
            float var72 = 305.0F;
            String var49 = var268;
            boolean var181 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var181 || !var49.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var161 = this.palette.ON_COVER;
               }

               String var201 = var49.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var201, var72, var96, var119, var141, var161);
               Object var229 = null;
               var229 = null;
            }

            var268 = this.entries.isEmpty()
               ? "没有词表；可选择含 CSV 的 ZIP，或导入当前文件夹"
               : "第 " + (this.page + 1) + " / " + Math.max(1, (this.entries.size() + 5) / 6) + " 页";
            var161 = this.palette.MUTED;
            var141 = 0.76F;
            var119 = 32.0F;
            var96 = 900.0F;
            var72 = -240.0F;
            var49 = var268;
            var181 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var181 || !var49.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var161 = this.palette.ON_COVER;
               }

               String var202 = var49.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var202, var72, var96, var119, var141, var161);
               Object var231 = null;
               var231 = null;
            }
         } else if (this.mode == Overlay.Mode.MESSAGE && this.updateNoticeOpen) {
            this.drawUpdateNotice(var1);
         } else if (this.mode == Overlay.Mode.MESSAGE) {
            String var267 = textPage(this.message, this.messagePage, 420);
            Color var160 = this.palette.TEXT;
            float var140 = 0.95F;
            float var118 = 275.0F;
            float var95 = 980.0F;
            float var71 = 210.0F;
            String var48 = var267;
            boolean var180 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
            if (this.mode != Overlay.Mode.GUIDE && !var180 || !var48.equals(this.screenTitle())) {
               if (this.mode == Overlay.Mode.DEATH_CHECK
                  && this.journey != null
                  && this.journey.error() == null
                  && this.journey.death() != null
                  && "CHOICE".equals(this.journey.death().stage)) {
                  var160 = this.palette.ON_COVER;
               }

               String var200 = var48.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
               this.fitLabel(var1, var200, var71, var95, var118, var140, var160);
               Object var227 = null;
               var227 = null;
            }

            if (textPages(this.message, 420) > 1) {
               this.label(var1, this.messagePage + 1 + " / " + textPages(this.message, 420), -98.0F, 480.0F, 0.76F, this.palette.MUTED);
            }
         } else if (this.mode == Overlay.Mode.PICKER) {
            this.label(
               var1,
               this.desktopFiles != null
                  ? "请选择要导入的词表文件。\n\n支持 ZIP / CSV / TSV / TXT。\n取消选择不会改变已有词表和学习进度。\n\n若文件窗口没有打开，可返回设置使用“游戏目录 / 其他导入”。"
                  : "正在打开安卓系统文件选择器。\n\n在系统界面的“最近”或“下载内容”中选择 ZIP / CSV / TSV / TXT。\n选择后会自动复制到游戏可读取的位置并导入。\n\n若窗口没有打开，可返回设置使用“游戏目录 / 其他导入”。",
               200.0F,
               980.0F,
               0.95F,
               this.palette.TEXT
            );
            if (this.desktopFiles != null && this.desktopFiles.importMayBeBehind()) {
               this.label(var1, "若文件窗口被游戏遮住，请按 Alt+Tab 切换。", -110.0F, 980.0F, 0.72F, this.palette.MUTED);
            }
         } else if (this.mode != Overlay.Mode.ROOM_CHOICE) {
            if (this.mode == Overlay.Mode.WAREHOUSE && this.warehouse.parts.isEmpty()) {
               this.label(var1, "仓库暂无词表\n可在词表详情选择加入仓库", 105.0F, 980.0F, 0.9F, this.palette.MUTED);
            } else if (this.mode == Overlay.Mode.WAREHOUSE_BOOK || this.mode == Overlay.Mode.WAREHOUSE_DELETE) {
               CoursePart book = this.warehouse.parts.get(this.warehouseSelection);
               this.fitLabel(var1, book.name + " · " + book.chapters.size() + "章 · " + book.totalWords + "词", 270.0F, 980.0F, 48.0F, 0.9F, this.palette.TEXT);
               if (this.mode == Overlay.Mode.WAREHOUSE_DELETE) {
                  this.label(var1, "确认删除此仓库词表？", 100.0F, 980.0F, 1.0F, this.palette.TEXT);
               }
            } else if (this.mode == Overlay.Mode.DRAGON && this.dragonEntries.isEmpty()) {
               this.label(var1, "暂无错词收藏\n本局第5次答错时，小骨龙会自动收录。", 110.0F, 980.0F, 0.9F, this.palette.MUTED);
            } else if (this.mode == Overlay.Mode.PARTS) {
               String var266 = this.catalog.parts.size()
                  + "部分 · 合计"
                  + this.catalog.chapters.size()
                  + "章 · 已掌握 "
                  + this.totalMastered(this.catalog)
                  + "/"
                  + this.catalog.totalWords
                  + "词 · 第"
                  + (this.partPage + 1)
                  + "页";
               Color var159 = this.palette.MUTED;
               float var139 = 0.82F;
               float var117 = 34.0F;
               float var94 = 1000.0F;
               float var70 = 305.0F;
               String var47 = var266;
               boolean var179 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
               if (this.mode != Overlay.Mode.GUIDE && !var179 || !var47.equals(this.screenTitle())) {
                  if (this.mode == Overlay.Mode.DEATH_CHECK
                     && this.journey != null
                     && this.journey.error() == null
                     && this.journey.death() != null
                     && "CHOICE".equals(this.journey.death().stage)) {
                     var159 = this.palette.ON_COVER;
                  }

                  String var199 = var47.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
                  this.fitLabel(var1, var199, var70, var94, var117, var139, var159);
                  Object var225 = null;
                  var225 = null;
               }

               if (this.catalog.parts.isEmpty()) {
                  this.label(var1, "尚未添加词表", 140.0F, 980.0F, 1.0F, this.palette.MUTED);
               }
            } else if (this.mode == Overlay.Mode.CHAPTERS) {
               CoursePart var37 = this.catalog.parts.get(this.selectedPart);
               String var265 = "第"
                  + (this.selectedPart + 1)
                  + "部分 · "
                  + shorten(var37.name, 25)
                  + " · 第"
                  + (this.chapterPage + 1)
                  + "/"
                  + (var37.chapters.size() + 5) / 6
                  + "页";
               Color var158 = this.palette.MUTED;
               float var138 = 0.82F;
               float var116 = 34.0F;
               float var93 = 1000.0F;
               float var69 = 305.0F;
               String var46 = var265;
               boolean var178 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
               if (this.mode != Overlay.Mode.GUIDE && !var178 || !var46.equals(this.screenTitle())) {
                  if (this.mode == Overlay.Mode.DEATH_CHECK
                     && this.journey != null
                     && this.journey.error() == null
                     && this.journey.death() != null
                     && "CHOICE".equals(this.journey.death().stage)) {
                     var158 = this.palette.ON_COVER;
                  }

                  String var198 = var46.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
                  this.fitLabel(var1, var198, var69, var93, var116, var138, var158);
                  Object var223 = null;
                  var223 = null;
               }
            } else if (this.mode == Overlay.Mode.WORDS) {
               Chapter var36 = this.catalog.chapters.get(this.selectedChapter);
               String var264 = this.catalog.position(this.selectedChapter)
                  + " · "
                  + shorten(var36.name, 20)
                  + " · 第"
                  + (this.wordPage + 1)
                  + "/"
                  + (var36.words.size() + 5) / 6
                  + "页";
               Color var157 = this.palette.MUTED;
               float var137 = 0.82F;
               float var115 = 34.0F;
               float var92 = 1000.0F;
               float var68 = 305.0F;
               String var45 = var264;
               boolean var177 = this.mode == Overlay.Mode.CHALLENGE && this.challenge != null && this.challenge.error() == null && this.challenge.opening();
               if (this.mode != Overlay.Mode.GUIDE && !var177 || !var45.equals(this.screenTitle())) {
                  if (this.mode == Overlay.Mode.DEATH_CHECK
                     && this.journey != null
                     && this.journey.error() == null
                     && this.journey.death() != null
                     && "CHOICE".equals(this.journey.death().stage)) {
                     var157 = this.palette.ON_COVER;
                  }

                  String var197 = var45.replace("确认后会清除本批的答题进度与错词。\n下次可以从本批起点重新选择词数。", "取消本批后，已刷记录仍会保留。\n下次将从未刷的单词继续，可在完成页重新开始一轮。");
                  this.fitLabel(var1, var197, var68, var92, var115, var137, var157);
                  Object var221 = null;
                  var221 = null;
               }
            } else if (this.mode == Overlay.Mode.RESET) {
               this.label(var1, "重新学习第" + (this.selectedPart + 1) + "部分？", 205.0F, 980.0F, 1.0F, this.palette.TEXT);
            } else if (this.mode == Overlay.Mode.PART_REMOVE) {
               this.label(
                  var1,
                  "移除第" + (this.selectedPart + 1) + "部分“" + shorten(this.catalog.parts.get(this.selectedPart).name, 25) + "”？",
                  205.0F,
                  980.0F,
                  1.0F,
                  this.palette.TEXT
               );
               this.label(var1, "单词学习记录保留", 120.0F, 980.0F, 0.8F, this.palette.MUTED);
            }
         }

         for (int var40 = 0; var40 < this.buttons.size(); var40++) {
            Overlay.Button var41 = this.buttons.get(var40);
            if (!var41.invisible) {
               if (var41.notebookRow) {
                  this.notebookRow(var1, var41, var40 == this.pressed);
               } else if (var41 == this.hudButton) {
                  this.drawHud(var1, var41, this.hudCaptured);
               } else if (var41.sidebar) {
                  this.drawSidebarTab(var1, var41, var40 == this.pressed);
               } else {
                  boolean var88 = var40 == this.pressed;
                  if (var41.guideTile025) {
                     this.drawGuideTile025(var1, var41, var88);
                  } else if (var41.dragonIcon) {
                     this.drawDragonIcon(var1, var41, var88);
                  } else if (var41.fontPreview025 != null) {
                     this.drawEnglishFontPreview(var1, var41, var88);
                  } else if (var41.realmCard025 != null) {
                     this.drawRealmCard(var1, var41, var88);
                  } else if (var41.openingOption025) {
                     this.drawOpeningOption025(var1, var41, var88);
                  } else if (var41.subtitle024 != null) {
                     this.drawChoiceButton024(var1, var41, var88);
                  } else {
                     this.themedButton(var1, var41, var88);
                     Object var261 = null;
                  }
               }
            }
         }
      this.drawPlayGuideFloat(var1);
      this.drawRelicNotice(var1);
      } finally {
         this.font = var2;
         this.unscaledCapHeight = var3;
         var1.setColor(var4);
         this.font.setColor(var5);
         this.font.getData().setScale(var6, var7);
      }
   }

   private void drawGuide(SpriteBatch var1) {
      FeatureGuide.Page var2 = FeatureGuide.PAGES[this.guidePage];
      this.fitLabel(var1, var2.title, 250.0F, 1000.0F, 55.0F, 1.12F, this.palette.MINT);
      if (var2.table.length == 0) {
         this.fitLabel(var1, var2.text, 155.0F, 970.0F, 290.0F, 1.02F, this.palette.TEXT);
      } else {
         this.fitLabel(var1, var2.text, 170.0F, 1000.0F, 116.0F, 0.91F, this.palette.TEXT);
         float var3 = 44.0F;
         float var4 = 40.0F;
         int var5 = var2.table[0].length;

         for (int var6 = 0; var6 < var2.table.length; var6++) {
            float var7 = var4 - var6 * var3;
            this.rect(
               var1,
               this.width / 2.0F - 510.0F * this.scale,
               this.height / 2.0F + (var7 - var3) * this.scale,
               1020.0F * this.scale,
               var3 * this.scale,
               var6 == 0 ? this.palette.INSET : (var6 % 2 == 0 ? this.palette.PALE : this.palette.PAPER)
            );
            this.rect(
               var1,
               this.width / 2.0F - 510.0F * this.scale,
               this.height / 2.0F + (var7 - var3) * this.scale,
               1020.0F * this.scale,
               this.scale,
               this.palette.LINE
            );

            for (int var8 = 0; var8 < var5; var8++) {
               float var9 = 1020.0F / var5;
               this.centered(
                  var1,
                  var2.table[var6][var8],
                  this.width / 2.0F + (-510.0F + var8 * var9 + 12.0F) * this.scale,
                  this.height / 2.0F + (var7 - var3 / 2.0F) * this.scale,
                  (var9 - 24.0F) * this.scale,
                  var6 == 0 ? 0.85F : 0.8F,
                  var6 == 0 ? this.palette.HEADING : this.palette.TEXT
               );
            }
         }
      }

      this.fitLabel(var1, var2.foot, -195.0F, 1000.0F, 40.0F, 0.76F, this.palette.MUTED);
      this.fitLabel(var1, this.guidePage + 1 + " / " + FeatureGuide.PAGES.length, -335.0F, 240.0F, 24.0F, 0.7F, this.palette.MUTED);
   }

   private void selectFont(float var1) {
      float var2 = this.scale;
      if (Gdx.graphics != null) {
         float var3 = Math.min(Gdx.graphics.getBackBufferWidth() / this.width, Gdx.graphics.getBackBufferHeight() / this.height);
         if (var3 > 0.0F) {
            var2 *= var3;
         }
      }

      BitmapFont var4 = this.overlayFonts.at(var1, var2, "SYSTEM");
      if (var4 != this.font) {
         this.font = var4;
         this.unscaledCapHeight = Math.max(1.0F, this.font.getCapHeight() / this.font.getData().scaleY);
      }
   }

   private void selectEnglishFont(float size) {
      float effectiveScale = this.scale;
      if (Gdx.graphics != null) {
         float viewportScale = Math.min(Gdx.graphics.getBackBufferWidth() / this.width, Gdx.graphics.getBackBufferHeight() / this.height);
         if (viewportScale > 0.0F) effectiveScale *= viewportScale;
      }
      BitmapFont selected = this.overlayFonts.at(size, effectiveScale, this.storage.englishTestFont);
      if (selected != this.font) {
         this.font = selected;
         this.unscaledCapHeight = Math.max(1.0F, this.font.getCapHeight() / this.font.getData().scaleY);
      }
   }

   private void label(SpriteBatch var1, String var2, float var3, float var4, float var5, Color var6) {
      this.selectFont(26.0F * var5);
      this.font.getData().setScale(26.0F * this.scale / this.unscaledCapHeight * var5);
      this.font.setColor(var6);
      this.font.draw(var1, var2, this.width / 2.0F - var4 * this.scale / 2.0F, this.height / 2.0F + var3 * this.scale, var4 * this.scale, 1, true);
   }

   private String screenTitle() {
      if (this.mode == Overlay.Mode.DEATH_CHECK
         && this.journey != null
         && this.journey.error() == null
         && this.journey.death() != null
         && "CHOICE".equals(this.journey.death().stage)) {
         return "春秋蝉，还是三气归来？";
      } else {
         switch (this.mode) {
            case REVIEW_GUIDE:
               return "急速刷词模式";
            case GUIDE:
               return "功能引导";
            case SCOPE:
               return this.scopePart == null ? "新局词表" : "选择章节";
            case ACT_REVIEW:
               ActReview var1 = this.journey == null ? null : this.journey.run.state().actReview;
               return var1 != null && var1.finished() ? "跨幕试炼 · 结算" : "跨幕试炼 · 第" + (var1 == null ? 0 : var1.act) + "幕";
            case REPORT:
               return "本局学习结算";
            case ROOM_SETTINGS:
               return "房间基础题量";
            case HIDDEN:
            case ROOM_CHOICE:
            case NOTEBOOK:
            case NOTEBOOK_HIDE:
            case NOTEBOOK_WORD:
            case NOTEBOOK_LOCKED:
            default:
               return "尖塔背单词";
            case SETTINGS:
               return "学习设置";
            case DIFFICULTY:
               return "难度设置";
            case TRANSFER:
               return "导入与导出";
            case EXPORT_CHOICE:
               return "导出学习数据";
            case EXPORT_BOOKS:
               return "选择要导出的词表";
            case EXPORTED_BOOKS:
               return "已导出的词表";
            case QUIZ:
               return this.reason;
            case BROWSER:
               return "导入词表";
            case MESSAGE:
               return this.messageTitle;
            case PARTS:
               return "词表管理";
            case ARCHIVE_PART:
               return "加入私人仓库";
            case WAREHOUSE:
               return "私人仓库";
            case WAREHOUSE_BOOK:
               return "仓库词表";
            case WAREHOUSE_DELETE:
               return "删除仓库词表";
            case DRAGON:
               return "小骨龙 · 错词收藏";
            case PART_REMOVE:
               return "移除词表";
            case CHAPTERS:
               return "章节进度";
            case WORDS:
               return "词汇记录";
            case RESET:
               return "重新学习";
            case PICKER:
               return "选择词表";
            case ROOM_ERROR:
               return "保存挑战";
            case EXAM:
               return "四级考试";
            case DEATH_CHECK:
               return "恩？刘晓燕";
            case JOURNEY_ERROR:
               return "保存进度";
            case CHALLENGE:
               return "提分秘籍";
            case LESSON:
               return "你去spa";
            case RULES:
               return "生命奖惩";
            case EXAM_SETTINGS:
               return "四级考试设置";
            case EXPORT:
               return this.wordbookExport != null ? "导出词表" : this.reportExport ? "导出本局报告" : "导出学习记录";
            case RIVER_CHECK:
               return "逆流河 · 战前抽查";
            case REALM:
               return "元境";
            case EXAM_LIBRARY:
               return "考试词库";
            case SCREEN_IMPORTS:
               return "已导入词表";
            case SCREEN_SECTIONS:
               return this.screeningGroup.name;
            case SCREEN_BATCH:
               return "选择刷词数量";
            case SCREEN_NUMBER:
               return "输入自定义词数";
            case SCREEN_METHOD:
               return "选择刷词方式";
            case SCREEN_QUESTION:
               return "刷词筛选";
            case SCREEN_CANCEL:
               return "取消本批刷词？";
            case SCREEN_COMPLETE:
               return "本轮刷词完成";
         }
      }
   }

   private boolean restPrompt() {
      return this.mode == Overlay.Mode.CHALLENGE
         && this.challenge != null
         && this.challenge.error() == null
         && !this.challenge.opening()
         && this.challenge.review() != null
         && "PROMPT".equals(this.challenge.review().stage);
   }

   private boolean wordScreen() {
      if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
         return true;
      } else if (this.mode == Overlay.Mode.ACT_REVIEW) {
         return this.journey != null
            && this.journey.error() == null
            && this.journey.run.state().actReview != null
            && !this.journey.run.state().actReview.finished();
      } else if (this.mode == Overlay.Mode.QUIZ) {
         return this.current != null;
      } else if (this.mode == Overlay.Mode.RIVER_CHECK) {
         return this.riverRealm.error() == null
            && this.riverRealm.review() != null
            && "QUESTIONS".equals(this.riverRealm.review().stage)
            && !this.riverRealm.review().finished();
      } else if (this.mode == Overlay.Mode.EXAM) {
         return this.exams != null && this.exams.error() == null && this.exams.exam() != null && "QUESTIONS".equals(this.exams.exam().stage);
      } else if (this.mode == Overlay.Mode.LESSON) {
         return this.lesson != null && this.lesson.error() == null && this.lesson.session() != null && "QUESTIONS".equals(this.lesson.session().stage);
      } else {
         return this.mode == Overlay.Mode.DEATH_CHECK
            ? this.journey != null && this.journey.error() == null && this.journey.death() != null && "QUESTIONS".equals(this.journey.death().stage)
            : this.mode == Overlay.Mode.CHALLENGE
               && this.challenge != null
               && this.challenge.error() == null
               && this.challenge.review() != null
               && "QUESTIONS".equals(this.challenge.review().stage);
      }
   }

   private float studyFraction() {
      if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
         return (float)this.screeningBatch.answered() / this.screeningBatch.size;
      } else if (this.mode == Overlay.Mode.ACT_REVIEW) {
         ActReview var2 = this.journey.run.state().actReview;
         return (float)var2.index / Math.max(1, var2.questions.size());
      } else if (this.mode == Overlay.Mode.QUIZ) {
         if (this.roomChallenge.active()) {
            return (float)this.roomChallenge.answered() / this.roomChallenge.target();
         } else if (this.session.finished()) {
            return 1.0F;
         } else {
            Chapter var1 = this.session.course.chapters.get(this.session.chapterIndex());
            return (float)this.session.completedCount(this.session.chapterIndex()) / Math.max(1, var1.words.size());
         }
      } else if (this.mode == Overlay.Mode.RIVER_CHECK) {
         return (float)this.riverRealm.review().index / Math.max(1, this.riverRealm.review().questions.size());
      } else if (this.mode == Overlay.Mode.EXAM) {
         return this.exams.exam().index / 20.0F;
      } else if (this.mode == Overlay.Mode.LESSON) {
         return this.lesson.session().index / 20.0F;
      } else if (this.mode == Overlay.Mode.DEATH_CHECK) {
         return (float)this.journey.death().index / Math.max(1, this.journey.death().questions.size());
      } else {
         return this.mode == Overlay.Mode.CHALLENGE ? this.challenge.review().answered / 15.0F : 0.0F;
      }
   }

   private int totalMastered(Course var1) {
      if (this.totalsCourse != var1 || this.totalsProgress != this.progress || this.totalsRevision != this.progress.revision()) {
         this.totalsMastered = 0;

         for (Chapter var2 : var1.chapters) {
            this.totalsMastered = this.totalsMastered + this.progress.masteredCount(var2);
         }

         this.totalsCourse = var1;
         this.totalsProgress = this.progress;
         this.totalsRevision = this.progress.revision();
      }

      return this.totalsMastered;
   }

   private boolean wideSettings() {
      return this.mode == Overlay.Mode.SETTINGS
         || this.mode == Overlay.Mode.DIFFICULTY
         || this.mode == Overlay.Mode.TRANSFER
         || this.mode == Overlay.Mode.EXPORT_CHOICE
         || this.mode == Overlay.Mode.EXAM_SETTINGS
         || this.mode == Overlay.Mode.ROOM_SETTINGS
         || this.mode == Overlay.Mode.RULES
         || this.mode == Overlay.Mode.SCREEN_METHOD;
   }

   private void journalPaper(SpriteBatch var1) {
      this.panel(var1, -820.0F, -432.0F, 1640.0F, 864.0F);
      float var2 = this.width / 2.0F - 815.0F * this.scale;
      float var3 = this.height / 2.0F - 427.0F * this.scale;
      float var4 = this.width / 2.0F - 389.0F * this.scale;
      this.rounded(var1, var2, var3, 426.0F * this.scale, 854.0F * this.scale, 18.0F * this.scale, this.palette.COVER);
      this.rect(var1, var4 - 22.0F * this.scale, var3, 22.0F * this.scale, 854.0F * this.scale, this.palette.COVER);
      this.rect(var1, var4, var3 + 8.0F * this.scale, 5.0F * this.scale, 838.0F * this.scale, this.palette.EDGE);
      this.rect(var1, var4 + 5.0F * this.scale, var3 + 8.0F * this.scale, 7.0F * this.scale, 838.0F * this.scale, this.palette.INSET);

      for (int var5 = 1; var5 < 16; var5++) {
         float var6 = var3 + var5 * 53 * this.scale;
         this.rect(var1, var4 - 12.0F * this.scale, var6, 22.0F * this.scale, 2.0F * this.scale, this.palette.BRASS);
         this.rect(var1, var4 - 10.0F * this.scale, var6 - 2.0F * this.scale, 2.0F * this.scale, 6.0F * this.scale, this.palette.EDGE);
      }

      this.buttonText(
         var1, "学习设置", this.width / 2.0F - 737.0F * this.scale, this.height / 2.0F + 331.0F * this.scale, 300.0F * this.scale, 1.43F, this.palette.ON_COVER, 8
      );
      this.rect(
         var1, this.width / 2.0F - 736.0F * this.scale, this.height / 2.0F + 278.0F * this.scale, 290.0F * this.scale, 2.0F * this.scale, this.palette.LEAF
      );
      var1.setColor(this.palette.LEAF_LIGHT);
      var1.draw(
         this.journalSprig(), this.width / 2.0F - 706.0F * this.scale, this.height / 2.0F - 420.0F * this.scale, 174.0F * this.scale, 136.0F * this.scale
      );
      var1.setColor(Color.WHITE);
      this.buttonText(
         var1,
         this.mode == Overlay.Mode.SETTINGS ? "学习内容" : this.screenTitle(),
         this.width / 2.0F - 299.0F * this.scale,
         this.height / 2.0F + 328.0F * this.scale,
         710.0F * this.scale,
         2.15F,
         this.palette.HEADING,
         8
      );
      this.rect(
         var1, this.width / 2.0F - 299.0F * this.scale, this.height / 2.0F + 267.0F * this.scale, 1048.0F * this.scale, 2.0F * this.scale, this.palette.LINE
      );
   }

   private Texture journalSprig() {
      if (this.sprig != null) {
         return this.sprig;
      } else {
         Pixmap var1 = new Pixmap(110, 86, Format.RGBA8888);
         var1.setColor(0.0F, 0.0F, 0.0F, 0.0F);
         var1.fill();
         var1.setColor(1.0F, 1.0F, 1.0F, 0.6F);
         var1.drawLine(21, 79, 47, 15);
         var1.drawLine(90, 80, 63, 37);

         for (int var2 = 0; var2 < 4; var2++) {
            int var3 = 27 + 5 * var2;
            int var4 = 66 - 13 * var2;
            var1.drawLine(var3, var4, var3 - 11, var4 - 5);
            var1.drawLine(var3 - 11, var4 - 5, var3 - 14, var4 - 14);
            var1.drawLine(var3 - 14, var4 - 14, var3 - 4, var4 - 9);
            var1.drawLine(var3 - 4, var4 - 9, var3, var4);
            var1.drawLine(var3, var4, var3 + 12, var4 - 6);
            var1.drawLine(var3 + 12, var4 - 6, var3 + 16, var4 - 16);
            var1.drawLine(var3 + 16, var4 - 16, var3 + 7, var4 - 11);
            var1.drawLine(var3 + 7, var4 - 11, var3, var4);
         }

         for (int var7 = 0; var7 < 3; var7++) {
            int var8 = 84 - 6 * var7;
            int var9 = 70 - 10 * var7;
            var1.drawLine(var8, var9, var8 - 12, var9 - 4);
            var1.drawLine(var8 - 12, var9 - 4, var8 - 15, var9 - 12);
            var1.drawLine(var8 - 15, var9 - 12, var8 - 4, var9 - 8);
            var1.drawLine(var8 - 4, var9 - 8, var8, var9);
            var1.drawLine(var8, var9, var8 + 7, var9 - 6);
            var1.drawLine(var8 + 7, var9 - 6, var8 + 8, var9 - 13);
            var1.drawLine(var8 + 8, var9 - 13, var8, var9 - 8);
            var1.drawLine(var8, var9 - 8, var8, var9);
         }

         try {
            this.sprig = new Texture(var1);
            this.sprig.setFilter(TextureFilter.Linear, TextureFilter.Linear);
         } finally {
            var1.dispose();
         }

         return this.sprig;
      }
   }

   private void journalStatus(SpriteBatch var1) {
      float var2 = this.width / 2.0F - 299.0F * this.scale;
      if (this.mode == Overlay.Mode.SETTINGS) {
         int var3 = this.totalMastered(this.course());
         String var4 = this.storage.hasAchievement() ? " · 这就是四级吗" : "";
         if (this.storage.hasHomeAchievement()) {
            var4 = var4 + " · 回家吧孩子";
         }

         this.buttonText(
            var1,
            "已掌握 " + var3 + "/" + this.course().totalWords + " 词" + var4,
            var2,
            this.height / 2.0F + 235.0F * this.scale,
            1048.0F * this.scale,
            0.95F,
            this.palette.HEADING,
            8
         );
         this.buttonText(var1, this.courseStatus(), var2, this.height / 2.0F + 194.0F * this.scale, 1048.0F * this.scale, 0.84F, this.palette.MUTED, 8);
         float var5 = (float)var3 / Math.max(1, this.course().totalWords);
         this.rect(var1, var2, this.height / 2.0F + 170.0F * this.scale, 1048.0F * this.scale, 3.0F * this.scale, this.palette.LINE);
         if (var5 > 0.0F) {
            this.rect(var1, var2, this.height / 2.0F + 170.0F * this.scale, 1048.0F * this.scale * var5, 3.0F * this.scale, this.palette.LEAF);
         }
         boolean inRun = VocabularySpire.inRun();
         this.buttonText(var1, "游戏模式", var2 + 12.0F * this.scale,
            this.height / 2.0F + (inRun ? 107.0F : 94.0F) * this.scale,
            230.0F * this.scale, 1.18F, this.palette.TEXT, 8);
         if (inRun) {
            this.buttonText(var1, "原版仅局外切换", var2 + 12.0F * this.scale,
               this.height / 2.0F + 72.0F * this.scale,
               230.0F * this.scale, 0.63F, this.palette.MUTED, 8);
         }
         this.drawEnglishFontPreview(var1);
      }

      String var6 = this.storage.warning.isEmpty() ? this.notice : this.storage.warning;
      if (var6.isEmpty() && this.mode == Overlay.Mode.DIFFICULTY) {
         var6 = this.suspended ? "自动出牌查词与进房挑战已暂停 · 考试按各自规则进行" : "暂停仅作用于本局自动出牌查词与进房挑战";
      }

      if (var6.isEmpty() && this.mode == Overlay.Mode.SETTINGS) {
         var6 = "本局词表在开局确定 · 拖动「单词」可移动入口";
      }

      this.buttonText(
         var1,
         var6,
         var2,
         this.height / 2.0F - (this.mode == Overlay.Mode.SETTINGS ? 418 : 285) * this.scale,
         1048.0F * this.scale,
         0.8F,
         this.storage.warning.isEmpty() ? this.palette.MUTED : this.palette.ROSE,
         8
      );
   }

   private void drawEnglishFontPreview(SpriteBatch batch) {
      float y = this.height / 2.0F - 286.0F * this.scale;
      this.centered(batch, "英文字体预览 · 点击字体卡片切换", this.width / 2.0F - 375.0F * this.scale, y,
         860.0F * this.scale, 0.68F, this.palette.MUTED);
   }

   private void drawEnglishFontPreview(SpriteBatch batch, Overlay.Button button, boolean pressed) {
      float s = this.scale;
      Color edge = button.selected ? this.palette.LEAF : this.palette.EDGE;
      this.rounded(batch, button.x, button.y, button.w, button.h, 10.0F * s, edge);
      this.rounded(batch, button.x + 2.0F * s, button.y + 2.0F * s, button.w - 4.0F * s, button.h - 4.0F * s,
         8.0F * s, pressed ? this.palette.PALE : this.palette.INSET);
      String face = button.fontPreview025;
      this.centered(batch, OverlayFonts.label(face).split(" · ")[0], button.x + 8.0F * s, button.y + button.h - 15.0F * s,
         button.w - 16.0F * s, 0.62F, button.selected ? this.palette.HEADING : this.palette.MUTED);
      this.drawEnglishSample(batch, face, "strategy", button);
   }

   private void drawEnglishSample(SpriteBatch batch, String face, String text, Overlay.Button button) {
      BitmapFont oldFont = this.font;
      float oldCap = this.unscaledCapHeight;
      float effectiveScale = this.scale;
      if (Gdx.graphics != null) {
         float viewportScale = Math.min(Gdx.graphics.getBackBufferWidth() / this.width, Gdx.graphics.getBackBufferHeight() / this.height);
         if (viewportScale > 0.0F) effectiveScale *= viewportScale;
      }
      BitmapFont selected = this.overlayFonts.at(26.0F, effectiveScale, face);
      float selectedOldX = selected.getData().scaleX;
      float selectedOldY = selected.getData().scaleY;
      Color selectedOldColor = new Color(selected.getColor());
      try {
         this.font = selected;
         this.unscaledCapHeight = Math.max(1.0F, selected.getCapHeight() / selected.getData().scaleY);
         selected.getData().setScale(26.0F * this.scale / this.unscaledCapHeight * 0.9F);
         selected.setColor(this.palette.TEXT);
         GlyphLayout sample = new GlyphLayout(selected, text);
         float availableWidth = Math.max(1.0F, button.w - 24.0F * this.scale);
         if (sample.width > availableWidth) {
            float fit = availableWidth / sample.width;
            selected.getData().setScale(selected.getData().scaleX * fit, selected.getData().scaleY * fit);
            sample.setText(selected, text);
         }
          float baseline = button.y + button.h * 0.52F;
         float x = button.x + (button.w - sample.width) / 2.0F;
         selected.draw(batch, sample, x, baseline);
      } finally {
         selected.getData().setScale(selectedOldX, selectedOldY);
         selected.setColor(selectedOldColor);
         this.font = oldFont;
         this.unscaledCapHeight = oldCap;
      }
   }

   private void examSettingsText(SpriteBatch var1) {
      this.fitLabel(var1, "仅用于战后卡牌强化考试 · 每场开始时锁定设置", 293.0F, 1000.0F, 32.0F, 0.82F, this.palette.MUTED);
      this.rounded(
         var1,
         this.width / 2.0F - 500.0F * this.scale,
         this.height / 2.0F + 102.0F * this.scale,
         1000.0F * this.scale,
         150.0F * this.scale,
         14.0F * this.scale,
         this.palette.INSET
      );
      this.centered(
         var1,
         this.storage.examInitialFailurePercent + "%",
         this.width / 2.0F - 480.0F * this.scale,
         this.height / 2.0F + 195.0F * this.scale,
         960.0F * this.scale,
         2.2F,
         this.palette.HEADING
      );
      this.label(var1, "初始失败率 · 范围 0%～100%", 143.0F, 960.0F, 0.8F, this.palette.MUTED);
      int var2 = this.storage.examInitialFailurePercent;
      this.fitLabel(
         var1,
         "答对0题："
            + ExamRules.failurePercent(0, var2)
            + "%  ·  答对15题："
            + ExamRules.failurePercent(15, var2)
            + "%  ·  答对20题："
            + ExamRules.failurePercent(20, var2)
            + "%",
         -179.0F,
         1000.0F,
         28.0F,
         0.82F,
         this.palette.MINT
      );
      this.fitLabel(var1, "前15题每题降低2个百分点，后5题每题降低3个百分点；最低0%。", -221.0F, 1000.0F, 28.0F, 0.7F, this.palette.MUTED);
      this.fitLabel(
         var1,
         this.storage.warning.isEmpty() ? "已自动保存 · 进行中的考试和读档重试仍沿用本场参数" : this.storage.warning,
         -263.0F,
         1000.0F,
         29.0F,
         0.7F,
         this.storage.warning.isEmpty() ? this.palette.MUTED : this.palette.ROSE
      );
   }

   private void drawRulesSummary(SpriteBatch batch) {
      StudyHealthRules rules = this.storage.healthRules;
      float s = this.scale;
      float centerX = this.width / 2.0F;
      float centerY = this.height / 2.0F + RULES_CONTENT_SHIFT * s;
      float contentWidth = this.rulesContentWidth() * s;
      float cardGap = 48.0F * s;
      float cardH = 410.0F * s;
      float cardW = (contentWidth - cardGap) / 2.0F;
      float cardY = centerY - 110.0F * s;
      float left = centerX - contentWidth / 2.0F;
      float right = left + cardW + cardGap;
      this.rounded(batch, left, cardY, cardW, cardH, 15.0F * s, this.palette.EDGE);
      this.rounded(batch, left + 3.0F * s, cardY + 3.0F * s, cardW - 6.0F * s, cardH - 6.0F * s, 13.0F * s, this.palette.PAPER);
      this.rounded(batch, right, cardY, cardW, cardH, 15.0F * s, this.palette.EDGE);
      this.rounded(batch, right + 3.0F * s, cardY + 3.0F * s, cardW - 6.0F * s, cardH - 6.0F * s, 13.0F * s, this.palette.PAPER);
      this.rect(batch, left + 5.0F * s, cardY + cardH - 48.0F * s, cardW - 10.0F * s, 42.0F * s, this.palette.PALE);
      this.rect(batch, right + 5.0F * s, cardY + cardH - 48.0F * s, cardW - 10.0F * s, 42.0F * s, this.palette.PALE);
      this.centered(batch, "答对奖励", left, centerY + 278.0F * s, cardW, 0.88F, this.palette.HEADING);
      this.centered(batch, "答错代价", right, centerY + 278.0F * s, cardW, 0.88F, this.palette.HEADING);
      this.buttonText(batch, "首次通过错误上限", left + 22.0F * s, centerY + 195.0F * s, 310.0F * s, 0.76F, this.palette.TEXT, 8);
      this.buttonText(batch, "每几个达标词奖励一次", left + 22.0F * s, centerY + 115.0F * s, 310.0F * s, 0.76F, this.palette.TEXT, 8);
      this.buttonText(batch, "每次增加最大生命", left + 22.0F * s, centerY + 35.0F * s, 310.0F * s, 0.76F, this.palette.TEXT, 8);
      this.centered(batch, "急速模式答对一次计为达标；奖励只增加最大生命上限，不立即回血。",
          left + 20.0F * s, centerY - 58.0F * s, cardW - 40.0F * s, 0.68F, this.palette.MUTED);
      this.buttonText(batch, "错误统计", right + 18.0F * s, centerY + 195.0F * s, 122.0F * s, 0.76F, this.palette.TEXT, 8);
      this.buttonText(batch, "扣除方式", right + 18.0F * s, centerY + 125.0F * s, 122.0F * s, 0.76F, this.palette.TEXT, 8);
      this.buttonText(batch, rules.everyBlock ? "每满几次错误扣一次" : "从第几次错误开始扣",
          right + 18.0F * s, centerY + 55.0F * s, 320.0F * s, 0.73F, this.palette.TEXT, 8);
      this.buttonText(batch, rules.everyBlock ? "每次扣除最大生命" : "首次扣除 / 每次递增",
          right + 18.0F * s, centerY - 25.0F * s, 320.0F * s, 0.73F, this.palette.TEXT, 8);
      String penaltyNote = rules.everyBlock
         ? "每满 " + rules.penaltyStart + " 次错误，扣 " + rules.penaltyHp + " 点最大生命上限。"
         : "从第 " + rules.penaltyStart + " 次错误起递增，每次增加 " + rules.penaltyHp + " 点。";
      this.centered(batch, penaltyNote, right + 18.0F * s, centerY - 62.0F * s, cardW - 36.0F * s, 0.68F, this.palette.MUTED);

      float previewX = centerX - contentWidth / 2.0F;
      float previewY = centerY - 410.0F * s;
      float previewW = contentWidth;
      float previewH = 270.0F * s;
      this.rounded(batch, previewX, previewY, previewW, previewH, 14.0F * s, this.palette.EDGE);
      this.rounded(batch, previewX + 3.0F * s, previewY + 3.0F * s, previewW - 6.0F * s, previewH - 6.0F * s, 12.0F * s, this.palette.PAPER);
      this.buttonText(batch, "按当前设置预览：同一个词" + (rules.consecutive ? "连续" : "累计") + "答错",
          previewX + 24.0F * s, centerY - 168.0F * s, previewW - 48.0F * s, 0.82F, this.palette.HEADING, 8);
      this.buttonText(batch, "每格显示本次错误实际扣除的最大生命值",
         previewX + 24.0F * s, centerY - 202.0F * s, previewW - 48.0F * s, 0.69F, this.palette.MUTED, 8);
      float cellGap = 14.0F * s;
      float cellWidth = (previewW - 48.0F * s - 7.0F * cellGap) / 8.0F;
      for (int i = 0; i < 8; i++) {
         int loss = rules.nextLoss(i);
         float x = previewX + 24.0F * s + i * (cellWidth + cellGap);
         float y = centerY - 310.0F * s;
         this.rounded(batch, x, y, cellWidth, 78.0F * s, 10.0F * s, loss == 0 ? this.palette.INSET : this.palette.EDGE);
         this.centered(batch, "第 " + (i + 1) + " 次", x + 2.0F * s, y + 57.0F * s, cellWidth - 4.0F * s, 0.67F, this.palette.MUTED);
         this.centered(batch, loss == 0 ? "0" : "−" + loss, x + 2.0F * s, y + 22.0F * s, cellWidth - 4.0F * s, 0.88F,
            loss == 0 ? this.palette.MINT : this.palette.ROSE);
      }
      String status = this.storage.warning.isEmpty()
         ? "更改后自动保存 · 规则只影响新结算 · 仅改变最大生命上限"
         : this.storage.warning;
      this.centered(batch, status, previewX + 20.0F * s, centerY - 392.0F * s, previewW - 40.0F * s, 0.62F,
         this.storage.warning.isEmpty() ? this.palette.MUTED : this.palette.ROSE);
   }

   private void panel(SpriteBatch var1, float var2, float var3, float var4, float var5) {
      var2 = this.width / 2.0F + var2 * this.scale;
      var3 = this.height / 2.0F + var3 * this.scale;
      var4 *= this.scale;
      var5 *= this.scale;
      this.rounded(
         var1, var2 - 3.0F * this.scale, var3 - 23.0F * this.scale, var4 + 6.0F * this.scale, var5 + 7.0F * this.scale, 23.0F * this.scale, this.palette.SHADOW
      );
      this.rounded(var1, var2, var3 - 13.0F * this.scale, var4, var5 + 9.0F * this.scale, 22.0F * this.scale, this.palette.EDGE);
      this.rounded(var1, var2, var3 - 6.0F * this.scale, var4, var5 + 4.0F * this.scale, 22.0F * this.scale, this.palette.INSET);
      this.rounded(var1, var2, var3, var4, var5, 22.0F * this.scale, this.palette.LINE);
      this.rounded(
         var1, var2 + 2.0F * this.scale, var3 + 2.0F * this.scale, var4 - 4.0F * this.scale, var5 - 4.0F * this.scale, 20.0F * this.scale, this.palette.PAPER
      );
   }

   private void progressBar(SpriteBatch var1, float var2, float var3) {
      float var4 = this.width / 2.0F - 500.0F * this.scale;
      float var5 = this.height / 2.0F + var3 * this.scale;
      this.rounded(var1, var4, var5, 1000.0F * this.scale, 4.0F * this.scale, 2.0F * this.scale, this.palette.INSET);
      if (var2 > 0.0F) {
         this.rounded(var1, var4, var5, 1000.0F * this.scale * Math.min(1.0F, var2), 4.0F * this.scale, 2.0F * this.scale, this.palette.HEADING);
      }
   }

   private boolean answerShown() {
      return this.mode == Overlay.Mode.CHALLENGE ? this.challengeRevealed : this.revealed;
   }

   private String answerText() {
      return this.mode == Overlay.Mode.CHALLENGE ? this.challengeMeaning : this.meaningDisplay;
   }

   private int answerPage() {
      return this.mode == Overlay.Mode.CHALLENGE ? this.challengeMeaningPage : this.meaningPage;
   }

   private void answerPage(int var1) {
      int var2 = Math.max(0, Math.min(var1, this.questionPages().size() - 1));
      if (this.mode == Overlay.Mode.CHALLENGE) {
         this.challengeMeaningPage = var2;
      } else {
         this.meaningPage = var2;
      }
   }

   private List<String> questionPages() {
      BitmapFont var1 = this.font;
      float var2 = this.unscaledCapHeight;
      this.selectFont(36.0F);

      List var9;
      try {
         BitmapFont var3 = this.font;
         String var4 = this.answerText();
         if (!var4.equals(this.answerPagesText) || this.answerPagesFont != var3 || this.answerPagesScale != this.scale) {
            float var5 = this.font.getData().scaleX;
            float var6 = this.font.getData().scaleY;

            try {
               this.font.getData().setScale(36.0F * this.scale / this.unscaledCapHeight);
               this.answerPages = QuestionText.pages(this.font, var4, 1088.0F * this.scale, 98.0F * this.scale);
            } finally {
               this.font.getData().setScale(var5, var6);
            }

            this.answerPagesText = var4;
            this.answerPagesFont = var3;
            this.answerPagesScale = this.scale;
         }

         var9 = this.answerPages;
      } finally {
         this.font = var1;
         this.unscaledCapHeight = var2;
      }

      return var9;
   }

   private String questionEnglish() {
      if (this.mode == Overlay.Mode.SCREEN_QUESTION) {
         return this.screeningBatch.current().english;
      } else if (this.mode == Overlay.Mode.QUIZ) {
         return this.current == null ? "" : this.current.english;
      } else if (this.mode == Overlay.Mode.ACT_REVIEW) {
         return this.journey.run.state().actReview.current().english;
      } else if (this.mode == Overlay.Mode.RIVER_CHECK) {
         return this.riverRealm.review().current().english;
      } else if (this.mode == Overlay.Mode.EXAM) {
         return this.exams.exam().current().english;
      } else if (this.mode == Overlay.Mode.LESSON) {
         return this.lesson.session().current().english;
      } else if (this.mode == Overlay.Mode.DEATH_CHECK) {
         return this.journey.death().current().english;
      } else {
         return this.mode == Overlay.Mode.CHALLENGE ? this.challenge.review().current.english : "";
      }
   }

   private void questionButtons(Runnable var1, Runnable var2) {
      this.pronunciation.context(this.questionEnglish());
      Overlay.Button var3 = this.button(this.pronunciation.label(), 370.0F, 350.0F, 230.0F, 80.0F, this.pronunciation::request);
      var3.speakerButton = true;
      var3.enabled = !this.pronunciation.busy();
      this.answerPage(this.answerPage());
      if (!this.answerShown()) {
         Overlay.Button var5 = this.button("揭晓中文", -300.0F, -286.0F, 600.0F, 104.0F, () -> {
            if (this.mode == Overlay.Mode.CHALLENGE) {
               this.challengeRevealed = true;
            } else {
               this.revealed = true;
            }
         });
         var5.questionAction = true;
      } else {
         this.button("没有记住", -580.0F, -286.0F, 560.0F, 104.0F, var1).questionAction = true;
         this.button("记住了", 20.0F, -286.0F, 560.0F, 104.0F, var2).questionAction = true;
         if (this.questionPages().size() > 1) {
            Overlay.Button var7 = this.button("上一段", -566.0F, -157.0F, 200.0F, 46.0F, () -> this.answerPage(this.answerPage() - 1));
            var7.enabled = this.answerPage() > 0;
            var7.questionNav = true;
            Overlay.Button var6 = this.button("下一段", 366.0F, -157.0F, 200.0F, 46.0F, () -> this.answerPage(this.answerPage() + 1));
            var6.enabled = this.answerPage() + 1 < this.questionPages().size();
            var6.questionNav = true;
         }
      }
   }

   private void english(SpriteBatch var1, String var2) {
      this.selectEnglishFont(62.0F);
      float var3 = 2.3846154F;
      float var4 = 26.0F * this.scale / this.unscaledCapHeight;
      GlyphLayout var5 = new GlyphLayout();
      this.font.setColor(this.palette.TEXT);

      for (int var6 = 0; var6 < 32; var6++) {
         this.font.getData().setScale(var4 * var3);
         var5.setText(this.font, var2, this.palette.TEXT, 1120.0F * this.scale, 1, true);
         if (var5.width <= 1120.0F * this.scale + 0.1F && var5.height <= 132.0F * this.scale + 0.1F) {
            break;
         }

         var3 *= 0.92F;
      }

      this.font.draw(var1, var5, this.width / 2.0F - 560.0F * this.scale, this.height / 2.0F + 174.0F * this.scale + var5.height / 2.0F);
   }

   private void definition(SpriteBatch var1) {
      this.rounded(
         var1,
         this.width / 2.0F - 582.0F * this.scale,
         this.height / 2.0F - 159.0F * this.scale,
         1164.0F * this.scale,
         207.0F * this.scale,
         12.0F * this.scale,
         this.palette.INSET
      );
      this.fitLabel(var1, this.answerShown() ? "中 文 释 义" : "回 想 词 义", 32.0F, 800.0F, 22.0F, 0.68F, this.answerShown() ? this.palette.MINT : this.palette.MUTED);
      if (this.answerShown()) {
         List var2 = this.questionPages();
         this.selectFont(36.0F);
         this.font.getData().setScale(36.0F * this.scale / this.unscaledCapHeight);
         this.font.setColor(this.palette.MINT);
         GlyphLayout var3 = new GlyphLayout(
            this.font, (CharSequence)var2.get(Math.min(this.answerPage(), var2.size() - 1)), this.palette.MINT, 1088.0F * this.scale, 1, true
         );
         this.font.draw(var1, var3, this.width / 2.0F - 1088.0F * this.scale / 2.0F, this.height / 2.0F - 53.0F * this.scale + var3.height / 2.0F);
         this.centered(
            var1,
            var2.size() > 1 ? "释义 " + (this.answerPage() + 1) + " / " + var2.size() : "核对词义后，选择下方按钮",
            this.width / 2.0F - 340.0F * this.scale,
            this.height / 2.0F - 134.0F * this.scale,
            680.0F * this.scale,
            0.72F,
            this.palette.MUTED
         );
      } else {
         this.centered(
            var1,
            "先在心中回想，再揭晓中文答案",
            this.width / 2.0F - 540.0F * this.scale,
            this.height / 2.0F - 53.0F * this.scale,
            1080.0F * this.scale,
            0.96F,
            this.palette.MUTED
         );
      }
   }

   private void fitLabel(SpriteBatch var1, String var2, float var3, float var4, float var5, float var6, Color var7) {
      this.selectFont(26.0F * var6);
      float var8 = 26.0F * this.scale / this.unscaledCapHeight;
      this.font.setColor(var7);
      GlyphLayout var9 = new GlyphLayout();

      for (int var10 = 0; var10 < 32; var10++) {
         this.font.getData().setScale(var8 * var6);
         var9.setText(this.font, var2, var7, var4 * this.scale, 1, true);
         if (var9.width <= var4 * this.scale + 0.1F && var9.height <= var5 * this.scale + 0.1F) {
            break;
         }

         var6 *= 0.92F;
      }

      this.font.draw(var1, var9, this.width / 2.0F - var4 * this.scale / 2.0F, this.height / 2.0F + var3 * this.scale);
   }

   private void drawUpdateNotice(SpriteBatch batch) {
      float size = 34.0F;
      float textWidth = 1520.0F * this.scale;
      float textHeight = 625.0F * this.scale;
      this.selectFont(size);
      this.font.setColor(this.palette.TEXT);
      GlyphLayout layout = new GlyphLayout();
      while (true) {
         this.font.getData().setScale(size * this.scale / this.unscaledCapHeight);
         layout.setText(this.font, this.message, this.palette.TEXT, textWidth, 8, true);
         if (layout.width <= textWidth + 0.1F && layout.height <= textHeight + 0.1F) break;
         size -= 1.0F;
      }
      this.font.draw(batch, layout, (this.width - textWidth) / 2.0F, this.height / 2.0F + 300.0F * this.scale);
   }

   private void drawSidebarTab(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      if (var2.selected || var3) {
         this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 12.0F * this.scale, this.palette.LEAF);
      }

      if (var2.selected) {
         this.rounded(var1, var2.x, var2.y + 12.0F * this.scale, 6.0F * this.scale, var2.h - 24.0F * this.scale, 3.0F * this.scale, this.palette.BRASS);
      }

      Color var4 = !var2.selected && !var3 ? this.palette.LEAF_LIGHT : this.palette.ON_COVER;
      float var5 = var2.y + var2.h / 2.0F;
      this.rect(
         var1,
         var2.x + 27.0F * this.scale,
         var5 - 2.0F * this.scale,
         15.0F * this.scale,
         3.0F * this.scale,
         var2.selected ? this.palette.BRASS : this.palette.LEAF_LIGHT
      );
      this.buttonText(var1, var2.label, var2.x + 59.0F * this.scale, var5, 240.0F * this.scale, 1.08F, var4, 8);
   }

   private void drawHud(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      this.rounded(var1, var2.x, var2.y - 4.0F * this.scale, var2.w, var2.h, 14.0F * this.scale, this.palette.SHADOW);
      this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 14.0F * this.scale, this.palette.BRASS);
      this.rounded(
         var1,
         var2.x + 2.0F * this.scale,
         var2.y + 2.0F * this.scale,
         var2.w - 4.0F * this.scale,
         var2.h - 4.0F * this.scale,
         12.0F * this.scale,
         var3 ? this.palette.LEAF : this.palette.COVER
      );

      for (int var4 = 0; var4 < 3; var4++) {
         this.rect(var1, var2.x + 14.0F * this.scale, var2.y + (23 + var4 * 8) * this.scale, 12.0F * this.scale, 2.0F * this.scale, this.palette.BRASS);
      }

      this.centered(var1, var2.label, var2.x + 32.0F * this.scale, var2.y + var2.h / 2.0F, var2.w - 44.0F * this.scale, 1.04F, this.palette.ON_COVER);
   }

   private void themedButton(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      String var4 = var2.label;
      if (var2.speakerButton) {
         this.speakerButton(var1, var2, var3);
      } else {
         boolean var5 = var4.equals("记住了") || var4.equals("三气归来...我还不能死我要再战");
         boolean var6 = var4.equals("没有记住") || var4.equals("若是刚炼成的春秋蝉有效，来生还是要做邪魔！") || var4.startsWith("确认移除") || var4.startsWith("确认重新");
         if (this.palette == NIGHT) {
            if (var4.equals("记住了")) {
               var5 = false;
               var6 = true;
            } else if (var4.equals("没有记住")) {
               var5 = true;
               var6 = false;
            }
         }

         boolean var7 = var4.startsWith("本局暂停查词：") || var4.startsWith("出牌查词：") || var4.startsWith("进房挑战：");
         boolean var8 = this.mode == Overlay.Mode.EXAM && (var4.startsWith("攻击 ") || var4.startsWith("格挡 "));
         boolean var9 = var2.primary || var4.equals("揭晓中文") || var4.equals("继续") || var4.startsWith("重试") || var4.startsWith("开始") || var4.startsWith("确认结果");
         boolean var10 = var9 || var5 || var2.selected;
         boolean var11 = var2.settingRow && !var7;
         boolean var12 = var11 && this.journalSettings();
         Color var13 = var3 ? this.palette.EDGE : (var2.selected ? this.palette.BRASS : (var6 ? this.palette.BRASS : (var10 ? this.palette.COVER : this.palette.LINE)));
         Color var14 = var10
            ? (var3 ? this.palette.LEAF : this.palette.COVER)
            : (var6 ? (var3 ? this.palette.INSET : this.palette.BLUSH) : (!var7 && !var3 ? this.palette.PALE : this.palette.INSET));
         Color var15 = var10 ? this.palette.ON_COVER : (var6 ? this.palette.ROSE : this.palette.TEXT);
         if (!var2.enabled && !var2.value) {
            var13 = this.palette.LINE;
            var14 = this.palette.PAPER;
            var15 = var4.equals("-") ? this.palette.TEXT : this.palette.MUTED;
         }

         if (!var2.value && !var12) {
            this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 10.0F * this.scale, var13);
            this.rounded(
               var1, var2.x + 1.5F * this.scale, var2.y + 1.5F * this.scale, var2.w - 3.0F * this.scale, var2.h - 3.0F * this.scale, 8.5F * this.scale, var14
            );
         } else {
            if (!var12 || var3) {
               this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 10.0F * this.scale, this.palette.INSET);
            }

            if (var12) {
               this.rect(var1, var2.x, var2.y, var2.w, 2.0F * this.scale, this.palette.LINE);
            }
         }

         if (var4.contains(" · 当前")) {
            this.rect(var1, var2.x + 3.0F * this.scale, var2.y + 12.0F * this.scale, 4.0F * this.scale, var2.h - 24.0F * this.scale, this.palette.BRASS);
         }

         if (var7) {
            this.buttonText(
               var1,
               var4.substring(0, var4.indexOf(65306)),
               var2.x + 34.0F * this.scale,
               var2.y + var2.h / 2.0F,
               var2.w - 239.0F * this.scale,
               this.journalSettings() ? 1.28F : 1.08F,
               this.palette.TEXT,
               8
            );
            float var16 = var2.x + var2.w - 110.0F * this.scale;
            float var17 = var2.y + var2.h / 2.0F - 17.0F * this.scale;
            boolean var18 = var4.endsWith("开启");
            this.centered(var1, var18 ? "开启" : "关闭", var16 - 92.0F * this.scale, var2.y + var2.h / 2.0F, 78.0F * this.scale, 0.82F, this.palette.MUTED);
            this.rounded(var1, var16, var17, 76.0F * this.scale, 34.0F * this.scale, 17.0F * this.scale, var18 ? this.palette.LEAF : this.palette.SWITCH_OFF);
            this.rounded(
               var1,
               var16 + (var18 ? 45 : 5) * this.scale,
               var17 + 4.0F * this.scale,
               26.0F * this.scale,
               26.0F * this.scale,
               13.0F * this.scale,
               this.palette.ON_COVER
            );
         } else {
            if (var11) {
               this.buttonText(var1, var4, var2.x + 34.0F * this.scale, var2.y + var2.h / 2.0F, var2.w - 112.0F * this.scale, var12 ? 1.24F : 1.08F, var15, 8);
            } else {
               this.centered(
                  var1,
                  var4,
                  var2.x + 14.0F * this.scale,
                  var2.y + var2.h / 2.0F,
                  var2.w - 28.0F * this.scale,
                  var2.questionAction ? 1.18F : (var2.questionNav ? 0.82F : (var8 ? 1.35F : 0.88F)),
                  var15
               );
            }

            if (var11) {
               this.centered(var1, "›", var2.x + var2.w - 42.0F * this.scale, var2.y + var2.h / 2.0F, 24.0F * this.scale, 1.1F, this.palette.ROSE);
            }
         }
      }
   }

   private void questionTitle(SpriteBatch var1, float var2) {
      this.centered(
         var1,
         this.screenTitle(),
         this.width / 2.0F - 640.0F * this.scale,
         this.height / 2.0F + (var2 - 14.0F) * this.scale,
         1280.0F * this.scale,
         1.16F,
         this.palette.HEADING
      );
   }

   private void speakerButton(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 15.0F * this.scale, this.palette.LINE);
      this.rounded(
         var1,
         var2.x + 2.0F * this.scale,
         var2.y + 2.0F * this.scale,
         var2.w - 4.0F * this.scale,
         var2.h - 4.0F * this.scale,
         13.0F * this.scale,
         var3 ? this.palette.INSET : this.palette.PALE
      );
      Texture var4 = this.speakerTexture();
      if (var4 != null) {
         var1.setColor(var2.enabled ? this.palette.HEADING : this.palette.MUTED);
         var1.draw(var4, var2.x + 16.0F * this.scale, var2.y + 23.0F * this.scale, 34.0F * this.scale, 34.0F * this.scale);
         var1.setColor(Color.WHITE);
      }

      this.centered(
         var1,
         var2.label,
         var2.x + 62.0F * this.scale,
         var2.y + var2.h / 2.0F,
         var2.w - 74.0F * this.scale,
         0.92F,
         var2.enabled ? this.palette.TEXT : this.palette.MUTED
      );
   }

   private EnemyPressure.Snapshot actPressure(ActReview var1) {
      return var1.resultPressure != null
         ? var1.resultPressure
         : new EnemyPressure.Snapshot(this.course(), this.journey.run.state().pressure, var1.act, 0, false, EnemyPressure.scoreGuideEquipped());
   }

   private void actResultText(SpriteBatch var1, ActReview var2) {
      EnemyPressure.Snapshot var3 = this.actPressure(var2);
      this.centered(
         var1, "未通过单词", this.width / 2.0F - 500.0F * this.scale, this.height / 2.0F + 260.0F * this.scale, 1000.0F * this.scale, 0.9F, this.palette.MUTED
      );
      this.centered(
         var1,
         var2.failed() + " / " + var2.questions.size(),
         this.width / 2.0F - 500.0F * this.scale,
         this.height / 2.0F + 199.0F * this.scale,
         1000.0F * this.scale,
         1.9F,
         var2.failed() == 0 ? this.palette.MINT : this.palette.ROSE
      );
      this.centered(
         var1,
         var2.failed() == 0 ? "全部通过 · 单词本中的本次未通过词已清空" : "未通过词已记入单词本 · 最多显示 16 个",
         this.width / 2.0F - 570.0F * this.scale,
         this.height / 2.0F + 137.0F * this.scale,
         1140.0F * this.scale,
         0.8F,
         this.palette.TEXT
      );
      this.centered(
         var1, "本幕敌方增益", this.width / 2.0F - 540.0F * this.scale, this.height / 2.0F + 59.0F * this.scale, 1080.0F * this.scale, 0.88F, this.palette.HEADING
      );
      int[] var4 = new int[]{var3.plated, var3.metallicize, var3.regeneration, var3.strength};
      String[] var5 = new String[]{"多层护甲", "金属化", "再生", "力量"};
      float var6 = this.width / 2.0F - 528.0F * this.scale;
      float var7 = 250.0F * this.scale;
      float var8 = 18.0F * this.scale;
      float var9 = this.height / 2.0F - 87.0F * this.scale;

      for (int var10 = 0; var10 < var4.length; var10++) {
         float var11 = var6 + var10 * (var7 + var8);
         this.rounded(var1, var11, var9, var7, 116.0F * this.scale, 14.0F * this.scale, this.palette.LINE);
         this.rounded(
            var1, var11 + 2.0F * this.scale, var9 + 2.0F * this.scale, var7 - 4.0F * this.scale, 112.0F * this.scale, 12.0F * this.scale, this.palette.INSET
         );
         this.centered(var1, var5[var10], var11, var9 + 82.0F * this.scale, var7, 0.72F, this.palette.MUTED);
         this.centered(var1, Integer.toString(var4[var10]), var11, var9 + 35.0F * this.scale, var7, 1.48F, this.palette.HEADING);
      }

      this.centered(
         var1,
         "第 " + var2.act + " 幕  ·  试炼正确 " + var2.correct + " / " + var2.questions.size() + "  ·  本房挑战仍可削减护甲、金属化与再生",
         this.width / 2.0F - 585.0F * this.scale,
         this.height / 2.0F - 145.0F * this.scale,
         1170.0F * this.scale,
         0.68F,
         this.palette.MUTED
      );
   }

   private Texture speakerTexture() {
      if (this.speakerIcon != null) {
         return this.speakerIcon;
      } else {
         Pixmap var1 = new Pixmap(32, 32, Format.RGBA8888);
         var1.setColor(1.0F, 1.0F, 1.0F, 0.0F);
         var1.fill();
         var1.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         var1.fillRectangle(3, 12, 7, 8);
         var1.fillTriangle(9, 12, 19, 5, 19, 27);
         var1.fillTriangle(9, 12, 9, 20, 19, 27);
         var1.drawLine(22, 11, 25, 13);
         var1.drawLine(25, 13, 27, 16);
         var1.drawLine(27, 16, 25, 19);
         var1.drawLine(25, 19, 22, 21);
         var1.drawLine(23, 5, 27, 8);
         var1.drawLine(27, 8, 30, 12);
         var1.drawLine(30, 12, 31, 16);
         var1.drawLine(31, 16, 30, 20);
         var1.drawLine(30, 20, 27, 24);
         var1.drawLine(27, 24, 23, 27);

         try {
            this.speakerIcon = new Texture(var1);
            this.speakerIcon.setFilter(TextureFilter.Linear, TextureFilter.Linear);
         } finally {
            var1.dispose();
         }

         return this.speakerIcon;
      }
   }

   private void roomChoicePanel(SpriteBatch var1) {
      this.panel(var1, -550.0F, -282.0F, 1100.0F, 507.0F);
      this.label(var1, "单词挑战", 155.0F, 800.0F, 1.25F, this.palette.HEADING);
      this.rect(
         var1, this.width / 2.0F - 36.0F * this.scale, this.height / 2.0F + 112.0F * this.scale, 72.0F * this.scale, 2.0F * this.scale, this.palette.EDGE
      );
   }

   private void centered(SpriteBatch var1, String var2, float var3, float var4, float var5, float var6, Color var7) {
      this.buttonText(var1, var2, var3, var4, var5, var6, var7, 1);
   }

   private void buttonText(SpriteBatch var1, String var2, float var3, float var4, float var5, float var6, Color var7, int var8) {
      this.selectFont(26.0F * var6);
      this.font.getData().setScale(26.0F * this.scale / this.unscaledCapHeight * var6);
      this.font.setColor(var7);
      GlyphLayout var9 = new GlyphLayout(this.font, var2);
      if (var9.width > var5) {
         this.font.getData().setScale(this.font.getData().scaleX * var5 / var9.width);
         var9.setText(this.font, var2);
      }

      this.font.draw(var1, var2, var3, var4 + var9.height / 2.0F, var5, var8, false);
   }

   private void rounded(SpriteBatch var1, float var2, float var3, float var4, float var5, float var6, Color var7) {
      if (!(var4 <= 0.0F) && !(var5 <= 0.0F)) {
         var6 = Math.min(var6, Math.min(var4, var5) / 2.0F);
         if (this.circle == null) {
            Pixmap var8 = new Pixmap(64, 64, Format.RGBA8888);
            var8.setColor(1.0F, 1.0F, 1.0F, 0.0F);
            var8.fill();
            var8.setColor(Color.WHITE);
            var8.fillCircle(32, 32, 31);

            try {
               this.circle = new Texture(var8);
               this.circle.setFilter(TextureFilter.Linear, TextureFilter.Linear);
            } finally {
               var8.dispose();
            }
         }

         this.rect(var1, var2 + var6, var3, var4 - 2.0F * var6, var5, var7);
         this.rect(var1, var2, var3 + var6, var4, var5 - 2.0F * var6, var7);
         var1.setColor(var7);
         var1.draw(this.circle, var2, var3, 2.0F * var6, 2.0F * var6);
         var1.draw(this.circle, var2 + var4 - 2.0F * var6, var3, 2.0F * var6, 2.0F * var6);
         var1.draw(this.circle, var2, var3 + var5 - 2.0F * var6, 2.0F * var6, 2.0F * var6);
         var1.draw(this.circle, var2 + var4 - 2.0F * var6, var3 + var5 - 2.0F * var6, 2.0F * var6, 2.0F * var6);
         var1.setColor(Color.WHITE);
      }
   }

   private void rect(SpriteBatch var1, float var2, float var3, float var4, float var5, Color var6) {
      var1.setColor(var6);
      var1.draw(this.pixel, var2, var3, var4, var5);
      var1.setColor(Color.WHITE);
   }

   static int textPages(String var0, int var1) {
      return Math.max(1, (var0.codePointCount(0, var0.length()) + var1 - 1) / var1);
   }

   static String textPage(String var0, int var1, int var2) {
      int var3 = var0.codePointCount(0, var0.length());
      int var4 = Math.min(var3, Math.max(0, var1) * var2);
      return var0.substring(var0.offsetByCodePoints(0, var4), var0.offsetByCodePoints(0, Math.min(var3, var4 + var2)));
   }

   private void enterDeath024() {
      if (this.journey != null) {
         this.journey.chooseDeath024(true);
      }
   }

   private void declineDeath024() {
      if (this.journey != null) {
         this.journey.chooseDeath024(false);
      }
   }

   private void missDeath024() {
      if (this.journey != null) {
         this.journey.answerDeath(false);
      }
   }

   private void rememberDeath024() {
      if (this.journey != null) {
         this.journey.answerDeath(true);
      }
   }

   private void reviveDeath024() {
      if (this.journey != null) {
         this.journey.finishDeath(true);
      }
   }

   private Overlay.Button deathChoiceButton024(String var1, String var2, float var3, float var4, float var5, float var6, Runnable var7) {
      Overlay.Button var8 = this.button(var1, var3, var4, var5, var6, var7);
      var8.subtitle024 = var2;
      return var8;
   }

   private void retryDeath024() {
      this.journey.retry();
   }

   private void drawDeathChoice024(SpriteBatch var1) {
      this.rounded(
         var1,
         this.width / 2.0F - 540.0F * this.scale,
         this.height / 2.0F - 345.0F * this.scale,
         1080.0F * this.scale,
         658.125F * this.scale,
         12.0F * this.scale,
         this.palette.COVER
      );
      SceneArt024.draw(
         var1, "revival-choice", this.width / 2.0F - 540.0F * this.scale, this.height / 2.0F - 345.0F * this.scale, 1080.0F * this.scale, 658.125F * this.scale
      );
      this.buttonText(
         var1,
         "先做选择，再决定是否参加复活考",
         this.width / 2.0F - 498.0F * this.scale,
         this.height / 2.0F + 260.0F * this.scale,
         510.0F * this.scale,
         0.82F,
         this.palette.ON_COVER,
         8
      );
      this.buttonText(
         var1,
         "本局复活机会仅一次",
         this.width / 2.0F - 498.0F * this.scale,
         this.height / 2.0F - 248.0F * this.scale,
         510.0F * this.scale,
         0.72F,
         this.palette.ON_COVER,
         8
      );
   }

   private void drawChoiceButton024(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 12.0F * this.scale, this.palette.BRASS);
      this.rounded(
         var1,
         var2.x + 2.0F * this.scale,
         var2.y + 2.0F * this.scale,
         var2.w - 4.0F * this.scale,
         var2.h - 4.0F * this.scale,
         10.0F * this.scale,
         var3 ? this.palette.LEAF : this.palette.COVER
      );
      String[] var4 = var2.label.split("\n");

      for (int var5 = 0; var5 < var4.length; var5++) {
         this.buttonText(
            var1,
            var4[var5],
            var2.x + 24.0F * this.scale,
            var2.y + var2.h - (34.0F + var5 * 32.0F) * this.scale,
            var2.w - 48.0F * this.scale,
            var5 == 0 ? 0.92F : 0.76F,
            this.palette.ON_COVER,
            8
         );
      }

      this.buttonText(
         var1, var2.subtitle024, var2.x + 24.0F * this.scale, var2.y + 25.0F * this.scale, var2.w - 48.0F * this.scale, 0.68F, this.palette.ON_COVER, 8
      );
   }

   private void layoutGuide025() {
      this.buttons.clear();

      for (int var1 = 0; var1 < GuideContent025.TITLES.length; var1++) {
         boolean special = var1 == GuideContent025.TITLES.length - 1;
         float var2 = special ? -820.0F : (GuideContent025.X[var1] == 0 ? -820.0F : -540.0F);
         Overlay.Button var3 = this.button(
            GuideContent025.TITLES[var1],
            var2,
            special ? -420.0F : GuideContent025.Y[var1],
            special ? 545.0F : 265.0F,
            special ? 62.0F : 52.0F,
            Patch022.action(this, "selectGuide025", new Class[]{int.class}, new Object[]{var1})
         );
         var3.guideTile025 = true;
         var3.guideActive025 = var1 == this.guidePage;
         var3.guideSpecial025 = special;
      }

      String var4 = this.guideReturn == Overlay.Mode.DIFFICULTY ? "返回难度设置" : (this.guideReturn == Overlay.Mode.TRANSFER ? "返回导入与导出" : "返回学习设置");
      this.button(var4, -250.0F, -490.0F, 500.0F, 64.0F, Patch022.action(this, "finishGuide"));
      if (this.guidePage == GuideContent025.TITLES.length - 1 && this.parchmentVisible) {
         this.button("缩小为独立悬浮按钮", 280.0F, -435.0F, 270.0F, 54.0F, this::minimizePlayGuide);
         this.button("关闭教学按钮", 560.0F, -435.0F, 215.0F, 54.0F, this::closePlayGuide);
      }
   }

   private void selectGuide025(int var1) {
      if (var1 >= 0 && var1 < GuideContent025.TITLES.length) {
         this.guidePage = var1;
         if (var1 == GuideContent025.TITLES.length - 1) {
            this.parchmentVisible = true;
            this.parchmentScroll = 0.0F;
            this.storage.playGuideFloatVisible = true;
            this.storage.save();
         } else {
            this.parchmentVisible = false;
         }
      }
   }

   private void drawGuide025(SpriteBatch var1) {
      float var2 = this.scale;
      this.rounded(var1, this.width / 2.0F - 850.0F * var2, this.height / 2.0F - 480.0F * var2, 600.0F * var2, 870.0F * var2, 18.0F * var2, this.palette.COVER);
      this.rounded(var1, this.width / 2.0F - 210.0F * var2, this.height / 2.0F - 385.0F * var2, 1030.0F * var2, 720.0F * var2, 18.0F * var2, this.palette.PALE);
      this.buttonText(var1, "功能引导", this.width / 2.0F - 650.0F * var2, this.height / 2.0F + 430.0F * var2, 1300.0F * var2, 1.34F, this.palette.HEADING, 1);
      this.centered(var1, "点击左侧关键词，直接查看对应玩法", this.width / 2.0F - 600.0F * var2, this.height / 2.0F + 390.0F * var2, 1200.0F * var2, 0.78F, this.palette.MUTED);

      for (int var3 = 0; var3 < GuideContent025.GROUPS.length; var3++) {
         this.buttonText(
            var1,
            GuideContent025.GROUPS[var3],
            this.width / 2.0F - 820.0F * var2,
            this.height / 2.0F + GuideContent025.GROUP_Y[var3] * var2,
            575.0F * var2,
            0.9F,
            this.palette.BRASS,
            8
         );
      }

      int var4 = Math.max(0, Math.min(GuideContent025.TITLES.length - 1, this.guidePage));
      if (var4 == GuideContent025.TITLES.length - 1) {
         if (this.parchmentVisible) this.drawParchment025(var1, var2);
         else this.drawClosedParchment025(var1, var2);
         return;
      }
      this.buttonText(
         var1,
         GuideContent025.TITLES[var4],
         this.width / 2.0F - 165.0F * var2,
         this.height / 2.0F + 230.0F * var2,
         930.0F * var2,
         1.2F,
         this.palette.HEADING,
         8
      );
      this.rect(var1, this.width / 2.0F - 165.0F * var2, this.height / 2.0F + 198.0F * var2, 930.0F * var2, 2.0F * var2, this.palette.LINE);
      String[] var5 = GuideContent025.BODIES[var4].split("\\n");
      float var6 = 158.0F;

      for (int var7 = 0; var7 < var5.length; var7++) {
         this.buttonText(var1, var5[var7], this.width / 2.0F - 165.0F * var2, this.height / 2.0F + var6 * var2, 930.0F * var2, 0.92F, this.palette.TEXT, 8);
         var6 -= 48.0F;
      }

      for (String[][] table : new String[][][] {GuideContent025.table(var4), GuideContent025.summaryComparison(var4)}) {
         if (table == null) continue;
         float left = this.width / 2.0F - 165.0F * var2;
         float cell = 930.0F * var2 / table[0].length;
         for (int row = 0; row < table.length; row++) {
            float y = this.height / 2.0F + var6 * var2;
            this.rect(var1, left, y - 35 * var2, 930 * var2, 42 * var2, row == 0 ? this.palette.INSET : this.palette.PAPER);
            for (int column = 0; column < table[row].length; column++) {
               this.buttonText(var1, table[row][column], left + column * cell + 8 * var2, y, cell - 16 * var2, .82F, this.palette.TEXT, 8);
            }
            var6 -= 44;
         }
      }

      this.buttonText(
         var1, GuideContent025.TIPS[var4], this.width / 2.0F - 165.0F * var2, this.height / 2.0F - 310.0F * var2, 930.0F * var2, 0.78F, this.palette.MUTED, 8
      );
   }

   private void drawGuideTile025(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      boolean var4 = var2.guideActive025;
      Color var5 = var2.guideSpecial025 ? this.palette.BRASS : (!var4 && !var3 ? this.palette.LINE : this.palette.BRASS);
      Color var6 = var2.guideSpecial025 ? (var4 ? this.palette.LEAF : this.palette.INSET) : (var4 ? this.palette.COVER : (var3 ? this.palette.INSET : this.palette.PALE));
      if (var4) {
         float padding = 4.0F * this.scale;
         this.rounded(var1, var2.x - padding, var2.y - 6.0F * this.scale,
            var2.w + 2.0F * padding, var2.h + 2.0F * padding, 13.0F * this.scale, this.palette.SHADOW);
      }
      this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 10.0F * this.scale, var5);
      this.rounded(
         var1, var2.x + 2.0F * this.scale, var2.y + 2.0F * this.scale, var2.w - 4.0F * this.scale, var2.h - 4.0F * this.scale, 8.0F * this.scale, var6
      );
      if (var4) {
         this.rounded(
            var1,
            var2.x + 7.0F * this.scale,
            var2.y + 10.0F * this.scale,
            4.0F * this.scale,
            var2.h - 20.0F * this.scale,
            2.0F * this.scale,
            this.palette.BRASS
         );
      }

      this.centered(
         var1,
         var2.label,
         var2.x + 14.0F * this.scale,
         var2.y + var2.h / 2.0F,
         var2.w - 28.0F * this.scale,
         0.88F,
         var2.guideSpecial025 ? (var4 ? this.palette.ON_COVER : this.palette.HEADING) : (var4 ? this.palette.ON_COVER : this.palette.TEXT)
      );
   }

   private void drawParchment025(SpriteBatch batch, float scale) {
      float left = this.width / 2.0F - 180.0F * scale;
      float textWidth = 950.0F * scale;
      this.centered(batch, "游玩方式一览", left, this.height / 2.0F + 300.0F * scale, textWidth, 1.16F, this.palette.HEADING);
      this.rect(batch, left, this.height / 2.0F + 268.0F * scale, textWidth, 2.0F * scale, this.palette.LINE);
      List<String> lines = this.parchmentLines();
      float bodyScale = this.parchmentTextScale(lines, textWidth, scale);
      float top = this.height / 2.0F + PARCHMENT_BODY_TOP * scale;
      float bottom = this.height / 2.0F + PARCHMENT_BODY_BOTTOM * scale;
      for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
         float lineY = this.height / 2.0F + (238.0F - lineIndex * PARCHMENT_LINE_HEIGHT) * scale + this.parchmentScroll * scale;
         String line = lines.get(lineIndex);
         if (!line.isEmpty() && lineY > bottom + 8.0F * scale && lineY < top - 8.0F * scale) {
            Color color = line.startsWith("一、") || line.startsWith("二、") || line.startsWith("三、") || line.startsWith("【")
               ? this.palette.HEADING : this.palette.TEXT;
            this.drawParchmentLine(batch, line, left, lineY, bodyScale, color);
         }
      }

      float maxScroll = this.parchmentMaxScroll();
      if (maxScroll > 0.0F) {
         float trackX = left + textWidth + 10.0F * scale;
         float trackHeight = top - bottom - 16.0F * scale;
         float thumbHeight = Math.max(30.0F * scale, trackHeight * (top - bottom) / (top - bottom + maxScroll * scale));
         float ratio = Math.max(0.0F, Math.min(1.0F, this.parchmentScroll / maxScroll));
         float thumbY = top - 8.0F * scale - thumbHeight - ratio * (trackHeight - thumbHeight);
         this.rect(batch, trackX, bottom + 8.0F * scale, 4.0F * scale, trackHeight, this.palette.LINE);
         this.rounded(batch, trackX, thumbY, 4.0F * scale, thumbHeight, 2.0F * scale, this.palette.BRASS);
      }
   }

   private float parchmentTextScale(List<String> lines, float maxWidth, float scale) {
      this.selectFont(26.0F * PARCHMENT_TEXT_SCALE);
      float baseScale = 26.0F * scale / this.unscaledCapHeight * PARCHMENT_TEXT_SCALE;
      float widest = 0.0F;
      GlyphLayout layout = new GlyphLayout();
      for (String line : lines) {
         if (line.isEmpty()) continue;
         this.font.getData().setScale(baseScale);
         layout.setText(this.font, line);
         widest = Math.max(widest, layout.width);
      }
      return widest > maxWidth && widest > 0.0F
         ? PARCHMENT_TEXT_SCALE * maxWidth / widest
         : PARCHMENT_TEXT_SCALE;
   }

   private void drawParchmentLine(SpriteBatch batch, String line, float x, float y, float textScale, Color color) {
      this.font.getData().setScale(26.0F * this.scale / this.unscaledCapHeight * textScale);
      this.font.setColor(color);
      GlyphLayout layout = new GlyphLayout(this.font, line);
      this.font.draw(batch, layout, x, y + layout.height / 2.0F);
   }

   private void drawClosedParchment025(SpriteBatch batch, float scale) {
      float left = this.width / 2.0F - 160.0F * scale;
      this.centered(batch, "游玩方式已缩小为独立悬浮按钮", left + 460.0F * scale, this.height / 2.0F + 70.0F * scale,
         920.0F * scale, 1.08F, this.palette.HEADING);
      this.centered(batch, "点击“游玩步骤”可随时重新打开；关闭按钮后，可从左侧目录重新启用。",
         left + 460.0F * scale, this.height / 2.0F + 22.0F * scale, 920.0F * scale, 0.78F, this.palette.MUTED);
      this.centered(batch, "滚轮、拖动或触屏滑动可以上下查看完整内容。",
         left + 460.0F * scale, this.height / 2.0F - 24.0F * scale, 920.0F * scale, 0.74F, this.palette.MUTED);
   }

   private void drawOpeningScene025(SpriteBatch var1) {
      SceneArt024.drawCover(var1, "opening", 0.0F, 0.0F, this.width, this.height, 0.5F, 0.5F);
      float var2 = this.scale;
      float var3 = this.width / 2.0F - 550.0F * var2;
      float var4 = this.height * 0.755F - 50.0F * var2;
      float var5 = 1100.0F * var2;
      float var6 = 100.0F * var2;
      this.rounded(var1, var3, var4, var5, var6, 12.0F * var2, new Color(0.42F, 0.33F, 0.16F, 0.95F));
      this.rounded(var1, var3 + 2.0F * var2, var4 + 2.0F * var2, var5 - 4.0F * var2, var6 - 4.0F * var2, 10.0F * var2, new Color(0.015F, 0.018F, 0.022F, 0.88F));
      this.centered(var1, "怎么办？怎么办？怎么办？明天怎么办？", var3 + 16.0F * var2, var4 + var6 / 2.0F, var5 - 32.0F * var2, 1.18F, new Color(1.0F, 0.8F, 0.12F, 1.0F));
   }

   private void drawOpeningOption025(SpriteBatch var1, Overlay.Button var2, boolean var3) {
      float var4 = this.scale;
      this.rounded(var1, var2.x, var2.y, var2.w, var2.h, 12.0F * var4, new Color(0.44F, 0.35F, 0.2F, 0.95F));
      this.rounded(
         var1,
         var2.x + 2.0F * var4,
         var2.y + 2.0F * var4,
         var2.w - 4.0F * var4,
         var2.h - 4.0F * var4,
         10.0F * var4,
         var3 ? new Color(0.1F, 0.15F, 0.21F, 0.94F) : new Color(0.035F, 0.052F, 0.075F, 0.91F)
      );
      this.centered(var1, var2.label, var2.x + 22.0F * var4, var2.y + var2.h * 0.66F, var2.w - 44.0F * var4, 0.82F, new Color(0.94F, 0.95F, 0.97F, 1.0F));
      this.centered(var1, var2.subtitle024, var2.x + 22.0F * var4, var2.y + var2.h * 0.30F, var2.w - 44.0F * var4, 0.65F, new Color(0.91F, 0.82F, 0.58F, 1.0F));
   }

   void releaseScope022() {
      if (this.journey != null && this.journey.run.state().endReason != null) {
         String var1 = this.journey.run.state().runId;
         if (!Objects.equals(this.endedRun022, var1)) {
            this.endedCourse022 = this.catalog.selected(this.journey.run.state().selectedChapters);
            this.endedRun022 = var1;
         }

         if (this.scope != null) {
            this.scope = null;
            this.session = new MasterySession(this.catalog, this.progress, new Random());
            this.completedReviews.clear();
         }

         this.selectedScope.clear();
         this.selectingScope = false;
      }
   }

   Course runCourse022() {
      if (this.endedCourse022 != null && this.journey != null && Objects.equals(this.endedRun022, this.journey.run.state().runId)) {
         return this.endedCourse022;
      } else {
         return this.journey == null ? this.course() : this.catalog.selected(this.journey.run.state().selectedChapters);
      }
   }

   private void clearScreeningNumber022() {
      this.screeningNumber = "";
   }

   private void backspaceScreeningNumber022() {
      if (!this.screeningNumber.isEmpty()) {
         this.screeningNumber = this.screeningNumber.substring(0, this.screeningNumber.length() - 1);
      }
   }

   private void backToScreeningBatch022() {
      this.screeningFeedback = "";
      this.change(Overlay.Mode.SCREEN_BATCH);
   }

   private void openCustomScreeningNumber022() {
      this.screeningFeedback = "";
      this.screeningNumber = "";
      this.change(Overlay.Mode.SCREEN_NUMBER);
   }

   private void closeRoomResult022() {
      this.rooms.closeResult();
   }

   private void choosePig024() {
      this.challenge.choose("PIG");
   }

   private void chooseCrane024() {
      this.challenge.choose("SCROLL");
   }

   private static final class Button {
      final String label;
      final float x;
      final float y;
      final float w;
      final float h;
      final Runnable run;
      boolean enabled = true;
      boolean selected;
      boolean value;
      boolean invisible;
      boolean notebookRow;
      boolean questionAction;
      boolean questionNav;
      boolean speakerButton;
      boolean settingRow;
      boolean dragonIcon;
      boolean primary;
      boolean sidebar;
      int notebookIndex;
      NotebookCatalog.Entry notebookEntry;
      Runnable hold;
      String subtitle024;
      boolean guideTile025;
      boolean guideActive025;
      boolean guideSpecial025;
      boolean openingOption025;
      String fontPreview025;
      AbstractCard realmCard025;

      Button(String var1, float var2, float var3, float var4, float var5, Runnable var6) {
         this.label = var1;
         this.x = var2;
         this.y = var3;
         this.w = var4;
         this.h = var5;
         this.run = var6;
      }

      boolean contains(float var1, float var2) {
         return var1 >= this.x && var2 >= this.y && var1 <= this.x + this.w && var2 <= this.y + this.h;
      }
   }

   static enum Mode {
      REVIEW_GUIDE,
      GUIDE,
      SCOPE,
      ACT_REVIEW,
      REPORT,
      ROOM_SETTINGS,
      HIDDEN,
      SETTINGS,
      DIFFICULTY,
      TRANSFER,
      EXPORT_CHOICE,
      EXPORT_BOOKS,
      EXPORTED_BOOKS,
      QUIZ,
      BROWSER,
      MESSAGE,
      PARTS,
      ARCHIVE_PART,
      WAREHOUSE,
      WAREHOUSE_BOOK,
      WAREHOUSE_DELETE,
      DRAGON,
      PART_REMOVE,
      CHAPTERS,
      WORDS,
      RESET,
      PICKER,
      ROOM_CHOICE,
      ROOM_ERROR,
      EXAM,
      DEATH_CHECK,
      JOURNEY_ERROR,
      CHALLENGE,
      LESSON,
      RULES,
      EXAM_SETTINGS,
      EXPORT,
      NOTEBOOK,
      NOTEBOOK_HIDE,
      NOTEBOOK_WORD,
      NOTEBOOK_LOCKED,
      RIVER_CHECK,
      REALM,
      EXAM_LIBRARY,
      SCREEN_IMPORTS,
      SCREEN_SECTIONS,
      SCREEN_BATCH,
      SCREEN_NUMBER,
      SCREEN_METHOD,
      SCREEN_QUESTION,
      SCREEN_CANCEL,
      SCREEN_COMPLETE;
   }

   private static final class Palette {
      final Color PAPER;
      final Color PALE;
      final Color INSET;
      final Color COVER;
      final Color LEAF;
      final Color LEAF_LIGHT;
      final Color LINE;
      final Color EDGE;
      final Color BRASS;
      final Color HEADING;
      final Color TEXT;
      final Color MUTED;
      final Color MINT;
      final Color ROSE;
      final Color BLUSH;
      final Color ON_COVER;
      final Color DIM;
      final Color SHADOW;
      final Color SWITCH_OFF;

      Palette(
         int var1,
         int var2,
         int var3,
         int var4,
         int var5,
         int var6,
         int var7,
         int var8,
         int var9,
         int var10,
         int var11,
         int var12,
         int var13,
         int var14,
         int var15,
         int var16,
         int var17,
         Color var18,
         Color var19
      ) {
         this.PAPER = Overlay.tone(var1);
         this.PALE = Overlay.tone(var2);
         this.INSET = Overlay.tone(var3);
         this.COVER = Overlay.tone(var4);
         this.LEAF = Overlay.tone(var5);
         this.LEAF_LIGHT = Overlay.tone(var6);
         this.LINE = Overlay.tone(var7);
         this.EDGE = Overlay.tone(var8);
         this.BRASS = Overlay.tone(var9);
         this.HEADING = Overlay.tone(var10);
         this.TEXT = Overlay.tone(var11);
         this.MUTED = Overlay.tone(var12);
         this.MINT = Overlay.tone(var13);
         this.ROSE = Overlay.tone(var14);
         this.BLUSH = Overlay.tone(var15);
         this.ON_COVER = Overlay.tone(var16);
         this.SWITCH_OFF = Overlay.tone(var17);
         this.DIM = var18;
         this.SHADOW = var19;
      }
   }
}
