package ai.elthoria.mobile.graal;

import org.graalvm.nativeimage.hosted.Feature;
import org.graalvm.nativeimage.hosted.RuntimeReflection;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * GraalVM native-image {@link Feature} (adapted from Kompile's
 * {@code KompileJacksonReflectionFeature}) that automatically registers Elthoria's
 * Jackson-bound world-simulation POJOs, DTOs, records, and Kompile graph-reasoning query
 * result records for runtime reflection.
 */
public final class ElthoriaMobileReflectionFeature implements Feature {

    private static final List<Class<?>> JDK_COLLECTION_TYPES = List.of(
            ArrayList.class,
            LinkedList.class,
            HashSet.class,
            LinkedHashSet.class,
            TreeSet.class,
            HashMap.class,
            LinkedHashMap.class,
            TreeMap.class
    );

    private static final List<String> ALLOWED_PREFIXES = List.of(
            "ai/elthoria/",
            "ai/kompile/graph/reasoning/"
    );

    private static final List<String> EXCLUDED_PREFIXES = List.of(
            "ai/kompile/graph/reasoning/embedding/",
            "ai/kompile/graph/reasoning/debug/"
    );

    @Override
    public String getDescription() {
        return "Auto-registers Elthoria & Kompile graph-reasoning Jackson POJOs/records for mobile AOT reflection.";
    }

    @Override
    public void beforeAnalysis(BeforeAnalysisAccess access) {
        Set<String> classNames = new LinkedHashSet<>();
        List<Path> roots = access.getApplicationClassPath();
        if (roots != null) {
            for (Path root : roots) {
                collectClasses(root, classNames);
            }
        }

        int registered = 0;
        int skipped = 0;
        for (Class<?> jdkType : JDK_COLLECTION_TYPES) {
            try {
                RuntimeReflection.register(jdkType);
                RuntimeReflection.register(jdkType.getDeclaredConstructors());
                registered++;
            } catch (Throwable ignored) {
                skipped++;
            }
        }
        for (String className : classNames) {
            try {
                Class<?> clazz = access.findClassByName(className);
                if (clazz == null || clazz.isInterface() || clazz.isAnnotation() || clazz.isSynthetic()) {
                    continue;
                }
                if (Modifier.isAbstract(clazz.getModifiers()) && !clazz.isEnum()) {
                    continue;
                }
                Constructor<?>[] constructors = clazz.getDeclaredConstructors();
                Method[] methods = clazz.getDeclaredMethods();
                Field[] fields = clazz.getDeclaredFields();
                RuntimeReflection.register(clazz);
                RuntimeReflection.register(constructors);
                RuntimeReflection.register(methods);
                RuntimeReflection.register(fields);
                registered++;
            } catch (Throwable ignored) {
                skipped++;
            }
        }
        System.err.println("[ElthoriaMobileReflectionFeature] Registered " + registered
                + " classes (" + skipped + " skipped) for mobile AOT Jackson reflection.");
    }

    private static void collectClasses(Path root, Set<String> out) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        if (Files.isDirectory(root)) {
            try (var walk = Files.walk(root)) {
                walk.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                    String rel = root.relativize(p).toString().replace(File.separatorChar, '/');
                    maybeAdd(rel, out);
                });
            } catch (Exception ignored) {
            }
        } else if (root.toString().endsWith(".jar")) {
            try (ZipFile zip = new ZipFile(root.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
                        maybeAdd(entry.getName(), out);
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static void maybeAdd(String resourceName, Set<String> out) {
        for (String excluded : EXCLUDED_PREFIXES) {
            if (resourceName.startsWith(excluded)) {
                return;
            }
        }
        for (String prefix : ALLOWED_PREFIXES) {
            if (resourceName.startsWith(prefix)) {
                String name = resourceName.substring(0, resourceName.length() - ".class".length())
                        .replace('/', '.');
                out.add(name);
                return;
            }
        }
    }
}
