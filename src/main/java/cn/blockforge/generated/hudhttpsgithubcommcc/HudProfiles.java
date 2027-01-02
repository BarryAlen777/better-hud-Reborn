package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.fml.loading.FMLPaths;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

final class HudProfiles {
    private static List<ConfigValue<?>> entries() {
        List<ConfigValue<?>> result = new ArrayList<>();
        HudOptions.options(null).forEach(o -> result.add(o.value()));
        for (Widget w : Widget.values()) {
            result.add(w.enabled);
            if (w.x != null) {
                result.add(w.x); result.add(w.y); result.add(w.anchor); result.add(w.scale);
                result.add(w.point); result.add(w.pivot);
                if (w.placementOrder != null) result.add(w.placementOrder);
            }
            var priority = HudOptions.priority(w);
            if (priority != null) result.add(priority);
            HudOptions.options(w).forEach(o -> result.add(o.value()));
        }
        return result;
    }

    private static Path folder() { return FMLPaths.CONFIGDIR.get().resolve("betterhud-profiles"); }
    private static Path path(String profile) {
        if (!valid(profile)) throw new IllegalArgumentException("Invalid profile name");
        return folder().resolve(profile + ".properties");
    }
    static boolean valid(String name) { return name.length() <= 36 && name.matches("[\\p{L}\\p{N}_-][\\p{L}\\p{N}_ -]*")
            && !name.endsWith(" ") && !name.matches("(?i)CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]"); }
    static List<String> saved() throws IOException {
        if (!Files.isDirectory(folder())) return List.of();
        try (var files = Files.list(folder())) {
            return files.filter(file -> Files.isRegularFile(file,java.nio.file.LinkOption.NOFOLLOW_LINKS)).map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".properties")).map(name -> name.substring(0,name.length() - 11))
                    .filter(HudProfiles::valid).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        }
    }
    static void classic() {
        for (var entry : entries()) reset(entry);
        HudSettings.spec().save();
    }
    static void vanilla() {
        for (var entry : entries()) reset(entry);
        for (Widget widget : Widget.values()) {
            if (widget.group != HudSettings.Group.EXTRA) widget.enabled.set(widget.group == HudSettings.Group.VANILLA);
        }
        HudSettings.spec().save();
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void reset(ConfigValue entry) { entry.set(entry.getDefault()); }
    static boolean exists(String name) { return valid(name) && Files.isRegularFile(path(name),java.nio.file.LinkOption.NOFOLLOW_LINKS); }
    static void save(String name) throws IOException {
        Path destination = path(name);
        Files.createDirectories(destination.getParent());
        Properties p = new Properties();
        for (var entry : entries()) p.setProperty(String.join(".",entry.getPath()), entry.get().toString());
        Path temporary = Files.createTempFile(destination.getParent(),"hud-",".tmp");
        try {
            try (Writer out = Files.newBufferedWriter(temporary,StandardCharsets.UTF_8)) { p.store(out,"Better HUD profile"); }
            Files.move(temporary,destination,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
    }
    static void load(String name) throws IOException {
        if (!exists(name)) throw new IOException("Profile not found");
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(path(name),StandardCharsets.UTF_8)) { p.load(in); }
        if (!p.containsKey(String.join(".",HudOptions.CLASSIC.getPath()))) HudOptions.CLASSIC.set(false);
        for (Widget widget : Widget.values()) {
            if (widget.placementOrder != null) reset(widget.placementOrder);
        }
        for (var entry : entries()) {
            String raw = p.getProperty(String.join(".",entry.getPath()));
            if (raw != null) restore(entry,raw);
        }
        HudSettings.spec().save();
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void restore(ConfigValue entry,String raw) {
        Object base = entry.getDefault();
        try {
            Object v;
            if (base instanceof Enum<?> e) v = Enum.valueOf(e.getDeclaringClass(),raw);
            else if (base instanceof Integer) v = Integer.valueOf(raw);
            else if (base instanceof Boolean && (raw.equals("true") || raw.equals("false"))) v = Boolean.valueOf(raw);
            else return;
            var spec = (net.minecraftforge.common.ForgeConfigSpec.ValueSpec)HudSettings.spec().getSpec().get(entry.getPath());
            if (spec != null && spec.test(v)) entry.set(v);
        } catch (IllegalArgumentException ignored) { /* Leave the current value alone when a profile line is invalid. */ }
    }
    private HudProfiles() {}
}
