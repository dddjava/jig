package org.dddjava.jig.infrastructure.javaproductreader;

import org.dddjava.jig.application.JigEventRepository;
import org.dddjava.jig.domain.model.sources.filesystem.DocFile;
import org.dddjava.jig.domain.model.sources.filesystem.FilesystemSources;
import org.dddjava.jig.domain.model.sources.filesystem.SourceBasePath;
import org.dddjava.jig.domain.model.sources.filesystem.SourceBasePaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ClassOrJavaSourceCollectorDocFilesTest {

    @TempDir
    Path tempDir;

    @Test
    void doc_files配下のファイルをソースの起点からの相対パスで収集する() throws IOException {
        Path base = tempDir.resolve("src/main/java");
        write(base.resolve("com/example/order/Order.java"));
        write(base.resolve("com/example/order/doc-files/state.png"));
        write(base.resolve("com/example/order/doc-files/sub/detail.svg"));
        write(base.resolve("com/example/doc-files/overview.png"));

        var actual = collect(base);

        assertEquals(List.of(
                "com/example/doc-files/overview.png",
                "com/example/order/doc-files/state.png",
                "com/example/order/doc-files/sub/detail.svg"
        ), relativePaths(actual));
    }

    @Test
    void doc_files配下のjavaファイルは解析対象に含めない() throws IOException {
        Path base = tempDir.resolve("src/main/java");
        write(base.resolve("com/example/Foo.java"));
        write(base.resolve("com/example/doc-files/Example.java"));

        var actual = collect(base);

        assertEquals(List.of(base.resolve("com/example/Foo.java")), List.copyOf(actual.javaFilePaths().javaPaths()));
        assertEquals(List.of("com/example/doc-files/Example.java"), relativePaths(actual));
    }

    @Test
    void doc_filesがなければ空() throws IOException {
        Path base = tempDir.resolve("src/main/java");
        write(base.resolve("com/example/Foo.java"));

        assertEquals(List.of(), collect(base).docFiles().list());
    }

    @Test
    void 複数の起点で同じ相対パスがある場合は先に見つかった方を採用する() throws IOException {
        Path first = tempDir.resolve("a/src/main/java");
        Path second = tempDir.resolve("b/src/main/java");
        write(first.resolve("com/example/doc-files/x.png"));
        write(second.resolve("com/example/doc-files/x.png"));
        write(second.resolve("com/example/doc-files/y.png"));

        var actual = collect(first, second);

        assertEquals(List.of(
                new DocFile("com/example/doc-files/x.png", first.resolve("com/example/doc-files/x.png")),
                new DocFile("com/example/doc-files/y.png", second.resolve("com/example/doc-files/y.png"))
        ), actual.docFiles().list());
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "シンボリックリンクの作成に権限が必要なため")
    void シンボリックリンクは収集しない() throws IOException {
        Path base = tempDir.resolve("src/main/java");
        Path outside = tempDir.resolve("outside.txt");
        write(outside);
        write(base.resolve("com/example/doc-files/real.png"));
        Files.createSymbolicLink(base.resolve("com/example/doc-files/link.txt"), outside);

        assertEquals(List.of("com/example/doc-files/real.png"), relativePaths(collect(base)));
    }

    private FilesystemSources collect(Path... javaBasePaths) {
        var sourceBasePaths = new SourceBasePaths(new SourceBasePath(List.of()), new SourceBasePath(List.of(javaBasePaths)));
        return new ClassOrJavaSourceCollector(new JigEventRepository(Locale.JAPANESE)).collectSources(sourceBasePaths);
    }

    private static List<String> relativePaths(FilesystemSources sources) {
        return sources.docFiles().list().stream().map(DocFile::relativePath).toList();
    }

    private static void write(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, path.getFileName().toString());
    }
}
