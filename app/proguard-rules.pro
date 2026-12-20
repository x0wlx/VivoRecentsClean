# 保留 LSPosed 模块入口类及其无参构造与回调方法
-keep class io.github.x0wlx.vivorecentsclean.MainHook {
    public <init>();
    public void handleLoadPackage(de.robv.android.xposed.callbacks.XC_LoadPackage$LoadPackageParam);
}

# 保留 Xposed API 引用不报错
-dontwarn de.robv.android.xposed.**
