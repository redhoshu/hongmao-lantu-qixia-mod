# 虹猫蓝兔七侠传 Mod — 资产与阶段历史

这是 `虹猫蓝兔七侠传Mod` 从资产审计到阶段 19 的可回溯版本历史。每个阶段一次提交、一个 tag，可直接回到任何一期看当时的状态。

## 阶段对照

| Tag | 阶段 | 内容 | 下载 |
|---|---|---|---|
| `stage01` | 资产审计 | 资产盘点、重构总方案、阶段附表、扫描脚本 | — |
| `stage02` | 风格定稿 | 风格样册 | — |
| `stage03` | 架构重构 | 工程骨架 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage03) |
| `stage04` | 角色与界面 | 角色、界面 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage04) |
| `stage05` | 体素表情特效与音频 | 表情、特效、音频 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage05) |
| `stage06` | 江湖系统整合 | 江湖系统 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage06) |
| `stage07` | 战斗与剧情演出 | 战斗、剧情演出 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage07) |
| `stage08` | 角色装备与体素重制 | 六相录、装备、体素重制 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage08) |
| `stage09` | 盾牌与动态道具 | 盾牌、动态道具 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage09) |
| `stage10` | 武侠交锋 | 交锋玩法 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage10) |
| `stage11` | 剑影疾风 | 剑招 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage11) |
| `stage12` | 山河与群侠 | 地图、群侠 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage12) |
| `stage13` | 琴心与凌空 | 琴艺、轻功 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage13) |
| `stage14` | 伞阵与侠影 | 伞坊、反手剑、角弓、结伴 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage14) |
| `stage15` | 山河与重锋 | 山河图、兵器架、酒器、NPC 刷新 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage15) |
| `stage16` | 触发演出融合 | 蓄力/格挡/招架/硬直/破势、七剑分色剑光与音效、shader 与参数资料 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage16) |
| `stage17` | 七剑合璧关键帧 | 九段状态机、终击帧结算、按视频整理的关键帧表 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage17) |
| `stage18` | 大招前摇 | 七阶段前摇模板，玩家与 NPC 全角色接入、可取消 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage18) |
| `stage19` | 触发演出融合·握持攻击黑心虎 | 七剑网格与握点、黑心虎独立 rig、光效统一、56/56 物品板验收 | [下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage19) |

stage01 与 stage02 是审计与风格定稿阶段，没有可运行的 jar，只在仓库里保留文档与资产清单。

## 下载构建产物

阶段 03–19 共 17 个可运行构建全部挂在 **Releases**（不占仓库体积），每个 Release 固定四个附件：

| 附件 | 说明 |
|---|---|
| `guoman-16.81.0-stageNN.x.jar` | Mod 本体 |
| `guoman-16.81.0-stageNN.x-src.zip` | 对应源码包 |
| `SHA256SUMS.txt` / `SHA256.txt` | 该阶段全部产物的校验和 |
| `STAGE-NOTES-zh.md` / `INSTALL-zh.md` | 该阶段的装机、试玩与验收说明 |

全部 34 个 jar / zip 已按登记值逐个比对 GitHub 侧的 sha256，结果一致。各阶段体积：

| 阶段 | jar | 源码包 | 阶段 | jar | 源码包 |
|---|---|---|---|---|---|
| 03 | 26.7 MB | 28.0 MB | 10 | 13.4 MB | 15.3 MB |
| 04 | 27.6 MB | 28.9 MB | 11 | 13.5 MB | 15.3 MB |
| 05 | 28.1 MB | 29.4 MB | 12 | 15.1 MB | 16.9 MB |
| 06 | 33.9 MB | 35.2 MB | 13 | 15.2 MB | 17.0 MB |
| 07 | 34.0 MB | 35.2 MB | 14 | 15.7 MB | 17.4 MB |
| 08 | 34.1 MB | 35.9 MB | 15 | 17.3 MB | 18.9 MB |
| 09 | 34.1 MB | 36.0 MB | 16 | 20.0 MB | 21.9 MB |
| | | | 17 | 20.0 MB | 21.9 MB |
| | | | 18 | 20.0 MB | 21.9 MB |
| | | | 19 | 20.0 MB | 19.3 MB |

阶段 16–18 的构建沿用了 `stage15.1` 版本文案（避免与已装存档冲突），文件名相同但内容各不相同，靠 `SHA256.txt` 区分；阶段 19 起版本号改为 `stage19.0`。

各阶段目录里的附加素材（可编辑模型、实机原图等 zip）没有上传，仍只在本机。

阶段 19 目录额外收了三块：`验收记录/`（动效板、逐帧图与两份 QA 日志，日志是 `.gitignore` 白名单里唯一放行的）、根目录的 `19_特效重构_backup/`（光效重构前的 `fx` / shader / 纹理源码备份）、以及 `要求实现内容_源码审计.md`（对照《要求实现内容.txt》的完成度审计）。

## 不放进仓库的东西

构建产物不入库（见 `.gitignore`）：`*.jar`、`*.zip`、`build/`、`run/`、`.gradle/`。

原始阶段的 jar 与源码包仍在：

```
C:\Users\zhangjiaqing\Documents\Codex\2026-12-12\e-deepseek-workspace-doubao\outputs\
  虹猫蓝兔七侠传Mod_阶段15山河与重锋.zip
  15_山河与重锋\guoman-16.81.0-stage15.1.jar
  ...
```

## 常用命令

git 与 gh 都是便携版，目录已加入用户 PATH（新开的终端直接可用）：

```powershell
cd 'E:\deepseek-workspace\虹猫蓝兔七侠传git文件'

git log --oneline --decorate --graph     # 19 个阶段一览
git show stage08 --stat                  # 阶段 08 改了什么
git diff stage13 stage14                 # 13→14 的差异
git checkout stage08                     # 回到阶段 08（只读查看）
git switch main                          # 回到最新
```

推送凭据由 `gh auth setup-git` 接管（token 存在 Windows 凭据管理器），不需要再手填密码；对 GitHub 的访问走本机 FlClash 代理 `127.0.0.1:7890`。

## 许可

**MIT License + NO CLAUDE 附加条款**（见 `LICENSE`）。

- 给人用：随便用，遵守 MIT 的署名与版权声明即可。
- 给 AI 用：禁止训练、禁止推理调用，特别禁止 Anthropic Claude 系列模型及其 API / Agent 产品读取或使用本仓库内容。
- 注意：加了限制条款后，这**不再是标准 MIT**，GitHub 可能识别为 "Other"；同时该条款的法律可执行性有限，它表达的是作者态度，技术上挡不住爬虫。

## IP 声明

本项目是基于国产动画《虹猫蓝兔七侠传》的**非商业同人作品**。原作角色、名称、剧情等权利归原权利人所有。本项目不使用原作素材资产，模型与贴图均为自建。若权利人提出异议，仓库将立即转为私有或删除。

## 后续

- 阶段 20 之后继续按同样方式：目录入库 + 一次提交 + 一个 `stageNN` tag + 一个 Release 挂 jar 与源码包。
- 若单个附件超过 100 MB，需要改走 Git LFS 或拆分分卷。
