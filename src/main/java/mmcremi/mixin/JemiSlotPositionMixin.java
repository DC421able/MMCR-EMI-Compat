package mmcremi.mixin;

import dev.emi.emi.jemi.impl.JemiRecipeSlotBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mmcremi.emi.StructureMaterialPager;
import mmcremi.emi.StructurePagerState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把 MMCR 结构页的 RENDER_ONLY 材料槽摆成一行（每页 9 格），并在构造前定好坐标。
 *
 * <p>{@code JemiRecipeSlotBuilder.x/y} 是 public 可变字段，{@code JemiRecipeSlot} 的构造器
 * 直接读它们；因此在构造器 HEAD 改写即可影响最终渲染位置
 * （{@code SlotWidget} 的 x/y 是 final，只能在这一刻定）。
 */
@Mixin(value = JemiRecipeSlotBuilder.class, remap = false)
public abstract class JemiSlotPositionMixin {

    @Inject(method = "<init>(Lmezz/jei/api/recipe/RecipeIngredientRole;II)V", at = @At("RETURN"),
            remap = false, require = 0)
    private void mmcremi$position(RecipeIngredientRole role, int x, int y, CallbackInfo ci) {
        if (role != RecipeIngredientRole.RENDER_ONLY || !StructurePagerState.collectingStructure()) {
            return;
        }
        JemiRecipeSlotBuilder self = (JemiRecipeSlotBuilder) (Object) this;
        int index = StructurePagerState.nextMaterialIndex();
        int inPage = index - StructurePagerState.firstSlotIndex();
        if (inPage >= 0 && inPage < StructureMaterialPager.SLOTS_PER_PAGE) {
            self.x = StructureMaterialPager.originX() + StructureMaterialPager.slotX(inPage);
            self.y = StructurePagerState.materialY();
        } else {
            self.x = -1000;
            self.y = -1000;
        }
    }
}
