package ly.dms.dm.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 通用 MyBatis Mapper 迁移工具。
 *
 * 默认规则:
 * 1. 从源仓库扫描 src/main/resources/mapper 下的 *Mapper.xml
 * 2. 按 XML namespace 定位原 Mapper 接口
 * 3. 在目标仓库生成 原包名 + ".mysql" 的新接口，并在类名后追加 Mysql
 * 4. XML 拷贝到 src/main/resources/mapper/mysql，并将 namespace 改为新接口全限定名
 * 5. Mapper 直接或间接依赖的 com.ly.* 本地类按原包路径拷贝到目标仓库
 *
 * 运行示例:
 * java ly.dms.dm.test.MybatisMapperMigrationTool
 * java ly.dms.dm.test.MybatisMapperMigrationTool D:\qiwei\busi-csc-clue-service D:\xinchuang\ly-dms-dm
 */
public final class MybatisMapperMigrationTool {

    private static final String DEFAULT_SOURCE_REPO = "D:\\qiwei\\mp-base-service";
    private static final String DEFAULT_TARGET_REPO = "D:\\qiwei\\ly-dms-dm";
    private static final String MODE_MIGRATE = "migrate";
    private static final String MODE_SYNC_BACK = "sync-back";

    private static final Pattern PACKAGE_PATTERN = Pattern.compile("(?m)^\\s*package\\s+([A-Za-z0-9_\\.]+)\\s*;");
    private static final Pattern TYPE_PATTERN = Pattern.compile("(?m)^\\s*public\\s+(?:interface|class|enum)\\s+([A-Za-z0-9_]+)\\b");
    private static final Pattern IMPORT_PATTERN = Pattern.compile("(?m)^\\s*import\\s+([A-Za-z0-9_\\.]+)\\s*;");
    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("<mapper\\s+namespace=\"([^\"]+)\"");

    private MybatisMapperMigrationTool() {
    }

    public static void main(String[] args) throws IOException {
        String mode = args.length > 0 ? args[0] : MODE_SYNC_BACK;
        if (MODE_SYNC_BACK.equalsIgnoreCase(mode)) {
            Path targetRepo = args.length > 1 ? Paths.get(args[1]) : Paths.get(DEFAULT_TARGET_REPO);
            Path sourceRepo = args.length > 2 ? Paths.get(args[2]) : Paths.get(DEFAULT_SOURCE_REPO);
            String mapperSubDir = args.length > 3 ? args[3] : "dm";
            SyncBackResult result = syncConvertedXmlBackToSource(targetRepo, sourceRepo, mapperSubDir);
            System.out.printf("Synced XML files back to source: %d%n", result.syncedCount());
            if (!result.syncedFiles().isEmpty()) {
                System.out.println("Synced files:");
                result.syncedFiles().forEach(System.out::println);
            }
            if (!result.skippedFiles().isEmpty()) {
                System.out.println("Skipped files:");
                result.skippedFiles().forEach(System.out::println);
            }
            return;
        }

        Path sourceRepo = args.length > 1 ? Paths.get(args[1]) : Paths.get(DEFAULT_SOURCE_REPO);
        Path targetRepo = args.length > 2 ? Paths.get(args[2]) : Paths.get(DEFAULT_TARGET_REPO);
        MigrationResult result = migrate(sourceRepo, targetRepo);
        System.out.printf("Migrated mapper XML files: %d%n", result.migratedMapperCount());
        System.out.printf("Copied dependency classes: %d%n", result.copiedDependencyCount());
        if (!result.skippedFiles().isEmpty()) {
            System.out.println("Skipped files:");
            result.skippedFiles().forEach(System.out::println);
        }
    }

