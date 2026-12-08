package mmcremi.emi;

import java.util.concurrent.atomic.AtomicReference;
import mmcremi.MmcrEmiCompat;

/**
 * MMCR 结构页材料分页状态（EMI 侧）。
 *
 * <p>EMI 每次重建配方页都会重新执行 {@code JemiRecipe#addWidgets}，所以「当前第几页」
 * 与「当前材料条 y」必须跨单次构建保存在这里，按「类别 + 配方」区分。
 */
public final class StructurePagerState {

    /** 当前正在收集槽位的类别实现类全名；null 表示不在结构页。 */
    private static final AtomicReference<String> COLLECTING = new AtomicReference<>(null);

    private static String pageKey = "";
    private static int page;
    private static int categoryHeight = 150;
    private static int materialCount;
    /** 当前构建内已见到的 RENDER_ONLY 槽数（用于按顺序编号）。 */
    private static int seenMaterial;

    private StructurePagerState() {
    }

    /** setRecipe 开始前调用。 */
    public static void begin(Object category, Object recipe) {
        String name = category == null ? null : category.getClass().getName();
        COLLECTING.set(name);
        String key = name + "#" + System.identityHashCode(recipe);
        if (!key.equals(pageKey)) {
            pageKey = key;
            page = 0;
            materialCount = 0;
        }
        seenMaterial = 0;
    }

    /** setRecipe 结束后调用。 */
    public static void end() {
        COLLECTING.set(null);
    }

    /** 当前是否正在为 MMCR 结构页收集槽位。 */
    public static boolean collectingStructure() {
        return StructureMaterialPager.STRUCTURE_CATEGORY_CLASS.equals(COLLECTING.get());
    }

    /** 记录类别高度（用于算材料条 y）。 */
    public static void setCategoryHeight(int height) {
        categoryHeight = height;
    }

    public static int categoryHeight() {
        return categoryHeight;
    }

    public static int materialY() {
        return StructureMaterialPager.originY(categoryHeight);
    }

    public static int page() {
        return page;
    }

    public static int firstSlotIndex() {
        return page * StructureMaterialPager.SLOTS_PER_PAGE;
    }

    public static int pageCount() {
        return Math.max(1, (materialCount + StructureMaterialPager.SLOTS_PER_PAGE - 1)
                / StructureMaterialPager.SLOTS_PER_PAGE);
    }

    /** 统计材料槽总数（收集时累加）。 */
    public static void noteMaterialSlot() {
        materialCount++;
    }

    /**
     * 取下一个材料槽序号（从 0 起），同时更新总数。
     *
     * <p>MMCR 的 {@code setRecipe} 会为每个材料 new 一个
     * {@code JemiRecipeSlotBuilder}，所以构造顺序 == 材料顺序，编号可靠。
     * 总数在每次构建时重新累计，翻页后仍能得到正确的页数。
     */
    public static int nextMaterialIndex() {
        int index = seenMaterial++;
        materialCount = Math.max(materialCount, index + 1);
        return index;
    }

    /** 一次构建收集完成：固定本配方的材料总数。 */
    public static void commitCount() {
        // materialCount 已由 nextMaterialIndex 更新为本次构建的最大值
    }

    /** 翻页；返回是否真的变化了。 */
    public static boolean turn(int step) {
        int pages = pageCount();
        int next = page + step;
        if (next < 0 || next >= pages) {
            return false;
        }
        page = next;
        MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] structure materials page {}/{}", page + 1, pages);
        return true;
    }
}
