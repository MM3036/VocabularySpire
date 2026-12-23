package vocabularyspire;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** 0.16.36 regression checks for guide typography, settings layouts, pressure relic and class-card selection. */
public final class Regression030 {
    private static int checks;

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static float[] textBounds(String svg, String text) {
        int end = svg.indexOf(">" + text + "</text>");
        check(end >= 0, "rendered label exists: " + text);
        int start = svg.lastIndexOf("<text", end);
        float x = svgAttribute(svg, start, "x=\"");
        float y = svgAttribute(svg, start, "y=\"");
        float width = svgAttribute(svg, start, "textLength=\"");
        return new float[]{x, y, width};
    }

    private static float[] textBoundsContaining(String svg, String fragment) {
        int tag = 0;
        while ((tag = svg.indexOf("<text", tag)) >= 0) {
            int content = svg.indexOf('>', tag) + 1;
            int end = svg.indexOf("</text>", content);
            if (end < 0) return null;
            if (svg.substring(content, end).contains(fragment)) {
                return new float[]{svgAttribute(svg, tag, "x=\""), svgAttribute(svg, tag, "y=\""),
                    svgAttribute(svg, tag, "textLength=\""), svgAttribute(svg, tag, "font-size=\"")};
            }
            tag = end + 7;
        }
        return null;
    }

    private static List<float[]> textBoundsAll(String svg, String text) {
        ArrayList<float[]> boxes = new ArrayList<float[]>();
        int search = 0;
        String needle = ">" + text + "</text>";
        while ((search = svg.indexOf(needle, search)) >= 0) {
            int tag = svg.lastIndexOf("<text", search);
            boxes.add(new float[]{svgAttribute(svg, tag, "x=\""), svgAttribute(svg, tag, "y=\""),
                svgAttribute(svg, tag, "textLength=\""), svgAttribute(svg, tag, "font-size=\"")});
            search += needle.length();
        }
        return boxes;
    }

    private static float svgAttribute(String svg, int start, String key) {
        int value = svg.indexOf(key, start) + key.length();
        int end = svg.indexOf('"', value);
        return Float.parseFloat(svg.substring(value, end));
    }

    private static String svgColor(com.badlogic.gdx.graphics.Color color) {
        return String.format(java.util.Locale.ROOT, "#%02x%02x%02x", Math.round(color.r * 255),
            Math.round(color.g * 255), Math.round(color.b * 255));
    }

    private static boolean hasRect(String svg, float x, float y, float width, float height, String color) {
        return svg.contains(String.format(java.util.Locale.ROOT,
            "x=\"%.2f\" y=\"%.2f\" width=\"%.2f\" height=\"%.2f\" fill=\"%s\"",
            x, y, width, height, color));
    }

