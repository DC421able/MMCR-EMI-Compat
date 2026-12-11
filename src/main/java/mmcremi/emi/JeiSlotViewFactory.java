package mmcremi.emi;

import dev.emi.emi.jemi.JemiPlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawablesView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import mmcremi.MmcrEmiCompat;
import net.minecraft.world.item.ItemStack;

/**
 * 给 MMCR 结构页提供一份「真的」JEI 槽位视图。
 *
 * <h2>为什么</h2>
 * JEMI 构造 extras 时传的是 {@code new JemiRecipeExtrasBuilder(null)}，于是
 * {@code getRecipeSlots()} 为 null。MMCR 0.2.x 的结构页用
 * {@code layoutSlots.getSlots(RENDER_ONLY)} 取材料槽、交给
 * {@code StructureMaterialWidget} 负责<b>摆放 + 翻页按钮 + 页码</b>。
 * 拿不到槽位，用户就看到「材料全挤左上角、没有翻页」。
 *
 * <h2>做法</h2>
 * 不自己画控件，而是用 <b>JEI 自己的 guiHelper</b> 按 MMCR 的
 * {@code StructureStageSlots} 同样的规则生成真正的
 * {@link IRecipeSlotDrawable}：每个材料一个槽位、按 9 个一组分页。
 * 这些槽位是真正的 JEI 可绘制槽位（有背景、提示、数量叠层），
 * MMCR 的原生 {@code StructureMaterialWidget} 就会像在 JEI 里一样工作——
 * 按钮贴图、翻页范围、页码文案全部与 JEI 完全一致。
 *
 * <p>JEI 的 helper 从 {@code JemiPlugin.runtime} 取（EMI 的 JEMI 会把这个
 * runtime 设好，因为 EMI 本来就是靠它读 JEI 数据的）。取不到时退回 null，
 * 由调用方走旧的降级路径。
 */
public final class JeiSlotViewFactory {

    private JeiSlotViewFactory() {
    }

    /** 取 JEI 的 guiHelper；EMI 尚未提供 runtime 时返回 null。 */
    public static IGuiHelper guiHelper() {
        try {
            IJeiRuntime runtime = JemiPlugin.runtime;
            if (runtime == null) {
                return null;
            }
            return runtime.getJeiHelpers().getGuiHelper();
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] JEI guiHelper unavailable", t);
            return null;
        }
    }

    /**
     * 为给定的物品栈列表创建一组 RENDER_ONLY 可绘制槽位。
     *
     * @param stacks  按 MMCR 材料顺序排列的物品栈（每个材料一个）
     * @param amount  MMCR 的 {@code ISlottedRecipeWidget} 内部会重新 setPosition，
     *                这里给的初始坐标只是占位
     */
    public static List<IRecipeSlotDrawable> renderOnlySlots(List<ItemStack> stacks, int amount) {
        IGuiHelper helper = guiHelper();
        IIngredientManager ingredients = ingredientManager();
        if (helper == null) {
            return List.of();
        }
        List<IRecipeSlotDrawable> out = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            Optional<ITypedIngredient<?>> typed = ingredients == null
                    ? Optional.empty()
                    : ingredients.createTypedIngredient(VanillaTypes.ITEM_STACK, stack, true)
                            .map(t -> (ITypedIngredient<?>) t);
            List<Optional<ITypedIngredient<?>>> list = new ArrayList<>(1);
            list.add(typed);
            IRecipeSlotDrawable slot = helper.createRecipeSlotDrawable(
                    RecipeIngredientRole.RENDER_ONLY, list, Set.of(), amount);
            slot.setPosition(0, 0);
            out.add(slot);
        }
        return out;
    }

    private static IIngredientManager ingredientManager() {
        try {
            IJeiRuntime runtime = JemiPlugin.runtime;
            return runtime == null ? null : runtime.getIngredientManager();
        } catch (Throwable t) {
            return null;
        }
    }

    /** 一个最小的 {@link IRecipeSlotDrawablesView}，只提供槽位列表。 */
    public static IRecipeSlotDrawablesView view(List<IRecipeSlotDrawable> slots) {
        return () -> slots;
    }
}
