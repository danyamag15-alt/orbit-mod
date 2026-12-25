package dev.petrik;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

class MenuScreen extends Screen {
    private final List<Companion> companions;

    MenuScreen(List<Companion> companions) {
        super(Text.literal("Петрик Капусточка"));
        this.companions = companions;
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 36;
        for (Companion c : companions) {
            addDrawableChild(ButtonWidget.builder(label(c), button -> {
                c.enabled = !c.enabled;
                if (c.enabled && client.player != null && client.world != null) {
                    c.spawnNear(client);
                }
                button.setMessage(label(c));
                Settings.save(companions);
            }).dimensions(left, top, 200, 20).build());
            top += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), button -> close())
                .dimensions(left, top + 8, 200, 20).build());
    }

    private static Text label(Companion c) {
        return Text.literal(c.kind.title + ": " + (c.enabled ? "§aвключён" : "§cвыключен"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
