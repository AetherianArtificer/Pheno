package com.aetherianartificer.pheno.api;

import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The public API contract: nothing under {@code api/v1} may name a loader type or an internal Pheno type; Gson is allowed, as Pheno is written in JSON.
 * Reads the compiled classes' constant pools directly, both class references and the type descriptors in method
 * and field signatures, so a type that only appears in a signature is caught too.
 */
class ApiV1IsolationTest {

    private static final String API_PREFIX = "com/aetherianartificer/pheno/api/v1/";
    private static final Pattern DESCRIPTOR_TYPE = Pattern.compile("L([A-Za-z0-9_$/]+);");

    @Test
    void apiV1NamesOnlyJavaMinecraftGsonAndItself() throws IOException {
        List<Path> files = apiClassFiles();
        assertFalse(files.isEmpty(), "no compiled api/v1 classes found; pheno.classes must point at the main output");
        List<String> leaks = new ArrayList<>();
        for (Path file : files) {
            for (String type : referencedTypes(file)) {
                if (!allowed(type)) leaks.add(file.getFileName() + " -> " + type);
            }
        }
        assertTrue(leaks.isEmpty(), "api/v1 leaks:\n" + String.join("\n", leaks));
    }

    private static boolean allowed(String type) {
        return type.startsWith("java/") || type.startsWith("net/minecraft/") || type.startsWith("com/google/gson/")
                || type.startsWith(API_PREFIX);
    }

    /** Every class named in the constant pool, plus every class in any type descriptor or signature string. */
    static Set<String> referencedTypes(Path file) throws IOException {
        Set<String> out = new TreeSet<>();
        try (InputStream raw = Files.newInputStream(file); DataInputStream in = new DataInputStream(raw)) {
            if (in.readInt() != 0xCAFEBABE) throw new IOException("not a class file: " + file);
            in.readUnsignedShort();
            in.readUnsignedShort();
            int count = in.readUnsignedShort();
            String[] utf8 = new String[count];
            List<Integer> classIndexes = new ArrayList<>();
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf8[i] = in.readUTF();
                    case 7 -> classIndexes.add(in.readUnsignedShort());
                    case 8, 16, 19, 20 -> in.readUnsignedShort();
                    case 3, 4 -> in.readInt();
                    case 5, 6 -> {
                        in.readLong();
                        i++;
                    }
                    case 9, 10, 11, 12, 17, 18 -> in.readInt();
                    case 15 -> {
                        in.readUnsignedByte();
                        in.readUnsignedShort();
                    }
                    default -> throw new IOException("unknown constant pool tag " + tag + " in " + file);
                }
            }
            for (int index : classIndexes) {
                String name = utf8[index];
                if (name == null) continue;
                if (name.startsWith("[")) {
                    Matcher m = DESCRIPTOR_TYPE.matcher(name);
                    while (m.find()) out.add(m.group(1));
                } else {
                    out.add(name);
                }
            }
            for (String s : utf8) {
                // Only descriptors and signatures, not names: a record keeps its parts as "levels;mostLevels", which
                // would read as a type.
                if (s == null || s.isEmpty() || "(L[<".indexOf(s.charAt(0)) < 0) continue;
                Matcher m = DESCRIPTOR_TYPE.matcher(s);
                while (m.find()) out.add(m.group(1));
            }
        }
        return out;
    }

    private static List<Path> apiClassFiles() throws IOException {
        List<Path> out = new ArrayList<>();
        for (String root : System.getProperty("pheno.classes", "").split(java.io.File.pathSeparator)) {
            if (root.isBlank()) continue;
            Path dir = Path.of(root).resolve(API_PREFIX);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.filter(p -> p.toString().endsWith(".class")).forEach(out::add);
            }
        }
        return out;
    }
}
