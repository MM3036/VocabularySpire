# 源码来源

当前源码对应 0.16.39。更新后首次进入对局会显示本轮更新内容，确认后按版本记录已读状态。生命奖惩比例页与四级考试设置页使用相同的 1280×910 外框，内部保持居中的标题、等宽双栏卡片、整行预览和返回按钮布局；标题略微下移并与顶部边框保留安全间距。“游玩方式一览”使用占满内容页宽度的单列顺序排版，同级文字统一字号并加宽行距，支持滚轮和触控上下滚动。此前版本完成生命奖惩页布局、学习设置字体预览、教学悬浮按钮和正文、星眸遗物尺寸及错词压力说明。

- JAR 中与 0.16.14 相同的类使用此前交付的 Java 源文件。
- 0.16.22 至 0.16.26 的新增辅助类使用维护工作目录里的 Java 源文件。补丁修改的宿主类已经合入 `src/main/java/vocabularyspire`，源码构建无需旧模组 JAR。
- `BossRoomLoadPatch`、`ChallengeController` 和 `ProtectedRestReview` 的热修改动从提供的 0.16.26 Boss 读档修复 JAR 恢复。Windows 文件选择器与导入页提示采用维护工作目录里的 Java 源文件。
- 下列类从已发布的 0.16.26 JAR 恢复，随后修正反编译生成的泛型、局部变量或异常处理等编译问题。恢复文件可能保留 `var1` 等临时变量名。

| 类 | 类 |
| --- | --- |
| Course | CourseIO |
| EnemyPressure | FeatureGuide |
| JourneyController | JourneyRunSave |
| MainMenuAbandonPatch | MasteryProgress |
| MasterySession | NativeJourneyGame |
| Overlay | OverlayFonts |
| RoomStudyController | RunWordSummary |
| ScreeningLibrary | Storage |
| StudyExport | VocabularySpire |
| WordGroups | WordLists |

八类内置考试词库与所需场景资源均已纳入 `src/main/resources`；无需旧版模组 JAR 即可重新构建。
