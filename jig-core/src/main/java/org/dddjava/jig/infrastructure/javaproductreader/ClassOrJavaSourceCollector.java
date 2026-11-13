package org.dddjava.jig.infrastructure.javaproductreader;

import org.dddjava.jig.application.JigEventRepository;
import org.dddjava.jig.domain.model.sources.filesystem.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.util.stream.Collectors.*;

/**
 * classやjavaファイルを対象とするSourceReader
 */
public class ClassOrJavaSourceCollector {
    private static final Logger logger = LoggerFactory.getLogger(ClassOrJavaSourceCollector.class);

    private static final String DOC_FILES_DIRECTORY_NAME = "doc-files";

    private final JigEventRepository jigEventRepository;

    public ClassOrJavaSourceCollector(JigEventRepository jigEventRepository) {
        this.jigEventRepository = jigEventRepository;
    }

    private ClassFilePaths collectClassSources(SourceBasePaths sourceBasePaths) {
        return sourceBasePaths.classSourceBasePaths().stream()
                .map(classSourceBasePath -> collectSourcePathList(classSourceBasePath, path -> path.getFileName().toString().endsWith(".class")))
                .flatMap(List::stream)
                .collect(collectingAndThen(toUnmodifiableList(), ClassFilePaths::new));
    }

    private enum JavaFileType {ModuleInfoFile, PackageInfoFile, JavaFile, DocFile}

    private record JavaSourceCollection(JavaFilePaths javaFilePaths, DocFiles docFiles) {
    }

    /**
     * Javaソースの基準パスから .java と doc-files 配下のファイルを収集する。
     * javadoc と同様に doc-files 配下はソースとして扱わないため、doc-files 配下の .java は解析対象に含めない。
     */
    private JavaSourceCollection collectJavaSources(SourceBasePaths sourceBasePaths) {
        Map<JavaFileType, List<Path>> javaFiles = new EnumMap<>(JavaFileType.class);
        Map<String, DocFile> docFiles = new LinkedHashMap<>();
        for (Path basePath : sourceBasePaths.javaSourceBasePaths()) {
            Map<JavaFileType, List<Path>> collected = collectSourcePathList(basePath, path -> true).stream()
                    .flatMap(path -> javaFileType(basePath, path).map(type -> Map.entry(type, path)).stream())
                    .collect(groupingBy(Map.Entry::getKey, mapping(Map.Entry::getValue, toList())));
            collected.forEach((type, paths) -> javaFiles.computeIfAbsent(type, key -> new ArrayList<>()).addAll(paths));
            collected.getOrDefault(JavaFileType.DocFile, List.of()).forEach(path -> {
                var docFile = new DocFile(slashSeparated(basePath.relativize(path)), path);
                var existing = docFiles.putIfAbsent(docFile.relativePath(), docFile);
                if (existing != null) {
                    // 同じFQNのクラスが複数ある場合（JigTypes）と同じく、先に見つかった方を採用する
                    logger.warn("doc-files の {} が重複しています。{} を採用し、{} は無視します。",
                            docFile.relativePath(), existing.path(), docFile.path());
                }
            });
        }
        return new JavaSourceCollection(
                new JavaFilePaths(
                        javaFiles.getOrDefault(JavaFileType.PackageInfoFile, List.of()),
                        javaFiles.getOrDefault(JavaFileType.JavaFile, List.of())),
                new DocFiles(List.copyOf(docFiles.values())));
    }

    private static Optional<JavaFileType> javaFileType(Path basePath, Path path) {
        if (isUnderDocFiles(basePath.relativize(path))) {
            // シンボリックリンクはリンク先の実体が出力に含まれてしまうため対象外にする
            return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) ? Optional.of(JavaFileType.DocFile) : Optional.empty();
        }
        String fileName = path.getFileName().toString();
        if (!fileName.endsWith(".java")) {
            return Optional.empty();
        }
        return Optional.of(switch (fileName) {
            case "package-info.java" -> JavaFileType.PackageInfoFile;
            case "module-info.java" -> JavaFileType.ModuleInfoFile;
            default -> JavaFileType.JavaFile;
        });
    }

    /**
     * ファイル名を除くいずれかのディレクトリが doc-files であるか
     */
    private static boolean isUnderDocFiles(Path relativePath) {
        Path parent = relativePath.getParent();
        return parent != null && StreamSupport.stream(parent.spliterator(), false)
                .anyMatch(name -> name.toString().equals(DOC_FILES_DIRECTORY_NAME));
    }

    private static String slashSeparated(Path relativePath) {
        return StreamSupport.stream(relativePath.spliterator(), false)
                .map(Path::toString)
                .collect(joining("/"));
    }

    private List<Path> collectSourcePathList(Path basePath, Predicate<Path> filter) {
        try {
            if (!Files.exists(basePath)) {
                jigEventRepository.notify指定されたパスが存在しない(basePath);
                return List.of();
            }
            try (Stream<Path> pathStream = Files.walk(basePath)) {
                // Files.walkの列挙順はファイルシステム依存で不定なため、以降の解析結果を再現可能にするためにソートする
                return pathStream
                        .filter(filter)
                        .sorted()
                        .toList();
            }
        } catch (IOException | UncheckedIOException | SecurityException e) {
            jigEventRepository.notifyパスの収集に失敗しました(basePath, originalException(e));
            return List.of();
        }
    }

    private static Exception originalException(Exception e) {
        if (e instanceof UncheckedIOException uncheckedIOException) {
            return uncheckedIOException.getCause();
        }
        return e;
    }

    public FilesystemSources collectSources(SourceBasePaths sourceBasePaths) {
        logger.info("read paths: {}", sourceBasePaths);
        JavaSourceCollection javaSources = collectJavaSources(sourceBasePaths);
        return new FilesystemSources(sourceBasePaths, javaSources.javaFilePaths(), collectClassSources(sourceBasePaths), javaSources.docFiles());
    }
}
