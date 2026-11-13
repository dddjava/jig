package org.dddjava.jig.domain.model.sources.javasources;

import org.dddjava.jig.domain.model.data.packages.PackageId;
import org.dddjava.jig.domain.model.data.types.TypeId;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * 型・パッケージとJavaソースファイルパスの対応。
 * JigType本体には保持せず、別経路で参照するために用いる。
 *
 * @param javaSourceBasePaths ソースファイルパスの起点。{@link #sourceDirectory(Path)} の相対化に使う。
 */
public record TypeSourcePaths(Map<TypeId, Path> typeMap, Map<PackageId, Path> packageMap, List<Path> javaSourceBasePaths) {

    public static TypeSourcePaths empty() {
        return new TypeSourcePaths(Map.of(), Map.of(), List.of());
    }

    public Optional<Path> find(TypeId typeId) {
        return Optional.ofNullable(typeMap.get(typeId));
    }

    public Optional<Path> find(PackageId packageId) {
        return Optional.ofNullable(packageMap.get(packageId));
    }

    /**
     * ソースファイルのあるディレクトリを、起点からの相対パス（'/'区切り）で返す。
     * Javadocの doc-files への相対参照はこのディレクトリを起点に解決される。
     * デフォルトパッケージのソースは空文字になる。
     */
    public Optional<String> sourceDirectory(Path sourcePath) {
        return javaSourceBasePaths.stream()
                .filter(sourcePath::startsWith)
                .findFirst()
                .map(basePath -> StreamSupport.stream(basePath.relativize(sourcePath.getParent()).spliterator(), false)
                        .map(Path::toString)
                        .filter(name -> !name.isEmpty())
                        .collect(Collectors.joining("/")));
    }
}
