# 源码来源

当前源码对应 0.16.41，基于 0.16.39 开发。新增原版模式、获得遗物提示、局内词表排序、删除、私人仓库、小骨龙错词收藏，并修复急速刷词跨局进度与元境选牌存档。同步完善功能引导和错词总结，放大首次入局更新页的正文。此前版本已完成更新提示、生命奖惩页面、四级设置页面、学习设置字体预览、教学悬浮按钮、星眸遗物和错词压力说明。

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
