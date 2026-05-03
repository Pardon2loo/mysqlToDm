package ly.dms.dm.util;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 批量转换 Mapper 工具
 * 用于批量转换多个 Mapper 文件
 */
public class BatchConvertMapper {

    private static final Path DEFAULT_MYSQL_XML_DIR = Paths.get("src", "main", "resources", "mapper", "mysql");
    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("namespace\\s*=\\s*\"([^\"]+)\"");
    
    /**
     * 批量转换 Mapper 文件
     * 
     * @param mapperXmlFiles Mapper XML 文件名列表（不含路径）
     */
    public static void batchConvertMappers(String[] mapperXmlFiles) {
        System.out.println("=".repeat(80));
        System.out.println("批量转换 Mapper 工具");
        System.out.println("=".repeat(80));
        System.out.println("待转换文件数量: " + mapperXmlFiles.length);
        System.out.println();
        
        List<String> successList = new ArrayList<>();
        List<String> failList = new ArrayList<>();
        List<String> missingList = new ArrayList<>();
        
        for (int i = 0; i < mapperXmlFiles.length; i++) {
            String xmlFile = mapperXmlFiles[i];
            System.out.println("\n" + "=".repeat(80));
            System.out.println("[" + (i + 1) + "/" + mapperXmlFiles.length + "] 正在转换: " + xmlFile);
            System.out.println("=".repeat(80));
            
            try {
                // 从 XML 文件名提取 Mapper 接口名
                // 例如: CheckWarehousingMapper.xml -> ICheckWarehousingMapper
                String mapperInterfaceName = extractMapperInterfaceName(xmlFile);
                
                if (mapperInterfaceName == null) {
                    System.err.println("✗ 无法从文件名提取 Mapper 接口名: " + xmlFile);
                    failList.add(xmlFile + " (无法提取接口名)");
                    continue;
                }
                
                // 如果源和本地都找不到对应 Mapper，记录并跳过
                if (!sourceJavaExists(mapperInterfaceName) && !localJavaExists(mapperInterfaceName)) {
                    String missing = mapperInterfaceName + ".java (from " + xmlFile + ")";
                    System.err.println("✗ 未找到 Mapper 文件: " + missing);
                    missingList.add(missing);
                    continue;
                }

                // 执行转换
                ConvertMySQLToDM.convertMapper(mapperInterfaceName, xmlFile);
                successList.add(xmlFile);
                System.out.println("✓ 转换成功: " + xmlFile);
                
            } catch (Exception e) {
                System.err.println("✗ 转换失败: " + xmlFile);
                System.err.println("  错误: " + e.getMessage());
                e.printStackTrace();
                failList.add(xmlFile + " (" + e.getMessage() + ")");
            }
        }
        
        // 输出汇总
        System.out.println("\n" + "=".repeat(80));
        System.out.println("批量转换完成");
        System.out.println("=".repeat(80));
        System.out.println("成功: " + successList.size() + " 个");
        System.out.println("失败: " + failList.size() + " 个");
        
        if (!successList.isEmpty()) {
            System.out.println("\n成功列表:");
            for (String file : successList) {
                System.out.println("  ✓ " + file);
            }
        }
        
        if (!failList.isEmpty()) {
            System.out.println("\n失败列表:");
            for (String file : failList) {
                System.out.println("  ✗ " + file);
            }
        }

        if (!missingList.isEmpty()) {
            System.out.println("\n未找到的 Mapper 列表:");
            for (String item : missingList) {
                System.out.println("  ⚠ " + item);
            }
        }
    }

    /**
     * 自动扫描 src/main/resources/mapper/mysql 下的全部 XML 并批量转换。
     */
    public static void batchConvertMysqlDirectory() {
        batchConvertMappers(listMysqlMapperXmlFiles());
    }

