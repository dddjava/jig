package org.dddjava.jig.domain.model.sources.filesystem;

import java.nio.file.Path;

/**
 * Javadocの doc-files 配下のファイル
 *
 * @param relativePath ソースの基準パスからの相対パス（'/'区切り）。例: {@code com/example/order/doc-files/state.png}
 * @param path         実ファイルのパス
 */
public record DocFile(String relativePath, Path path) {
}
