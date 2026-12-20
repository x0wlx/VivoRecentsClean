# OriginOS（橘子系统）后台精简

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE) [![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](LICENSE-MITNC-1.0)

一个用于精简 vivo / iQOO 手机 OriginOS（橘子系统）最近任务界面的 LSPosed 模块，支持隐藏应用名旁的下拉箭头（不会留空白占位）以及底部的一键清除按钮。支持新版 LSPosed 热重载，改完开关下次进后台就能看到效果。

## 使用方法

安装后在 LSPosed 中启用模块，作用域勾选系统桌面（com.bbk.launcher2），首次启用后重启一次桌面即可。

## 兼容性

仅在 vivo OriginOS（橘子系统）5 的系统桌面上测试通过，其他版本（包括更高版本）及 iQOO 机型暂未测试，不保证可用。

## 实现说明

1. **隐藏应用名下拉箭头**：Hook `RecentsPluginHub#onPluginLoaded` 获取插件 `ClassLoader`，控制 `com.vivo.recents.views.TaskLabelView#mIsHideArrow` / `hideArrow(boolean)`，同时释放箭头占位宽度。
2. **隐藏底部一键清除按钮**：Hook `com.vivo.recents.actions.SingleLayoutModeBottomActions` 的构造、`setActionsVisibility`、`show`、`getAnimation`。
3. **新版 LSPosed 热重载**：启用 `xposedsharedprefs=true`（`xposedminversion=93`）与 `XSharedPreferences` 实时重载，在模块界面切换开关后下次进入最近任务即时生效，无需重启桌面。

## 使用 GitHub Actions 自动编译

将本目录全部文件推送到 GitHub 仓库后，GitHub Actions（`.github/workflows/build.yml`）会自动使用 Gradle 8.10.2 + JDK 17 构建，并在 **Actions -> Artifacts** 中产出可直接安装的 `VivoRecentsClean-release` APK。

## 开源与免责

项目主要基于 GPL-3.0 协议开源，同时提供 MITNC-1.0（MIT + NO CLAUDE）作为备选协议，双协议二选一（GPL-3.0 OR MITNC-1.0），任选其一遵守即可。协议全文见 [LICENSE](LICENSE)（GPL-3.0）与 [LICENSE-MITNC-1.0](LICENSE-MITNC-1.0)。源码：https://github.com/x0wlx/VivoRecentsClean

本模块与 vivo / iQOO / OriginOS（橘子系统）官方无关，请自行承担使用风险。Hook 目标为系统桌面内部实现，系统更新后可能失效；使用前请自行评估风险，作者不对使用本模块造成的任何问题负责。
