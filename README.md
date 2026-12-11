# 尖塔背单词 · VocabularySpire

VocabularySpire 是《杀戮尖塔》一代的中文英语学习模组。出牌查词、进房答题、战后考四级。背熟的词可以带来遗物和卡牌强化，反复答错的词会给后续战斗增加压力。倒下后还可能碰上「恩？刘晓燕」复活考。

## 玩法

- **边爬塔边背词。** 普通学习里，同一个词连续记住三次就算掌握。战后拿到「四级的认可」，可参加四级考试，争取给目标卡牌增加攻击或格挡。作者曾以默认强度爬到塔顶，当局记住 200 多个单词。
- **新局接着学。** 开局沿用上一局的选词和学习进度，可整组选取，也可逐章调整。遗物进阶、错词压力、生命奖惩和主动追加题量的次数按本局答题重新结算。
- **错词压力与跨幕考试。** 反复答错会积累本局压力，给敌人增加护甲、金属化或力量。进入下一幕时，符合条件的错词会进入跨幕考试。答对可清除该词的压力，历史错误次数会保留。
- **复活考和开局路线。** 开局可选猪或鹤，获得不同奖励。急速模式下，本局前四章全部答对后解锁复活。触发复活机会时，「春秋蝉」放弃复活并结束本局，「三气归来」进入考试。考到对应正确率可以带着部分生命回来。
- **八类词库与分批刷词。** 创意工坊版内置四级、六级、高考、考研、托福、雅思、托业和专升本词库，各库按考试提供大纲、听力、阅读、写作、口语等对应专项。可分批判断眼熟程度，把筛出的错词加入爬塔词表。进度按词表保存，爬塔中刷过的词会同步到对应的刷词进度。
- **词表与报告。** 单词本可查看并隐藏熟悉的词。支持导入 UTF-8 的 CSV、TSV、TXT，以及包含章节词表的 ZIP 和文件夹。导出词表时可多选，每份词表各生成一个文件。本局报告可在学习设置中主动导出，也可在对局结算时导出。报告 CSV 中的错误数可查看，单词与释义可直接重新导入。
- **日间、夜间和玩法目录。** 点击「单词」可打开学习设置。功能引导可以按目录直达对应玩法。

## 安装

Steam 玩家订阅 ModTheSpire、BaseMod 和本模组，然后从 Steam 启动《杀戮尖塔》，选择「玩 With Mods」，在启动器中启用 BaseMod 和 VocabularySpire。进入游戏后点击「单词」，选择词表或打开功能引导。

- [VocabularySpire 创意工坊](https://steamcommunity.com/sharedfiles/filedetails/?id=3853252376)
- [ModTheSpire](https://steamcommunity.com/sharedfiles/filedetails/?id=1605060445) · [BaseMod](https://steamcommunity.com/sharedfiles/filedetails/?id=1605833019)

手动安装可在 [GitHub Releases](https://github.com/MM3036/VocabularySpire/releases/latest) 的「Assets（资产）」下载模组本体，也可直接下载 [VocabularySpire-0.16.28.jar](https://github.com/MM3036/VocabularySpire/releases/download/v0.16.28/VocabularySpire-0.16.28.jar)。电脑手动安装时，将 JAR 放进 ModTheSpire 使用的 `mods` 目录，并启用 BaseMod 和 VocabularySpire。Android 的 Slay the Amethyst 1.6.2 使用同一份 JAR，按手机启动器的方式安装。学习进度保存在各自设备上。

### 词表格式示例

~~~csv
单词,释义
perceive,察觉；理解
reconcile,和解；使一致
"in a word",总而言之
~~~

## 从源码构建

当前源码对应 0.16.28。部分只有已发布字节码的类从 0.16.26 JAR 恢复为 Java 并修正编译问题，文件清单见 [SOURCE.md](SOURCE.md)。构建产物会随打包资源和构建环境而变化。

需要 Python 3.8+、Java 17+、Eclipse ECJ 3.33.0，以及本机安装的《杀戮尖塔》一代 `desktop-1.0.jar`、ModTheSpire.jar 和 BaseMod.jar。构建产物面向 Java 8。下面使用 PowerShell，路径替换为本机文件。

~~~powershell
python build.py --game-jar 'D:/SteamLibrary/steamapps/common/SlayTheSpire/desktop-1.0.jar' `
  --modthespire-jar 'D:/mods/ModTheSpire.jar' --basemod-jar 'D:/mods/BaseMod.jar' `
  --ecj-jar 'D:/tools/ecj-3.33.0.jar' --test
~~~

[ECJ 3.33.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.33.0/)

产物位于 `dist/VocabularySpire-0.16.28-source-build.jar`。仓库提供示例词表，构建后可导入自己的词表。若本地已有 0.16.26 创意工坊 JAR，可附加 `--workshop-resources /path/to/VocabularySpire-0.16.26.jar`，在本机带入原版词库和场景图。

`--test` 运行词表导入导出、刷词同步、存档兼容、功能引导、新局结算和复活流程的无窗口回归。可用 `--test-java /path/to/java8` 在 Java 8 上执行。若 Java 17 未加入 PATH，可用 `--java /path/to/java17` 指定。

## 反馈与许可

欢迎提交问题和修复。报告问题时请附上模组版本、平台、复现步骤和相关报错，发送日志前请移除个人路径及学习数据。

项目自有代码和文档采用 [MIT 许可证](LICENSE)。随附的第三方图形遵循各自许可，详见 [NOTICE.md](NOTICE.md)。