    private static void rulesGeometry(Overlay rules, int width, int height, Path previews, String name) throws Exception {
        Regression022.call(rules, "layout", new Class<?>[0]);
        float scale = (Float)Regression022.field(rules, "scale");
        float contentWidth = (Float)Regression022.call(rules, "rulesContentWidth", new Class<?>[0]);
        float frameWidth = (Float)Regression022.call(rules, "rulesFrameWidth", new Class<?>[0]);
        float frameHeight = (Float)Regression022.call(rules, "rulesFrameHeight", new Class<?>[0]);
        float centerX = width / 2.0F;
        float centerY = height / 2.0F;
        float panelLeft = centerX - frameWidth * scale / 2.0F;
        float panelRight = centerX + frameWidth * scale / 2.0F;
        float panelBottom = centerY - frameHeight * scale / 2.0F;
        float panelTop = centerY + frameHeight * scale / 2.0F;
        float cardWidth = (contentWidth - 48.0F) * scale / 2.0F;
        float firstLeft = centerX - contentWidth * scale / 2.0F;
        float secondLeft = firstLeft + cardWidth + 48.0F * scale;
        float cardBottom = centerY - 20.0F * scale;
        float cardHeight = 410.0F * scale;
        float previewLeft = centerX - contentWidth * scale / 2.0F;
        float previewBottom = centerY - 320.0F * scale;
        float previewWidth = contentWidth * scale;
        float previewHeight = 270.0F * scale;
        float cardTop = cardBottom + cardHeight;
        check(Math.abs((panelLeft + panelRight) / 2.0F - centerX) < 0.1F
            && Math.abs((panelBottom + panelTop) / 2.0F - centerY) < 0.1F,
            name + " centers the main panel horizontally and vertically");
        check(Math.abs(frameWidth - 1280.0F) < 0.1F && Math.abs(frameHeight - 910.0F) < 0.1F,
            name + " uses the same frame size as the CET-4 settings page");
        check(panelLeft >= 12.0F * scale && panelRight <= width - 12.0F * scale
            && panelBottom >= 12.0F * scale && panelTop <= height - 12.0F * scale,
            name + " keeps the fixed-size frame fully visible inside the window");
        check(Math.abs(contentWidth - 1200.0F) < 0.1F,
            name + " uses one consistent full-width content area inside the frame");
        check(firstLeft >= panelLeft && secondLeft + cardWidth <= panelRight,
            name + " keeps equal-width reward and penalty cards inside the centered panel");
        check(Math.abs(firstLeft + cardWidth + 48.0F * scale - secondLeft) < 0.1F,
            name + " keeps the card gap consistent");
        check(cardBottom >= panelBottom && cardTop <= centerY + 390.0F * scale + 0.1F && cardTop < panelTop,
            name + " keeps aligned cards below the heading and inside the centered panel");
        check(previewLeft >= panelLeft && previewLeft + previewWidth <= panelRight
            && previewBottom >= panelBottom && previewBottom + previewHeight < cardBottom,
            name + " expands the preview across the page below both cards and inside the panel");
        int backButtons = 0;
        for (Object button : (List<?>)Regression022.field(rules, "buttons")) {
            if (!"返回设置".equals(Regression022.field(button, "label"))) continue;
            backButtons++;
            float x = (Float)Regression022.field(button, "x");
            float y = (Float)Regression022.field(button, "y");
            float buttonWidth = (Float)Regression022.field(button, "w");
            float buttonHeight = (Float)Regression022.field(button, "h");
            check(x >= panelLeft && x + buttonWidth <= panelRight && y >= panelBottom && y + buttonHeight <= previewBottom,
                name + " keeps the return control inside the panel below the preview");
        }
        check(backButtons == 1, name + " provides one return control");
        String svg = new String(Files.readAllBytes(previews.resolve(name + ".svg")), java.nio.charset.StandardCharsets.UTF_8);
        float[] title = textBounds(svg, "生命奖惩");
        check(Math.abs(title[0] + title[2] / 2.0F - centerX) < 1.0F,
            name + " centers the heading over the main panel");
        float titleTopInset = title[1] - (height - panelTop);
        check(titleTopInset >= 36.0F * scale,
            name + " moves the heading down far enough to clear the top frame border");
        float headingToCards = height - (centerY + 390.0F * scale) - title[1];
        check(Math.abs(headingToCards - 22.0F * scale) <= 4.0F * scale,
            name + " uses the upper page area while keeping a clear title-to-card gap");
    }

    private static Overlay ui(Overlay.Mode mode, int width, int height, boolean phone, boolean night) throws Exception {
        Class<?> settings = Class.forName("com.megacrit.cardcrawl.core.Settings");
        settings.getField("WIDTH").setInt(null, width);
        settings.getField("HEIGHT").setInt(null, height);
        Gdx.app = Regression022.proxy(Application.class, (p,m,a) -> m.getName().equals("getType")
            ? (phone ? Application.ApplicationType.Android : Application.ApplicationType.Desktop)
            : Regression022.defaultValue(m.getReturnType()));
        Gdx.graphics = Regression022.proxy(Graphics.class, (p,m,a) -> m.getName().equals("getWidth") ? width
            : m.getName().equals("getHeight") ? height : Regression022.defaultValue(m.getReturnType()));
        Gdx.input = Regression022.proxy(Input.class, (p,m,a) -> Regression022.defaultValue(m.getReturnType()));
        Course course = Regression022.course(24);
        Storage storage = new Storage(Files.createTempDirectory("vocab030-ui-").toFile());
        storage.installCourse(course);
        storage.nightTheme = night;
        Overlay overlay = new Overlay(storage, course, null, false);
        Regression022.call(overlay, "change", new Class<?>[]{Overlay.Mode.class}, mode);
        return overlay;
    }

