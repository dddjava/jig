package org.dddjava.jig.domain.model.sources.javasources;

import org.dddjava.jig.domain.model.data.packages.PackageId;
import org.dddjava.jig.domain.model.data.types.TypeId;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
                // 起点が入れ子に指定されていても、パッケージのディレクトリになるよう最も深い起点を使う
                .max(Comparator.comparingInt(Path::getNameCount))
                .map(basePath -> basePath.relativize(sourcePath.getParent()).toString().replace('\\', '/'));
    }
}
