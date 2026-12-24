package dev.despotes.vanilla;

import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.JAVA_BOOLEAN;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/**
 * Restores the SDL3 game window on Windows without activating it.
 *
 * <p>SDL_RestoreWindow / SDL_ShowWindow call ShowWindow with an activating command, which
 * pulls the game to the foreground and interrupts whatever the user is doing. Resolve the
 * native HWND from SDL3 window properties and issue ShowWindow(SW_SHOWNOACTIVATE) directly
 * via the JDK Foreign Function &amp; Memory API. Loaded lazily so non-Windows hosts never
 * touch user32.
 */
final class Win32Window {

    private static final int SW_SHOWNOACTIVATE = 4;

    private Win32Window() {
    }

    private static final class ShowWindowHandle {
        static final MethodHandle INSTANCE = resolve();

        private static MethodHandle resolve() {
            try {
                if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
                    return null;
                }
                Linker linker = Linker.nativeLinker();
                SymbolLookup user32 = SymbolLookup.libraryLookup("user32.dll", Arena.global());
                var address = user32.find("ShowWindow").orElse(null);
                if (address == null) {
                    return null;
                }
                return linker.downcallHandle(address,
                        FunctionDescriptor.of(JAVA_BOOLEAN, JAVA_LONG, JAVA_INT));
            } catch (Throwable t) {
                return null;
            }
        }
    }

    static boolean restoreWithoutActivating(long sdlWindow) {
        MethodHandle showWindow = ShowWindowHandle.INSTANCE;
        if (sdlWindow == 0 || showWindow == null) {
            return false;
        }
        try {
            int properties = SDLVideo.SDL_GetWindowProperties(sdlWindow);
            if (properties == 0) {
                return false;
            }
            long hwnd = SDLProperties.SDL_GetPointerProperty(
                    properties, SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
            if (hwnd == 0) {
                return false;
            }
            return (boolean) showWindow.invokeExact(hwnd, SW_SHOWNOACTIVATE);
        } catch (Throwable t) {
            return false;
        }
    }
}