    private static void settingsLayouts() throws Exception {
        Path previews = Paths.get("build", "previews");
        Overlay rules = ui(Overlay.Mode.RULES, 1920, 1080, false, false);
        rules.storage.healthRules.rewardMaxErrors = 0;
        Render024.render(rules, "rules-day-036", previews);
        String day = new String(Files.readAllBytes(previews.resolve("rules-day-036.svg")), java.nio.charset.StandardCharsets.UTF_8);
        check(day.contains("第 1 次") && day.contains("第 8 次"), "health page renders all eight error preview cells");
        check(day.contains(">-</text>"), "disabled first-error decrement keeps its minus visible");
        rules.storage.nightTheme = true;
        Render024.render(rules, "rules-night-036", previews);
        String night = new String(Files.readAllBytes(previews.resolve("rules-night-036.svg")), java.nio.charset.StandardCharsets.UTF_8);
        check(!day.equals(night), "health page palette changes for night mode");
        Object selectedRule = null;
        for (Object button : (List<?>)Regression022.field(rules, "buttons")) {
            if ("累计错误".equals(Regression022.field(button, "label"))
                && (Boolean)Regression022.field(button, "selected")) selectedRule = button;
        }
        check(selectedRule != null, "night-mode health rule has a selected option");
        float selectedScale = (Float)Regression022.field(rules, "scale");
        float selectedX = (Float)Regression022.field(selectedRule, "x");
        float selectedY = (Float)Regression022.field(selectedRule, "y");
        float selectedW = (Float)Regression022.field(selectedRule, "w");
        float selectedH = (Float)Regression022.field(selectedRule, "h");
        Object palette = Regression022.field(rules, "palette");
        String selectedEdge = svgColor((com.badlogic.gdx.graphics.Color)Regression022.field(palette, "BRASS"));
        check(hasRect(night, selectedX + 10.0F * selectedScale, 1080.0F - selectedY - selectedH,
            selectedW - 20.0F * selectedScale, selectedH, selectedEdge),
            "selected night-mode option keeps a contrasting visible border");
        rulesGeometry(rules, 1920, 1080, previews, "rules-day-036");
        rules.pronunciation.close();

        Overlay desktopSmallRules = ui(Overlay.Mode.RULES, 1366, 768, false, false);
        Render024.render(desktopSmallRules, "rules-desktop-small-036", previews);
        rulesGeometry(desktopSmallRules, 1366, 768, previews, "rules-desktop-small-036");
        desktopSmallRules.pronunciation.close();

        Overlay phoneRules = ui(Overlay.Mode.RULES, 1280, 720, true, true);
        Render024.render(phoneRules, "rules-phone-night-036", previews);
        rulesGeometry(phoneRules, 1280, 720, previews, "rules-phone-night-036");
        phoneRules.pronunciation.close();

        Overlay settings = ui(Overlay.Mode.SETTINGS, 1280, 720, true, false);
        settings.storage.englishTestFont = "LORA";
        settings.storage.save();
        Render024.render(settings, "settings-phone-fonts-033", previews);
        Regression022.call(settings, "layout", new Class<?>[0]);
        float settingsScale = (Float)Regression022.field(settings, "scale");
        float settingsContentLeft = 1280.0F / 2.0F - 389.0F * settingsScale;
        float firstFontLeft = 0.0F;
        float lastFontRight = 0.0F;
        String settingsSvg = new String(Files.readAllBytes(previews.resolve("settings-phone-fonts-033.svg")), java.nio.charset.StandardCharsets.UTF_8);
        List<float[]> fontSamples = textBoundsAll(settingsSvg, "strategy");
        check(fontSamples.size() == 3, "all three font cards render their sample word");
        int fontSampleIndex = 0;
        for (Object button : (List<?>)Regression022.field(settings, "buttons")) {
            String face = (String)Regression022.field(button, "fontPreview025");
            if (face != null) {
                float x = (Float)Regression022.field(button, "x");
                float width = (Float)Regression022.field(button, "w");
                float y = (Float)Regression022.field(button, "y");
                float height = (Float)Regression022.field(button, "h");
                float[] sample = fontSamples.get(fontSampleIndex++);
                check(sample[0] >= x + 2.0F * settingsScale
                    && sample[0] + sample[2] <= x + width - 2.0F * settingsScale,
                    "font sample stays inside its card horizontally: " + face);
                float cardTop = 720.0F - y - height;
                float cardBottom = 720.0F - y;
                check(sample[1] >= cardTop && sample[1] <= cardBottom,
                    "font sample baseline stays inside its card vertically: " + face);
                check(x >= settingsContentLeft, "font preview stays to the right of the sidebar: " + face);
                check(x >= lastFontRight, "font preview cards do not overlap: " + face);
                if (face.equals("ROBOTO")) firstFontLeft = x;
                lastFontRight = x + width;
            }
        }
        check(Math.abs((firstFontLeft + lastFontRight) / 2.0F - (1280.0F / 2.0F + 135.0F * settingsScale)) < 0.1F,
            "the three English font previews are centered together in the content page");
        check("LORA".equals(settings.storage.englishTestFont), "font setting fixture begins with its saved face");
        Revival024.InputState input = new Revival024.InputState(true);
        Gdx.input = Regression022.proxy(Input.class, input);
        Revival024.click(settings, input, "Lora · strategy");
        check("LORA".equals(settings.storage.englishTestFont), "font preview can select its matching test face");
        Revival024.click(settings, input, "Lato · strategy");
        check("LATO".equals(settings.storage.englishTestFont), "font preview switches the actual test face");
        settings.pronunciation.close();

        Overlay guideFloat = ui(Overlay.Mode.HIDDEN, 1366, 768, false, false);
        guideFloat.storage.playGuideFloatVisible = true;
        Render024.render(guideFloat, "guide-float-desktop-small-033", previews);
        String floatSvg = new String(Files.readAllBytes(previews.resolve("guide-float-desktop-small-033.svg")), java.nio.charset.StandardCharsets.UTF_8);
        float[] label = textBounds(floatSvg, "游玩步骤");
        float[] rect = (float[])Regression022.call(guideFloat, "playGuideRect", new Class<?>[0]);
        float guideFloatScale = (Float)Regression022.field(guideFloat, "scale");
        check(Math.abs(label[0] + label[2] / 2.0F - (rect[0] + (rect[2] - 36.0F * guideFloatScale) / 2.0F)) < 1.0F,
            "the floating guide label is centered before its close-button column");
        float[] close = textBounds(floatSvg, "×");
        float closeLeft = rect[0] + rect[2] - 36.0F * guideFloatScale;
        check(close[0] >= closeLeft && close[0] + close[2] <= rect[0] + rect[2]
            && Math.abs(close[0] + close[2] / 2.0F - (closeLeft + 18.0F * guideFloatScale)) < 1.0F,
            "the floating guide close icon stays inside its button");
        guideFloat.pronunciation.close();

        Overlay guidePage = ui(Overlay.Mode.SETTINGS, 1366, 768, false, false);
        Regression022.call(guidePage, "openGuide", new Class<?>[0]);
        Regression022.call(guidePage, "selectGuide025", new Class<?>[]{int.class}, GuideContent025.TITLES.length - 1);
        Render024.render(guidePage, "play-guide-text-desktop-small-036", previews);
        String guideSvg = new String(Files.readAllBytes(previews.resolve("play-guide-text-desktop-small-036.svg")), java.nio.charset.StandardCharsets.UTF_8);
        float[] guideHeading = textBounds(guideSvg, "一、准备阶段");
        float guidePageScale = (Float)Regression022.field(guidePage, "scale");
        check(guideHeading[2] / guidePageScale >= 23.5F, "play-guide body text uses the larger readable size");
        List<?> guideLines = (List<?>)Regression022.call(guidePage, "parchmentLines", new Class<?>[0]);
        check(guideLines.size() >= 35, "play-guide content uses a single, vertically scrollable sequence");
        boolean wrappedSafely = true;
        boolean hasExport = false;
        int visibleGuideLines = 0;
        float uniformGuideFontSize = -1.0F;
        for (Object item : guideLines) {
            String line = (String)item;
            if (line.codePointCount(0, line.length()) > 32) wrappedSafely = false;
            if (line.equals("三、导出")) hasExport = true;
            if (!line.isEmpty()) {
                List<float[]> rendered = textBoundsAll(guideSvg, line);
                if (!rendered.isEmpty()) {
                    float fontSize = rendered.get(0)[3];
                    if (uniformGuideFontSize < 0.0F) uniformGuideFontSize = fontSize;
                    check(Math.abs(fontSize - uniformGuideFontSize) < 0.01F,
                        "play-guide lines at the same level share one font size");
                    visibleGuideLines++;
                }
            }
        }
        check(wrappedSafely, "every single-column guide line stays inside the full page width");
        check(hasExport, "the scrollable single column keeps the export section");
        check(visibleGuideLines >= 8, "enough play-guide lines are visible to verify typography");
        float maxGuideScroll = (Float)Regression022.call(guidePage, "parchmentMaxScroll", new Class<?>[0]);
        check(maxGuideScroll > 800.0F, "single-column guide height produces enough vertical scrolling");
        Regression022.set(guidePage, "parchmentScroll", maxGuideScroll);
        Render024.render(guidePage, "play-guide-bottom-desktop-small-036", previews);
        String guideBottomSvg = new String(Files.readAllBytes(previews.resolve("play-guide-bottom-desktop-small-036.svg")), java.nio.charset.StandardCharsets.UTF_8);
        float[] exportHeading = textBounds(guideBottomSvg, "三、导出");
        check(Math.abs(guideHeading[0] - exportHeading[0]) < 0.1F,
            "top and bottom guide sections share the same full-width left edge");
        guidePage.pronunciation.close();
    }

