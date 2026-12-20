package io.github.x0wlx.vivorecentsclean;

import android.animation.AnimatorSet;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "[VivoRecentsClean]";
    private static final String TARGET_PACKAGE = "com.bbk.launcher2";

    private volatile ClassLoader hookedPluginCl;
    private volatile XSharedPreferences xPrefs;

    private XSharedPreferences getPrefs() {
        XSharedPreferences prefs = xPrefs;
        if (prefs == null) {
            synchronized (this) {
                prefs = xPrefs;
                if (prefs == null) {
                    prefs = new XSharedPreferences(BuildConfig.APPLICATION_ID, Prefs.PREFS_NAME);
                    prefs.makeWorldReadable();
                    xPrefs = prefs;
                }
            }
        }
        return prefs;
    }

    private boolean isHideArrowEnabled() {
        XSharedPreferences prefs = getPrefs();
        if (prefs.hasFileChanged()) {
            prefs.reload();
        }
        return prefs.getBoolean(Prefs.KEY_HIDE_ARROW, Prefs.DEFAULT_HIDE_ARROW);
    }

    private boolean isHideClearAllEnabled() {
        XSharedPreferences prefs = getPrefs();
        if (prefs.hasFileChanged()) {
            prefs.reload();
        }
        return prefs.getBoolean(Prefs.KEY_HIDE_CLEAR_ALL, Prefs.DEFAULT_HIDE_CLEAR_ALL);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET_PACKAGE.equals(lpparam.packageName)) return;

        Class<?> hubClass = XposedHelpers.findClassIfExists(
                "com.android.quickstep.recents.plugin.RecentsPluginHub",
                lpparam.classLoader
        );
        if (hubClass == null) {
            XposedBridge.log(TAG + " RecentsPluginHub not found");
            return;
        }

        // 拦截插件加载，获取动态加载的 com.vivo.recents 独立 ClassLoader
        XposedBridge.hookAllMethods(hubClass, "onPluginLoaded", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (param.args == null || param.args.length == 0 || param.args[0] == null) return;
                ClassLoader pluginCl = param.args[0].getClass().getClassLoader();
                if (pluginCl == null || pluginCl == hookedPluginCl) return;
                hookedPluginCl = pluginCl;

                XposedBridge.log(TAG + " Plugin loaded, installing hooks on " + pluginCl);
                hookTaskLabelArrow(pluginCl);
                hookClearAllButton(pluginCl);
            }
        });
    }

    /**
     * 需求 1：隐藏 TaskLabelView 下拉箭头（支持免重启热重载）
     * 目标：com.vivo.recents.views.TaskLabelView#mIsHideArrow / hideArrow(boolean)
     */
    private void hookTaskLabelArrow(ClassLoader pluginCl) {
        Class<?> labelClass = XposedHelpers.findClassIfExists(
                "com.vivo.recents.views.TaskLabelView",
                pluginCl
        );
        if (labelClass == null) {
            XposedBridge.log(TAG + " TaskLabelView not found");
            return;
        }

        XposedHelpers.findAndHookConstructor(
                labelClass,
                Context.class,
                AttributeSet.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (isHideArrowEnabled()) {
                            XposedHelpers.setBooleanField(param.thisObject, "mIsHideArrow", true);
                        }
                    }
                }
        );

        XposedHelpers.findAndHookMethod(
                labelClass,
                "hideArrow",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isHideArrowEnabled()) {
                            param.args[0] = true;
                        }
                    }
                }
        );

        // 热重载同步：绘制前实时读取开关状态，切换开关后下次进入最近任务立即生效
        XposedHelpers.findAndHookMethod(
                labelClass,
                "onDraw",
                Canvas.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        boolean wantHide = isHideArrowEnabled();
                        boolean current = XposedHelpers.getBooleanField(param.thisObject, "mIsHideArrow");
                        if (current != wantHide) {
                            XposedHelpers.setBooleanField(param.thisObject, "mIsHideArrow", wantHide);
                        }
                    }
                }
        );
    }

    /**
     * 需求 2：隐藏底部一键清除按钮（支持免重启热重载）
     * 目标：com.vivo.recents.actions.SingleLayoutModeBottomActions
     */
    private void hookClearAllButton(ClassLoader pluginCl) {
        Class<?> actionsClass = XposedHelpers.findClassIfExists(
                "com.vivo.recents.actions.SingleLayoutModeBottomActions",
                pluginCl
        );
        if (actionsClass == null) {
            XposedBridge.log(TAG + " SingleLayoutModeBottomActions not found");
            return;
        }

        XposedBridge.hookAllConstructors(actionsClass, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (isHideClearAllEnabled()) {
                    setContainerHidden(param.thisObject, true);
                }
            }
        });

        XposedHelpers.findAndHookMethod(
                actionsClass,
                "setActionsVisibility",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isHideClearAllEnabled()) {
                            setContainerHidden(param.thisObject, true);
                            param.setResult(null);
                        } else {
                            setContainerHidden(param.thisObject, false);
                        }
                    }
                }
        );

        XposedHelpers.findAndHookMethod(
                actionsClass,
                "show",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isHideClearAllEnabled()) {
                            setContainerHidden(param.thisObject, true);
                            param.setResult(null);
                        } else {
                            setContainerHidden(param.thisObject, false);
                        }
                    }
                }
        );

        XposedHelpers.findAndHookMethod(
                actionsClass,
                "getAnimation",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        boolean show = (Boolean) param.args[0];
                        if (show && isHideClearAllEnabled()) {
                            setContainerHidden(param.thisObject, true);
                            AnimatorSet empty = new AnimatorSet();
                            empty.setDuration(0);
                            param.setResult(empty);
                        } else if (show) {
                            setContainerHidden(param.thisObject, false);
                        }
                    }
                }
        );
    }

    private static void setContainerHidden(Object instance, boolean hidden) {
        Object obj = XposedHelpers.getObjectField(instance, "mLayoutContainer");
        if (!(obj instanceof View)) return;
        View container = (View) obj;
        if (hidden) {
            container.setVisibility(View.GONE);
            container.setClickable(false);
        } else {
            container.setClickable(true);
        }
    }
}
