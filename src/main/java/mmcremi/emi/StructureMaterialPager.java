package mmcremi.emi;

import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * MMCR 0.2.4 结构页的几何常量（对齐作者自己的 StructurePreviewLayout）。
 *
 * <pre>
 * WIDTH = 168
 * TITLE = (4, 4, 160, 16)
 * viewport(height)      = (3, 22, 161, height - 47)
 * materialOrigin(vp)    = (vp.left, vp.bottom + 2)
 * heightForScale: 1->300, 2->280, 3->220, 其它->150
 * StructureMaterialWidget: SLOTS_PER_PAGE = 9, SLOT_STEP = 17, 条高 17
 * </pre>
 *
 * <h2>修右侧少一块</h2>
 * 作者用 {@code viewport.left = 3}、{@code width = 161}：右边剩 {@code 168 - (3+161) = 4}px，
 * 左边 3px —— 视觉上右边比左边少一截。本类把材料条统一成
 * <b>左右各 3px、宽 162</b>（168 - 3 - 3），两边对称。
 */
public final class StructureMaterialPager {

    /** MMCR 结构页类别实现类（只有它会被重排）。 */
    public static final String STRUCTURE_CATEGORY_CLASS =
            "cn.howxu.mmcr.compat.jei.MachineStructureCategory";

    /** 类别宽度（MMCR 固定 168）。 */
    public static final int CATEGORY_WIDTH = 168;
    /** 一行材料槽数量（与 MMCR SLOTS_PER_PAGE 一致）。 */
    public static final int SLOTS_PER_PAGE = 9;
    /** 槽位步进（与 MMCR SLOT_STEP 一致）。 */
    public static final int SLOT_STEP = 17;
    /** 左右内缩，对称。 */
    public static final int INSET = 3;
    /** 对称后的材料条宽度：168 - 3 - 3 = 162（原为 161）。 */
    public static final int STRIP_WIDTH = CATEGORY_WIDTH - INSET * 2;

    private StructureMaterialPager() {
    }

    /** MMCR 的 heightForScale。 */
    public static int categoryHeight(int guiScale) {
        return switch (guiScale) {
            case 1 -> 300;
            case 2 -> 280;
            case 3 -> 220;
            default -> 150;
        };
    }

    /** 材料条左边缘（= MMCR viewport.left）。 */
    public static int originX() {
        return INSET;
    }

    /** 材料条上边缘：MMCR materialOrigin(viewport).y = 22 + (h - 47) + 2。 */
    public static int originY(int categoryHeight) {
        return 22 + (categoryHeight - 47) + 2;
    }

    /** 页内第 n 个槽的 x。 */
    public static int slotX(int indexInPage) {
        return indexInPage * SLOT_STEP;
    }

    /** 材料条矩形（用于绘制分页按钮的背景/命中）。 */
    public static ScreenRectangle strip(int categoryHeight) {
        return new ScreenRectangle(originX(), originY(categoryHeight), STRIP_WIDTH, 17);
    }

    /** 分页按钮位置：条右端外侧 2px，上下两个 8x8。 */
    public static int pagerButtonX() {
        return INSET + STRIP_WIDTH - 8 - 2;
    }
}
