package mmcremi.emi;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import mmcremi.MmcrEmiCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * 翻页后请求 EMI 重建当前配方页。
 *
 * <p>EMI 的 {@code RecipeScreen#setPage(tabPage, tab, page)} 会
 * {@code currentPage.clear()} 并重新走一遍 {@code addWidgets}——槽位坐标随之按新页码重算。
 * 为避免直接依赖 EMI 内部类，这里通过反射调用；EMI 改版时安静失效。
 */
public final class StructurePageRefresh {

    private StructurePageRefresh() {
    }

    public static void request() {
        try {
            Screen screen = Minecraft.getInstance().screen;
            if (screen == null) {
                return;
            }
            Class<?> screenClass = screen.getClass();
            if (!screenClass.getName().equals("dev.emi.emi.screen.RecipeScreen")) {
                return;
            }
            int tabPage = intField(screenClass, screen, "tabPage");
            int tab = intField(screenClass, screen, "tab");
            int page = intField(screenClass, screen, "page");
            Method setPage = screenClass.getMethod("setPage", int.class, int.class, int.class);
            // 用同一页重建；EMI 会清空 currentPage 后重新构建
            setPage.invoke(screen, tabPage, tab, page);
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] page refresh failed", t);
        }
    }

    private static int intField(Class<?> owner, Object instance, String name) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(instance);
    }
}
