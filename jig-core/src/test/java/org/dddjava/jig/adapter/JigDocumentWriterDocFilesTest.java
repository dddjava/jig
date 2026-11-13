package org.dddjava.jig.adapter;

import org.dddjava.jig.domain.model.sources.filesystem.DocFile;
import org.dddjava.jig.domain.model.sources.filesystem.DocFiles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JigDocumentWriterDocFilesTest {

    @TempDir
    Path tempDir;

    @Test
    void doc_filesをソースと同じ相対配置でバイト単位のままコピーする() throws IOException {
        Path source = tempDir.resolve("src/com/example/doc-files/sub/image.png");
        Files.createDirectories(source.getParent());
        Files.write(source, new byte[]{(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF});
        Path output = tempDir.resolve("out");

        new JigDocumentWriter(output, Locale.JAPANESE)
                .copyDocFiles(new DocFiles(List.of(new DocFile("com/example/doc-files/sub/image.png", source))));

        assertEquals(-1L, Files.mismatch(source, output.resolve("doc-files/com/example/doc-files/sub/image.png")));
    }

    @Test
    void 既存のファイルは上書きする() throws IOException {
        Path source = tempDir.resolve("src/doc-files/a.txt");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "new");
        Path output = tempDir.resolve("out");
        Path copied = output.resolve("doc-files/doc-files/a.txt");
        Files.createDirectories(copied.getParent());
        Files.writeString(copied, "old");

        new JigDocumentWriter(output, Locale.JAPANESE)
                .copyDocFiles(new DocFiles(List.of(new DocFile("doc-files/a.txt", source))));

        assertEquals("new", Files.readString(copied));
    }
}
