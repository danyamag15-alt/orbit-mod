package orbit;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Menu values, kept in config/orbit/settings.properties. */
final class Settings {
    int orbits = 1;
    int pictures = 2;
    double speed = 0.3; // turns per second
    private final Path file;

    private Settings(Path file) {
        this.file = file;
    }

    static Settings load(Path file) {
        Settings s = new Settings(file);
        if (!Files.exists(file)) return s;
        try (Reader in = Files.newBufferedReader(file)) {
            Properties p = new Properties();
            p.load(in);
            s.orbits = Math.clamp(Integer.parseInt(p.getProperty("orbits", "1")), 1, 5);
            s.pictures = Math.clamp(Integer.parseInt(p.getProperty("pictures", "2")), 1, 8);
            s.speed = Math.clamp(Double.parseDouble(p.getProperty("speed", "0.3")), 0.0, 2.0);
        } catch (IOException | NumberFormatException e) {
            System.err.println("[orbit] " + e.getMessage());
        }
        return s;
    }

    void save() {
        Properties p = new Properties();
        p.setProperty("orbits", Integer.toString(orbits));
        p.setProperty("pictures", Integer.toString(pictures));
        p.setProperty("speed", Double.toString(speed));
        try {
            Files.createDirectories(file.getParent());
            try (Writer out = Files.newBufferedWriter(file)) {
                p.store(out, "Orbit");
            }
        } catch (IOException e) {
            System.err.println("[orbit] " + e.getMessage());
        }
    }
}
