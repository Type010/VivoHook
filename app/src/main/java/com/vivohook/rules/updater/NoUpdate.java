package com.vivohook.rules.updater;

import android.app.Notification;

import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** 系统升级：检查更新直接显示“已是最新”，并丢弃升级通知。 */
public class NoUpdate extends BaseHook {

    @Override
    public void init() {
        Class<?> presenter = findClassIfExists("com.bbk.updater.ui.UpdatePresenter");
        if (presenter == null) return;

        for (Method m : presenter.getDeclaredMethods()) {
            if (!"checkUpdate".equals(m.getName()) || m.getParameterCount() != 0) continue;
            hook(m, chain -> {
                if (showUpToDate(chain.getThisObject())) {
                    log("updater: shown as up-to-date");
                    return null;
                }
                return chain.proceed();
            });
            log("updater hook checkUpdate");
        }

        for (Method m : presenter.getDeclaredMethods()) {
            if (!"onCheckEvent".equals(m.getName()) || m.getParameterCount() != 1) continue;
            hook(m, chain -> {
                Object event = chain.getArg(0);
                if (isNewVersionEvent(event) && showUpToDate(chain.getThisObject())) {
                    log("updater: new-version event -> up-to-date");
                    return null;
                }
                return chain.proceed();
            });
            log("updater hook onCheckEvent");
        }

        blockNotifications();
    }

    private boolean showUpToDate(Object presenter) {
        try {
            Object view = presenter.getClass().getMethod("getMvpView").invoke(presenter);
            if (view == null) return false;
            Class<?> viewApi = findClass("com.bbk.updater.ui.UpdateView");
            Class<?> statusCls = findClass(
                    "com.bbk.updater.ui.widget.CheckIndicatorView$CheckIndicatorStatus");
            Object upToDate = null;
            for (Object e : statusCls.getEnumConstants()) {
                if ("UP_TO_DATE".equals(((Enum<?>) e).name())) {
                    upToDate = e;
                    break;
                }
            }
            if (upToDate == null) return false;
            viewApi.getMethod("changeToNoVersion").invoke(view);
            viewApi.getMethod("setCheckIndicatorStatus", statusCls).invoke(view, upToDate);
            return true;
        } catch (Throwable t) {
            logW("updater up-to-date: " + t);
            return false;
        }
    }

    private static boolean isNewVersionEvent(Object event) {
        if (event == null) return false;
        try {
            Object id = event.getClass().getMethod("getEventId").invoke(event);
            return id instanceof Integer && ((Integer) id) == 16;
        } catch (Throwable t) {
            return false;
        }
    }

    private void blockNotifications() {
        Class<?> nm = findClassIfExists("android.app.NotificationManager");
        if (nm == null) return;
        for (Method m : nm.getDeclaredMethods()) {
            if (!"notify".equals(m.getName())) continue;
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length < 2 || pt[pt.length - 1] != Notification.class) continue;
            hook(m, chain -> {
                log("updater notification dropped");
                return null;
            });
        }
    }
}
