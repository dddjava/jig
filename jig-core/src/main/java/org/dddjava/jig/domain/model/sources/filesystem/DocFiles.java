package org.dddjava.jig.domain.model.sources.filesystem;

import java.util.List;

/**
 * Javadocの doc-files 配下のファイル群
 *
 * javadoc と同じく、内容を解釈せずそのまま出力先に配置する。
 * 何を置くかは利用者の判断であり、種類やサイズで選別しない。
 */
public record DocFiles(List<DocFile> list) {

    public static DocFiles empty() {
        return new DocFiles(List.of());
    }
}
