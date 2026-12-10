# 源码来源

当前源码对应 Steam 创意工坊 0.16.26 的功能。

- JAR 中与 0.16.14 相同的类使用此前交付的 Java 源文件。
- 0.16.22 至 0.16.26 的新增辅助类使用维护工作目录里的 Java 源文件。补丁修改的宿主类已经合入 `src/main/java/vocabularyspire`，源码构建无需旧模组 JAR。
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

Steam 发行版 SHA-256 为 `614140f03114c8bc4687a8cd8edbaf4d7e728aaaf679d92110fc24f6b8e1d844`。
