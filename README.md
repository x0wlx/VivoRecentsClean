# VivoRecentsClean

极简 OriginOS 最近任务（`com.bbk.launcher2` + `com.vivo.recents`）LSPosed 模块：

1. **隐藏应用名下拉箭头**：Hook `RecentsPluginHub#onPluginLoaded` 获取插件 `ClassLoader`，控制 `com.vivo.recents.views.TaskLabelView#mIsHideArrow` / `hideArrow(boolean)`，同时释放箭头占位宽度。
2. **隐藏底部一键清除按钮**：Hook `com.vivo.recents.actions.SingleLayoutModeBottomActions` 的构造、`setActionsVisibility`、`show`、`getAnimation`。
3. **新版 LSPosed 热重载**：启用 `xposedsharedprefs=true`（`xposedminversion=93`）与 `XSharedPreferences` 实时重载，在模块界面切换开关后下次进入最近任务即时生效，无需重启桌面。


> **兼容性说明**：本模块针对 OriginOS（橘子系统），仅在 OriginOS 15 版本的系统桌面上测试过；橘子 5 以上版本不保证有用，其他版本也不保证能用，Hook 点可能随系统更新失效。

## 使用 GitHub Actions 自动编译

将本目录全部文件推送到 GitHub 仓库后，GitHub Actions（`.github/workflows/build.yml`）会自动使用 Gradle 8.10.2 + JDK 17 构建，并在 **Actions -> Artifacts** 中产出可直接安装的 `VivoRecentsClean-release` APK。

## 启用方式

1. 安装构建好的 APK；
2. 在 LSPosed 中启用「最近任务精简」，作用域勾选 **系统桌面 (`com.bbk.launcher2`)**；
3. 首次启用后重启一次「系统桌面」，之后在模块界面切换开关即可即时生效。

## 开源声明

本项目以 [GNU General Public License v3.0](LICENSE) 开源。你可以自由使用、修改和分发本项目，但分发修改版时须同样以 GPL-3.0 开源并附带源码。

本模块为个人学习与自用作品，与 vivo / OriginOS 官方无关。Hook 目标为系统桌面内部实现，系统更新后可能失效；使用前请自行评估风险，作者不对使用本模块造成的任何问题负责。
