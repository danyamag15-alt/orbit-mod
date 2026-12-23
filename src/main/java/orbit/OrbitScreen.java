package orbit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

final class OrbitScreen extends Screen {
    private final OrbitClient mod;
    private final Settings settings;

    OrbitScreen(OrbitClient mod, Settings settings) {
        super(Component.literal("Orbit"));
        this.mod = mod;
        this.settings = settings;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 82;
        addRenderableWidget(new Slider(x, y, (settings.orbits - 1) / 4.0,
            v -> settings.orbits = 1 + (int) Math.round(v * 4),
            () -> "Орбит: " + settings.orbits));
        addRenderableWidget(new Slider(x, y + 26, (settings.pictures - 1) / 7.0,
            v -> settings.pictures = 1 + (int) Math.round(v * 7),
            () -> "Картинок на орбите: " + settings.pictures));
        addRenderableWidget(new Slider(x, y + 52, settings.speed / 2.0,
            v -> settings.speed = v * 2,
            () -> String.format(Locale.ROOT, "Скорость: %.2f об/с", settings.speed)));
        addRenderableWidget(new Slider(x, y + 78, (settings.size - 0.1) / 1.4,
            v -> settings.size = 0.1 + v * 1.4,
            () -> String.format(Locale.ROOT, "Размер: %.2f блока", settings.size)));
        for (int i = 0; i < OrbitClient.MAX_PICTURES; i++) {
            addRenderableWidget(new Thumbnail(width / 2 - 119 + i * 30, y + 118, i));
        }
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
            .bounds(x, y + 156, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 98, 0xFFFFFFFF);
        graphics.drawCenteredString(font, Component.literal("Нажми на картинку, чтобы включить или выключить"),
            width / 2, height / 2 + 24, 0xFFAAAAAA);
    }

    @Override
    public void removed() {
        settings.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A clickable picture: green frame when it is in the orbit, dimmed when switched off. */
    private final class Thumbnail extends AbstractWidget {
        private final int index;

        Thumbnail(int x, int y, int index) {
            super(x, y, 28, 28, Component.literal("Картинка " + (index + 1)));
            this.index = index;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            Identifier texture = mod.picture(index);
            boolean on = texture != null && !settings.isHidden(index);
            int frame = on ? 0xFF55FF55 : isHovered() ? 0xFFFFFFFF : 0xFF555555;
            graphics.fill(getX(), getY(), getX() + 28, getY() + 28, frame);
            graphics.fill(getX() + 2, getY() + 2, getX() + 26, getY() + 26, 0xFF202020);
            if (texture == null) {
                graphics.drawCenteredString(font, Integer.toString(index + 1), getX() + 14, getY() + 10, 0xFF777777);
                return;
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, getX() + 2, getY() + 2, 0, 0, 24, 24, 24, 24);
            if (!on) graphics.fill(getX() + 2, getY() + 2, getX() + 26, getY() + 26, 0xB0000000);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (mod.picture(index) != null) settings.toggle(index);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private static final class Slider extends AbstractSliderButton {
        private final DoubleConsumer apply;
        private final Supplier<String> label;

        Slider(int x, int y, double value, DoubleConsumer apply, Supplier<String> label) {
            super(x, y, 200, 20, Component.literal(label.get()), value);
            this.apply = apply;
            this.label = label;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label.get()));
        }

        @Override
        protected void applyValue() {
            apply.accept(value);
        }
    }
}