    public static MigrationResult migrate(Path sourceRepo, Path targetRepo) throws IOException {
        Objects.requireNonNull(sourceRepo, "sourceRepo");
        Objects.requireNonNull(targetRepo, "targetRepo");

        Map<String, Path> javaIndex = buildJavaIndex(sourceRepo);
        Set<String> copiedDependencies = new HashSet<>();
        List<String> skippedFiles = new ArrayList<>();
        int migratedMapperCount = 0;

        for (Path xmlFile : listMapperXmlFiles(sourceRepo)) {
            String xmlContent = Files.readString(xmlFile, StandardCharsets.UTF_8);
            Matcher namespaceMatcher = NAMESPACE_PATTERN.matcher(xmlContent);
            if (!namespaceMatcher.find()) {
                skippedFiles.add("XML without namespace: " + xmlFile);
                continue;
            }

            String originalNamespace = namespaceMatcher.group(1);
            Path mapperSource = javaIndex.get(originalNamespace);
            if (mapperSource == null) {
                skippedFiles.add("XML without matching mapper: " + xmlFile + " => " + originalNamespace);
                continue;
            }

            JavaSource mapperJava = parseJavaSource(mapperSource);
            String newPackageName = mapperJava.packageName() + ".mysql";
            String newTypeName = mapperJava.typeName() + "Mysql";
            String newNamespace = newPackageName + "." + newTypeName;

            String newMapperContent = renameMapper(
                    mapperJava.content(),
                    mapperJava.packageName(),
                    mapperJava.typeName(),
                    newPackageName,
                    newTypeName
            );
            Path targetMapperPath = targetRepo.resolve("src/main/java")
                    .resolve(newPackageName.replace('.', '/'))
                    .resolve(newTypeName + ".java");
            writeUtf8(targetMapperPath, newMapperContent);

            copyDependencies(mapperJava.imports(), javaIndex, targetRepo, copiedDependencies, skippedFiles);

            String newXmlContent = replaceFirst(
                    xmlContent,
                    Pattern.compile("(<mapper\\s+namespace=\")[^\"]+(\")"),
                    "$1" + Matcher.quoteReplacement(newNamespace) + "$2"
            );
            Path targetXmlPath = targetRepo.resolve("src/main/resources/mapper/mysql").resolve(xmlFile.getFileName());
            writeUtf8(targetXmlPath, newXmlContent);
            migratedMapperCount++;
        }

        return new MigrationResult(migratedMapperCount, copiedDependencies.size(), skippedFiles);
    }