    private static void bundledExamLibraries() throws Exception {
        for (String[] exam : ScreeningLibrary.EXAMS) {
            String root = "/vocabularyspire/exams/" + exam[0] + "/";
            try (java.io.InputStream index = Regression030.class.getResourceAsStream(root + "index.txt");
                 java.io.InputStream firstChapter = Regression030.class.getResourceAsStream(root + "1.tsv")) {
                check(index != null && firstChapter != null, "bundled exam library is packaged: " + exam[1]);
            }
        }
    }

    private static void healthPreviewValues() {
        StudyHealthRules rules = new StudyHealthRules();
        int[] triangular = {0, 0, 0, 1, 2, 3, 4, 5};
        for (int i = 0; i < triangular.length; i++) check(rules.nextLoss(i) == triangular[i], "cumulative penalty preview value " + (i + 1));
        rules.everyBlock = true;
        rules.penaltyStart = 3;
        rules.penaltyHp = 2;
        int[] blocks = {0, 0, 2, 0, 0, 2, 0, 0};
        for (int i = 0; i < blocks.length; i++) check(rules.nextLoss(i) == blocks[i], "fixed-block penalty preview value " + (i + 1));
    }

    private static void scoreGuidePressure() {
        Course course = Regression022.course(36);
        Map<String,Integer> pressure = new HashMap<String,Integer>();
        for (Chapter chapter : course.chapters) {
            for (int i = 0; i < chapter.words.size(); i++) {
                int value = i < 6 ? 4 : i < 12 ? 3 : 2;
                pressure.put(chapter.wordKey(i), value);
            }
        }
        EnemyPressure.Snapshot normal = new EnemyPressure.Snapshot(course, pressure, 1, 0, false, false);
        EnemyPressure.Snapshot reduced = new EnemyPressure.Snapshot(course, pressure, 1, 0, false, true);
        check(normal.plated - reduced.plated == 1, "ScoreGuide reduces armor by one");
        check(normal.metallicize - reduced.metallicize == 1, "ScoreGuide reduces metallicize by one");
        check(normal.regeneration - reduced.regeneration == 1, "ScoreGuide reduces regeneration by one");
        check(normal.strength == reduced.strength && normal.cardLimit == reduced.cardLimit, "ScoreGuide preserves strength and act-four card limit rules");
        check(normal.atTwo == reduced.atTwo && normal.atThree == reduced.atThree && normal.atFour == reduced.atFour,
            "ScoreGuide changes enemy gains without rewriting word pressure records");

        EnemyPressure.Snapshot actFour = new EnemyPressure.Snapshot(course, pressure, 4, 0, false, true);
        EnemyPressure.Snapshot actFourNormal = new EnemyPressure.Snapshot(course, pressure, 4, 0, false, false);
        check(actFour.plated == Math.max(0, actFourNormal.plated - 1)
            && actFour.metallicize == Math.max(0, actFourNormal.metallicize - 1)
            && actFour.regeneration == Math.max(0, actFourNormal.regeneration - 1), "ScoreGuide reduction is floored at zero");
        check(actFour.cardLimit == actFourNormal.cardLimit, "ScoreGuide never changes act-four card limit");
    }