    /**
     * 列出 src/main/resources/mapper/mysql 下的全部 XML 文件名。
     */
    public static String[] listMysqlMapperXmlFiles() {
        if (!Files.exists(DEFAULT_MYSQL_XML_DIR)) {
            return new String[0];
        }

        try (Stream<Path> stream = Files.list(DEFAULT_MYSQL_XML_DIR)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .filter(name -> name.endsWith(".xml"))
                    .sorted()
                    .toArray(String[]::new);
        } catch (IOException e) {
            throw new RuntimeException("扫描 mapper/mysql 目录失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 从 XML 文件名提取 Mapper 接口名
     * 例如: CheckWarehousingMapper.xml -> ICheckWarehousingMapper
     *       ClaimStatementMapper.xml -> IClaimStatementMapper
     */
    private static String extractMapperInterfaceName(String xmlFileName) {
        String namespaceDerivedName = extractMapperInterfaceNameFromNamespace(xmlFileName);
        if (namespaceDerivedName != null && !namespaceDerivedName.isEmpty()) {
            return namespaceDerivedName;
        }

        // 移除 .xml 后缀
        String name = xmlFileName;
        if (name.endsWith(".xml")) {
            name = name.substring(0, name.length() - 4);
        }
        
        // 如果已经以 I 开头，直接返回
        if (name.startsWith("I") && name.length() > 1 && Character.isUpperCase(name.charAt(1))) {
            return name;
        }
        
        // 如果是 DAO 结尾，保持原名（如 TPaBuDlrAccountHisDAO）
        if (name.endsWith("DAO")) {
            return name;
        }

        // 如果以 Mapper 结尾，优先匹配 I 前缀是否存在
        if (name.endsWith("Mapper")) {
            String iName = "I" + name;
            if (sourceJavaExists(iName)) {
                return iName;
            }
            if (sourceJavaExists(name)) {
                return name;
            }
            return name; // 默认保持原名
        }
        
        // 其他情况：默认加 I 前缀和 Mapper 后缀
        String fallback = "I" + name + "Mapper";
        if (sourceJavaExists(fallback)) {
            return fallback;
        }
        if (sourceJavaExists(name)) {
            return name;
        }
        return fallback;
    }

    private static String extractMapperInterfaceNameFromNamespace(String xmlFileName) {
        Path xmlPath = DEFAULT_MYSQL_XML_DIR.resolve(xmlFileName);
        if (!Files.exists(xmlPath)) {
            return null;
        }

        try {
            String content = Files.readString(xmlPath);
            Matcher matcher = NAMESPACE_PATTERN.matcher(content);
            if (!matcher.find()) {
                return null;
            }

            String namespace = matcher.group(1);
            int lastDot = namespace.lastIndexOf('.');
            if (lastDot < 0 || lastDot == namespace.length() - 1) {
                return null;
            }

            String className = namespace.substring(lastDot + 1);
            if (className.endsWith("Mysql")) {
                className = className.substring(0, className.length() - "Mysql".length());
            }
            return className;
        } catch (IOException e) {
            throw new RuntimeException("读取 XML namespace 失败: " + xmlFileName, e);
        }
    }

    private static boolean sourceJavaExists(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        Path sourceRoot = Paths.get("D:\\xinchuang\\dfyyc-dms-features-dev-dms");
        if (!Files.exists(sourceRoot)) {
            return false;
        }
        try {
            return javaFileExists(sourceRoot, className) || javaFileExists(sourceRoot, toMysqlClassName(className));
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean localJavaExists(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        Path localRoot = Paths.get("src", "main", "java");
        if (!Files.exists(localRoot)) {
            return false;
        }
        try {
            return javaFileExists(localRoot, className) || javaFileExists(localRoot, toMysqlClassName(className));
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean javaFileExists(Path root, String className) throws IOException {
        if (className == null || className.isEmpty()) {
            return false;
        }
        final boolean[] found = {false};
        final String target = className + ".java";
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (file.getFileName() != null && file.getFileName().toString().equals(target)) {
                    found[0] = true;
                    return FileVisitResult.TERMINATE;
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return found[0];
    }

    private static String toMysqlClassName(String className) {
        if (className == null || className.isEmpty() || className.endsWith("Mysql")) {
            return className;
        }
        return className + "Mysql";
    }
    
    /**
     * 清除旧的 Mapper 文件（可选）
     * 清除 src/main/java/ly/dms/dm/mapper/mysql 和 src/main/java/ly/dms/dm/mapper/dm 目录下的所有文件
     */
    public static void clearOldMappers() throws IOException {
        System.out.println("=".repeat(80));
        System.out.println("清除旧的 Mapper 文件");
        System.out.println("=".repeat(80));
        
        Path mysqlMapperDir = Paths.get("src", "main", "java", "ly", "dms", "dm", "mapper", "mysql");
        Path dmMapperDir = Paths.get("src", "main", "java", "ly", "dms", "dm", "mapper", "dm");
        Path mysqlXmlDir = Paths.get("src", "main", "resources", "mapper", "mysql");
        Path dmXmlDir = Paths.get("src", "main", "resources", "mapper", "dm");
        
        int deletedCount = 0;
        
        // 清除 MySQL Mapper Java 文件
        if (Files.exists(mysqlMapperDir)) {
            deletedCount += deleteDirectoryContents(mysqlMapperDir, "*.java");
        }
        
        // 清除 DM Mapper Java 文件
        if (Files.exists(dmMapperDir)) {
            deletedCount += deleteDirectoryContents(dmMapperDir, "*.java");
        }
        
        // 清除 MySQL XML 文件（保留备份）
        if (Files.exists(mysqlXmlDir)) {
            deletedCount += deleteDirectoryContents(mysqlXmlDir, "*.xml");
        }
        
        // 清除 DM XML 文件
        if (Files.exists(dmXmlDir)) {
            deletedCount += deleteDirectoryContents(dmXmlDir, "*.xml");
        }
        
        System.out.println("✓ 已清除 " + deletedCount + " 个文件");
    }
    
    /**
     * 删除目录下的指定类型文件
     */
    private static int deleteDirectoryContents(Path dir, String pattern) throws IOException {
        if (!Files.exists(dir)) {
            return 0;
        }
        
        final int[] count = {0};
        final PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (matcher.matches(file.getFileName())) {
                    Files.delete(file);
                    count[0]++;
                    System.out.println("  删除: " + file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        
        return count[0];
    }
    
    /**
     * 主方法：批量转换指定的 Mapper 文件
     */
    public static void main(String[] args) {
        // 用户提供的需要转换的 Mapper XML 文件列表
        String[] mapperXmlFiles = {
            "CheckWarehousingMapper.xml",
            "ClaimStatementMapper.xml",
            "DlrRemitSeachMapper.xml",
            "IPaBuSapOrderInvoiceMapper.xml",
            "SparePartsIndexMapper.xml",
            "OtherOutboundSearchMapper.xml",
            "SluggishPartsQueryMapper.xml",
            "SparePartsBorrowingQueryMapper.xml",
            "IPaBuDlrClaimOrderMapper.xml",
            "CommonListMapper.xml",
            "XapiMapper.xml",
            "CheckStoreSearchMapper.xml",
            "OtherOutboundAuditMapper.xml",
            "ReviewSalesPriceSluggishPartsMapper.xml",
            "SettingSalesPriceSluggishPartsMapper.xml",
            "ClaimApplyForAuditMapper.xml",
            "ClaimSearchMapper.xml",
            "RefundSearchMapper.xml",
            "PurchaseClaimApplyMapper.xml",
            "OrderReviewTimingSettingMapper.xml",
            "BonusOrderConfirmDlrMapper.xml",
            "BonusOrderOperReviewMapper.xml",
            "DlrCapitalAccountMapper.xml",
            "PartSalesInvoiceUnReviewMapper.xml",
            "SparePartsIndexPrintMapper.xml",
            "SparePartsInvoiceDetailsMapper.xml",
            "SummaryOfInvoiceInformationMapper.xml",
            "SalesOrderReturnMapper.xml",
            "WmDbPartListMapper.xml",
            "DlrSafetyStockBaseMapper.xml",
            "IPaBuDlrInStoreDMapper.xml",
            "IPaBuDlrInStoreMapper.xml",
            "IPaBuDlrOutStoreMapper.xml",
            "IPaDbDlrWarehouseMapper.xml",
            "IPaDlrSaleOrderBaseMapper.xml",
            "UnderdialEndRuleSetMapper.xml",
            "BonusKindManageMapper.xml",
            "RepeatedVerificationSettlementMapper.xml",
            "SparePartsSalesSettlementReviewMapper.xml",
            "SparePartsSalesRefundMapper.xml",
            "IPaDbDlrAddressCodeMapper.xml",
            "PaBuDlrStorageMoveMapper.xml",
            "SluggishSharingSettingsMapper.xml",
            "ClaimOutStorageMapper.xml",
            "FinancialReviewOfSalesReturnMapper.xml",
            "OrderReviewConfigurationItemsMapper.xml",
            "SluggishItemAllowanceSetMapper.xml",
            "TransportModeMaintenanceMapper.xml",
            "BonusAllOrderMapper.xml",
            "BonusOrderBusiReviewMapper.xml",
            "BonusUseRatioSettingMapper.xml",
            "DlrRemitMapper.xml",
            "PartSalesInvoiceQueryMapper.xml",
            "WareHouseManageOemMapper.xml",
            "BonusOrderSubmitFinReviewMapper.xml",
            "TPaBuDlrAccountHisDAO.xml",
            "OrderTypeAndTransportMapper.xml",
            "TPaBuExpressInfoMapper.xml",
            "TPaBuExpressLinkMapper.xml"
        };
        
        try {
            // 可选：先清除旧的 Mapper 文件
            // 注意：取消注释下面的行会删除所有旧的 Mapper 文件
            // clearOldMappers();
            
            // 批量转换
            batchConvertMappers(mapperXmlFiles);
            
        } catch (Exception e) {
            System.err.println("批量转换失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