    public static SyncBackResult syncConvertedXmlBackToSource(Path targetRepo, Path sourceRepo, String mapperSubDir) throws IOException {
        Objects.requireNonNull(targetRepo, "targetRepo");
        Objects.requireNonNull(sourceRepo, "sourceRepo");
        String actualSubDir = (mapperSubDir == null || mapperSubDir.isBlank()) ? "dm" : mapperSubDir.trim();

        Path convertedMapperDir = targetRepo.resolve("src/main/resources/mapper").resolve(actualSubDir);
        List<String> syncedFiles = new ArrayList<>();
        List<String> skippedFiles = new ArrayList<>();

        if (!Files.isDirectory(convertedMapperDir)) {
            skippedFiles.add("Converted mapper directory not found: " + convertedMapperDir);
            return new SyncBackResult(0, syncedFiles, skippedFiles);
        }

        Map<String, Path> sourceXmlIndex = buildXmlIndex(sourceRepo);

        try (Stream<Path> paths = Files.walk(convertedMapperDir)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".xml"))
                    .sorted(Path::compareTo)
                    .forEach(path -> {
                        try {
                            String xmlContent = Files.readString(path, StandardCharsets.UTF_8);
                            Matcher namespaceMatcher = NAMESPACE_PATTERN.matcher(xmlContent);
                            if (!namespaceMatcher.find()) {
                                skippedFiles.add("XML without namespace: " + path);
                                return;
                            }

                            String targetNamespace = namespaceMatcher.group(1);
                            String sourceNamespace = normalizeSourceNamespace(targetNamespace);
                            Path targetPath = sourceXmlIndex.get(sourceNamespace);
                            if (targetPath == null) {
                                skippedFiles.add("Source XML not found for namespace: " + sourceNamespace + " <- " + path);
                                return;
                            }

                            writeUtf8(targetPath, Files.readString(path, StandardCharsets.UTF_8));
                            syncedFiles.add(path + " -> " + targetPath);
                        } catch (IOException e) {
                            skippedFiles.add("Failed to sync: " + path + " => " + e.getMessage());
                        }
                    });
        }

        return new SyncBackResult(syncedFiles.size(), syncedFiles, skippedFiles);
    }

    private static Map<String, Path> buildXmlIndex(Path sourceRepo) throws IOException {
        Map<String, Path> xmlIndex = new HashMap<>();
        try (Stream<Path> paths = Files.walk(sourceRepo)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".xml"))
                    .filter(path -> path.toString().replace('\\', '/').contains("/src/main/resources/mapper/"))
                    .forEach(xmlFile -> {
                        try {
                            String content = Files.readString(xmlFile, StandardCharsets.UTF_8);
                            Matcher namespaceMatcher = NAMESPACE_PATTERN.matcher(content);
                            if (namespaceMatcher.find()) {
                                xmlIndex.put(namespaceMatcher.group(1), xmlFile);
                            }
                        } catch (IOException ignored) {
                        }
                    });
        }
        return xmlIndex;
    }

    private static String normalizeSourceNamespace(String targetNamespace) {
        if (targetNamespace.contains(".mysql.")) {
            String normalized = targetNamespace.replace(".mysql.", ".");
            if (normalized.endsWith("Mysql")) {
                return normalized.substring(0, normalized.length() - "Mysql".length());
            }
            return normalized;
        }
        return targetNamespace;
    }

    private static Map<String, Path> buildJavaIndex(Path sourceRepo) throws IOException {
        Map<String, Path> javaIndex = new HashMap<>();
        try (Stream<Path> javaRoots = Files.walk(sourceRepo)) {
            javaRoots.filter(Files::isDirectory)
                    .filter(path -> path.toString().replace('\\', '/').endsWith("/src/main/java"))
                    .forEach(javaRoot -> {
                        try (Stream<Path> javaFiles = Files.walk(javaRoot)) {
                            javaFiles.filter(Files::isRegularFile)
                                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                                    .forEach(javaFile -> {
                                        try {
                                            JavaSource javaSource = parseJavaSource(javaFile);
                                            javaIndex.put(javaSource.packageName() + "." + javaSource.typeName(), javaFile);
                                        } catch (IllegalArgumentException | IOException ignored) {
                                        }
                                    });
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        return javaIndex;
    }

    private static List<Path> listMapperXmlFiles(Path sourceRepo) throws IOException {
        List<Path> xmlFiles = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(sourceRepo)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("Mapper.xml"))
                    .filter(path -> path.toString().replace('\\', '/').contains("/src/main/resources/mapper/"))
                    .forEach(xmlFiles::add);
        }
        xmlFiles.sort(Path::compareTo);
        return xmlFiles;
    }

    private static void copyDependencies(List<String> imports,
                                         Map<String, Path> javaIndex,
                                         Path targetRepo,
                                         Set<String> copiedDependencies,
                                         List<String> skippedFiles) throws IOException {
        Deque<String> queue = new ArrayDeque<>(imports);
        while (!queue.isEmpty()) {
            String importFqcn = queue.removeFirst();
            if (!importFqcn.startsWith("com.ly.") || copiedDependencies.contains(importFqcn)) {
                continue;
            }

            Path sourceJava = javaIndex.get(importFqcn);
            if (sourceJava == null) {
                skippedFiles.add("Dependency not found: " + importFqcn);
                continue;
            }

            JavaSource dependencySource = parseJavaSource(sourceJava);
            Path targetDependency = targetRepo.resolve("src/main/java")
                    .resolve(dependencySource.packageName().replace('.', '/'))
                    .resolve(dependencySource.typeName() + ".java");
            writeUtf8(targetDependency, dependencySource.content());
            copiedDependencies.add(importFqcn);

            for (String nestedImport : dependencySource.imports()) {
                if (nestedImport.startsWith("com.ly.") && !copiedDependencies.contains(nestedImport)) {
                    queue.addLast(nestedImport);
                }
            }
        }
    }

    private static JavaSource parseJavaSource(Path javaFile) throws IOException {
        String content = Files.readString(javaFile, StandardCharsets.UTF_8);
        Matcher packageMatcher = PACKAGE_PATTERN.matcher(content);
        Matcher typeMatcher = TYPE_PATTERN.matcher(content);
        if (!packageMatcher.find() || !typeMatcher.find()) {
            throw new IllegalArgumentException("No package or public type: " + javaFile);
        }

        List<String> imports = new ArrayList<>();
        Matcher importMatcher = IMPORT_PATTERN.matcher(content);
        while (importMatcher.find()) {
            imports.add(importMatcher.group(1));
        }
        return new JavaSource(content, packageMatcher.group(1), typeMatcher.group(1), imports);
    }

    private static String renameMapper(String content,
                                       String originalPackage,
                                       String originalType,
                                       String newPackage,
                                       String newType) {
        String updated = replaceFirst(
                content,
                Pattern.compile("(?m)^(\\s*package\\s+)" + Pattern.quote(originalPackage) + "(\\s*;)"),
                "$1" + Matcher.quoteReplacement(newPackage) + "$2"
        );
        return replaceFirst(
                updated,
                Pattern.compile("(?m)^(\\s*public\\s+(?:interface|class|enum)\\s+)" + Pattern.quote(originalType) + "(\\b)"),
                "$1" + Matcher.quoteReplacement(newType) + "$2"
        );
    }

    private static String replaceFirst(String content, Pattern pattern, String replacement) {
        Matcher matcher = pattern.matcher(content);
        if (!matcher.find()) {
            return content;
        }
        return matcher.replaceFirst(replacement);
    }

    private static void writeUtf8(Path targetFile, String content) throws IOException {
        Files.createDirectories(targetFile.getParent());
        Files.writeString(targetFile, content, StandardCharsets.UTF_8);
    }

    private record JavaSource(String content, String packageName, String typeName, List<String> imports) {
    }

    public record MigrationResult(int migratedMapperCount, int copiedDependencyCount, List<String> skippedFiles) {
    }

    public record SyncBackResult(int syncedCount, List<String> syncedFiles, List<String> skippedFiles) {
    }
}
