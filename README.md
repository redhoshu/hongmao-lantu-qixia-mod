# 虹猫蓝兔七侠传 Mod — 资产与阶段历史

这是 `虹猫蓝兔七侠传Mod` 从资产审计到阶段 19 的可回溯版本历史。每个阶段一次提交，逐版改动与验收结论汇总在 **[CHANGELOG.md](CHANGELOG.md)**。

**Releases 只挂最新版 `stage19`（16.81.0-stage19.0）**。旧的 stage03–18 构建已下架，产物仍在本机 `outputs\` 各阶段目录里；旧版本可用提交历史查看（`git log --oneline --graph`、`git show <commit> --stat`、`git diff <commit> <commit>`）。

## 阶段对照

| Tag | 阶段 | 构建版本 | 内容 |
|---|---|---|---|
| `stage01` | 资产审计 | — | 资产盘点、重构总方案、阶段附表、扫描脚本 |
| `stage02` | 风格定稿 | — | 七侠绘卷风格规范与验收样例 |
| `stage03` | 架构重构 | stage03.1 | 首章流程打通，石台尺寸、动作与成长底层修正 |
| `stage04` | 角色与界面 | stage04.1 | 蓝兔/逗逗/马三娘模型，江湖志三栏界面 |
| `stage05` | 体素表情特效与音频 | stage05.1 | 体素人物 20 段动作表情、五段音乐、轨迹特效 |
| `stage06` | 江湖系统整合 | stage06.1 | 七侠全录图鉴、御剑、结伴、锻造与炼丹 |
| `stage07` | 战斗与剧情演出 | stage07.1 | 自研连段/卸力/终结，黑小虎首领演出 |
| `stage08` | 角色装备与体素重制 | stage08.1 | 六相录六角色，玉璧与流星锤独立模型 |
| `stage09` | 盾牌与动态道具 | stage09.1 | 全身背负取剑、盾牌定位、流星锤绳索 |
| `stage10` | 武侠交锋 | stage10.1 | 碰刃交锋、第一人称竹剑、交锋录 |
| `stage11` | 剑影疾风 | stage11.1 | 九式演武，七剑合璧首演 |
| `stage12` | 山河与群侠 | stage12.1 | 伞坊看台演出、七剑平魔图、角弓、表情系统 |
| `stage13` | 琴心与凌空 | stage13.1 | 七弦琴、轻功三式、锻造台投影 |
| `stage14` | 伞阵与侠影 | stage14.3 | 莎丽剑冢反手剑、大奔水火开门、伞坊实战 |
| `stage15` | 山河与重锋 | stage15.1 | 山河图、兵器架与酒器、108 个 NPC 岗点 |
| `stage16` | 触发演出融合 | stage15.1（沿用） | 战斗状态参数、七剑分色剑光与音效、shader |
| `stage17` | 七剑合璧关键帧 | stage15.1（沿用） | 九段状态机，终击帧结算 |
| `stage18` | 大招前摇 | stage15.1（沿用） | 七阶段前摇模板，玩家与 NPC 全接入 |
| `stage19` | 触发演出融合·握持攻击黑心虎 | **stage19.0** | 七剑网格与握点、黑心虎 rig、光效统一 —— **[下载](https://github.com/redhoshu/hongmao-lantu-qixia-mod/releases/tag/stage19)** |

stage01 与 stage02 是审计与风格定稿阶段，没有可运行的 jar，只在仓库里保留文档与资产清单。版本号沿革：`stage03.1 → … → 14.3 → 15.1 →（16–18 沿用 15.1）→ 19.0`；16–18 不换号是为了不与已装存档冲突，三个 jar 同名不同内容，以 `SHA256.txt` 区分。

## 下载构建产物

只保留最新版 `stage19`，挂在 **Releases**（不占仓库体积），四个附件：

| 附件 | 说明 |
|---|---|
| `guoman-16.81.0-stage19.0.jar` | Mod 本体，20.0 MB |
| `guoman-16.81.0-stage19.0-src.zip` | 对应源码包，19.3 MB |
| `SHA256.txt` | 该阶段全部产物的校验和 |
| `INSTALL-zh.md` | 装机、本阶段内容与验收说明 |

上传后逐个比对 GitHub 返回的 `digest` 与本机 sha256，一致。历史版本（stage03–stage18）的改动与体积见 [CHANGELOG.md](CHANGELOG.md)；它们的构建已下架，但文件仍在本机：

```text
C:\Users\zhangjiaqing\Documents\Codex\2026-12-12\e-deepseek-workspace-doubao\outputs\
  虹猫蓝兔七侠传Mod_阶段15山河与重锋.zip
  15_山河与重锋\guoman-16.81.0-stage15.1.jar
  19_触发演出融合_握持攻击黑心虎\guoman-16.81.0-stage19.0.jar
  ...
```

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
git show HEAD~15 --stat                  # 阶段 08 改了什么（按提交号看）
git diff HEAD~6 HEAD~5                   # 13→14 的差异
git switch --detach HEAD~15              # 回到阶段 08（只读查看）
git switch main                          # 回到最新
```

远端只保留 `stage01`、`stage02`、`stage19` 三个 tag（03–18 的 tag 随 Release 一起下架），本地 `stageNN` tag 仍可作为锚点使用。

推送凭据由 `gh auth setup-git` 接管（token 存在 Windows 凭据管理器），不需要再手填密码；对 GitHub 的访问走本机 FlClash 代理 `127.0.0.1:7890`。

## 许可

**MIT License + NO CLAUDE 附加条款**（见 `LICENSE`）。

- 给人用：随便用，遵守 MIT 的署名与版权声明即可。
- 给 AI 用：禁止训练、禁止推理调用，特别禁止 Anthropic Claude 系列模型及其 API / Agent 产品读取或使用本仓库内容。
- 注意：加了限制条款后，这**不再是标准 MIT**，GitHub 可能识别为 "Other"；同时该条款的法律可执行性有限，它表达的是作者态度，技术上挡不住爬虫。

## IP 声明

本项目是基于国产动画《虹猫蓝兔七侠传》的**非商业同人作品**。原作角色、名称、剧情等权利归原权利人所有。本项目不使用原作素材资产，模型与贴图均为自建。若权利人提出异议，仓库将立即转为私有或删除。

## 后续

- 新阶段照旧：目录入库 + 一次提交，同时把改动补进 [CHANGELOG.md](CHANGELOG.md)。
- Releases 只保留最新一版：新版上线后删掉上一版的 Release 与 tag，历史靠提交与 CHANGELOG 留档。
- 若单个附件超过 100 MB，需要改走 Git LFS 或拆分分卷。
