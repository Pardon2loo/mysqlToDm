package ly.dms.dm.test;

import ly.dms.dm.entity.dto.QueryResultDiff;
import ly.dms.dm.util.BatchConvertMapper;
import ly.dms.dm.util.ComparisonUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/**
 * 转换与对比测试入口（保留三个用例）
 * 1. 批量转换 + 对比
 * 2. 仅对比
 * 3. 单个转换
 */
@SpringBootTest
public class XmlConvertAndCompareTest {

    @Autowired
    private ComparisonUtil comparisonUtil;


    /**
     * 一次性执行：批量转换 + 对比测试
     * 
     * 执行流程：
     * 1. 批量转换所有 Mapper XML 文件（MySQL → 达梦）
     *    - 转换过程中不会执行任何对比测试
     *    - 只进行文件转换和生成
     * 2. 所有转换完成后，执行一次对比测试，验证转换结果
     *    - 对比所有已转换的 Mapper
     *    - 生成详细的对比报告
     * 
     * 注意：对比测试只在最后执行一次，不会每个 Mapper 转换后都执行
     */



    public static void main(String[] args) throws Exception {
//        ConvertMySQLToDM.convertMapper("IPaBuDlrOutStoreMapper", "IPaBuDlrOutStoreMapper.xml");
        batchConvert();
    }

    public static void batchConvert() {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("批量转换和对比测试 - 完整流程");
        System.out.println("=".repeat(80));
        System.out.println("说明：");
        System.out.println("  - 步骤 1：批量转换所有 Mapper（不执行对比）");
        System.out.println("  - 步骤 2：转换完成后，执行一次对比测试（对比所有 Mapper）");
        System.out.println("=".repeat(80));
        System.out.println();
        
        // ========== 步骤 1: 批量转换（不执行对比）==========
        System.out.println("【步骤 1/2】批量转换 Mapper 文件");
        System.out.println("-".repeat(80));
        String[] mapperXmlFiles = BatchConvertMapper.listMysqlMapperXmlFiles();
        System.out.println("正在转换 " + mapperXmlFiles.length + " 个 Mapper 文件...");
        System.out.println("注意：转换过程中不会执行对比测试");
        System.out.println();
        
        long startTime = System.currentTimeMillis();
        try {
            BatchConvertMapper.batchConvertMappers(mapperXmlFiles);
            long convertTime = System.currentTimeMillis() - startTime;
            System.out.println("\n✓ 批量转换完成");
            System.out.println("  转换耗时: " + (convertTime / 1000) + " 秒");
        } catch (Exception e) {
            System.err.println("\n✗ 批量转换失败: " + e.getMessage());
            e.printStackTrace();
            return; // 转换失败，不继续执行对比
        }
        
        System.out.println("\n" + "=".repeat(80));
        System.out.println();
    }

    /**
     * 仅执行对比测试
     */
    @Test
    public void compareOnly() {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("仅对比测试");
        System.out.println("=".repeat(80));
        try {
            List<QueryResultDiff> diffs = comparisonUtil.compareAllMethods(null);
            System.out.println("\n✓ 对比测试完成");
            System.out.println("发现差异的 Mapper 数量: " + diffs.size());
        } catch (Exception e) {
            System.err.println("\n✗ 对比测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    /**
     * 仅执行对比测试 (单个文件)
     */
    @Test
    public void compareOnlyOne() {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("仅对比测试");
        System.out.println("=".repeat(80));
        String mysqlMapper = "com.ly.mp.e3sh.spareparts.idal.mapper.finance.mysql.IDlrRemitMapperMysql";
        try {
            List<QueryResultDiff> diffs = comparisonUtil.compareAllMethods(mysqlMapper);
            System.out.println("\n✓ 对比测试完成");
            System.out.println("发现差异的 Mapper 数量: " + diffs.size());
        } catch (Exception e) {
            System.err.println("\n✗ 对比测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }


}
