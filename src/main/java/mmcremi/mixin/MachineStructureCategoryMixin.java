package mmcremi.mixin;

import cn.howxu.mmcr.compat.jei.MachineStructureCategory;
import cn.howxu.mmcr.compat.jei.MachineStructureDisplay;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawablesView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mmcremi.MmcrEmiCompat;
import mmcremi.emi.StructurePagerWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MMCR 多方块结构页在 EMI 下的适配。
 *
 * <p>MMCR 0.2.4 的 {@code createRecipeExtras}：
 * <pre>
 * preview = new JeiStructurePreviewWidget(panel, vp.left, vp.top, vp.w, vp.h, im);
 * builder.addWidget(preview);                 // 3D 预览 —— EMI 下行得通
 * builder.addInputHandler(preview);           // 旋转/缩放 —— 由我们的 input bridge 转发
 * IRecipeSlotDrawablesView slots = builder.getRecipeSlots();   // ← EMI: null
 * StructureStageSlots stageSlots = new StructureStageSlots(...); // ← 需要 slots
 * StructureMaterialWidget materials = ...;
 * builder.addSlottedWidget(materials, slots.getSlots(RENDER_ONLY)); // ← NPE
 * </pre>
 *
 * <p>注入点在 {@code getRecipeSlots()} 之前：预览与其输入处理器此时已添加，取消即可
 * 避免 NPE；随后由本方法补上一个 EMI 侧的 {@link StructurePagerWidget}
 * （材料已由 {@code JemiSlotPositionMixin} 摆好，这里只负责分页按钮与页码）。
 */
@Mixin(value = MachineStructureCategory.class, remap = false)
public abstract class MachineStructureCategoryMixin {

    @Inject(
            method = "createRecipeExtras(Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;Lcn/howxu/mmcr/compat/jei/MachineStructureDisplay;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;getRecipeSlots()Lmezz/jei/api/gui/ingredient/IRecipeSlotDrawablesView;",
                    shift = At.Shift.BEFORE
            ),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void mmcremi$guardMaterialWidget(IRecipeExtrasBuilder builder,
                                             MachineStructureDisplay display,
                                             IFocusGroup focuses,
                                             CallbackInfo ci) {
        IRecipeSlotDrawablesView slots = builder.getRecipeSlots();
        // EMI/JEMI 给的是 null（我们自己的 JemiRecipeSlotDrawablesView 是空列表）。
        // 两种情况都不能让 MMCR 继续：它要 9 个可绘制槽位，否则 NPE 或
        // IllegalArgumentException("nine material slots required")。
        if (slots == null || slots.getSlots(RecipeIngredientRole.RENDER_ONLY).size() != 9) {
            MmcrEmiCompat.noteStructureExtrasSkipped();
            StructurePagerWidget.attach(builder, display);
            ci.cancel();
        }
    }
}
