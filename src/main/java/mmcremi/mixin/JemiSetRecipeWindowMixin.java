package mmcremi.mixin;

import dev.emi.emi.jemi.JemiRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mmcremi.MmcrEmiCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 标出「正在执行 MMCR 结构页 setRecipe」这段窗口。
 *
 * <p>{@link StructureSlotHiderMixin} 需要知道当前正在创建的槽位是否属于 MMCR 结构页，
 * 才能只隐藏那一批、不影响其它模组的槽位。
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
        boolean structure = MmcrEmiCompat.isStructureCategory(category);
        MmcrEmiCompat.enterStructureCollect(structure);
        try {
            category.setRecipe(builder, recipe, focuses);
        } finally {
            MmcrEmiCompat.enterStructureCollect(false);
        }
    }
}
