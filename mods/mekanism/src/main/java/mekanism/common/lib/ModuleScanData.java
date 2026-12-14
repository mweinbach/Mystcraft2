/*
 * Mekanism 1.19.2 port - native Fabric annotation scanning.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.lib;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import mekanism.common.Mekanism;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * The annotations in one Mekanism module's classes. Forge collected these for every mod while discovering mods; Fabric has no
 * such scan, so the port reads the class files of the loaded Mekanism modules with ASM the first time they are needed.
 * Annotation values are stored the way Forge's scanner stored them: classes as {@link Type}, enums as {@link EnumHolder},
 * arrays as lists and nested annotations as maps.
 *
 * @param modId       The module's mod id.
 * @param displayName The module's name.
 * @param roots       The roots of the module's jar (or, in development, its output directories).
 * @param annotations Every annotation on a class, field or method in the module.
 */
public record ModuleScanData(String modId, String displayName, List<Path> roots, Set<AnnotationData> annotations) {

    /**
     * The Mekanism modules whose classes carry Mekanism's annotations, in load order.
     */
    private static final List<String> MODULES = List.of(Mekanism.MODID, "mekanismgenerators", "mekanismtools", "mekanismadditions");

    @Nullable
    private static List<ModuleScanData> scanData;

    /**
     * @param annotationType Annotation type.
     * @param targetType     What the annotation is on: a type, field or method.
     * @param clazz          Class the annotation is in.
     * @param memberName     The class name, the field name, or the method name followed by its descriptor.
     * @param annotationData Annotation values by name.
     */
    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz, String memberName, Map<String, Object> annotationData) {
    }

    /**
     * An enum annotation value.
     *
     * @param desc  Descriptor of the enum type.
     * @param value Name of the enum constant.
     */
    public record EnumHolder(String desc, String value) {
    }

    /**
     * Scans the loaded Mekanism modules once and returns their annotations. In development every module shares its output
     * directories, so each root is scanned once.
     */
    public static synchronized List<ModuleScanData> get() {
        if (scanData == null) {
            List<ModuleScanData> data = new ArrayList<>();
            Set<Path> seen = new HashSet<>();
            for (String modId : MODULES) {
                ModContainer container = FabricLoader.getInstance().getModContainer(modId).orElse(null);
                if (container != null) {
                    List<Path> roots = container.getRootPaths().stream().filter(seen::add).toList();
                    data.add(scan(modId, container.getMetadata().getName(), roots));
                }
            }
            scanData = List.copyOf(data);
        }
        return scanData;
    }

    /**
     * The first existing match among the roots, or a path in the first root that does not exist.
     */
    public Path findResource(String... pathName) {
        if (pathName.length == 0) {
            throw new IllegalArgumentException("Missing path");
        }
        Path fallback = null;
        for (Path root : roots) {
            Path path = root.resolve(String.join(root.getFileSystem().getSeparator(), pathName));
            if (Files.exists(path)) {
                return path;
            } else if (fallback == null) {
                fallback = path;
            }
        }
        return fallback == null ? Path.of(String.join("/", pathName)) : fallback;
    }

    private static ModuleScanData scan(String modId, String displayName, List<Path> roots) {
        Set<AnnotationData> annotations = new LinkedHashSet<>();
        for (Path root : roots) {
            try (Stream<Path> files = Files.walk(root)) {
                files.filter(path -> path.toString().endsWith(".class")).forEach(path -> {
                    try (InputStream stream = Files.newInputStream(path)) {
                        new ClassReader(stream).accept(new Scanner(annotations::add), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return new ModuleScanData(modId, displayName, List.copyOf(roots), annotations);
    }

    private static final class Scanner extends ClassVisitor {

        private final Consumer<AnnotationData> sink;
        private Type clazz;

        Scanner(Consumer<AnnotationData> sink) {
            super(Opcodes.ASM9);
            this.sink = sink;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            clazz = Type.getObjectType(name);
        }

        private AnnotationVisitor collect(String descriptor, ElementType targetType, String memberName) {
            Map<String, Object> values = new HashMap<>();
            sink.accept(new AnnotationData(Type.getType(descriptor), targetType, clazz, memberName, values));
            return new ValueCollector(values::put);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            return collect(descriptor, ElementType.TYPE, clazz.getClassName());
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            return new FieldVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                    return collect(annotationDescriptor, ElementType.FIELD, name);
                }
            };
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                    return collect(annotationDescriptor, ElementType.METHOD, name + descriptor);
                }
            };
        }
    }

    private interface ValueSink {

        void accept(String name, Object value);
    }

    private static final class ValueCollector extends AnnotationVisitor {

        private final ValueSink sink;

        ValueCollector(ValueSink sink) {
            super(Opcodes.ASM9);
            this.sink = sink;
        }

        @Override
        public void visit(String name, Object value) {
            sink.accept(name, value);
        }

        @Override
        public void visitEnum(String name, String descriptor, String value) {
            sink.accept(name, new EnumHolder(descriptor, value));
        }

        @Override
        public AnnotationVisitor visitAnnotation(String name, String descriptor) {
            Map<String, Object> nested = new HashMap<>();
            sink.accept(name, nested);
            return new ValueCollector(nested::put);
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            List<Object> values = new ArrayList<>();
            sink.accept(name, values);
            return new ValueCollector((ignored, value) -> values.add(value));
        }
    }
}
