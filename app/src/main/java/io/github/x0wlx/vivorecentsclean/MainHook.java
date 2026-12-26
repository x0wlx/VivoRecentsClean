package io.github.x0wlx.vivorecentsclean;

import android.animation.AnimatorSet;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * libxposed API 102 entry. Scope: com.bbk.launcher2.
 * Switches are read from the module app's world-readable shared_prefs XML,
 * re-parsed when the file changes, so toggles apply without restarting.
 */
public final class MainHook extends XposedModule {

    private static final String TARGET_PACKAGE = "com.bbk.launcher2";
    private static final File PREFS_FILE = new File(
            "/data/user/0/io.github.x0wlx.vivorecentsclean/shared_prefs/"
                    + Prefs.PREFS_NAME + ".xml");

    private volatile ClassLoader hookedPluginCl;
    private volatile long prefsMtime = -1;
    private volatile boolean hideArrow = Prefs.DEFAULT_HIDE_ARROW;
    private volatile boolean hideClearAll = Prefs.DEFAULT_HIDE_CLEAR_ALL;

    private void refreshPrefs() {
        long mtime = PREFS_FILE.lastModified();
        if (mtime == prefsMtime) return;
        prefsMtime = mtime;
        try {
            String xml = new String(Files.readAllBytes(PREFS_FILE.toPath()), StandardCharsets.UTF_8);
            hideArrow = parseBoolean(xml, Prefs.KEY_HIDE_ARROW, Prefs.DEFAULT_HIDE_ARROW);
            hideClearAll = parseBoolean(xml, Prefs.KEY_HIDE_CLEAR_ALL, Prefs.DEFAULT_HIDE_CLEAR_ALL);
        } catch (Throwable ignored) {
        }
    }

    private static boolean parseBoolean(String xml, String key, boolean fallback) {
        int i = xml.indexOf("name=\"" + key + "\"");
        if (i < 0) return fallback;
        int v = xml.indexOf("value=\"", i);
        if (v < 0) return fallback;
        return xml.startsWith("true", v + 7);
    }

    private boolean isHideArrowEnabled() {
        refreshPrefs();
        return hideArrow;
    }

    private boolean isHideClearAllEnabled() {
        refreshPrefs();
        return hideClearAll;
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!TARGET_PACKAGE.equals(param.getPackageName())) return;
        Class<?> hubClass = findClass(
                "com.android.quickstep.recents.plugin.RecentsPluginHub",
                param.getClassLoader());
        if (hubClass == null) return;
        for (Method m : hubClass.getDeclaredMethods()) {
            if (!m.getName().equals("onPluginLoaded")) continue;
            hook(m).intercept(chain -> {
                Object result = chain.proceed();
                List<Object> args = chain.getArgs();
                if (!args.isEmpty() && args.get(0) != null) {
                    ClassLoader pluginCl = args.get(0).getClass().getClassLoader();
                    if (pluginCl != null && pluginCl != hookedPluginCl) {
                        hookedPluginCl = pluginCl;
                        hookTaskLabelArrow(pluginCl);
                        hookClearAllButton(pluginCl);
                    }
                }
                return result;
            });
        }
    }

    private void hookTaskLabelArrow(ClassLoader pluginCl) {
        Class<?> labelClass = findClass("com.vivo.recents.views.TaskLabelView", pluginCl);
        if (labelClass == null) return;
        try {
            Constructor<?> ctor = labelClass.getDeclaredConstructor(Context.class, AttributeSet.class);
            hook(ctor).intercept(chain -> {
                Object result = chain.proceed();
                if (isHideArrowEnabled()) {
                    setBooleanField(chain.getThisObject(), "mIsHideArrow", true);
                }
                return result;
            });
        } catch (Throwable ignored) {
        }
        hookMethod(labelClass, "hideArrow", boolean.class, chain -> {
            if (isHideArrowEnabled()) {
                return chain.proceed(new Object[]{true});
            }
            return chain.proceed();
        });
        hookMethod(labelClass, "onDraw", Canvas.class, chain -> {
            boolean wantHide = isHideArrowEnabled();
            Object self = chain.getThisObject();
            if (getBooleanField(self, "mIsHideArrow") != wantHide) {
                setBooleanField(self, "mIsHideArrow", wantHide);
            }
            return chain.proceed();
        });
    }

    private void hookClearAllButton(ClassLoader pluginCl) {
        Class<?> actionsClass = findClass(
                "com.vivo.recents.actions.SingleLayoutModeBottomActions", pluginCl);
        if (actionsClass == null) return;
        for (Constructor<?> ctor : actionsClass.getDeclaredConstructors()) {
            hook(ctor).intercept(chain -> {
                Object result = chain.proceed();
                if (isHideClearAllEnabled()) {
                    setContainerHidden(chain.getThisObject(), true);
                }
                return result;
            });
        }
        XposedInterface.Hooker visibilityHooker = chain -> {
            if (isHideClearAllEnabled()) {
                setContainerHidden(chain.getThisObject(), true);
                return null;
            }
            setContainerHidden(chain.getThisObject(), false);
            return chain.proceed();
        };
        hookMethod(actionsClass, "setActionsVisibility", boolean.class, visibilityHooker);
        hookMethod(actionsClass, "show", boolean.class, visibilityHooker);
        hookMethod(actionsClass, "getAnimation", boolean.class, chain -> {
            boolean show = (Boolean) chain.getArgs().get(0);
            if (show && isHideClearAllEnabled()) {
                setContainerHidden(chain.getThisObject(), true);
                AnimatorSet empty = new AnimatorSet();
                empty.setDuration(0);
                return empty;
            }
            if (show) setContainerHidden(chain.getThisObject(), false);
            return chain.proceed();
        });
    }

    private void hookMethod(Class<?> clazz, String name, Class<?> paramType,
                            XposedInterface.Hooker hooker) {
        try {
            Method m = clazz.getDeclaredMethod(name, paramType);
            hook(m).intercept(hooker);
        } catch (Throwable ignored) {
        }
    }

    private static Class<?> findClass(String name, ClassLoader cl) {
        try {
            return Class.forName(name, false, cl);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field findField(Object obj, String name) throws Exception {
        Class<?> c = obj.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static boolean getBooleanField(Object obj, String name) {
        try {
            return findField(obj, name).getBoolean(obj);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setBooleanField(Object obj, String name, boolean value) {
        try {
            findField(obj, name).setBoolean(obj, value);
        } catch (Throwable ignored) {
        }
    }

    private static void setContainerHidden(Object instance, boolean hidden) {
        try {
            Object obj = findField(instance, "mLayoutContainer").get(instance);
            if (!(obj instanceof View)) return;
            View container = (View) obj;
            if (hidden) {
                container.setVisibility(View.GONE);
                container.setClickable(false);
            } else {
                container.setClickable(true);
            }
        } catch (Throwable ignored) {
        }
    }
}