    private static void starEyePressure() throws Exception {
        Overlay overlay = ui(Overlay.Mode.HIDDEN, 1920, 1080, false, false);
        JourneyTests.Game game = new JourneyTests.Game();
        JourneyController journey = new JourneyController(overlay, new JourneyRunSave(), game, new Random(31), true);
        overlay.journey = journey;
        String first = overlay.course().chapters.get(0).wordKey(0);
        String second = overlay.course().chapters.get(0).wordKey(1);
        JourneyRunSave.State state = journey.run.state();
        state.pressure.put(first, 2);
        EnemyPressure.Snapshot snapshot = new EnemyPressure.Snapshot(overlay.course(), state.pressure, 2, 0, false, false);
        String description = overlay.starEyeDescription(snapshot);
        check(description.contains("当前错词压力合计：2"), "Star Eye sums the stored pressure values instead of reading the next unanswered word");
        check(description.contains("本场开战结算 NL 护甲 " + snapshot.plated)
            && description.contains("金属化 " + snapshot.metallicize)
            && description.contains("再生 " + snapshot.regeneration)
            && description.contains("力量 " + snapshot.strength), "Star Eye reports the current act's four enemy buffs");

        check(description.contains("≥2 次 1 词 → 多层护甲 +0") && description.contains("错词提供再生 +0"),
            "Star Eye lists qualifying words and their extra layers");
        check(overlay.starEyeDescription(null).contains("下场预估"), "non-combat inspection shows a forecast");
        java.lang.reflect.Field instanceField = VocabularySpire.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        Object previousInstance = instanceField.get(null);
        Object previousPlayer = com.megacrit.cardcrawl.dungeons.AbstractDungeon.player;
        VocabularySpire mod = new VocabularySpire();
        instanceField.set(null, mod);
        java.lang.reflect.Field modOverlay = VocabularySpire.class.getDeclaredField("overlay");
        modOverlay.setAccessible(true);
        modOverlay.set(mod, overlay);
        java.lang.reflect.Field modJourney = VocabularySpire.class.getDeclaredField("journey");
        modJourney.setAccessible(true);
        modJourney.set(mod, journey);
        java.lang.reflect.Field playerField = VocabularySpire.class.getDeclaredField("player");
        playerField.setAccessible(true);
        playerField.set(mod, com.megacrit.cardcrawl.dungeons.AbstractDungeon.class.getField("player"));
        try {
            HookTests.Player player = new HookTests.Player();
            com.megacrit.cardcrawl.dungeons.AbstractDungeon.player = player;
            StarEyeRelic relic = new StarEyeRelic();
            player.relics.add(relic);
            check(relic.description.contains("当前错词压力合计：2"), "the live relic begins with the saved pressure description");
            state.pressure.put(second, 3);
            java.lang.reflect.Method refresh = VocabularySpire.class.getDeclaredMethod("refreshStarEyeDescription");
            refresh.setAccessible(true);
            refresh.invoke(mod);
            check(relic.description.contains("当前错词压力合计：5") && relic.description.equals(relic.tips.get(0).body),
                "the native tooltip body tracks the updated description");
            state.pressure.remove(first);
            refresh.invoke(mod);
            check(relic.description.contains("当前错词压力合计：3"), "the visible relic description refreshes when an act exam clears pressure");
        } finally {
            instanceField.set(null, previousInstance);
            com.megacrit.cardcrawl.dungeons.AbstractDungeon.player = previousPlayer;
            overlay.pronunciation.close();
        }
    }

