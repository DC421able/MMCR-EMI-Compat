package mmcremi.mixin;

import dev.emi.emi.jemi.JemiRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mmcremi.emi.StructurePagerState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 划定「MMCR 结构页正在收集槽位」的窗口。
 *
 * <p>{@code JemiRecipe#addWidgets} 里会调用
 * {@code category.setRecipe(builder, recipe, focuses)}。这里包一层：
 * 调用前标记当前类别，调用后清除。窗口内
 * {@code JemiRecipeLayoutBuilder#addSlot} 产出的 RENDER_ONLY 槽会被打上结构页标记，
 * 之后由 {@link JemiSlotPositionMixin} 摆到材料条上。
 */
@Mixin(value = JemiRecipe.class, remap = false)
public abstract class JemiSetRecipeWindowMixin {

    @Redirect(
            method = "addWidgets",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/api/recipe/category/IRecipeCategory;setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Ljava/lang/Object;Lmezz/jei/api/recipe/IFocusGroup;)V"
            ),
            remap = false,
            require = 0
    )
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void mmcremi$wrapSetRecipe(IRecipeCategory category, IRecipeLayoutBuilder builder,
                                       Object recipe, IFocusGroup focuses) {
        JemiRecipe self = (JemiRecipe) (Object) this;
        int height = -1;
        try {
            height = category.getHeight();
        } catch (Throwable ignored) {
        }
        StructurePagerState.setCategoryHeight(height > 0 ? height : 150);
        StructurePagerState.begin(category, recipe);
        try {
            category.setRecipe(builder, recipe, focuses);
        } finally {
            StructurePagerState.commitCount();
            StructurePagerState.end();
        }
    }
}
