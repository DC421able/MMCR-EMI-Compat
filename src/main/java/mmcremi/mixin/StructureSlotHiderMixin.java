package mmcremi.mixin;

import dev.emi.emi.jemi.impl.JemiRecipeSlotBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mmcremi.MmcrEmiCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 隐藏 JEMI 为 MMCR 结构页自建的那批材料槽位。
 *
 * <h2>为什么需要</h2>
 * MMCR 结构页的 {@code setRecipe} 会为每个材料调用
 * {@code builder.addSlot(RENDER_ONLY)}——<b>不带坐标</b>，于是
 * {@code JemiRecipeLayoutBuilder.addSlot(role)} 转调
 * {@code addSlot(role, 0, 0)}，在 (0,0) 生成 N 个槽位。
 *
 * <p>随后 {@code JemiRecipe.addWidgets} 会为这批槽位各建一个
 * {@code JemiSlotWidget} 画在 (0,0)——这就是「所有材料挤在左上角」的直接原因。
 *
 * <p>而 MMCR 本意是：槽位的<b>位置与绘制由它自己的 {@code StructureMaterialWidget} 负责</b>
 * （它会在 {@code syncStage()} 里 {@code setPosition(i%9*17, 1)} 并把它们画出来）。
 * 我们的 {@code MachineStructureCategoryMixin} 已经给 MMCR 提供了真实的 JEI 槽位视图，
 * 所以这批 JEMI 自建的 widget 是多余的，必须隐藏，否则会出现「左上角一堆 + 下方一行」的双份显示。
 *
 * <h2>做法</h2>
 * 在 {@link JemiRecipeSlotBuilder} 构造完成时，把 MMCR 结构类别的
 * RENDER_ONLY 槽位坐标推到画布外。其余类别（含 MMCR 机器配方页）不动。
 */
@Mixin(value = JemiRecipeSlotBuilder.class, remap = false)
public abstract class StructureSlotHiderMixin {

    @Inject(method = "<init>(Lmezz/jei/api/recipe/RecipeIngredientRole;II)V",
            at = @At("RETURN"), remap = false, require = 0)
    private void mmcremi$hideStructureMaterialSlot(RecipeIngredientRole role, int x, int y, CallbackInfo ci) {
        if (role != RecipeIngredientRole.RENDER_ONLY) {
            return;
        }
        if (!MmcrEmiCompat.insideStructureExtras()) {
            return;
        }
        JemiRecipeSlotBuilder self = (JemiRecipeSlotBuilder) (Object) this;
        self.x = -10000;
        self.y = -10000;
    }
}