    private static void realmCardPool() throws Exception {
        Set<String> colors = new HashSet<String>(Arrays.asList("RED", "GREEN", "BLUE", "PURPLE"));
        List<com.megacrit.cardcrawl.cards.AbstractCard> templates = new ArrayList<com.megacrit.cardcrawl.cards.AbstractCard>();
        for (String color : colors) {
            for (int i = 0; i < 32; i++) {
                com.megacrit.cardcrawl.cards.AbstractCard card = new com.megacrit.cardcrawl.cards.AbstractCard();
                card.color = color;
                card.cardID = color + "-" + i;
                templates.add(card);
            }
        }
        for (int i = 0; i < 20; i++) {
            com.megacrit.cardcrawl.cards.AbstractCard neutral = new com.megacrit.cardcrawl.cards.AbstractCard();
            neutral.color = "COLORLESS";
            neutral.cardID = "neutral-" + i;
            templates.add(neutral);
        }
        com.megacrit.cardcrawl.cards.AbstractCard special = new com.megacrit.cardcrawl.cards.AbstractCard();
        special.cardID = "bug-placeholder";
        special.rarity = "SPECIAL";
        templates.add(special);
        com.megacrit.cardcrawl.cards.AbstractCard status = new com.megacrit.cardcrawl.cards.AbstractCard();
        status.cardID = "invalid-status";
        status.type = "STATUS";
        templates.add(status);
        check(NativeRiverRealmGame.selectRealmCards(Arrays.asList(special, status), colors, new Random(30)).isEmpty(),
            "realm excludes special placeholder and non-playable cards");
        List<com.megacrit.cardcrawl.cards.AbstractCard> chosen = NativeRiverRealmGame.selectRealmCards(templates, colors, new Random(30));
        check(chosen.size() == 50, "realm samples exactly fifty cards from the combined career pool");
        Set<String> selected = new HashSet<String>();
        Set<String> selectedColors = new HashSet<String>();
        for (com.megacrit.cardcrawl.cards.AbstractCard card : chosen) {
            check(colors.contains(card.color), "realm excludes non-career cards");
            check(selected.add(card.color + ":" + card.cardID), "realm does not offer duplicate career cards");
            selectedColors.add(card.color);
            check(!templates.contains(card), "realm selection uses independent card copies");
            check(card.isSeen && !card.isLocked && card.transparency == 1 && card.targetTransparency == 1,
                "realm cards are visible immediately without native game updates");
        }
        check(selectedColors.equals(colors), "merged pool includes all four base character classes");
    }

