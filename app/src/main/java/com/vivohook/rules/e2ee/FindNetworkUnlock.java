package com.vivohook.rules.e2ee;

import android.content.Context;

import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** com.vivo.e2ee：查找网络的设备信用风控。 */
public class FindNetworkUnlock extends BaseHook {

    private static final String CLS_CREDIT =
            "com.vivo.e2ee.base.devicesafe.devicecredit.DeviceCreditManager";

    @Override
    public void init() {
        Class<?> manager = findClassIfExists(CLS_CREDIT);
        if (manager == null) {
            logW("DeviceCreditManager not found");
            return;
        }
        for (Method m : manager.getDeclaredMethods()) {
            if (!"getCredit".equals(m.getName()) || m.getParameterCount() != 2) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p[0] != Context.class) continue;
            hook(m, chain -> {
                Object listener = chain.getArg(1);
                if (listener != null) {
                    try {
                        Method onResult = listener.getClass().getMethod("onResult", int.class);
                        onResult.setAccessible(true);
                        onResult.invoke(listener, 0);
                        log("device credit -> 0");
                    } catch (Throwable t) {
                        logW("credit callback failed: " + t);
                    }
                }
                return null;
            });
            log("find network credit hook installed");
            return;
        }
        logW("getCredit(Context, listener) not found");
    }
}
