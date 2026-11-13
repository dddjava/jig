/**
 * JIG が生成したサイトと、それを読むブラウザ資産との境界の契約。
 *
 * 入力は showcase fixture を解析した生成物で、Java 側の ShowcaseSiteContractTest が出力する。
 * 先に `./gradlew :jig-core:contractTest` を実行しておく必要がある（npm run test:contract がまとめて行う）。
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {SITE_DIRECTORY, assertSiteGenerated, loadData} = require('./site-directory');
const jigUtil = require('../../../main/resources/templates/assets/jig-util.js');

test.describe('生成サイトとブラウザ資産の境界', () => {

    test.before(assertSiteGenerated);

    test.describe('データJS', () => {
        // ページのJSが参照するグローバル名。変わると読み込み側が壊れる
        const DATA_GLOBALS = [
            ['domain-data.js', 'domainData'],
            ['glossary-data.js', 'glossaryData'],
            ['inbound-data.js', 'inboundData'],
            ['outbound-data.js', 'outboundData'],
            ['usecase-data.js', 'usecaseData'],
            ['package-data.js', 'packageData'],
            ['insight-data.js', 'insightData'],
            ['list-output-data.js', 'listData'],
            ['library-dependency-data.js', 'libraryDependencyData'],
            ['navigation-data.js', 'navigationData'],
            ['type-relations-data.js', 'typeRelationsData'],
            ['diagnostics-data.js', 'diagnosticsData'],
        ];

        DATA_GLOBALS.forEach(([fileName, globalName]) => {
            test(`${fileName} は globalThis.${globalName} を定義する`, () => {
                const container = loadData(fileName);

                assert.notEqual(container[globalName], undefined);
            });
        });

        test('ドメインモデルのデータは型とパッケージ根を持つ', () => {
            const {domainData} = loadData('domain-data.js');

            assert.ok(Array.isArray(domainData.types));
            assert.ok(domainData.types.length > 0);
            assert.ok(Array.isArray(domainData.domainPackageRoots));

            const order = domainData.types.find(type => type.fqn === 'showcase.domain.order.Order');
            assert.ok(order, 'ドメインの型が含まれていません');
            assert.ok(Array.isArray(order.fields));
            assert.ok(Array.isArray(order.methods));
        });

        test('用語集のデータはJavadoc由来の和名を持つ', () => {
            const {glossaryData} = loadData('glossary-data.js');

            const terms = Object.values(glossaryData.terms);
            assert.ok(terms.length > 0);
            assert.ok(JSON.stringify(terms).includes('注文番号'));
        });

        test('説明文中の doc-files への参照は、生成サイトに置かれたファイルへ解決される', () => {
            const {glossaryData} = loadData('glossary-data.js');
            const orderFqn = 'showcase.domain.order.Order';
            const reference = glossaryData.terms[orderFqn].description.match(/src="([^"]+)"/)?.[1];
            assert.equal(reference, 'doc-files/order-status.png', 'Javadoc の img がそのまま説明文に届いていません');

            const resolved = jigUtil.resolveDocFilesPath(reference, glossaryData.sourceDirectories[orderFqn]);

            assert.ok(fs.existsSync(path.join(SITE_DIRECTORY, resolved)), `解決先にファイルがありません: ${resolved}`);
        });

        test('ナビゲーションのデータは各ページへのリンクを持つ', () => {
            const {navigationData} = loadData('navigation-data.js');

            assert.ok(Array.isArray(navigationData.links));
            navigationData.links.forEach(link => {
                assert.equal(typeof link.href, 'string');
                assert.ok(link.href.endsWith('.html'), `hrefがページを指していません: ${link.href}`);
            });
        });

        test('引用符と山括弧を含む説明でもJSとして壊れない', () => {
            const {glossaryData} = loadData('glossary-data.js');

            // fixture の Quantity に仕込んだ説明。評価できている時点でエスケープは成立している
            const serialized = JSON.stringify(glossaryData);
            assert.ok(serialized.includes('数量'), '説明が読み取れていません');
        });
    });
});
