package dev.despotes.common.focus;

import com.mojang.blaze3d.platform.Window;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * OS window focus control that never grabs the user's focus.
 *
 * <p>Window lifecycle is backend-tolerant: older / modded 26.x runtimes expose a GLFW
 * window handle through {@code getWindow()} or a private {@code handle} field, while
 * 26.4.1+ replaced GLFW with SDL3 ({@code Window.handle()}). GLFW and SDL classes are
 * resolved reflectively so the common module still loads on runtimes that only ship one
 * of the two backends.
 */
public final class WindowControl {

    private static volatile boolean initialized;
    private static volatile Method minimize;
    private static volatile Method restore;

    private WindowControl() {
    }

    public static void setMinimized(Window window, boolean minimized) {
        long handle = windowHandle(window);
        if (handle == 0) {
            return;
        }
        ensureInitialized();
        Method target = minimized ? minimize : restore;
        if (target == null) {
            return;
        }
        try {
            target.invoke(null, handle);
        } catch (Throwable ignored) {
            // Best effort: a missed minimize/restore must never take the game down.
        }
    }

    private static synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (resolve("org.lwjgl.glfw.GLFW", "glfwIconifyWindow", "glfwRestoreWindow")) {
            return;
        }
        resolve("org.lwjgl.sdl.SDLVideo", "SDL_MinimizeWindow", "SDL_RestoreWindow");
    }

    private static boolean resolve(String className, String minimizeName, String restoreName) {
        try {
            Class<?> backend = Class.forName(className, false, WindowControl.class.getClassLoader());
            Method min = backend.getMethod(minimizeName, long.class);
            Method res = backend.getMethod(restoreName, long.class);
            minimize = min;
            restore = res;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static long windowHandle(Window w) {
        // 26.4.1+ (SDL3): public long handle()
        try {
            Method m = Window.class.getMethod("handle");
            Object value = m.invoke(w);
            if (value instanceof Number number && number.longValue() != 0) {
                return number.longValue();
            }
        } catch (Throwable ignored) {
        }
        // Pre-26.4 / modded loaders: public long getWindow()
        try {
            Method m = Window.class.getMethod("getWindow");
            Object value = m.invoke(w);
            if (value instanceof Number number && number.longValue() != 0) {
                return number.longValue();
            }
        } catch (Throwable ignored) {
        }
        // Older 26.x: private final long handle field
        try {
            Field f = Window.class.getDeclaredField("handle");
            f.setAccessible(true);
            Object value = f.get(w);
            if (value instanceof Number number) {
                return number.longValue();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }
}