# 行侠帖 · 七封来信，一次守谷

**16.81.0-stage33.0** · Minecraft Java 1.21.1 · NeoForge 21.1.268 · JDK 21 · Gradle 8.11.1

本目录公开游戏逻辑、着色器、测试、工具代码和必要的文字配置。角色音轨、贴图、角色模型、场景结构和演出数据未随代码公开。**这里可检查编译和章节逻辑。直接构建的 JAR 缺少运行资源，不能放进游戏。**

## 从哪段代码读起

1. [末地序章](guoman/src/main/java/com/guoman/dimension/volumes/qixia/prologue/)负责屠龙后的白猫、同心镜和家书。
2. [行侠帖](guoman/src/main/java/com/guoman/dimension/volumes/qixia/journey/Journey.java)管理接信、回信、信印、周目和尾声。[路线提示](guoman/src/main/java/com/guoman/dimension/volumes/qixia/journey/LettersRoad.java)沿用现有章节进度。[个人战阵](guoman/src/main/java/com/guoman/dimension/volumes/qixia/journey/RoadBattle.java)区分委托归属和最后一击。
3. [武艺令](guoman/src/main/java/com/guoman/dimension/volumes/qixia/wuyi/)管理十二位师父、招式和心法。回信可选修习换取悟道石，或选补给积攒战利品。[信物册](guoman/src/main/java/com/guoman/dimension/volumes/qixia/journey/Keepsakes.java)记录二十一件收藏。
4. [七剑守谷](guoman/src/main/java/com/guoman/dimension/volumes/qixia/journey/ValleyAid.java)可以逐阵选择不同剑主助阵。周目结束清空当轮信印，保留已学武艺、收藏和真气上限。完成八章、亲手击败黑心虎、守谷并送完家书后，可回白猫处报平安。
5. [玩家合璧](guoman/src/main/java/com/guoman/dimension/volumes/qixia/chord/)处理邀剑、编队、转向、命中和重伤。[参与者视角](guoman/src/main/java/com/guoman/dimension/client/chord/)与[演出代码](guoman/src/main/java/com/guoman/dimension/client/rig/)分开实现。

## 检查公开代码

准备 JDK 21 和 Python 3.9 或更新版本。将终端切到本说明所在目录。首次执行需要联网下载依赖。辅助脚本从 Gradle 仓库和 Modrinth 下载指定版本的文件并核对 SHA-512，遇到内容不符的本地文件会停止。

**Windows PowerShell**

```powershell
python .\prepare_deps.py
Set-Location -LiteralPath .\guoman
.\gradlew.bat -PnoMoonlight compileJava routeRegression
```

**macOS 或 Linux**

```sh
python3 ./prepare_deps.py
cd guoman
./gradlew -PnoMoonlight compileJava routeRegression
```

通过时会看到 `Route regression: 8/8 passed` 和 `BUILD SUCCESSFUL`。这组测试检查章节回退后应重置的状态，以及声望、已学招式、技能槽和收藏能否保留。已缓存 Gradle 及依赖时可以加 `--offline`。

## 完整工程与验收

持有完整测试源码包时，请另解压到空目录。使用包内的 `guoman` 工程和《工程说明.md》运行 `./gradlew -PnoMoonlight build`。该包已经带有四份本地依赖和 Gradle Wrapper，无需再运行此目录的辅助脚本。完整工程内的客户端测试会改动角色和世界，只在临时存档执行。

完整测试版通过 30 项服务端 GameTest。联机检查在同一台电脑上运行两个客户端。七人编队采用测试参与者模拟，未做七人真人联机或长期公开服压力测试。
