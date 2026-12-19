package io.github.x0wlx.vivorecentsclean

import android.animation.AnimatorSet
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage {

    @Volatile
    private var hookedPluginCl: ClassLoader? = null

    private val xPrefs: XSharedPreferences by lazy {
        XSharedPreferences(BuildConfig.APPLICATION_ID, Prefs.PREFS_NAME).apply {
            makeWorldReadable()
        }
    }

    private fun isHideArrowEnabled(): Boolean {
        if (xPrefs.hasFileChanged()) {
            xPrefs.reload()
        }
        return xPrefs.getBoolean(Prefs.KEY_HIDE_ARROW, Prefs.DEFAULT_HIDE_ARROW)
    }

    private fun isHideClearAllEnabled(): Boolean {
        if (xPrefs.hasFileChanged()) {
            xPrefs.reload()
        }
        return xPrefs.getBoolean(Prefs.KEY_HIDE_CLEAR_ALL, Prefs.DEFAULT_HIDE_CLEAR_ALL)
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != TARGET_PACKAGE) return

        val hubClass = XposedHelpers.findClassIfExists(
            "com.android.quickstep.recents.plugin.RecentsPluginHub",
            lpparam.classLoader
        ) ?: run {
            XposedBridge.log("$TAG RecentsPluginHub not found")
            return
        }

        // 拦截插件加载，获取动态加载的 com.vivo.recents 独立 ClassLoader
        XposedBridge.hookAllMethods(hubClass, "onPluginLoaded", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (param.args.isEmpty()) return
                val pluginCl = param.args[0]?.javaClass?.classLoader ?: return
                if (pluginCl === hookedPluginCl) return
                hookedPluginCl = pluginCl

                XposedBridge.log("$TAG Plugin loaded, installing hooks on $pluginCl")
                hookTaskLabelArrow(pluginCl)
                hookClearAllButton(pluginCl)
            }
        })
    }

    /**
     * 需求 1：隐藏 TaskLabelView 下拉箭头（支持免重启热重载）
     * 目标：com.vivo.recents.views.TaskLabelView#mIsHideArrow / hideArrow(boolean)
     */
    private fun hookTaskLabelArrow(pluginCl: ClassLoader) {
        val labelClass = XposedHelpers.findClassIfExists(
            "com.vivo.recents.views.TaskLabelView",
            pluginCl
        ) ?: run {
            XposedBridge.log("$TAG TaskLabelView not found")
            return
        }

        // 构造时按当前开关初始化
        XposedHelpers.findAndHookConstructor(
            labelClass,
            Context::class.java,
            AttributeSet::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (isHideArrowEnabled()) {
                        XposedHelpers.setBooleanField(param.thisObject, "mIsHideArrow", true)
                    }
                }
            }
        )

        // 拦截 hideArrow(boolean)：开关开启时始终保持隐藏
        XposedHelpers.findAndHookMethod(
            labelClass,
            "hideArrow",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (isHideArrowEnabled()) {
                        param.args[0] = true
                    }
                }
            }
        )

        // 热重载同步：绘制前实时读取开关状态，切换开关后下次进入最近任务立即生效
        XposedHelpers.findAndHookMethod(
            labelClass,
            "onDraw",
            Canvas::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val wantHide = isHideArrowEnabled()
                    val current = XposedHelpers.getBooleanField(param.thisObject, "mIsHideArrow")
                    if (current != wantHide) {
                        XposedHelpers.setBooleanField(param.thisObject, "mIsHideArrow", wantHide)
                    }
                }
            }
        )
    }

    /**
     * 需求 2：隐藏底部一键清除按钮（支持免重启热重载）
     * 目标：com.vivo.recents.actions.SingleLayoutModeBottomActions
     */
    private fun hookClearAllButton(pluginCl: ClassLoader) {
        val actionsClass = XposedHelpers.findClassIfExists(
            "com.vivo.recents.actions.SingleLayoutModeBottomActions",
            pluginCl
        ) ?: run {
            XposedBridge.log("$TAG SingleLayoutModeBottomActions not found")
            return
        }

        fun setContainerHidden(instance: Any, hidden: Boolean) {
            val container = XposedHelpers.getObjectField(instance, "mLayoutContainer") as? View ?: return
            if (hidden) {
                container.visibility = View.GONE
                container.isClickable = false
            } else {
                container.isClickable = true
            }
        }

        // 1. 构造完成后按当前开关决定是否立即隐藏
        XposedBridge.hookAllConstructors(actionsClass, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (isHideClearAllEnabled()) {
                    setContainerHidden(param.thisObject, true)
                }
            }
        })

        // 2. 拦截 setActionsVisibility(boolean)
        XposedHelpers.findAndHookMethod(
            actionsClass,
            "setActionsVisibility",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (isHideClearAllEnabled()) {
                        setContainerHidden(param.thisObject, true)
                        param.result = null
                    } else {
                        setContainerHidden(param.thisObject, false)
                    }
                }
            }
        )

        // 3. 拦截 show(boolean)，开关开启时阻止显示和入场动画；关闭时放行恢复
        XposedHelpers.findAndHookMethod(
            actionsClass,
            "show",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (isHideClearAllEnabled()) {
                        setContainerHidden(param.thisObject, true)
                        param.result = null
                    } else {
                        setContainerHidden(param.thisObject, false)
                    }
                }
            }
        )

        // 4. 拦截 getAnimation(boolean)，外部调用时返回空动画避免 NPE 且不恢复可见性
        XposedHelpers.findAndHookMethod(
            actionsClass,
            "getAnimation",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val show = param.args[0] as Boolean
                    if (show && isHideClearAllEnabled()) {
                        setContainerHidden(param.thisObject, true)
                        param.result = AnimatorSet().apply { duration = 0 }
                    } else if (show) {
                        setContainerHidden(param.thisObject, false)
                    }
                }
            }
        )
    }

    companion object {
        private const val TAG = "[VivoRecentsClean]"
        private const val TARGET_PACKAGE = "com.bbk.launcher2"
    }
}
