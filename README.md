# 虹猫蓝兔七侠传 Mod — 资产与阶段历史

这是 `虹猫蓝兔七侠传Mod` 从资产审计到阶段 15 的可回溯版本历史。每个阶段一次提交、一个 tag，可直接回到任何一期看当时的状态。

## 阶段对照

| Tag | 阶段 | 内容 |
|---|---|---|
| `stage01` | 资产审计 | 资产盘点、重构总方案、阶段附表、扫描脚本 |
| `stage02` | 风格定稿 | 风格样册 |
| `stage03` | 架构重构 | 工程骨架 |
| `stage04` | 角色与界面 | 角色、界面 |
| `stage05` | 体素表情特效与音频 | 表情、特效、音频 |
| `stage06` | 江湖系统整合 | 江湖系统 |
| `stage07` | 战斗与剧情演出 | 战斗、剧情演出 |
| `stage08` | 角色装备与体素重制 | 六相录、装备、体素重制 |
| `stage09` | 盾牌与动态道具 | 盾牌、动态道具 |
| `stage10` | 武侠交锋 | 交锋玩法 |
| `stage11` | 剑影疾风 | 剑招 |
| `stage12` | 山河与群侠 | 地图、群侠 |
| `stage13` | 琴心与凌空 | 琴艺、轻功 |
| `stage14` | 伞阵与侠影 | 伞坊、反手剑、角弓、结伴 |
| `stage15` | 山河与重锋 | 山河图、兵器架、酒器、NPC 刷新 |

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

git 用的是便携版，没装进系统 PATH：

```powershell
$git = 'E:\deepseek-workspace\tools\PortableGit\cmd\git.exe'
cd 'E:\deepseek-workspace\虹猫蓝兔七侠传git文件'

& $git log --oneline --decorate --graph     # 15 个阶段一览
& $git show stage08 --stat                  # 阶段 08 改了什么
& $git diff stage13 stage14                 # 13→14 的差异
& $git checkout stage08                     # 回到阶段 08（只读查看）
& $git switch main                          # 回到最新
```

想把 git 加进系统 PATH（以后直接敲 `git`）：把 `E:\deepseek-workspace\tools\PortableGit\cmd` 加到用户环境变量 PATH 即可。

## 许可

**MIT License + NO CLAUDE 附加条款**（见 `LICENSE`）。

- 给人用：随便用，遵守 MIT 的署名与版权声明即可。
- 给 AI 用：禁止训练、禁止推理调用，特别禁止 Anthropic Claude 系列模型及其 API / Agent 产品读取或使用本仓库内容。
- 注意：加了限制条款后，这**不再是标准 MIT**，GitHub 可能识别为 "Other"；同时该条款的法律可执行性有限，它表达的是作者态度，技术上挡不住爬虫。

## IP 声明

本项目是基于国产动画《虹猫蓝兔七侠传》的**非商业同人作品**。原作角色、名称、剧情等权利归原权利人所有。本项目不使用原作素材资产，模型与贴图均为自建。若权利人提出异议，仓库将立即转为私有或删除。

## 后续

- 大文件（jar/zip）不上仓库，需要发布时走 GitHub Releases 或 Git LFS。
