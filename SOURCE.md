# 源码来源

当前源码对应 0.16.28，在 0.16.26 热修的基础上更新了词表选择、导出流程、新局结算与功能引导。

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

Steam 和 GitHub Release 使用相同的 0.16.28 JAR，SHA-256 为 `334baa5ef333b5f50ddef583c7f91b6c6117de9206ce8b9016023e8ca20ce54c`。