    private static void parchment() throws Exception {
        Overlay desktop = ui(Overlay.Mode.SETTINGS, 1920, 1080, false, false);
        final int[] forwardedScrolls = {0};
        InputProcessor originalProcessor = new InputAdapter() {
            @Override public boolean scrolled(int amount) { forwardedScrolls[0] += amount; return false; }
        };
        final InputProcessor[] activeProcessor = {originalProcessor};
        final Revival024.InputState desktopInput = new Revival024.InputState(false);
        Input desktopInputProxy = Regression022.proxy(Input.class, (p,m,a) -> {
            if (m.getName().equals("getInputProcessor")) return activeProcessor[0];
            if (m.getName().equals("setInputProcessor")) { activeProcessor[0] = (InputProcessor)a[0]; return null; }
            return desktopInput.invoke(p,m,a);
        });
        Gdx.input = desktopInputProxy;
        Regression022.call(desktop, "openGuide", new Class<?>[0]);
        desktop.tickAt(System.nanoTime());
        Regression022.call(desktop, "selectGuide025", new Class<?>[]{int.class}, GuideContent025.TITLES.length - 1);
        desktop.tickAt(System.nanoTime());
        String body = GuideContent025.BODIES[GuideContent025.BODIES.length - 1];
        check(body.contains("一、准备阶段") && body.contains("二、游戏阶段") && body.contains("三、导出")
            && body.contains("考试词库-刷词") && body.contains("清除压力"), "parchment retains all three sections of the submitted play guide");

        float x = 1100.0F;
        float y = 540.0F;
        check(activeProcessor[0] instanceof InputMultiplexer, "parchment adds a wheel listener while preserving the game's input processor");
        activeProcessor[0].scrolled(1);
        boolean wheelConsumed = (Boolean)Regression022.call(desktop, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, x,y,false,false);
        float wheelScroll = (Float)Regression022.field(desktop, "parchmentScroll");
        check(wheelConsumed && wheelScroll > 0.0F && forwardedScrolls[0] == 1,
            "positive mouse-wheel movement scrolls down and still reaches the game's input processor");
        activeProcessor[0].scrolled(-1);
        Regression022.call(desktop, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, x,y,false,false);
        check((Float)Regression022.field(desktop, "parchmentScroll") == 0.0F, "opposite mouse-wheel movement returns toward the beginning");

        Revival024.InputState input = desktopInput;
        Regression022.set(desktop, "wasDown", false);
        boolean dragStarted = (Boolean)Regression022.call(desktop, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, x,y,true,true);
        Regression022.set(desktop, "wasDown", true);
        boolean dragMoved = (Boolean)Regression022.call(desktop, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, x,y+70.0F,true,false);
        check(dragStarted && dragMoved && (Float)Regression022.field(desktop, "parchmentScroll") > 0.0F,
            "dragging the parchment scrolls its contents (started=" + dragStarted + ", moved=" + dragMoved
                + ", dragging=" + Regression022.field(desktop, "parchmentDragging")
                + ", scroll=" + Regression022.field(desktop, "parchmentScroll") + ")");
        Regression022.call(desktop, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, x,y+70.0F,false,false);

        Overlay phone = ui(Overlay.Mode.SETTINGS, 1280, 720, true, false);
        Regression022.call(phone, "openGuide", new Class<?>[0]);
        phone.tickAt(System.nanoTime());
        Regression022.call(phone, "selectGuide025", new Class<?>[]{int.class}, GuideContent025.TITLES.length - 1);
        Revival024.InputState touch = new Revival024.InputState(true);
        Gdx.input = Regression022.proxy(Input.class, touch);
        Regression022.set(phone, "wasDown", false);
        Regression022.call(phone, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, 800.0F,360.0F,true,true);
        Regression022.set(phone, "wasDown", true);
        Regression022.call(phone, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, 800.0F,420.0F,true,false);
        check((Float)Regression022.field(phone, "parchmentScroll") > 0.0F, "touch dragging scrolls the parchment at phone scale");
        Regression022.call(phone, "parchmentInput", new Class<?>[]{float.class,float.class,boolean.class,boolean.class}, 800.0F,420.0F,false,false);
        phone.pronunciation.close();

        Revival024.InputState click = desktopInput;
        Gdx.input = desktopInputProxy;
        check(Regression030.class.getResourceAsStream("/vocabularyspire/images/guide-parchment.png") == null,
            "play guide uses the standard page background without a parchment image");
        Revival024.click(desktop, click, "缩小为独立悬浮按钮");
        check(desktop.storage.playGuideFloatVisible && !(Boolean)Regression022.field(desktop, "parchmentVisible"),
            "minimizing the play guide leaves an independent button enabled after the guide page closes");
        check(activeProcessor[0] == originalProcessor, "closing the guide page restores the game's original input processor");

        int wordHudX = desktop.storage.hudX, wordHudY = desktop.storage.hudY;
        float[] floatRect = (float[])Regression022.call(desktop, "playGuideRect", new Class<?>[0]);
        Regression022.set(desktop, "armed", true);
        Regression022.set(desktop, "wasDown", false);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, floatRect[0]+60.0F,floatRect[1]+25.0F,true);
        Regression022.set(desktop, "wasDown", true);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, floatRect[0]+100.0F,floatRect[1]+55.0F,true);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, floatRect[0]+100.0F,floatRect[1]+55.0F,false);
        Regression022.set(desktop, "wasDown", false);
        float[] movedFloat = (float[])Regression022.call(desktop, "playGuideRect", new Class<?>[0]);
        check(desktop.storage.playGuideX >= 0 && desktop.storage.playGuideY >= 0 && movedFloat[0] != floatRect[0]
            && movedFloat[1] != floatRect[1], "the independent play guide button can be dragged and remembers its position");
        check(desktop.storage.hudX == wordHudX && desktop.storage.hudY == wordHudY,
            "moving the play guide button does not move the separate word button");

        Regression022.set(desktop, "armed", true);
        Regression022.set(desktop, "wasDown", false);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, movedFloat[0]+60.0F,movedFloat[1]+25.0F,true);
        Regression022.set(desktop, "wasDown", true);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, movedFloat[0]+60.0F,movedFloat[1]+25.0F,false);
        Regression022.set(desktop, "wasDown", false);
        check(desktop.guiding() && (Boolean)Regression022.field(desktop, "parchmentVisible"),
            "clicking the movable button reopens the complete play guide");

        Revival024.click(desktop, click, "关闭教学按钮");
        check(!desktop.storage.playGuideFloatVisible && !desktop.guiding(), "the guide's close action removes the independent button");

        Revival024.click(desktop, click, "打开功能引导");
        Revival024.click(desktop, click, "游玩方式一览");
        Revival024.click(desktop, click, "返回学习设置");
        check(desktop.storage.playGuideFloatVisible && !desktop.guiding(),
            "leaving the guide page keeps its floating button available during play");

        float[] closeRect = (float[])Regression022.call(desktop, "playGuideRect", new Class<?>[0]);
        Regression022.set(desktop, "armed", true);
        Regression022.set(desktop, "wasDown", false);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, closeRect[0]+closeRect[2]-10.0F,closeRect[1]+25.0F,true);
        Regression022.set(desktop, "wasDown", true);
        Regression022.call(desktop, "playGuideInput", new Class<?>[]{float.class,float.class,boolean.class}, closeRect[0]+closeRect[2]-10.0F,closeRect[1]+25.0F,false);
        Regression022.set(desktop, "wasDown", false);
        check(!desktop.storage.playGuideFloatVisible, "the independent guide button has its own close control");

        InputProcessor replacementProcessor = new InputAdapter() {};
        Revival024.click(desktop, click, "打开功能引导");
        Revival024.click(desktop, click, "游玩方式一览");
        activeProcessor[0] = replacementProcessor;
        desktop.tickAt(System.nanoTime());
        Revival024.click(desktop, click, "返回学习设置");
        check(activeProcessor[0] == replacementProcessor,
            "closing the guide never overwrites a newer input processor installed by the game");
        desktop.pronunciation.close();
    }

    public static void main(String[] args) throws Exception {
        Regression022.init();
        healthPreviewValues();
        scoreGuidePressure();
        starEyePressure();
        bundledExamLibraries();
        realmCardPool();
        parchment();
        settingsLayouts();
        RiverRealmTests.run();
        System.out.println("PASS REGRESSION 036: " + checks + " pressure, card-pool, single-column guide, fixed rules-frame and font-layout checks");
    }
}
