package mmcremi.mixin;

import cn.howxu.mmcr.client.preview.StructureMaterialSummary;
import cn.howxu.mmcr.compat.jei.MachineStructureCategory;
import cn.howxu.mmcr.compat.jei.MachineStructureDisplay;
import dev.emi.emi.jemi.impl.extras.JemiRecipeExtrasBuilder;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawablesView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mmcremi.MmcrEmiCompat;
import mmcremi.emi.JeiSlotViewFactory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让 MMCR 结构页在 EMI 下**完全按 JEI 的样子**渲染。
 *
 * <h2>问题</h2>
 * JEMI 用 {@code new JemiRecipeExtrasBuilder(null)} 构造 extras，所以
 * {@code getRecipeSlots()} 为 null。MMCR 0.2.x 的
 * {@code createRecipeExtras} 从这里取材料槽交给
 * {@code StructureMaterialWidget}——由它负责**摆放 9 格一行 + 翻页按钮 + 页码**。
 * 拿不到槽位，这个 widget 就整个建不起来：材料全挤在 (0,0)、没有翻页。
 *
 * <h2>做法</h2>
 * 不自己画控件，而是用 <b>JEI 自己的 {@code IGuiHelper}</b> 造一份真实槽位视图，
 * 塞进 {@code JemiRecipeExtrasBuilder.slots}（public 可写字段）。
 * 于是 MMCR 的原生代码路径完整跑起来：
 * 材料条位置、每行 9 格、▲/▼ 按钮贴图、{@code 1/N} 页码，全部与 JEI 下一致。
 *
 * <p>替换失败（JEI runtime 未就绪等）时保留 null，由随后的判空注入兜底。
 */
@Mixin(value = MachineStructureCategory.class, remap = false)
public abstract class MachineStructureCategoryMixin {

    private static final String EXTRAS_DESC =
            "Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;Lcn/howxu/mmcr/compat/jei/MachineStructureDisplay;Lmezz/jei/api/recipe/IFocusGroup;";

    /** ① 先给 builder 装上真实槽位视图，让 MMCR 走原生路径。 */
    @Inject(method = "createRecipeExtras(" + EXTRAS_DESC + ")V", at = @At("HEAD"),
            require = 0, remap = false)
    private void mmcremi$provideRealSlots(IRecipeExtrasBuilder builder,
                                          MachineStructureDisplay display,
                                          IFocusGroup focuses,
                                          CallbackInfo ci) {
        if (!(builder instanceof JemiRecipeExtrasBuilder jemi) || jemi.slots != null) {
            return;
        }
        // JEI 下这一页的底色由 JEI 自己绘制（MMCR 没重写 getBackground）；
        // EMI 的 JEMI 只画 getBackground()，所以这里补一张同样的底。
        mmcremi$addJeiBackground(builder, display);
        try {
            List<ItemStack> stacks = materialStacks(display);
            if (stacks.isEmpty()) {
                return;
            }
            List<IRecipeSlotDrawable> slots = JeiSlotViewFactory.renderOnlySlots(stacks, 1);
            if (slots.isEmpty()) {
                MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] JEI guiHelper not ready; keeping null slot view");
                return;
            }
            jemi.slots = JeiSlotViewFactory.view(slots);
            MmcrEmiCompat.LOGGER.debug(
                    "[mmcr_emi_compat] supplied {} real JEI slots to the MMCR structure page", slots.size());
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] failed to build JEI slot view", t);
        }
    }

    /** ② 兜底：万一槽位仍然不可用，取消 MMCR 那段会 NPE 的逻辑（预览已添加）。 */
    @Inject(
            method = "createRecipeExtras(" + EXTRAS_DESC + ")V",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;getRecipeSlots()Lmezz/jei/api/gui/ingredient/IRecipeSlotDrawablesView;",
                    shift = At.Shift.BEFORE
            ),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void mmcremi$guardWhenSlotsStillMissing(IRecipeExtrasBuilder builder,
                                                    MachineStructureDisplay display,
                                                    IFocusGroup focuses,
                                                    CallbackInfo ci) {
        IRecipeSlotDrawablesView slots = builder.getRecipeSlots();
        // 视图存在、且能为 MMCR 提供足够材料槽就放行。
        // MMCR 0.2.x 的 StructureMaterialWidget 接受任意数量（按 9 个一页翻），
        // 所以这里只要求“不少于本机器的材料数”，不能写死 9。
        if (slots == null) {
            MmcrEmiCompat.noteStructureExtrasSkipped();
            ci.cancel();
            return;
        }
        int available = slots.getSlots(RecipeIngredientRole.RENDER_ONLY).size();
        int needed = materialStacks(display).size();
        if (available < needed) {
            MmcrEmiCompat.LOGGER.debug(
                    "[mmcr_emi_compat] slot view too small ({} < {}); skipping MMCR material widget",
                    available, needed);
            MmcrEmiCompat.noteStructureExtrasSkipped();
            ci.cancel();
        }
    }

    /** 在 extras 最前面挂上 JEI 同款背景（先加 = 先绘制 = 在最底层）。 */
    private void mmcremi$addJeiBackground(IRecipeExtrasBuilder builder, MachineStructureDisplay display) {
        try {
            int w = 168;
            int h = 150;
            if (this instanceof mezz.jei.api.recipe.category.IRecipeCategory<?> category) {
                w = category.getWidth();
                h = category.getHeight();
            }
            builder.addWidget(new mmcremi.emi.JeiBackgroundWidget(w, h));
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] JEI-style background added ({}x{})", w, h);
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] failed to add JEI background", t);
        }
    }

    /** 该机器所有结构阶段的材料，顺序与 MMCR 的 setRecipe 一致。 */
    private static List<ItemStack> materialStacks(MachineStructureDisplay display) {
        List<ItemStack> out = new ArrayList<>();
        try {
            for (StructureMaterialSummary summary : stageSummaries(display)) {
                for (StructureMaterialSummary.Entry entry : summary.entries()) {
                    out.add(entry.stack());
                }
            }
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] failed to enumerate structure materials", t);
        }
        return out;
    }

    /** {@code materialsByStage()} 是包私有；拿不到时退回单阶段 {@code materials()}。 */
    @SuppressWarnings("unchecked")
    private static List<StructureMaterialSummary> stageSummaries(MachineStructureDisplay display) {
        try {
            Method m = MachineStructureDisplay.class.getDeclaredMethod("materialsByStage");
            m.setAccessible(true);
            Object map = m.invoke(display);
            if (map instanceof Map<?, ?> mm) {
                List<StructureMaterialSummary> list = new ArrayList<>();
                for (Object v : mm.values()) {
                    if (v instanceof StructureMaterialSummary s) {
                        list.add(s);
                    }
                }
                if (!list.isEmpty()) {
                    return list;
                }
            }
        } catch (Throwable ignored) {
            // 老版本没有多阶段
        }
        StructureMaterialSummary single = display.materials();
        return single == null ? List.of() : List.of(single);
    }
}
