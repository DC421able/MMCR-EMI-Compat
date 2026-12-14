package mmcremi.emi;

import mmcremi.MmcrEmiCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * 在 EMI 里复刻 JEI 的配方页背景。
 *
 * <h2>为什么需要</h2>
 * MMCR 的 {@code MachineStructureCategory} 没有重写 {@code getBackground()}
 * （JEI 的默认实现直接返回 {@code null}），所以在 <b>JEI</b> 里这一页用的是
 * JEI 自己的标准配方页背景。
 *
 * <p>而 EMI 的 JEMI 桥接只在 {@code getBackground() != null} 时才画背景
 * （{@code JemiRecipe$JemiWidget.render}），于是 EMI 下这页<b>没有底色</b>，
 * 与 JEI 观感不一致。
 *
 * <h2>复刻方式</h2>
 * 直接用 JEI 的 GUI sprite，交给 {@link GuiGraphics#blitSprite} 处理：
 * 它读取该 sprite 的 {@code .mcmeta}（{@code nine_slice}, 64×64, border 16）
 * 自动九宫格拉伸，与 JEI 内部路径一致，无需手写切片。
 *
 * <p>sprite 名在不同 JEI 大版本间变过（{@code gui_background_v2} → 后续版本），
 * 所以按候选列表依次尝试，并缓存命中的那个。
 */
public final class JeiRecipeBackground {

    /** 候选 sprite ID，按新到旧尝试。 */
    private static final ResourceLocation[] CANDIDATES = {
            ResourceLocation.fromNamespaceAndPath("jei", "gui/gui_background_v2"),
            ResourceLocation.fromNamespaceAndPath("jei", "gui/gui_background"),
    };

    /** 命中的 sprite（-1 = 尚未探测，-2 = 全部失败）。 */
    private static int resolved = -1;

    private JeiRecipeBackground() {
    }

    /**
     * 在 (0,0)-(width,height) 范围内绘制背景。
     *
     * <p>调用前绘制原点应已平移到页面左上角（EMI 的 widget 包装会做这件事）。
     */
    public static void draw(GuiGraphics graphics, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ResourceLocation sprite = resolve();
        if (sprite == null) {
            return;
        }
        try {
            graphics.blitSprite(sprite, 0, 0, width, height);
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] failed to draw JEI recipe background", t);
        }
    }

    private static ResourceLocation resolve() {
        if (resolved == -2) {
            return null;
        }
        if (resolved >= 0) {
            return CANDIDATES[resolved];
        }
        for (int i = 0; i < CANDIDATES.length; i++) {
            if (spriteExists(CANDIDATES[i])) {
                resolved = i;
                MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] JEI background sprite = {}", CANDIDATES[i]);
                return CANDIDATES[i];
            }
        }
        resolved = -2;
        MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] no JEI background sprite found; drawing none");
        return null;
    }

    private static boolean spriteExists(ResourceLocation id) {
        try {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null) {
                return true; // 尚不可判定：先按可用处理，交给 blitSprite 自己容错
            }
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(
                    id.getNamespace(), "textures/" + id.getPath() + ".png");
            var manager = mc.getResourceManager();
            return manager != null && manager.getResource(file).isPresent();
        } catch (Throwable t) {
            return false;
        }
    }
}
