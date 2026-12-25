package dev.petrik;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/** Кто включён - запоминается в config/petrik.properties. */
final class Settings {
    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("petrik.properties");
    }

    static void load(List<Companion> companions) {
        if (!Files.exists(file())) {
            return;
        }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file())) {
            p.load(reader);
        } catch (IOException e) {
            System.err.println("[petrik] Не прочитал настройки: " + e);
            return;
        }
        for (Companion c : companions) {
            c.enabled = Boolean.parseBoolean(p.getProperty(c.kind.name(), "true"));
        }
    }

    static void save(List<Companion> companions) {
        Properties p = new Properties();
        for (Companion c : companions) {
            p.setProperty(c.kind.name(), Boolean.toString(c.enabled));
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            p.store(writer, null);
        } catch (IOException e) {
            System.err.println("[petrik] Не сохранил настройки: " + e);
        }
    }
}
