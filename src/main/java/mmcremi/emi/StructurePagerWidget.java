package mmcremi.emi;

import mezz.jei.api.gui.inputs.IJeiInputHandler;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import mmcremi.MmcrEmiCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * EMI 下 MMCR 结构页的材料分页控件。
 *
 * <h2>坐标约定（重要）</h2>
 * 本部件经 {@code JemiRecipeExtrasBuilderMixin} 包装后：
 * <ul>
 *   <li>绘制原点被平移到 {@link #getScreenRectangle()} 的左上角；</li>
 *   <li>{@code drawWidget} 收到的鼠标是 <b>部件局部坐标</b>；</li>
 *   <li>{@code handleInput}（作为 IJeiInputHandler）收到的同样是局部坐标。</li>
 * </ul>
 * 因此这里一律用局部坐标：材料条局部 x 从 0 到 {@code STRIP_WIDTH}，
 * 翻页按钮在条右端。
 *
 * <h2>布局</h2>
 * {@code JemiSlotPositionMixin} 已把材料槽排成一行 9 格（17px 步进）并挂在材料条上；
 * 本部件只画「上一页 / 下一页」两个 8×8 按钮和多页时的页码。
 */
public final class StructurePagerWidget implements IRecipeWidget, IJeiInputHandler {

    private static final int BUTTON_SIZE = 8;
    private static final int PREV_Y = 1;
    private static final int NEXT_Y = 9;

    private final ScreenRectangle area;

    private StructurePagerWidget(ScreenRectangle area) {
        this.area = area;
    }

    /** 在 extras 阶段挂上分页控件（只有 EMI 路径会走到）。 */
    public static void attach(IRecipeExtrasBuilder builder, Object display) {
        try {
            int height = StructurePagerState.categoryHeight();
            StructurePagerWidget widget = new StructurePagerWidget(
                    StructureMaterialPager.strip(height));
            builder.addWidget(widget);
            builder.addInputHandler(widget);
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] structure material pager attached at {}", widget.area);
        } catch (Throwable t) {
            MmcrEmiCompat.LOGGER.debug("[mmcr_emi_compat] failed to attach material pager", t);
        }
    }

    @Override
    public ScreenPosition getPosition() {
        return this.area.position();
    }

    @Override
    public ScreenRectangle getScreenRectangle() {
        return this.area;
    }

    /**
     * IJeiInputHandler 的命中区域 = 材料条在页面里的真实矩形。
     *
     * <p>{@code MmcrEmiInputBridge} 会把页面坐标减去 {@code area.left/top} 得到局部坐标再调
     * {@link #handleInput}，所以这里必须返回 <b>页面坐标</b>，而不是 (0,0)。
     */
    @Override
    public ScreenRectangle getArea() {
        return this.area;
    }

    /** 按钮在条内的局部 x。 */
    private int buttonLocalX() {
        return this.area.width() - BUTTON_SIZE - 2;
    }

    @Override
    public void drawWidget(GuiGraphics graphics, double mouseX, double mouseY) {
        int pages = StructurePagerState.pageCount();
        if (pages <= 1) {
            return;
        }
        int bx = buttonLocalX();
        boolean canPrev = StructurePagerState.page() > 0;
        boolean canNext = StructurePagerState.page() < pages - 1;
        fillButton(graphics, bx, PREV_Y, canPrev, true);
        fillButton(graphics, bx, NEXT_Y, canNext, false);

        String label = (StructurePagerState.page() + 1) + "/" + pages;
        graphics.drawString(Minecraft.getInstance().font, label, 2, 5, 0xFFC0C0C0, false);
    }

    private static void fillButton(GuiGraphics graphics, int x, int y, boolean enabled, boolean up) {
        int bg = enabled ? 0xFF8A8A8A : 0xFF3A3A3A;
        graphics.fill(x, y, x + BUTTON_SIZE, y + BUTTON_SIZE, bg);
        int fg = enabled ? 0xFFFFFFFF : 0xFF6A6A6A;
        for (int i = 0; i < 3; i++) {
            int yy = up ? y + 4 - i : y + 3 + i;
            graphics.fill(x + 3 - i, yy, x + 5 + i, yy + 1, fg);
        }
    }

    @Override
    public boolean handleInput(double mouseX, double mouseY, IJeiUserInput input) {
        if (input.getKey().getType() != com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
                || input.getKey().getValue() != 0) {
            return false;
        }
        int step = stepAt(mouseX, mouseY);
        if (step == 0) {
            return false;
        }
        if (input.isSimulate()) {
            return true;
        }
        if (!StructurePagerState.turn(step)) {
            return false;
        }
        StructurePageRefresh.request();
        return true;
    }

    /** 局部坐标命中判断。 */
    private int stepAt(double mouseX, double mouseY) {
        int bx = buttonLocalX();
        if (mouseX < bx || mouseX >= bx + BUTTON_SIZE) {
            return 0;
        }
        if (mouseY >= PREV_Y && mouseY < PREV_Y + BUTTON_SIZE) {
            return -1;
        }
        if (mouseY >= NEXT_Y && mouseY < NEXT_Y + BUTTON_SIZE) {
            return 1;
        }
        return 0;
    }
}
