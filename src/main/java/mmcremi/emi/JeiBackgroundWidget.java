package mmcremi.emi;

import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * 铺满整个配方页的 JEI 背景部件。
 *
 * <p>作为 {@link IRecipeWidget} 交给 EMI 的 JEMI extras，由
 * {@code JemiRecipeExtrasBuilderMixin} 按 {@link #getScreenRectangle()} 定位，
 * 因此在页内 (0,0) 铺满 width×height，绘制内容为 {@link JeiRecipeBackground}。
 *
 * <p>尺寸取自该类别自己的 {@code getWidth()} / {@code getHeight()}，
 * 与 JEI 里那张背景的覆盖范围一致。
 */
public final class JeiBackgroundWidget implements IRecipeWidget {

    private final int width;
    private final int height;

    public JeiBackgroundWidget(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    @Override
    public ScreenPosition getPosition() {
        return new ScreenPosition(0, 0);
    }

    @Override
    public ScreenRectangle getScreenRectangle() {
        return new ScreenRectangle(0, 0, this.width, this.height);
    }

    @Override
    public void drawWidget(GuiGraphics graphics, double mouseX, double mouseY) {
        JeiRecipeBackground.draw(graphics, this.width, this.height);
    }
}
