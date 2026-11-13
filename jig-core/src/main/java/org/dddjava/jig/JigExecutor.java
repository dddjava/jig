package org.dddjava.jig;

import org.dddjava.jig.adapter.JigDocumentGenerator;
import org.dddjava.jig.application.JigRepository;
import org.dddjava.jig.domain.model.data.packages.PackageId;
import org.dddjava.jig.domain.model.data.types.TypeId;
import org.dddjava.jig.domain.model.sources.filesystem.SourceBasePaths;
import org.dddjava.jig.infrastructure.configuration.Configuration;
import org.dddjava.jig.domain.model.data.git.GitRepositoryInfo;
import org.dddjava.jig.infrastructure.git.GitRepositoryReader;
import org.dddjava.jig.infrastructure.javaproductreader.DefaultJigRepositoryFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JigExecutor {
    private static final Logger logger = LoggerFactory.getLogger(JigExecutor.class);

    private final Configuration configuration;

    public JigExecutor(Configuration configuration) {
        this.configuration = configuration;
    }

    /**
     * 標準のJigExecutorを使用するエントリポイント
     */
    public static JigResult standard(Configuration configuration, SourceBasePaths sourceBasePaths) {
        Configuration executionConfiguration = configuration.newExecution();
        try {
            return executionConfiguration.jigMetrics()
                    .record(executionConfiguration.jigDocumentGenerator(),
                            () -> new JigExecutor(executionConfiguration).execute(sourceBasePaths));
        } finally {
            TypeId.clearCache();
            PackageId.clearCache();
        }
    }

    private JigResult execute(SourceBasePaths sourceBasePaths) {
        var startTime = System.currentTimeMillis();
        try {
            // configurationに従ってJigRepositoryの生成と初期化を行う。
            // 現状はローカルのJava/Classファイルを読む形なので固定実装だが雰囲気分けておく。
            // JARなどを読み取る場合やJavaファイルのみなどはSourceBasePathsの形も変わる想定。いつやるかは未定。
            // このフェーズで source -> data の変換を終え、以降は source は触らない。
            // ただし doc-files は解釈せずに出力先へ配置するもののため、ドキュメント生成時にコピーする。
            // 解析対象プロジェクトのgit情報をbest-effortで取得する
            GitRepositoryInfo gitRepositoryInfo = GitRepositoryReader.read(sourceBasePaths);

            DefaultJigRepositoryFactory jigRepositoryFactory = DefaultJigRepositoryFactory.init(configuration);
            JigRepository jigRepository = jigRepositoryFactory.createJigRepository(sourceBasePaths, gitRepositoryInfo.repositoryRoot());

            // JigRepositoryを参照してJIGドキュメントを生成する
            JigDocumentGenerator jigDocumentGenerator = configuration.jigDocumentGenerator();
            return jigDocumentGenerator.generate(jigRepository, gitRepositoryInfo);
        } finally {
            configuration.jigEventRepository().notifyWithLogger();
            logger.info("[JIG] all JIG documents completed: {} ms", System.currentTimeMillis() - startTime);
        }
    }
}
