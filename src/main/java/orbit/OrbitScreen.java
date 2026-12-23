package orbit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

final class OrbitScreen extends Screen {
    private final Settings settings;

    OrbitScreen(Settings settings) {
        super(Component.literal("Orbit"));
        this.settings = settings;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 55;
        addRenderableWidget(new Slider(x, y, (settings.orbits - 1) / 4.0,
            v -> settings.orbits = 1 + (int) Math.round(v * 4),
            () -> "Орбит: " + settings.orbits));
        addRenderableWidget(new Slider(x, y + 26, (settings.pictures - 1) / 7.0,
            v -> settings.pictures = 1 + (int) Math.round(v * 7),
            () -> "Картинок на орбите: " + settings.pictures));
        addRenderableWidget(new Slider(x, y + 52, settings.speed / 2.0,
            v -> settings.speed = v * 2,
            () -> String.format(Locale.ROOT, "Скорость: %.2f об/с", settings.speed)));
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
            .bounds(x, y + 86, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 75, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        settings.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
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
