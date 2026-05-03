package ly.dms.dm.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MySQL语法转达梦数据库语法转换工具
 * 将MyBatis Mapper XML文件中的MySQL语法转换为达梦数据库语法
 */
public class ConvertMySQLToDM {
    
    // 数据库字段类型缓存：Map<tableName.columnName, jdbcType>
    private static final Map<String, String> COLUMN_TYPE_CACHE = new HashMap<>();
    private static boolean COLUMN_TYPE_CACHE_LOADED = false;
    private static final Path COLUMN_TYPE_CACHE_FILE = Paths.get(
        "src", "test", "resources", "compare", "column_type_cache.json"
    );
    
    // 数据库连接信息（从 application.yml 读取）
    private static String DB_URL = null;
    private static String DB_USERNAME = null;
    private static String DB_PASSWORD = null;
    
    /**
     * 完整转换流程：XML转换 + 生成DM接口 + 添加注解 + 生成参数JSON
     * 
     * @param mysqlMapperJavaFile MySQL Mapper 接口名（不含.java），例如 "IClaimStatementMapper"
     * @param mysqlMapperXmlFile MySQL Mapper XML 文件名，例如 "ClaimStatementMapper.xml"
     * @throws Exception 转换过程中的任何异常
     */
    public static void convertMapper(String mysqlMapperJavaFile, String mysqlMapperXmlFile) throws Exception {
        System.out.println("=".repeat(80));
        System.out.println("MySQL 到 达梦数据库 完整转换工具");
        System.out.println("=".repeat(80));
        System.out.println("本工具将完成以下任务：");
        System.out.println("  1. 转换 Mapper XML 文件（MySQL → 达梦）");
        System.out.println("  2. 生成 DM Mapper 接口（从库）");
        System.out.println("  3. 为 MySQL Mapper 接口添加 @DS(\"master\") 注解");
        System.out.println("  4. 生成测试参数 JSON 文件");
        System.out.println("  5. 更新 mappers.json 配置文件");
        System.out.println("=".repeat(80));
        System.out.println();

        // 清理 .backup 后缀文件（避免残留）
        normalizeBackupFiles(Paths.get("src", "main", "java"), ".java");
        normalizeBackupFiles(Paths.get("src", "main", "resources", "mapper", "mysql"), ".xml");
        
        // 步骤 1: 转换 XML 文件
        System.out.println("【步骤 1/5】转换 Mapper XML 文件");
        System.out.println("-".repeat(80));
        convertXmlFile(mysqlMapperXmlFile);
        System.out.println();
        
        // 步骤 2: 准备基础 Mapper（从库）
        System.out.println("【步骤 2/5】准备基础 Mapper 接口（从库）");
        System.out.println("-".repeat(80));
        generateDmMapperInterface(mysqlMapperJavaFile);
        System.out.println();
        
        // 步骤 3: 生成 MySQL 变体 Mapper（主库）
        System.out.println("【步骤 3/5】生成 MySQL 变体 Mapper（@DS(\"master\")）");
        System.out.println("-".repeat(80));
        addMasterDSAnnotation(mysqlMapperJavaFile);
        System.out.println();
        
        // 步骤 4: 生成参数 JSON
        System.out.println("【步骤 4/5】生成测试参数 JSON 文件");
        System.out.println("-".repeat(80));
        generateParamsJson(mysqlMapperJavaFile, mysqlMapperXmlFile);
        System.out.println();
        
        // 步骤 5: 更新 mappers.json
        System.out.println("【步骤 5/5】更新 mappers.json 配置文件");
        System.out.println("-".repeat(80));
        updateMappersJson(mysqlMapperJavaFile);
        System.out.println();
        
        System.out.println("=".repeat(80));
        System.out.println("✓ 所有转换任务完成！");
        System.out.println("=".repeat(80));
        System.out.println("\n下一步：");
        System.out.println("  1. 检查生成的文件");
        System.out.println("  2. 运行测试： ClaimStatementComparisonTest.compareClaimStatementMapper()");
        System.out.println("  3. 查看对比报告： src/test/resources/compare/claimStatementCompare.txt");
        System.out.println();
    }
    
    /**
     * 命令行入口（可选）
     */
    public static void main(String[] args) {
        // 测试模式：如果传入 "test" 参数，运行测试用例
        if (args.length > 0 && "test".equals(args[0])) {
            testConversions();
            return;
        }
        
        // 配置：根据你的项目结构修改
        String mysqlMapperJavaFile = "IClaimStatementMapper";  // MySQL Mapper 接口名（不含.java）
        String mysqlMapperXmlFile = "ClaimStatementMapper.xml";  // MySQL Mapper XML 文件名
        
        try {
            convertMapper(mysqlMapperJavaFile, mysqlMapperXmlFile);
        } catch (Exception e) {
            System.err.println("\n✗ 错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 测试转换逻辑
     */
    private static void testConversions() {
        System.out.println("=".repeat(80));
        System.out.println("SQL 转换测试");
        System.out.println("=".repeat(80));
        
        // 测试用例 1: datediff + ifnull + now()
        String test1 = "SELECT datediff(ifnull(sl.close_date,now()), sl.create_date) as alarmDuration";
        String expected1 = "SELECT (NVL(sl.close_date,SYSDATE) - sl.create_date) as alarmDuration";
        System.out.println("\n测试 1: datediff + ifnull + now()");
        System.out.println("输入: " + test1);
        String result1 = convertMySQLToDM(test1);
        System.out.println("输出: " + result1);
        System.out.println("预期: " + expected1);
        System.out.println("结果: " + (normalizeSpaces(result1).equals(normalizeSpaces(expected1)) ? "✓ 通过" : "✗ 失败"));
        
        // 测试用例 2: 简单的 datediff
        String test2 = "SELECT datediff(end_date, start_date) as days";
        String expected2 = "SELECT (end_date - start_date) as days";
        System.out.println("\n测试 2: 简单的 datediff");
        System.out.println("输入: " + test2);
        String result2 = convertMySQLToDM(test2);
        System.out.println("输出: " + result2);
        System.out.println("预期: " + expected2);
        System.out.println("结果: " + (normalizeSpaces(result2).equals(normalizeSpaces(expected2)) ? "✓ 通过" : "✗ 失败"));
        
        // 测试用例 3: ifnull
        String test3 = "SELECT ifnull(amount, 0) as total";
        String expected3 = "SELECT NVL(amount, 0) as total";
        System.out.println("\n测试 3: ifnull");
        System.out.println("输入: " + test3);
        String result3 = convertMySQLToDM(test3);
        System.out.println("输出: " + result3);
        System.out.println("预期: " + expected3);
        System.out.println("结果: " + (normalizeSpaces(result3).equals(normalizeSpaces(expected3)) ? "✓ 通过" : "✗ 失败"));
        
        System.out.println("\n" + "=".repeat(80));
    }
    
    /**
     * 标准化空格（用于比较）
     */
    private static String normalizeSpaces(String s) {
        return s.replaceAll("\\s+", " ").trim();
    }
    
    /**
     * 源项目路径（dfyyc-dms-features-dev-dms）
     */
    private static final String SOURCE_PROJECT_PATH = "D:\\xinchuang\\dfyyc-dms-features-dev-dms";
    
    /**
     * 步骤1：转换 XML 文件
     * 如果目标文件不存在，会先从源项目拷贝
     */
    public static void convertXmlFile(String xmlFileName) throws IOException {
        String projectRoot = Paths.get("").toAbsolutePath().toString();
        String inputFile = Paths.get(projectRoot, "src", "main", "resources", "mapper", "mysql", xmlFileName).toString();
        String outputFile = Paths.get(projectRoot, "src", "main", "resources", "mapper", "dm", xmlFileName).toString();
        
        // 如果目标文件不存在，先从源项目拷贝
        Path inputPath = Paths.get(inputFile);
        if (!Files.exists(inputPath)) {
            System.out.println("目标文件不存在，正在从源项目拷贝: " + xmlFileName);
            Path sourceFile = findSourceXmlFile(xmlFileName);
            if (sourceFile != null && Files.exists(sourceFile)) {
                // 确保目标目录存在
                Files.createDirectories(inputPath.getParent());
                // 拷贝文件
                Files.copy(sourceFile, inputPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                System.out.println("✓ 已从源项目拷贝: " + sourceFile);
            } else {
                throw new IOException("无法在源项目中找到文件: " + xmlFileName + 
                    "\n源项目路径: " + SOURCE_PROJECT_PATH);
            }
        }
        
        System.out.println("正在读取 MySQL Mapper XML: " + inputFile);
        String content = readFile(inputFile);
        System.out.println("原文件大小: " + content.length() + " 字符");
            
        // 备份原文件
        if (Files.exists(Paths.get(inputFile))) {
            writeFile(inputFile + ".backup", content);
            System.out.println("已备份: " + inputFile + ".backup");
        }
        
        // 删除 MySQL 源文件中的注释
        System.out.println("\n清理 MySQL 源文件注释...");
        String cleanedContent = removeComments(content);
        // 记录源 namespace（用于 DM）
        String originalNamespace = extractNamespace(cleanedContent);
        // MySQL namespace：包名追加 .mysql，类名加 Mysql 后缀
        cleanedContent = updateMysqlNamespace(cleanedContent);
        writeFile(inputFile, cleanedContent);
        System.out.println("✓ MySQL 源文件注释已删除，文件大小: " + cleanedContent.length() + " 字符");
        
        System.out.println("\n开始转换 SQL 语法...");
        String converted = convertMySQLToDM(cleanedContent);
        
        // DM namespace：保持源 MySQL 一致（去掉 .mysql / Mysql）
        converted = updateDmNamespaceWithOriginal(converted, originalNamespace);
        
        ensureParentDir(outputFile);
        Path outputPath = Paths.get(outputFile);
        
        // 删除旧文件（包括备份）
        if (Files.exists(outputPath)) {
            Files.delete(outputPath);
            System.out.println("已删除旧文件: " + outputFile);
        }
        Path backupPath = Paths.get(outputFile + ".backup");
        if (Files.exists(backupPath)) {
            Files.delete(backupPath);
        }
        
        writeFile(outputFile, converted);
        System.out.println("\n✓ XML 文件转换完成");
        System.out.println("  输出文件: " + outputFile);
        System.out.println("  文件大小: " + converted.length() + " 字符");
    }
    
    /**
     * 步骤2：准备基础 Mapper 接口（从库）
     */
    public static void generateDmMapperInterface(String mysqlMapperClassName) throws IOException {
        // 基础接口基于源项目 Mapper（不带 .mysql 包，不加 Mysql 后缀）
        Path sourceJavaFile = findSourceJavaFile(mysqlMapperClassName);
        Path localJavaFile = findLocalJavaFileAny(mysqlMapperClassName);
        Path sourceForBase = (sourceJavaFile != null && Files.exists(sourceJavaFile)) ? sourceJavaFile : localJavaFile;

        if (sourceForBase == null || !Files.exists(sourceForBase)) {
            System.err.println("✗ 未找到源 Mapper 文件: " + mysqlMapperClassName + ".java");
            System.err.println("  请确保源项目或本地已存在该 Mapper 文件");
            return;
        }

        System.out.println("正在读取 Mapper 接口（用于生成基础 Mapper）: " + sourceForBase);
        String content = new String(Files.readAllBytes(sourceForBase), StandardCharsets.UTF_8);

        // 拷贝 Mapper 依赖的实体类
        copyEntityDependencies(content);

        // 包名：移除 .mysql（如果存在）
        Pattern packagePattern = Pattern.compile("package\\s+([^;]+)\\s*;");
        Matcher packageMatcher = packagePattern.matcher(content);
        String basePackage = null;
        if (packageMatcher.find()) {
            String originalPackage = packageMatcher.group(1);
            basePackage = toDmPackage(originalPackage);
            content = content.replaceAll("package\\s+" + Pattern.quote(originalPackage) + "\\s*;",
                                         "package " + basePackage + ";");
        }

        // 如果来源是 mysql 变体 Mapper，需要把接口名恢复为基础名
        Pattern typePattern = Pattern.compile("\\b(interface|class|enum)\\s+([A-Za-z0-9_]+)\\b");
        Matcher typeMatcher = typePattern.matcher(content);
        if (typeMatcher.find()) {
            String sourceTypeName = typeMatcher.group(2);
            if (!mysqlMapperClassName.equals(sourceTypeName)) {
                content = content.replaceFirst(
                        "\\b(interface|class|enum)\\s+" + Pattern.quote(sourceTypeName) + "\\b",
                        "$1 " + mysqlMapperClassName
                );
            }
        }

        // 添加或替换为 @DS("slave")
        content = content.replaceAll("@DS\\(\"[^\"]+\"\\)\\s*\n", "");
        String dsAnnotation = "@DS(\"slave\")\n";
        if (content.contains("@Repository")) {
            content = content.replaceFirst("@Repository\\s*\n", "@Repository\n" + dsAnnotation);
        } else {
            content = content.replaceFirst("public\\s+interface", dsAnnotation + "public interface");
        }

        // 确保导入了 @DS 注解
        if (!content.contains("import com.baomidou.dynamic.datasource.annotation.DS")) {
            String importSection = "import com.baomidou.dynamic.datasource.annotation.DS;\n";
            content = content.replaceFirst("(package[^;]+;\\s*\n)", "$1" + importSection + "\n");
        }

        // 写入基础 Mapper（源包路径）
        Path targetPath;
        if (basePackage != null) {
            Path pkgDir = packageToDir(basePackage);
            Files.createDirectories(pkgDir);
            targetPath = pkgDir.resolve(mysqlMapperClassName + ".java");
        } else {
            Path defaultDir = Paths.get("src", "main", "java", "ly", "dms", "dm", "mapper");
            Files.createDirectories(defaultDir);
            targetPath = defaultDir.resolve(mysqlMapperClassName + ".java");
        }

        if (Files.exists(targetPath)) {
            Files.delete(targetPath);
        }

        Files.write(targetPath, content.getBytes(StandardCharsets.UTF_8));

        System.out.println("✓ 基础 Mapper 接口已准备完成");
        System.out.println("  输出文件: " + targetPath.toAbsolutePath());
        System.out.println("  数据源: slave（从库）");
    }
    
    /**
     * 步骤3：为 MySQL Mapper 添加 @DS("master") 注解
     */
    public static void addMasterDSAnnotation(String mysqlMapperClassName) throws IOException {
        // 基础 Mapper（从库）应该已存在于源包路径
        Path baseMapperPath = findLocalJavaFileAny(mysqlMapperClassName);
        
        // 如果文件不存在，尝试从源项目拷贝
        if (baseMapperPath == null || !Files.exists(baseMapperPath)) {
            System.out.println("目标 Mapper 文件不存在，正在从源项目拷贝: " + mysqlMapperClassName + ".java");
            Path sourceJavaFile = findSourceJavaFile(mysqlMapperClassName);
            if (sourceJavaFile != null && Files.exists(sourceJavaFile)) {
                // 确定目标路径（保持源项目的包结构）
                Path targetPath = determineTargetPath(sourceJavaFile, mysqlMapperClassName);
                // 确保目标目录存在
                Files.createDirectories(targetPath.getParent());
                // 拷贝文件
                Files.copy(sourceJavaFile, targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                System.out.println("✓ 已从源项目拷贝: " + sourceJavaFile);
                System.out.println("  目标路径: " + targetPath);
                // 重新查找文件
                baseMapperPath = findLocalJavaFileAny(mysqlMapperClassName);
            }
        }
        
        if (baseMapperPath == null || !Files.exists(baseMapperPath)) {
            System.err.println("✗ 基础 Mapper 文件不存在: " + mysqlMapperClassName + ".java");
            System.err.println("  请确保文件已从源项目拷贝或已存在于项目中");
            return;
        }

        String content = new String(Files.readAllBytes(baseMapperPath), StandardCharsets.UTF_8);

        // 拷贝 Mapper 依赖的实体类
        copyEntityDependencies(content);

        // 强制替换为 @DS("master")
        content = content.replaceAll("@DS\\(\"[^\"]+\"\\)\\s*\n", "");
        String dsAnnotation = "@DS(\"master\")\n";
        if (content.contains("@Repository")) {
            content = content.replaceFirst("@Repository\\s*\n", "@Repository\n" + dsAnnotation);
        } else {
            content = content.replaceFirst("public\\s+interface", dsAnnotation + "public interface");
        }
        
        // 确保导入了 @DS 注解
        if (!content.contains("import com.baomidou.dynamic.datasource.annotation.DS")) {
            String importSection = "import com.baomidou.dynamic.datasource.annotation.DS;\n";
            content = content.replaceFirst("(package[^;]+;\\s*\n)", "$1" + importSection + "\n");
        }

        // MySQL 包名：追加 .mysql；类名加 Mysql 后缀
        String mysqlPackage = extractPackageNameFromContent(content);
        if (mysqlPackage != null) {
            String newPackage = toMysqlPackage(mysqlPackage);
            if (!newPackage.equals(mysqlPackage)) {
                content = content.replaceAll("package\\s+" + Pattern.quote(mysqlPackage) + "\\s*;",
                                             "package " + newPackage + ";");
                mysqlPackage = newPackage;
            }
        }

        // 类名加 Mysql 后缀
        String mysqlClassNameWithSuffix = toMysqlClassName(mysqlMapperClassName);
        if (!mysqlClassNameWithSuffix.equals(mysqlMapperClassName)) {
            // 允许 interface 后接 extends/implements
            content = content.replaceAll("\\binterface\\s+" + Pattern.quote(mysqlMapperClassName) + "\\b",
                                         "interface " + mysqlClassNameWithSuffix);
        }

        // 根据包名确定目标路径
        Path targetPath = baseMapperPath;
        if (mysqlPackage != null) {
            Path pkgDir = packageToDir(mysqlPackage);
            Files.createDirectories(pkgDir);
            targetPath = pkgDir.resolve(mysqlClassNameWithSuffix + ".java");
        }

        Files.write(targetPath, content.getBytes(StandardCharsets.UTF_8));

        System.out.println("✓ MySQL Mapper 添加 @DS(\"master\") 注解成功");
        System.out.println("  文件: " + targetPath.toAbsolutePath());
        System.out.println("  数据源: master（主库）");
    }
    
    /**
     * 步骤4：生成参数 JSON 文件
     */
    public static void generateParamsJson(String mysqlMapperClassName, String xmlFileName) throws IOException {
        // 直接使用传入的 XML 文件名，不再搜索
        String projectRoot = Paths.get("").toAbsolutePath().toString();
        Path mysqlMapperXmlPath = Paths.get(projectRoot, "src", "main", "resources", "mapper", "mysql", xmlFileName);
        
        if (!Files.exists(mysqlMapperXmlPath)) {
            System.err.println("✗ MySQL Mapper XML 文件不存在: " + mysqlMapperXmlPath);
            return;
        }
        
        System.out.println("正在解析 XML 文件: " + mysqlMapperXmlPath);
        String xmlContent = new String(Files.readAllBytes(mysqlMapperXmlPath), StandardCharsets.UTF_8);
        System.out.println("XML 文件大小: " + xmlContent.length() + " 字符");
        
        // 统计所有 SQL 标签总数
        String[] sqlTags = {"select", "insert", "update", "delete"};
        int totalCount = 0;
        Map<String, Integer> tagCounts = new LinkedHashMap<>();
        
        for (String tag : sqlTags) {
            Pattern countPattern = Pattern.compile("<" + tag + "\\s+id=\"", Pattern.CASE_INSENSITIVE);
            Matcher countMatcher = countPattern.matcher(xmlContent);
            int count = 0;
            while (countMatcher.find()) {
                count++;
                totalCount++;
            }
            if (count > 0) {
                tagCounts.put(tag, count);
            }
        }
        
        System.out.println("XML 中 SQL 标签统计:");
        for (Map.Entry<String, Integer> entry : tagCounts.entrySet()) {
            System.out.println("  <" + entry.getKey() + ">: " + entry.getValue() + " 个");
        }
        System.out.println("  总计: " + totalCount + " 个");
        
        // 解析所有 SQL 标签（select/insert/update/delete）
        Map<String, Map<String, Object>> methodParams = new LinkedHashMap<>();
        int matchedCount = 0;
        
        // 处理所有类型的 SQL 标签
        for (String tagName : sqlTags) {
            Pattern tagStartPattern = Pattern.compile(
                "<" + tagName + "\\s+id=\"([^\"]+)\"[^>]*>", 
                Pattern.CASE_INSENSITIVE
            );
            Matcher tagStartMatcher = tagStartPattern.matcher(xmlContent);
            
            while (tagStartMatcher.find()) {
                matchedCount++;
                String methodName = tagStartMatcher.group(1);
                int startPos = tagStartMatcher.end();
                
                // 查找匹配的结束标签
                String sqlContent = extractBalancedTagContent(xmlContent, startPos, tagName);
                
                if (sqlContent == null) {
                    System.out.println("  ⚠ " + methodName + " [" + tagName.toUpperCase() + "] - 无法提取 SQL 内容（标签不匹配）");
                    continue;
                }
                
                // 提取参数
                Map<String, Object> params = extractParameters(sqlContent);
                
                // 即使参数为空，也生成配置（用户可以手动添加参数）
                Map<String, Object> config = new LinkedHashMap<>();
                
                if (!params.isEmpty()) {
                    config.put("params", Collections.singletonList(params));
                    System.out.println("  ✓ " + methodName + " [" + tagName.toUpperCase() + "] - 检测到 " + 
                        params.size() + " 个参数: " + params.keySet());
                } else {
                    // 生成空参数配置，提示用户手动填写
                    config.put("params", Collections.singletonList(new LinkedHashMap<>()));
                    System.out.println("  ⚠ " + methodName + " [" + tagName.toUpperCase() + "] - 未检测到参数，请手动检查并添加");
                }
                
                // 只为 SELECT 识别匹配字段（用于列表对比）
                if ("select".equalsIgnoreCase(tagName)) {
                    String matchField = identifyMatchField(sqlContent);
                    if (matchField != null) {
                        config.put("matchField", matchField);
                    }
                }
                
                methodParams.put(methodName, config);
            }
        }
        
        System.out.println("\n匹配统计:");
        System.out.println("  XML 中总共有 " + totalCount + " 个 SQL 标签");
        System.out.println("  成功匹配并提取 " + matchedCount + " 个方法");
        if (matchedCount < totalCount) {
            System.out.println("  ⚠ 警告: 有 " + (totalCount - matchedCount) + " 个方法未被匹配");
            System.out.println("  可能原因: SQL 中包含嵌套的子查询或注释");
        }
        
        // 创建 Mapper 专属文件夹
        String mapperFolderName = extractMapperFolderName(mysqlMapperClassName);
        Path mapperDir = Paths.get("src", "test", "resources", "compare", mapperFolderName);
        Files.createDirectories(mapperDir);
        
        // 删除旧文件并写入 JSON 文件
        Path jsonPath = mapperDir.resolve(mysqlMapperClassName + ".json");
        
        // 删除旧文件
        if (Files.exists(jsonPath)) {
            Files.delete(jsonPath);
            System.out.println("已删除旧文件: " + jsonPath.getFileName());
        }
        
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        String jsonContent = objectMapper.writeValueAsString(methodParams);
        Files.write(jsonPath, jsonContent.getBytes(StandardCharsets.UTF_8));
        
        System.out.println("✓ 参数 JSON 文件生成成功");
        System.out.println("  输出文件: " + jsonPath.toAbsolutePath());
        System.out.println("  包含方法: " + methodParams.size() + " 个 (SELECT + INSERT + UPDATE + DELETE)");
        System.out.println("\n注意：");
        System.out.println("  - 已自动生成智能默认值（根据参数名推断）");
        System.out.println("  - 增删改操作参数同样自动生成");
        System.out.println("  - 请检查并修改为实际测试值以获得准确的对比结果");
        System.out.println("  - 对于列表查询，matchField 用于匹配对比的记录");
    }
    
    /**
     * 从 Mapper 类名提取文件夹名称
     * 例如：IClaimStatementMapper -> ClaimStatement
     */
    private static String extractMapperFolderName(String mapperClassName) {
        // 移除 'I' 前缀（如果有）
        if (mapperClassName.startsWith("I") && mapperClassName.length() > 1 
            && Character.isUpperCase(mapperClassName.charAt(1))) {
            mapperClassName = mapperClassName.substring(1);
        }
        
        // 移除 'Mapper' 后缀（如果有）
        if (mapperClassName.endsWith("Mapper")) {
            mapperClassName = mapperClassName.substring(0, mapperClassName.length() - 6);
        }
        
        return mapperClassName;
    }
    
    /**
     * 步骤5：更新 mappers.json 配置文件
     */
    public static void updateMappersJson(String mysqlMapperClassName) throws IOException {
        Path mappersJsonPath = Paths.get("src", "test", "resources", "compare", "mappers.json");
        Files.createDirectories(mappersJsonPath.getParent());
        
        // 构建 Mapper 配置（根据实际文件包名）
        String mysqlClassNameWithSuffix = toMysqlClassName(mysqlMapperClassName);
        Path mysqlMapperFile = findMapperJavaFile(mysqlClassNameWithSuffix, "mysql");
        String mysqlPackage = mysqlMapperFile != null ? extractPackageName(mysqlMapperFile) : null;
        String mysqlMapperFullName = mysqlPackage != null
            ? mysqlPackage + "." + mysqlClassNameWithSuffix
            : "ly.dms.dm.mapper.mysql." + mysqlClassNameWithSuffix;

        String dmClassName = mysqlMapperClassName;
        Path dmMapperFile = findLocalJavaFileAny(dmClassName);
        String dmPackage = dmMapperFile != null ? extractPackageName(dmMapperFile) : null;
        if (dmPackage != null) {
            dmPackage = toDmPackage(dmPackage);
        }
        String dmMapperFullName = dmPackage != null
            ? dmPackage + "." + dmClassName
            : "ly.dms.dm.mapper." + dmClassName;
        
        // 使用新的文件夹结构
        String mapperFolderName = extractMapperFolderName(mysqlMapperClassName);
        String paramsFile = mapperFolderName + "/" + mysqlMapperClassName + ".json";
        
        // 读取现有配置（如果存在）
        List<Map<String, String>> mapperPairs = new ArrayList<>();
        if (Files.exists(mappersJsonPath)) {
            try {
                ObjectMapper objectMapper = new ObjectMapper();
                String existingContent = Files.readString(mappersJsonPath, StandardCharsets.UTF_8);
                mapperPairs = objectMapper.readValue(existingContent, 
                    objectMapper.getTypeFactory().constructCollectionType(List.class, 
                        objectMapper.getTypeFactory().constructMapType(LinkedHashMap.class, String.class, String.class)));
            } catch (Exception e) {
                System.err.println("警告: 读取现有 mappers.json 失败，将创建新文件: " + e.getMessage());
                mapperPairs = new ArrayList<>();
            }
        }
        
        // 检查是否已存在相同的 Mapper 配置
        boolean found = false;
        for (Map<String, String> pair : mapperPairs) {
            if (mysqlMapperFullName.equals(pair.get("mysqlMapper"))) {
                // 更新现有配置
                pair.put("dmMapper", dmMapperFullName);
                pair.put("paramsFile", paramsFile);
                found = true;
                System.out.println("✓ 更新现有 Mapper 配置: " + mysqlMapperClassName);
                break;
            }
        }
        
        // 如果不存在，添加新配置
        if (!found) {
            Map<String, String> newPair = new LinkedHashMap<>();
            newPair.put("mysqlMapper", mysqlMapperFullName);
            newPair.put("dmMapper", dmMapperFullName);
            newPair.put("paramsFile", paramsFile);
            mapperPairs.add(newPair);
            System.out.println("✓ 添加新 Mapper 配置: " + mysqlMapperClassName);
        }
        
        // 删除旧文件并写入新配置
        if (Files.exists(mappersJsonPath)) {
            Files.delete(mappersJsonPath);
        }
        
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        String jsonContent = objectMapper.writeValueAsString(mapperPairs);
        Files.write(mappersJsonPath, jsonContent.getBytes(StandardCharsets.UTF_8));
        
        System.out.println("✓ mappers.json 已更新");
        System.out.println("  配置文件: " + mappersJsonPath.toAbsolutePath());
        System.out.println("  当前包含 Mapper: " + mapperPairs.size() + " 个");
    }
    
    /**
     * 从 SQL 中提取参数
     */
    private static Map<String, Object> extractParameters(String sqlContent) {
        Map<String, Object> params = new LinkedHashMap<>();
        
        // 第一步：先提取所有 <foreach> 的 item 属性值，用于后续排除
        Set<String> itemNames = new LinkedHashSet<>();
        Pattern foreachTagPattern = Pattern.compile("<foreach\\s+([^>]+)>", Pattern.CASE_INSENSITIVE);
        Matcher foreachTagMatcher = foreachTagPattern.matcher(sqlContent);
        
        // 临时保存所有 foreach 标签的起始位置，用于后续处理
        List<ForeachInfo> foreachInfos = new ArrayList<>();
        
        while (foreachTagMatcher.find()) {
            String attributes = foreachTagMatcher.group(1);
            
            // 提取 item 属性
            Pattern itemAttrPattern = Pattern.compile("item\\s*=\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
            Matcher itemMatcher = itemAttrPattern.matcher(attributes);
            if (itemMatcher.find()) {
                String itemName = itemMatcher.group(1);
                itemNames.add(itemName);  // 收集所有 item 名称
                
                // 保存 foreach 信息供后续处理
                ForeachInfo info = new ForeachInfo();
                info.attributes = attributes;
                info.startPos = foreachTagMatcher.start();
                info.endPos = foreachTagMatcher.end();
                info.itemName = itemName;
                foreachInfos.add(info);
            }
        }
        
        // 第二步：提取 #{param} 格式的参数，排除 item 变量名
        Pattern paramPattern = Pattern.compile("#\\{([^}]+)\\}");
        Matcher matcher = paramPattern.matcher(sqlContent);
        
        Set<String> foundParams = new LinkedHashSet<>();
        while (matcher.find()) {
            String fullParam = matcher.group(1).split(",")[0].trim();
            // 排除 item 本身和 item.xxx 格式
            boolean isItemVariable = false;
            for (String itemName : itemNames) {
                if (fullParam.equals(itemName) || fullParam.startsWith(itemName + ".")) {
                    isItemVariable = true;
                    break;
                }
            }
            if (!isItemVariable && !fullParam.isEmpty()) {
                foundParams.add(fullParam);
            }
        }
        
        // 第三步：处理 <foreach> 中的 collection 参数
        Set<String> collectionParams = new LinkedHashSet<>();
        Map<String, List<String>> collectionProperties = new LinkedHashMap<>();
        Set<String> rawItemCollections = new LinkedHashSet<>();
        
        for (ForeachInfo info : foreachInfos) {
            String attributes = info.attributes;
            
            // 提取 collection 属性（支持任意顺序）
            Pattern collectionAttrPattern = Pattern.compile("collection\\s*=\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
            Matcher collectionMatcher = collectionAttrPattern.matcher(attributes);
            
            String collection = null;
            if (collectionMatcher.find()) {
                collection = collectionMatcher.group(1);
                foundParams.add(collection);
                collectionParams.add(collection);
                info.collection = collection;
            }
            
            // 第四步：尝试找到对应的 </foreach> 并分析内容
            if (collection != null && info.itemName != null) {
                int endTagPos = sqlContent.indexOf("</foreach>", info.startPos);
                if (endTagPos > info.startPos) {
                    String foreachBody = sqlContent.substring(info.endPos, endTagPos);
                    
                    // 分析 foreach 内部是否有 #{item.xxx} / ${item.xxx} / test="item.xxx" 模式
                    List<String> properties = new ArrayList<>();
                    Pattern itemPropPattern = Pattern.compile("#\\{" + Pattern.quote(info.itemName) + "\\.([^},]+)");
                    Matcher itemPropMatcher = itemPropPattern.matcher(foreachBody);
                    while (itemPropMatcher.find()) {
                        String property = itemPropMatcher.group(1).trim();
                        if (!properties.contains(property)) {
                            properties.add(property);
                        }
                    }

                    Pattern itemDollarPropPattern = Pattern.compile("\\$\\{" + Pattern.quote(info.itemName) + "\\.([^}]+)\\}");
                    Matcher itemDollarPropMatcher = itemDollarPropPattern.matcher(foreachBody);
                    while (itemDollarPropMatcher.find()) {
                        String property = itemDollarPropMatcher.group(1).trim();
                        if (!properties.contains(property)) {
                            properties.add(property);
                        }
                    }

                    Pattern itemTestPropPattern = Pattern.compile(Pattern.quote(info.itemName) + "\\.([A-Za-z0-9_]+)");
                    Matcher itemTestPropMatcher = itemTestPropPattern.matcher(foreachBody);
                    while (itemTestPropMatcher.find()) {
                        String property = itemTestPropMatcher.group(1).trim();
                        if (!properties.contains(property)) {
                            properties.add(property);
                        }
                    }

                    if (foreachBody.contains("${" + info.itemName + "}")) {
                        rawItemCollections.add(collection);
                    }
                     
                    if (!properties.isEmpty()) {
                        collectionProperties.put(collection, properties);
                    }
                }
            }
        }
        
        // 分析 CONCAT 拼接模式，智能推断日期参数格式
        Map<String, String> paramFormats = analyzeConcat(sqlContent, foundParams);
        
        // 第五步：检测是否有使用 @Param 注解的嵌套参数（如 dto.vin, dto.type）
        // 将这些参数分组到一个对象中
        Map<String, Map<String, Object>> nestedParams = new LinkedHashMap<>();
        Set<String> processedParams = new LinkedHashSet<>();
        
        for (String param : foundParams) {
            // 检查是否包含 . 分隔符
            if (param.contains(".")) {
                String[] parts = param.split("\\.", 2);
                String prefix = parts[0];  // 例如 "dto"
                String property = parts[1]; // 例如 "vin"
                
                // 将属性分组到前缀下
                nestedParams.computeIfAbsent(prefix, k -> new LinkedHashMap<>());
                nestedParams.get(prefix).put(property, null); // 暂时设为 null，稍后填充默认值
                processedParams.add(param);
            }
        }
        
        // 为每个参数设置智能默认值
        for (String param : foundParams) {
            // 如果已经作为嵌套参数处理，跳过
            if (processedParams.contains(param)) {
                continue;
            }
            
            // 如果在 <foreach> 中，生成为数组
            if (collectionParams.contains(param)) {
                params.put(param, buildCollectionDefaultValue(param, collectionProperties, rawItemCollections, sqlContent));
            } else {
                // 如果检测到 CONCAT 模式，使用推断的格式
                if (paramFormats.containsKey(param)) {
                    params.put(param, paramFormats.get(param));
                } else {
                    // 根据数据库字段类型生成默认值
                    params.put(param, generateDefaultValue(param, sqlContent));
                }
            }
        }
        
        // 第六步：填充嵌套参数的默认值
        for (Map.Entry<String, Map<String, Object>> entry : nestedParams.entrySet()) {
            String prefix = entry.getKey();
            Map<String, Object> properties = entry.getValue();
            
            for (String property : properties.keySet()) {
                String fullParam = prefix + "." + property;
                
                // 如果检测到 CONCAT 模式，使用推断的格式
                if (paramFormats.containsKey(fullParam)) {
                    properties.put(property, paramFormats.get(fullParam));
                } else if (collectionParams.contains(fullParam)) {
                    properties.put(property, buildCollectionDefaultValue(fullParam, collectionProperties, rawItemCollections, sqlContent));
                } else {
                    // 根据数据库字段类型生成默认值
                    properties.put(property, generateDefaultValue(property, sqlContent));
                }
            }
            
            // 将嵌套对象作为一个整体参数
            params.put(prefix, properties);
        }
        
        return params;
    }
    
    /**
     * 分析 SQL 中的 CONCAT 拼接模式，推断参数格式
     * 例如：
     * - CONCAT(#{param}, '-01') -> param 应该是 "YYYY-MM" 格式
     * - CONCAT(#{param}, '-01-01') -> param 应该是 "YYYY" 格式
     * - CONCAT(#{param}, '-12-01') -> param 应该是 "YYYY" 格式
     */
    private static Map<String, String> analyzeConcat(String sqlContent, Set<String> params) {
        Map<String, String> paramFormats = new HashMap<>();
        
        for (String param : params) {
            // 只处理包含 date/year/month 的参数
            String lowerParam = param.toLowerCase();
            if (!lowerParam.contains("date") && !lowerParam.contains("year") && !lowerParam.contains("month")) {
                continue;
            }
            
            // 查找 CONCAT(#{param}, 'suffix') 模式
            Pattern pattern = Pattern.compile(
                "CONCAT\\s*\\(\\s*#\\{" + Pattern.quote(param) + "[^}]*\\}\\s*,\\s*'([^']+)'\\s*\\)",
                Pattern.CASE_INSENSITIVE
            );
            Matcher matcher = pattern.matcher(sqlContent);
            
            if (matcher.find()) {
                String suffix = matcher.group(1);
                
                // 根据后缀推断格式
                if (suffix.equals("-01-01")) {
                    // CONCAT(#{param}, '-01-01') -> param 是年份
                    if (lowerParam.contains("start") || lowerParam.contains("begin")) {
                        paramFormats.put(param, "2024");
                    } else if (lowerParam.contains("end")) {
                        paramFormats.put(param, "2024");
                    } else {
                        paramFormats.put(param, "2024");
                    }
                } else if (suffix.equals("-12-01")) {
                    // CONCAT(#{param}, '-12-01') -> param 是年份
                    if (lowerParam.contains("start") || lowerParam.contains("begin")) {
                        paramFormats.put(param, "2024");
                    } else if (lowerParam.contains("end")) {
                        paramFormats.put(param, "2024");
                    } else {
                        paramFormats.put(param, "2024");
                    }
                } else if (suffix.equals("-01")) {
                    // CONCAT(#{param}, '-01') -> param 是年-月
                    if (lowerParam.contains("start") || lowerParam.contains("begin")) {
                        paramFormats.put(param, "2024-01");
                    } else if (lowerParam.contains("end")) {
                        paramFormats.put(param, "2024-12");
                    } else {
                        paramFormats.put(param, "2024-01");
                    }
                }
            }
        }
        
        return paramFormats;
    }

    private static Object buildCollectionDefaultValue(String collectionParam,
                                                      Map<String, List<String>> collectionProperties,
                                                      Set<String> rawItemCollections,
                                                      String sqlContent) {
        if (collectionProperties.containsKey(collectionParam)) {
            List<String> properties = collectionProperties.get(collectionParam);
            Map<String, Object> obj = new LinkedHashMap<>();
            for (String prop : properties) {
                obj.put(prop, generateCollectionPropertyValue(collectionParam, prop, sqlContent));
            }
            return Collections.singletonList(obj);
        }

        if (rawItemCollections.contains(collectionParam)) {
            return Collections.singletonList(generateRawCollectionCondition(collectionParam));
        }

        return Collections.singletonList(generateScalarDefaultValue(extractLeafParamName(collectionParam)));
    }

    private static Object generateCollectionPropertyValue(String collectionParam, String property, String sqlContent) {
        String lowerCollection = collectionParam.toLowerCase();
        String lowerProperty = property.toLowerCase();

        if ("columnname".equals(lowerProperty)) {
            return lowerCollection.contains("nofieldmappinglist") ? "phone" : "extendsJson";
        }
        if ("condition".equals(lowerProperty)) {
            return "= 'TEST'";
        }
        if ("path".equals(lowerProperty) || lowerProperty.contains("jsonpath")) {
            return "$.b";
        }
        if (lowerProperty.contains("value")) {
            return "2";
        }

        return generateDefaultValue(property, sqlContent);
    }

    private static String generateRawCollectionCondition(String collectionParam) {
        String lowerCollection = collectionParam.toLowerCase();
        if (lowerCollection.contains("jsonfieldmappinglist")) {
            return "JSON_VALUE(EXTENDS_JSON, '$.b') = '2'";
        }
        return "1 = 1";
    }

    private static String extractLeafParamName(String paramName) {
        if (paramName == null || paramName.isEmpty()) {
            return paramName;
        }
        int dotIndex = paramName.lastIndexOf('.');
        return dotIndex >= 0 ? paramName.substring(dotIndex + 1) : paramName;
    }
    
    /**
     * 根据参数名生成智能默认值
     */
    /**
     * 生成默认值（根据数据库字段类型生成）
     * 
     * @param paramName 参数名
     * @param sqlContent SQL 语句内容（用于提取表名和字段名）
     * @return 默认值
     */
    private static Object generateDefaultValue(String paramName, String sqlContent) {
        // 确保已加载数据库配置
        loadDatabaseConfig();
        
        // 尝试从 SQL 中提取表名和字段名
        String jdbcType = extractAndQueryColumnType(paramName, sqlContent);
        
        if (jdbcType != null) {
            // 根据数据库字段类型生成默认值
            return generateValueByJdbcType(paramName, jdbcType);
        }
        
        // 未命中数据库字段类型时，使用最保守的最小安全值，不再按参数名猜 CODE001/测试名称。
        return generateSafeFallbackValue(paramName);
    }
    
    /**
     * 生成默认值（兼容旧方法）
     */
    private static Object generateDefaultValue(String paramName) {
        return generateSafeFallbackValue(paramName);
    }
    
    /**
     * 生成标量默认值
     */
    private static Object generateScalarDefaultValue(String paramName) {
        return generateSafeFallbackValue(paramName);
    }

    /**
     * 无法匹配数据库字段时的最小安全回退值。
     * 不再按参数名猜测业务语义值，例如 CODE001、测试名称。
     */
    private static Object generateSafeFallbackValue(String paramName) {
        String lowerParam = paramName.toLowerCase();

        // 校验开关字段优先按标志位处理，避免 checkTime 被误识别成日期
        if ("checktime".equals(lowerParam) || "checkphone".equals(lowerParam)
                || "checkqwuserid".equals(lowerParam) || "checkqwexternalid".equals(lowerParam)) {
            return "1";
        }
        
        // 日期时间类型
        if (lowerParam.contains("date") || lowerParam.contains("time")) {
            if (lowerParam.contains("start") || lowerParam.contains("begin")) {
                return "2024-01-01";
            } else if (lowerParam.contains("end")) {
                return "2024-12-31";
            }
            return "2024-01-01";
        }
        
        // 年份类型
        if (lowerParam.contains("year")) {
            return "2024";
        }
        
        // 月份类型
        if (lowerParam.contains("month")) {
            return "1";
        }
        
        // JSON 类型参数名兜底
        if (lowerParam.contains("json")) {
            return "{\"a\":1}";
        }
        
        // 数字/数量/金额/比例相关兜底
        if (lowerParam.contains("quarter")) {
            return 1;
        }

        if (lowerParam.contains("amount") || lowerParam.contains("price") || 
            lowerParam.contains("money") || lowerParam.contains("fee") || 
            lowerParam.contains("cost") || lowerParam.contains("pay") || 
            lowerParam.contains("balance") || lowerParam.contains("quota") || 
            lowerParam.contains("sum") || lowerParam.contains("total") || 
            lowerParam.contains("sam") || lowerParam.equals("trsam")) {
            return 1;
        }
        
        if (lowerParam.contains("coef") || lowerParam.contains("coefficient")) {
            return 1;
        }
        
        if (lowerParam.contains("rate") || lowerParam.contains("ratio") || 
            lowerParam.contains("percent") || lowerParam.contains("mileage") || 
            lowerParam.contains("labor")) {
            return 1;
        }
        
        if (lowerParam.contains("count") || lowerParam.contains("num") || lowerParam.contains("qty")) {
            return 1;
        }
        
        // 其余统一返回最小字符串值
        if (lowerParam.contains("id") || lowerParam.contains("code") || lowerParam.contains("no")
                || lowerParam.contains("name") || lowerParam.contains("user")
                || lowerParam.contains("status") || lowerParam.contains("type")
                || lowerParam.contains("flag") || lowerParam.startsWith("is")) {
            return "1";
        }
        
        return "1";
    }
    
    /**
     * 识别匹配字段（用于列表对比）
     */
    private static String identifyMatchField(String sqlContent) {
        // 尝试识别常见的 ID 字段
        String[] idFields = {"ID", "CODE", "NO", "KEY"};
        for (String field : idFields) {
            if (sqlContent.toUpperCase().contains(field)) {
                // 简单的启发式：找到第一个包含这些关键字的列
                Pattern pattern = Pattern.compile("(\\w*" + field + "\\w*)", Pattern.CASE_INSENSITIVE);
                Matcher matcher = pattern.matcher(sqlContent);
                if (matcher.find()) {
                    return matcher.group(1).toLowerCase();
                }
            }
        }
        return null;
    }
    
    
    /**
     * 查找 Mapper XML 文件
     */
    /**
     * 根据 Mapper 类名查找 XML 文件
     * 注意：此方法已废弃，建议直接传入 XML 文件名
     */
    @Deprecated
    private static Path findMapperXmlFile(String simpleClassName, String type) throws IOException {
        Path mapperDir = Paths.get("src", "main", "resources", "mapper", type);
        if (!Files.exists(mapperDir)) {
            return null;
        }
        
        // 移除 I 前缀和 Mapper 后缀，然后加上 Mapper.xml
        String xmlName = simpleClassName.replaceFirst("^I", "") + ".xml";
        
        // 修复：使用计算出的 xmlName 来精确匹配
        Optional<Path> match = Files.walk(mapperDir)
                .filter(path -> path.getFileName().toString().equals(xmlName))
                .findFirst();
        
        return match.orElse(null);
    }
    
    /**
     * 读取文件内容
     */
    private static String readFile(String filePath) throws IOException {
        return new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8);
    }
    
    /**
     * 写入文件内容
     */
    private static void writeFile(String filePath, String content) throws IOException {
        Files.write(Paths.get(filePath), content.getBytes(StandardCharsets.UTF_8));
    }

    private static void ensureParentDir(String filePath) throws IOException {
        Path path = Paths.get(filePath).toAbsolutePath();
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }
    
    /**
     * 删除 SQL 和 XML 注释
     */
    private static String removeComments(String content) {
        // 删除 XML/HTML 注释块：<!-- 注释内容 -->
        content = content.replaceAll("(?s)<!--.*?-->", "");
        // 删除所有 C 风格的多行注释：/* 任何内容 */（使用非贪婪匹配）
        content = content.replaceAll("/\\*.*?\\*/", "");
        // 删除行尾的单行注释：-- 注释（保留前面的内容）
        // 使用负向断言，确保不删除 XML 标签中的 --> 
        content = content.replaceAll("(?m)(?<!-)--(?![->])[^\\n]*", "");
        return content;
    }
    
    /**
     * 转换MySQL语法为达梦数据库语法
     */
    private static String convertMySQLToDM(String content) {
        int originalLength = content.length();
        
        // 0. 删除所有 SQL 注释
        System.out.println("  [0/15] 删除 SQL 注释");
        content = removeComments(content);
        
        // 1. 转换函数中的空字符串 "" -> ''（DM 不支持双引号字符串）
        System.out.println("  [1/15] 转换函数中的空字符串 \"\" -> ''");
        // 只转换逗号/左括号后的空字符串 ""，避免影响 XML 属性
        // 匹配：, "" 或 ( "" 或空格 ""
        content = content.replaceAll("([,\\(]\\s*)\"\"", "$1''");
        
        // 2. DATE_FORMAT 转换为 TO_CHAR
        System.out.println("  [2/15] 转换 DATE_FORMAT -> TO_CHAR");
        
        // DATE_FORMAT(col, '%Y-%m-%d %H:%i:%s') -> TO_CHAR(col, 'YYYY-MM-DD HH24:MI:SS')
        content = replaceIgnoreCase(content, 
            "DATE_FORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'%Y-%m-%d %H:%i:%s'\\s*\\)", 
            "TO_CHAR($1, 'YYYY-MM-DD HH24:MI:SS')");
        
        // DATE_FORMAT(col, '%Y-%m-%d') -> TO_CHAR(col, 'YYYY-MM-DD')
        content = replaceIgnoreCase(content,
            "DATE_FORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'%Y-%m-%d'\\s*\\)",
            "TO_CHAR($1, 'YYYY-MM-DD')");
        
        // DATE_FORMAT(col, '%Y%m%d') -> TO_CHAR(col, 'YYYYMMDD')
        content = replaceIgnoreCase(content,
            "DATE_FORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'%Y%m%d'\\s*\\)",
            "TO_CHAR($1, 'YYYYMMDD')");
        
        // DATE_FORMAT(col, '%y%m%d') -> TO_CHAR(col, 'YYMMDD')
        content = replaceIgnoreCase(content,
            "DATE_FORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'%y%m%d'\\s*\\)",
            "TO_CHAR($1, 'YYMMDD')");
        
        // DATE_FORMAT(col, '%Y-%m-%dT%H:%i:%s') -> TO_CHAR(col, 'YYYY-MM-DD"T"HH24:MI:SS')
        content = replaceIgnoreCase(content,
            "DATE_FORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'%Y-%m-%dT%H:%i:%s'\\s*\\)",
            "TO_CHAR($1, 'YYYY-MM-DD\"T\"HH24:MI:SS')");
        
        // 处理复杂的 DATE_FORMAT 表达式（包含括号和运算符）
        // DATE_FORMAT((expr), '%Y-%m-%d') -> TO_CHAR((expr), 'YYYY-MM-DD')
        content = convertComplexDateFormat(content);
        
        // 2.1. WITH RECURSIVE 日期序列转换（MySQL 变量写法 -> DM 标准递归 CTE）
        System.out.println("  [2.1/15] 转换 WITH RECURSIVE 日期序列");
        content = convertRecursiveDateSequence(content);

        // 3. IFNULL 转换为 NVL
        System.out.println("  [3/15] 转换 IFNULL -> NVL");
        content = replaceIgnoreCase(content, "\\bIFNULL\\s*\\(", "NVL(");
        
        // 4. IF(condition, true_val, false_val) 转换为 CASE WHEN
        System.out.println("  [4/15] 转换 IF -> CASE WHEN");
        content = convertIfToCaseWhen(content);
        
        // 5. NOW() 转换为 SYSDATE
        System.out.println("  [5/15] 转换 NOW() -> SYSDATE");
        content = replaceIgnoreCase(content, "\\bNOW\\s*\\(\\s*\\)", "SYSDATE");
        
        // 5.0. UUID() 转换为 SYS_GUID()
        System.out.println("  [5.0/15] 转换 UUID() -> SYS_GUID()");
        content = replaceIgnoreCase(content, "\\bUUID\\s*\\(\\s*\\)", "SYS_GUID()");
        
        // 5.1. CURDATE() 转换为 TRUNC(SYSDATE)
        System.out.println("  [5.1/15] 转换 CURDATE() -> TRUNC(SYSDATE)");
        content = replaceIgnoreCase(content, "\\bCURDATE\\s*\\(\\s*\\)", "TRUNC(SYSDATE)");
        
        // 5.2. year(date) 转换为 TO_CHAR(date, 'YYYY')
        System.out.println("  [5.2/15] 转换 year() -> TO_CHAR(..., 'YYYY')");
        content = replaceIgnoreCase(content, "\\byear\\s*\\(\\s*([^)]+)\\s*\\)", "TO_CHAR($1, 'YYYY')");
        
        // 5.3. month(date) 转换为 TO_CHAR(date, 'MM')
        System.out.println("  [5.3/15] 转换 month() -> TO_CHAR(..., 'MM')");
        content = replaceIgnoreCase(content, "\\bmonth\\s*\\(\\s*([^)]+)\\s*\\)", "TO_CHAR($1, 'MM')");
        
        // 5.4. DATE_SUB 和 ADDDATE 转换
        System.out.println("  [5.4/15] 转换 DATE_SUB/ADDDATE");
        content = convertDateSubAndAddDate(content);

        // 5.5. DATE(expr) 转换
        System.out.println("  [5.5/15] 转换 DATE(...)");
        content = convertDateFunction(content);

        // 5.6. STR_TO_DATE(expr, format) 转换
        System.out.println("  [5.6/15] 转换 STR_TO_DATE(...)");
        content = convertStrToDate(content);
        
        // 6. GROUP_CONCAT 转换为 LISTAGG (跳过已经转换的)
        System.out.println("  [6/15] 转换 GROUP_CONCAT -> LISTAGG");
        content = convertGroupConcat(content);
        
        // 7. LIMIT 转换
        System.out.println("  [7/15] 转换 LIMIT -> FETCH FIRST/OFFSET");
        
        // LIMIT 0,1 -> FETCH FIRST 1 ROWS ONLY
        content = replaceIgnoreCase(content, "\\bLIMIT\\s+0\\s*,\\s*1(?!\\d)", "FETCH FIRST 1 ROWS ONLY");
        
        // LIMIT 1 (行尾或后跟)) -> FETCH FIRST 1 ROWS ONLY
        content = replaceIgnoreCase(content, "\\bLIMIT\\s+1(?=\\s*[\\)\\n])", "FETCH FIRST 1 ROWS ONLY");
        
        // LIMIT n) -> FETCH FIRST n ROWS ONLY)
        content = replaceIgnoreCase(content, "\\bLIMIT\\s+(\\d+)(?=\\s*\\))", "FETCH FIRST $1 ROWS ONLY");
        
        // 8. 移除反引号 (MySQL标识符)
        System.out.println("  [8/15] 移除反引号");
        content = content.replaceAll("`([^`]+)`", "$1");
        
        // 8.5. INSERT VALUE -> INSERT VALUES（DM 不支持单数形式）
        System.out.println("  [8.5/15] 转换 VALUE -> VALUES");
        // 匹配 INSERT 语句中的 VALUE，确保后面紧跟左括号（避免误匹配列名）
        content = replaceIgnoreCase(content, "\\)\\s+VALUE\\s*\\(", ") VALUES (");
        
        // 9. 为 DM 保留关键字添加双引号
        System.out.println("  [9/15] 处理 DM 保留关键字");
        content = wrapReservedKeywords(content);
        
        // 9.1. 为以数字开头的标识符添加双引号
        System.out.println("  [9.1/15] 处理以数字开头的列名");
        content = wrapNumericStartIdentifiers(content);
        
        // 10. datediff 转换（支持嵌套函数）
        System.out.println("  [10/15] 转换 datediff -> 日期相减");
        content = convertDateDiff(content);
        
        // 10. DATE_ADD 转换（支持嵌套函数）
        System.out.println("  [10/15] 转换 DATE_ADD -> 日期加法");
        content = convertDateAdd(content);
        
        // 11. SELECT EXISTS 转换
        System.out.println("  [11/15] 转换 SELECT EXISTS");
        
        // 11.1 处理顶层的 SELECT EXISTS（完整转换）
        content = convertSelectExists(content);
        
        // 11.2 处理括号内的 (SELECT EXISTS ...) -> (EXISTS ...)
        content = replaceIgnoreCase(content, 
            "\\(\\s*SELECT\\s+EXISTS\\s*\\(", 
            "(EXISTS (");
        
        // 12. FORMAT 转换为 TRUNC
        System.out.println("  [12/15] 转换 FORMAT -> TRUNC");
        content = replaceIgnoreCase(content, 
            "\\bFORMAT\\s*\\(\\s*([^,]+?)\\s*,\\s*(\\d+)\\s*\\)", 
            "TRUNC($1, $2)");
        
        // 13. CONCAT with TO_CHAR 优化
        System.out.println("  [13/15] 优化 CONCAT");
        content = content.replaceAll(
            "CONCAT\\s*\\(\\s*TO_CHAR\\s*\\(\\s*([^,]+?)\\s*,\\s*'([^']+)'\\s*\\)\\s*,\\s*'\\.000Z'\\s*\\)",
            "TO_CHAR($1, '$2') || '.000Z'");
        
        // 14. LAST_DAY with CONCAT 转换
        System.out.println("  [14/15] 处理 LAST_DAY");
        content = replaceIgnoreCase(content,
            "LAST_DAY\\s*\\(\\s*CONCAT\\s*\\(\\s*([^,]+?)\\s*,\\s*'([^']+)'\\s*\\)\\s*\\)",
            "LAST_DAY(TO_DATE($1 || '$2', 'YYYY-MM-DD'))");
        
        System.out.println("\n转换统计:");
        System.out.println("  - 原文件: " + originalLength + " 字符");
        System.out.println("  - 新文件: " + content.length() + " 字符");
        System.out.println("  - 变化: " + (content.length() - originalLength) + " 字符");
        
        return content;
    }
    
    /**
     * 大小写不敏感的正则替换
     */
    private static String replaceIgnoreCase(String input, String regex, String replacement) {
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(input);
        return matcher.replaceAll(replacement);
    }
    
    /**
     * 为 DM 保留关键字添加双引号
     */
    private static String wrapReservedKeywords(String content) {
        int mapperStart = content.indexOf("<mapper");
        if (mapperStart == -1) {
            return wrapReservedKeywordsInSql(content);
        }

        String header = content.substring(0, mapperStart);
        String body = content.substring(mapperStart);
        return header + wrapReservedKeywordsInSql(body);
    }

    private static String wrapReservedKeywordsInSql(String content) {
        // DM 常见保留关键字列表
        String[] keywords = {
            "MODEL", "LEVEL", "COMMENT", "TRANSACTION", "SESSION", 
            "USER", "TIMESTAMP", "DATE", "TIME", "INTERVAL", "ZONE",
            "SEQUENCE", "TRIGGER", "VIEW", "INDEX", "SCHEMA", "CATALOG",
            "PARTITION", "RANGE", "HASH", "KEY", "VALUE", "CURRENT",
            "DEFAULT", "CASCADE", "RESTRICT", "ACTION", "PARTIAL",
            "SIMPLE", "FULL", "PRIOR", "CONNECT", "START", "CONNECT_BY_ROOT",
            "ROWNUM"  // 添加 rowNum（窗口函数常用别名）
        };
        
        for (String keyword : keywords) {
            // 1. 处理：表别名.关键字 -> 表别名."关键字"
            // 匹配：字母数字下划线.关键字（后面跟逗号/空格/AS/FROM/WHERE等）
            content = content.replaceAll(
                "(?i)([a-zA-Z0-9_]+\\.)(" + keyword + ")(?=\\s*(,|\\s+as\\s+|\\s+AS\\s+|\\s*$|\\s+from|\\s+FROM|\\s+where|\\s+WHERE|\\s+order|\\s+ORDER|\\s+group|\\s+GROUP))",
                "$1\"$2\""
            );
            
            // 2. 处理：AS 关键字 -> AS "关键字"
            content = content.replaceAll(
                "(?i)\\s+as\\s+(" + keyword + ")(?=\\s*(,|\\s*$))",
                " AS \"$1\""
            );
            
            // 3. 【新增】处理 INSERT/UPDATE 中的裸列名：关键字, -> "关键字",
            // 匹配：关键字后面跟逗号或换行符（INSERT 列名列表）
            // 注意：前面可以是空白、换行、左括号、逗号
            content = content.replaceAll(
                "(?i)(?<=[\\s\\(,])(" + keyword + ")(?=\\s*[,\\)])",
                "\"$1\""
            );
            
            // 4. 【新增】处理 SET 子句中的列名：SET 关键字 = 
            content = content.replaceAll(
                "(?i)\\bSET\\s+(" + keyword + ")(?=\\s*=)",
                "SET \"$1\""
            );

            // 5. 处理 SELECT / <sql> 列清单中的裸关键字：
            // MODEL,  MODEL FROM  , MODEL\nFROM  等 -> "MODEL"
            // 前后要求是分隔符，避免误伤已加引号或普通单词片段。
            content = content.replaceAll(
                "(?i)(?<=[\\s\\(,])(" + keyword + ")(?=\\s*(,|\\)|\\bFROM\\b|\\bWHERE\\b|\\bGROUP\\b|\\bORDER\\b|\\bHAVING\\b|\\n|\\r))",
                "\"$1\""
            );
        }
        
        return content;
    }
    
    /**
     * 为以数字开头的标识符添加双引号
     * 例如：a.910sl -> a."910sl", as 910sl -> as "910sl"
     * 注意：跳过 XML 声明和 DOCTYPE，只处理 SQL 语句
     */
    private static String wrapNumericStartIdentifiers(String content) {
        // 分离 XML 头部和内容
        int mapperStart = content.indexOf("<mapper");
        if (mapperStart == -1) {
            return content;  // 没有找到 <mapper> 标签，返回原内容
        }
        
        String header = content.substring(0, mapperStart);
        String body = content.substring(mapperStart);
        
        // 只对 body 部分进行替换
        // 1. 处理：表别名.数字开头的列名 -> 表别名."列名"
        // 匹配：字母数字下划线.数字开头的标识符（但不匹配单个数字，避免影响版本号）
        body = body.replaceAll(
            "([a-zA-Z_][a-zA-Z0-9_]*\\.)([0-9][a-zA-Z0-9_]+)",  // 要求列名至少2个字符（数字+字母/数字/下划线）
            "$1\"$2\""
        );
        
        // 2. 处理：AS 数字开头的别名 -> AS "别名"
        // 匹配：AS 后面跟数字开头的标识符（至少2个字符）
        body = body.replaceAll(
            "(?i)\\s+as\\s+([0-9][a-zA-Z0-9_]+)(?=\\s*(,|\\s*$|\\s+from|\\s+FROM|\\s+where|\\s+WHERE))",
            " AS \"$1\""
        );
        
        return header + body;
    }
    
    /**
     * 转换复杂的 DATE_FORMAT 表达式
     * 处理包含括号、运算符的复杂表达式
     */
    private static String convertComplexDateFormat(String content) {
        // 使用更精确的匹配，避免贪婪匹配破坏其他 SQL
        // 只匹配还没被转换的 DATE_FORMAT（避免重复转换）
        Pattern pattern = Pattern.compile(
            "\\bDATE_FORMAT\\s*\\(",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher matcher = pattern.matcher(content);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        
        while (matcher.find()) {
            // 添加匹配前的内容
            result.append(content, lastEnd, matcher.start());
            
            // 手动解析括号匹配
            int start = matcher.end();
            String innerContent = extractBracketContent(content, start);
            
            if (innerContent != null) {
                // 解析参数：第一个参数（表达式），第二个参数（格式）
                int commaPos = findTopLevelComma(innerContent);
                if (commaPos > 0) {
                    String expression = innerContent.substring(0, commaPos).trim();
                    String formatPart = innerContent.substring(commaPos + 1).trim();
                    
                    // 提取格式字符串
                    Pattern formatPattern = Pattern.compile("'([^']+)'");
                    Matcher formatMatcher = formatPattern.matcher(formatPart);
                    if (formatMatcher.find()) {
                        String format = formatMatcher.group(1);
                        String dmFormat = convertMySQLFormatToDM(format);
                        
                        // 生成 TO_CHAR
                        result.append("TO_CHAR(").append(expression)
                              .append(", '").append(dmFormat).append("')");
                        
                        lastEnd = start + innerContent.length() + 1;
                        continue;
                    }
                }
            }
            
            // 如果解析失败，保持原样
            result.append(matcher.group());
            lastEnd = matcher.end();
        }
        
        // 添加剩余内容
        result.append(content.substring(lastEnd));
        return result.toString();
    }

    /**
     * 转换 MySQL 风格的递归日期序列变量写法为达梦标准递归 CTE。
     */
    private static String convertRecursiveDateSequence(String content) {
        Pattern pattern = Pattern.compile(
            "(?is)with\\s+recursive\\s+(\\w+)\\s*\\(\\s*(\\w+)\\s*\\)\\s+as\\s*\\(\\s*" +
            "select\\s+@\\w+\\s*:=\\s*('(?:[^']|'')+')\\s*" +
            "union\\s+all\\s*" +
            "select\\s+@\\w+\\s*:=\\s*date_add\\s*\\(\\s*@\\w+\\s*,\\s*interval\\s+(\\d+)\\s+day\\s*\\)\\s*" +
            "from\\s+(\\w+)\\s+where\\s+(\\w+)\\s*<\\s*('(?:[^']|'')+')\\s*\\)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = pattern.matcher(content);
        StringBuffer sb = new StringBuffer();
        int count = 0;

        while (matcher.find()) {
            String cteName = matcher.group(1);
            String columnName = matcher.group(2);
            String startDate = matcher.group(3);
            String stepDays = matcher.group(4);
            String fromName = matcher.group(5);
            String whereColumn = matcher.group(6);
            String endDate = matcher.group(7);

            String replacement = "with recursive " + cteName + "(" + columnName + ") as ( "
                    + "select TO_DATE(" + startDate + ", 'YYYY-MM-DD') "
                    + "union all "
                    + "select " + columnName + " + " + stepDays + " from " + fromName
                    + " where " + whereColumn + " < TO_DATE(" + endDate + ", 'YYYY-MM-DD') )";

            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            count++;
        }

        matcher.appendTail(sb);
        if (count > 0) {
            System.out.println("      转换了 " + count + " 个递归日期序列");
        }
        return sb.toString();
    }
    
    /**
     * 在顶层查找逗号（不在括号内）
     */
    private static int findTopLevelComma(String content) {
        int depth = 0;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (c == ',' && depth == 0) {
                    return i;
                }
            } else {
                if (c == quoteChar && (i == 0 || content.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        return -1;
    }
    
    /**
     * 按逗号分割参数（支持嵌套括号）
     */
    private static String[] splitByComma(String content) {
        int commaPos = findTopLevelComma(content);
        if (commaPos > 0) {
            String param1 = content.substring(0, commaPos);
            String param2 = content.substring(commaPos + 1);
            return new String[]{param1, param2};
        }
        return null;
    }
    
    /**
     * 转换 MySQL 日期格式为 DM 格式
     */
    private static String convertMySQLFormatToDM(String mysqlFormat) {
        return mysqlFormat
            .replace("%Y", "YYYY")
            .replace("%y", "YY")
            .replace("%m", "MM")
            .replace("%d", "DD")
            .replace("%H", "HH24")
            .replace("%h", "HH")
            .replace("%i", "MI")
            .replace("%s", "SS")
            .replace("%S", "SS");
    }
    
    /**
     * 转换 IF 函数为 CASE WHEN
     * IF(condition, true_val, false_val) -> CASE WHEN condition THEN true_val ELSE false_val END
     */
    private static String convertIfToCaseWhen(String content) {
        Pattern pattern = Pattern.compile("\\bIF\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        int convertCount = 0;
        
        while (matcher.find()) {
            result.append(content, lastEnd, matcher.start());
            
            // 找到 IF 的完整内容
            int start = matcher.end();
            String ifContent = extractBracketContent(content, start);
            
            if (ifContent != null) {
                // 解析三个参数
                String[] params = splitIfParameters(ifContent);
                if (params != null && params.length == 3) {
                    String condition = params[0].trim();
                    String trueVal = params[1].trim();
                    String falseVal = params[2].trim();
                    
                    result.append("CASE WHEN ")
                          .append(condition)
                          .append(" THEN ")
                          .append(trueVal)
                          .append(" ELSE ")
                          .append(falseVal)
                          .append(" END");
                    
                    lastEnd = start + ifContent.length() + 1; // +1 for closing )
                    convertCount++;
                } else {
                    // 无法解析，保持原样
                    result.append(matcher.group());
                    lastEnd = matcher.end();
                }
            } else {
                // 无法提取，保持原样
                result.append(matcher.group());
                lastEnd = matcher.end();
            }
        }
        
        result.append(content.substring(lastEnd));
        System.out.println("      转换了 " + convertCount + " 个 IF 函数");
        return result.toString();
    }
    
    /**
     * 转换 DATE_ADD 函数（支持嵌套函数）
     * DATE_ADD(expr, INTERVAL n DAY) -> (expr + n)
     * 特殊处理：DATE_ADD(TO_CHAR(...), INTERVAL n DAY) -> TO_CHAR(TO_DATE(...) + n, 'YYYY-MM-DD')
     */
    private static String convertDateAdd(String content) {
        Pattern pattern = Pattern.compile("\\bDATE_ADD\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        int convertCount = 0;
        
        while (matcher.find()) {
            result.append(content, lastEnd, matcher.start());
            
            // 找到 DATE_ADD 的完整内容
            int start = matcher.end();
            String dateAddContent = extractBracketContent(content, start);
            
            if (dateAddContent != null) {
                // 解析 DATE_ADD 的参数：date_expr, INTERVAL n DAY
                String[] parts = splitDateAddParameters(dateAddContent);
                if (parts != null && parts.length == 2) {
                    String dateExpr = parts[0].trim();
                    String intervalPart = parts[1].trim();
                    
                    // 支持 INTERVAL 表达式 DAY/HOUR，例如 INTERVAL NVL(col,0) DAY
                    Pattern intervalPattern = Pattern.compile("INTERVAL\\s+(.+?)\\s+(DAY|HOUR)\\s*$", Pattern.CASE_INSENSITIVE);
                    Matcher intervalMatcher = intervalPattern.matcher(intervalPart);
                    
                    if (intervalMatcher.find()) {
                        String intervalExpr = intervalMatcher.group(1).trim();
                        String intervalUnit = intervalMatcher.group(2).trim().toUpperCase();
                        
                        // 特殊处理：如果 dateExpr 是 TO_CHAR(date, format)，需要转换为 TO_CHAR(TO_DATE(...) + n, format)
                        if ("DAY".equals(intervalUnit) && dateExpr.toUpperCase().startsWith("TO_CHAR")
                                && intervalExpr.matches("-?\\d+")) {
                            String converted = convertDateAddWithToChar(dateExpr, intervalExpr);
                            result.append(converted);
                        } else {
                            String normalizedDateExpr = normalizeDateAddBaseExpr(dateExpr, intervalUnit);
                            if ("HOUR".equals(intervalUnit)) {
                                result.append("(").append(normalizedDateExpr)
                                        .append(" + ((").append(intervalExpr).append(") / 24))");
                            } else {
                                result.append("(").append(normalizedDateExpr)
                                        .append(" + (").append(intervalExpr).append("))");
                            }
                        }
                        
                        lastEnd = start + dateAddContent.length() + 1; // +1 for closing )
                        convertCount++;
                    } else {
                        // 无法解析 INTERVAL，保持原样
                        result.append(matcher.group());
                        lastEnd = matcher.end();
                    }
                } else {
                    // 无法解析参数，保持原样
                    result.append(matcher.group());
                    lastEnd = matcher.end();
                }
            } else {
                // 无法提取，保持原样
                result.append(matcher.group());
                lastEnd = matcher.end();
            }
        }
        
        result.append(content.substring(lastEnd));
        System.out.println("      转换了 " + convertCount + " 个 DATE_ADD 函数");
        return result.toString();
    }

    private static String normalizeDateAddBaseExpr(String dateExpr, String intervalUnit) {
        String trimmed = dateExpr == null ? "" : dateExpr.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }

        if (isDateStringLiteral(trimmed)) {
            if ("HOUR".equalsIgnoreCase(intervalUnit)) {
                return "TO_DATE(" + trimmed + " || ' 00:00:00', 'YYYY-MM-DD HH24:MI:SS')";
            }
            return "TO_DATE(" + trimmed + ", 'YYYY-MM-DD')";
        }

        if (trimmed.matches("[#$]\\{[^}]+\\}")) {
            if ("HOUR".equalsIgnoreCase(intervalUnit)) {
                return "TO_DATE(CASE WHEN LENGTH(" + trimmed + ") >= 19 THEN SUBSTR(" + trimmed
                        + ", 1, 19) ELSE SUBSTR(" + trimmed + ", 1, 10) || ' 00:00:00' END, 'YYYY-MM-DD HH24:MI:SS')";
            }
            return "TO_DATE(SUBSTR(" + trimmed + ", 1, 10), 'YYYY-MM-DD')";
        }

        return trimmed;
    }
    
    /**
     * 分割 DATE_ADD 的参数
     * 处理嵌套的逗号，例如：TO_CHAR(date, 'format'), INTERVAL 1 DAY
     */
    private static String[] splitDateAddParameters(String content) {
        int depth = 0;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (c == ',' && depth == 0) {
                    // 找到分隔符
                    String part1 = content.substring(0, i);
                    String part2 = content.substring(i + 1);
                    return new String[]{part1, part2};
                }
            } else {
                if (c == quoteChar && (i == 0 || content.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        return null;
    }
    
    /**
     * 转换 datediff 函数（支持嵌套函数）
     * datediff(date1, date2) -> (date1 - date2)
     * 
     * 示例：
     * - datediff(NOW(), created_date) -> (SYSDATE - created_date)
     * - datediff(NVL(close_date, SYSDATE), create_date) -> (NVL(close_date, SYSDATE) - create_date)
     */
    private static String convertDateDiff(String content) {
        Pattern pattern = Pattern.compile("\\bdatediff\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        int convertedCount = 0;
        
        while (matcher.find()) {
            // 添加匹配前的内容
            result.append(content, lastEnd, matcher.start());
            
            // 提取括号内的内容
            int start = matcher.end();
            String innerContent = extractBracketContent(content, start);
            
            if (innerContent != null && !innerContent.trim().isEmpty()) {
                // 分割参数（支持嵌套括号）
                String[] params = splitByComma(innerContent);
                
                if (params != null && params.length == 2) {
                    String date1 = params[0].trim();
                    String date2 = params[1].trim();
                    
                    // 验证参数不为空
                    if (!date1.isEmpty() && !date2.isEmpty()) {
                        // 生成：(date1 - date2)
                        // 注意：不需要额外的括号，因为整个表达式已经用括号包裹
                        result.append("(").append(date1).append(" - ").append(date2).append(")");
                        
                        convertedCount++;
                        lastEnd = start + innerContent.length() + 1;  // +1 for closing ')'
                        continue;
                    }
                }
            }
            
            // 如果解析失败，保持原样并输出警告
            System.err.println("Warning: Failed to convert datediff at position " + matcher.start() + 
                             ", keeping original: " + matcher.group() + 
                             (innerContent != null ? innerContent : ""));
            result.append(matcher.group());
            lastEnd = matcher.end();
        }
        
        if (convertedCount > 0) {
            System.out.println("    ✓ Converted " + convertedCount + " datediff() function(s)");
        }
        
        // 添加剩余内容
        result.append(content.substring(lastEnd));
        return result.toString();
    }
    
    /**
     * 转换 DATE_SUB 和 ADDDATE 函数
     * DATE_SUB(date, INTERVAL n YEAR) -> ADD_MONTHS(date, -n*12)
     * DATE_SUB(date, INTERVAL n MONTH) -> ADD_MONTHS(date, -n)
     * DATE_SUB(date, INTERVAL n DAY) -> (date - n)
     * ADDDATE(date, INTERVAL n MONTH) -> ADD_MONTHS(date, n)
     * ADDDATE(date, INTERVAL n DAY) -> (date + n)
     */
    private static String convertDateSubAndAddDate(String content) {
        // 1. DATE_SUB(date, INTERVAL n YEAR)
        content = convertDateFunction(content, "DATE_SUB", "YEAR", true);
        
        // 2. DATE_SUB(date, INTERVAL n MONTH)
        content = convertDateFunction(content, "DATE_SUB", "MONTH", true);
        
        // 3. DATE_SUB(date, INTERVAL n DAY)
        content = convertDateFunction(content, "DATE_SUB", "DAY", true);
        
        // 4. ADDDATE(date, INTERVAL n MONTH)
        content = convertDateFunction(content, "ADDDATE", "MONTH", false);
        
        // 5. ADDDATE(date, INTERVAL n DAY)
        content = convertDateFunction(content, "ADDDATE", "DAY", false);
        
        // 6. SUBDATE(date, INTERVAL n MONTH)
        content = convertDateFunction(content, "SUBDATE", "MONTH", true);
        
        // 7. SUBDATE(date, INTERVAL n DAY)
        content = convertDateFunction(content, "SUBDATE", "DAY", true);
        
        return content;
    }

    private static String convertDateFunction(String content) {
        content = replaceIgnoreCase(
                content,
                "\\bDATE\\s*\\(\\s*(#\\{[^}]+\\})\\s*\\)",
                "TO_DATE(SUBSTR($1, 1, 10), 'YYYY-MM-DD')"
        );
        content = replaceIgnoreCase(
                content,
                "\\bDATE\\s*\\(\\s*('(?:[^']|'')+')\\s*\\)",
                "TO_DATE($1, 'YYYY-MM-DD')"
        );
        content = replaceIgnoreCase(
                content,
                "\\bDATE\\s*\\(\\s*([A-Za-z0-9_\\.]+)\\s*\\)",
                "TRUNC($1)"
        );
        return content;
    }

    private static String convertStrToDate(String content) {
        Pattern pattern = Pattern.compile(
                "\\bSTR_TO_DATE\\s*\\(\\s*(.+?)\\s*,\\s*'([^']+)'\\s*\\)",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        );
        Matcher matcher = pattern.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String expr = matcher.group(1).trim();
            String mysqlFormat = matcher.group(2);
            String dmFormat = convertMySqlDateFormatToDm(mysqlFormat);
            String replacement = "TO_DATE(" + expr + ", '" + dmFormat + "')";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String convertMySqlDateFormatToDm(String mysqlFormat) {
        String dmFormat = mysqlFormat;
        dmFormat = dmFormat.replace("%Y", "YYYY");
        dmFormat = dmFormat.replace("%y", "YY");
        dmFormat = dmFormat.replace("%m", "MM");
        dmFormat = dmFormat.replace("%c", "MM");
        dmFormat = dmFormat.replace("%d", "DD");
        dmFormat = dmFormat.replace("%e", "DD");
        dmFormat = dmFormat.replace("%H", "HH24");
        dmFormat = dmFormat.replace("%h", "HH12");
        dmFormat = dmFormat.replace("%I", "HH12");
        dmFormat = dmFormat.replace("%i", "MI");
        dmFormat = dmFormat.replace("%s", "SS");
        dmFormat = dmFormat.replace("%S", "SS");
        dmFormat = dmFormat.replace("%T", "HH24:MI:SS");
        dmFormat = dmFormat.replace("%k", "HH24");
        dmFormat = dmFormat.replace("%l", "HH12");
        dmFormat = dmFormat.replace("%p", "AM");
        return dmFormat;
    }
    
    /**
     * 转换日期函数（支持嵌套括号）
     * @param functionName DATE_SUB, ADDDATE, SUBDATE
     * @param unit YEAR, MONTH, DAY
     * @param isSubtract true 表示减法，false 表示加法
     */
    private static String convertDateFunction(String content, String functionName, String unit, boolean isSubtract) {
        Pattern pattern = Pattern.compile("\\b" + functionName + "\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        
        while (matcher.find()) {
            result.append(content, lastEnd, matcher.start());
            
            int start = matcher.end();
            String innerContent = extractBracketContent(content, start);
            
            if (innerContent != null) {
                // 使用正则匹配 INTERVAL n UNIT
                Pattern intervalPattern = Pattern.compile(
                    "^(.+?)\\s*,\\s*INTERVAL\\s+(-?\\d+)\\s+" + unit + "\\s*$",
                    Pattern.CASE_INSENSITIVE
                );
                Matcher intervalMatcher = intervalPattern.matcher(innerContent.trim());
                
                if (intervalMatcher.find()) {
                    String dateExpr = intervalMatcher.group(1).trim();
                    String number = intervalMatcher.group(2).trim();
                    int n = Integer.parseInt(number);
                    
                    // 如果是减法，取反
                    if (isSubtract) {
                        n = -n;
                    }
                    
                    String converted;
                    if (unit.equalsIgnoreCase("YEAR")) {
                        // YEAR -> ADD_MONTHS(date, n*12)
                        converted = "ADD_MONTHS(" + dateExpr + ", " + (n * 12) + ")";
                    } else if (unit.equalsIgnoreCase("MONTH")) {
                        // MONTH -> ADD_MONTHS(date, n)
                        converted = "ADD_MONTHS(" + dateExpr + ", " + n + ")";
                    } else {
                        // DAY -> (date + n) 或 (date - n)
                        if (n >= 0) {
                            converted = "(" + dateExpr + " + " + n + ")";
                        } else {
                            converted = "(" + dateExpr + " - " + (-n) + ")";
                        }
                    }
                    
                    result.append(converted);
                    lastEnd = start + innerContent.length() + 1;
                    continue;
                }
            }
            
            // 解析失败，保持原样
            result.append(matcher.group());
            lastEnd = matcher.end();
        }
        
        result.append(content.substring(lastEnd));
        return result.toString();
    }
    
    /**
     * 检测是否是日期字符串字面量（如 '2024-12-31' 或 #{paramName}）
     */
    private static boolean isDateStringLiteral(String expr) {
        if (expr == null) {
            return false;
        }
        String trimmed = expr.trim();
        // 检测单引号包裹的日期字符串：'YYYY-MM-DD' 或 'YYYY-MM-DD HH:MI:SS'
        if (trimmed.matches("^'\\d{4}-\\d{2}-\\d{2}.*'$")) {
            return true;
        }
        // 检测 MyBatis 参数：#{paramName}
        if (trimmed.matches("^#\\{[^}]+\\}$")) {
            return true;
        }
        return false;
    }
    
    /**
     * 转换 DATE_ADD(TO_CHAR(date, format), INTERVAL n DAY)
     * 转换为：TO_CHAR(TO_DATE(date, format) + n, format)
     */
    private static String convertDateAddWithToChar(String toCharExpr, String days) {
        // 提取 TO_CHAR 的参数
        Pattern toCharPattern = Pattern.compile("TO_CHAR\\s*\\((.+)\\)", Pattern.CASE_INSENSITIVE);
        Matcher toCharMatcher = toCharPattern.matcher(toCharExpr);
        
        if (toCharMatcher.find()) {
            String toCharContent = toCharMatcher.group(1);
            
            // 分割 TO_CHAR 的参数
            int depth = 0;
            boolean inQuotes = false;
            char quoteChar = 0;
            
            for (int i = 0; i < toCharContent.length(); i++) {
                char c = toCharContent.charAt(i);
                
                if (!inQuotes) {
                    if (c == '\'' || c == '"') {
                        inQuotes = true;
                        quoteChar = c;
                    } else if (c == '(') {
                        depth++;
                    } else if (c == ')') {
                        depth--;
                    } else if (c == ',' && depth == 0) {
                        // 找到分隔符
                        String dateParam = toCharContent.substring(0, i).trim();
                        String formatParam = toCharContent.substring(i + 1).trim();
                        
                        // 构建转换后的表达式
                        return "TO_CHAR(TO_DATE(" + dateParam + ", " + formatParam + ") + " + days + ", " + formatParam + ")";
                    }
                } else {
                    if (c == quoteChar && (i == 0 || toCharContent.charAt(i - 1) != '\\')) {
                        inQuotes = false;
                    }
                }
            }
        }
        
        // 如果无法解析，返回简单的加法
        return "(" + toCharExpr + " + " + days + ")";
    }
    
    /**
     * 转换顶层的 SELECT EXISTS
     * SELECT EXISTS (SELECT ... FROM ... WHERE ...) 
     * -> SELECT CASE WHEN EXISTS (SELECT ... FROM ... WHERE ...) THEN 1 ELSE 0 END FROM DUAL
     */
    private static String convertSelectExists(String content) {
        Pattern pattern = Pattern.compile("SELECT\\s+EXISTS\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        
        while (matcher.find()) {
            // 添加匹配前的内容
            result.append(content, lastEnd, matcher.start());
            
            // 提取 EXISTS 后面的括号内容
            int startPos = matcher.end();
            String existsContent = extractBracketContent(content, startPos);
            
            if (existsContent != null) {
                // 转换为 SELECT CASE WHEN EXISTS (...) THEN 1 ELSE 0 END FROM DUAL
                result.append("SELECT CASE WHEN EXISTS (")
                      .append(existsContent)
                      .append(") THEN 1 ELSE 0 END FROM DUAL");
                
                lastEnd = startPos + existsContent.length() + 1; // +1 for closing ')'
            } else {
                // 如果无法提取，保持原样
                result.append(matcher.group());
                lastEnd = matcher.end();
            }
        }
        
        // 添加剩余内容
        result.append(content.substring(lastEnd));
        return result.toString();
    }
    
    /**
     * 提取括号内的内容
     */
    private static String extractBracketContent(String content, int start) {
        int depth = 1;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = start; i < content.length(); i++) {
            char c = content.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                    if (depth == 0) {
                        return content.substring(start, i);
                    }
                }
            } else {
                if (c == quoteChar && (i == 0 || content.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        return null;
    }
    
    /**
     * 分割 IF 函数的三个参数
     */
    private static String[] splitIfParameters(String content) {
        String[] params = new String[3];
        int paramIndex = 0;
        int depth = 0;
        boolean inQuotes = false;
        char quoteChar = 0;
        StringBuilder current = new StringBuilder();
        
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                    current.append(c);
                } else if (c == '(') {
                    depth++;
                    current.append(c);
                } else if (c == ')') {
                    depth--;
                    current.append(c);
                } else if (c == ',' && depth == 0) {
                    if (paramIndex < 3) {
                        params[paramIndex++] = current.toString();
                        current = new StringBuilder();
                    } else {
                        return null; // 参数太多
                    }
                } else {
                    current.append(c);
                }
            } else {
                current.append(c);
                if (c == quoteChar && (i == 0 || content.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        if (paramIndex == 2 && current.length() > 0) {
            params[paramIndex] = current.toString();
            return params;
        }
        
        return null;
    }
    
    /**
     * 转换 GROUP_CONCAT 为 LISTAGG
     * 支持：
     * 1. GROUP_CONCAT(col) -> LISTAGG(col, ',')
     * 2. GROUP_CONCAT(col SEPARATOR sep) -> LISTAGG(col, sep)
     * 3. GROUP_CONCAT(col1, literal, col2) -> LISTAGG(col1 || literal || col2, ',')
     */
    private static String convertGroupConcat(String content) {
        Pattern pattern = Pattern.compile("\\bGROUP_CONCAT\\s*\\(", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        int convertCount = 0;
        
        while (matcher.find()) {
            result.append(content, lastEnd, matcher.start());
            
            int start = matcher.end();
            String innerContent = extractBracketContent(content, start);
            
            if (innerContent != null) {
                // 解析 GROUP_CONCAT 的参数
                String converted = parseGroupConcatArgs(innerContent);
                if (converted != null) {
                    result.append(converted);
                    lastEnd = start + innerContent.length() + 1;
                    convertCount++;
                    continue;
                }
            }
            
            // 解析失败，保持原样
            result.append(matcher.group());
            lastEnd = matcher.end();
        }
        
        result.append(content.substring(lastEnd));
        System.out.println("      转换了 " + convertCount + " 个 GROUP_CONCAT 函数");
        return result.toString();
    }
    
    /**
     * 解析 GROUP_CONCAT 的参数
     * 支持多种格式：
     * - col
     * - col1, col2, col3
     * - col1, 'literal', col2
     * - col SEPARATOR ','
     */
    private static String parseGroupConcatArgs(String args) {
        args = args.trim();
        
        // 处理 DISTINCT（暂时忽略，因为 LISTAGG 也支持 DISTINCT）
        boolean hasDistinct = false;
        if (args.toUpperCase().startsWith("DISTINCT ")) {
            hasDistinct = true;
            args = args.substring(9).trim();
        }
        
        // 查找 SEPARATOR 关键字
        String separator = "','";  // 默认分隔符
        int separatorPos = findSeparatorKeyword(args);
        
        String columnsExpr;
        if (separatorPos > 0) {
            columnsExpr = args.substring(0, separatorPos).trim();
            String separatorPart = args.substring(separatorPos + 9).trim();  // "SEPARATOR".length() = 9
            separator = separatorPart;
        } else {
            columnsExpr = args;
        }
        
        // 解析列表达式（可能包含多个列/字面量）
        String concatExpr = parseConcatExpression(columnsExpr);
        
        // 生成 LISTAGG 语法
        return "LISTAGG(" + concatExpr + ", " + separator + ") WITHIN GROUP (ORDER BY " + concatExpr + ")";
    }
    
    /**
     * 查找 SEPARATOR 关键字的位置（不在括号和引号内）
     */
    private static int findSeparatorKeyword(String content) {
        int depth = 0;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < content.length() - 9; i++) {
            char c = content.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (depth == 0 && content.substring(i, i + 9).equalsIgnoreCase("SEPARATOR")) {
                    return i;
                }
            } else {
                if (c == quoteChar && (i == 0 || content.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        return -1;
    }
    
    /**
     * 解析拼接表达式（多个列/字面量）
     * 例如：col1, ' ', col2 -> col1 || ' ' || col2
     */
    private static String parseConcatExpression(String expr) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            
            if (!inQuotes) {
                if (c == '\'' || c == '"') {
                    inQuotes = true;
                    quoteChar = c;
                    current.append(c);
                } else if (c == '(') {
                    depth++;
                    current.append(c);
                } else if (c == ')') {
                    depth--;
                    current.append(c);
                } else if (c == ',' && depth == 0) {
                    // 找到顶层逗号，分割参数
                    parts.add(current.toString().trim());
                    current = new StringBuilder();
                } else {
                    current.append(c);
                }
            } else {
                current.append(c);
                if (c == quoteChar && (i == 0 || expr.charAt(i - 1) != '\\')) {
                    inQuotes = false;
                }
            }
        }
        
        if (current.length() > 0) {
            parts.add(current.toString().trim());
        }
        
        // 如果只有一个参数，直接返回
        if (parts.size() == 1) {
            return parts.get(0);
        }
        
        // 多个参数，用 || 连接
        return String.join(" || ", parts);
    }
    
    /**
     * 提取平衡的 <select> 标签内容（处理嵌套的子查询）
     * 注意：只识别XML标签格式的 <select...>，不会被SQL中的比较运算符干扰
     */
    /**
     * 提取平衡标签内容（通用方法，支持 select/insert/update/delete）
     */
    private static String extractBalancedTagContent(String content, int startPos, String tagName) {
        int tagDepth = 1;  // 已经进入第一个标签
        int i = startPos;
        String openTag = "<" + tagName;
        String closeTag = "</" + tagName + ">";
        int openTagLen = openTag.length();
        int closeTagLen = closeTag.length();
        
        while (i < content.length() && tagDepth > 0) {
            // 使用不区分大小写的查找
            int nextOpenPos = indexOfIgnoreCase(content, openTag, i);
            int nextClosePos = indexOfIgnoreCase(content, closeTag, i);
            
            // 如果都没找到结束标签，说明标签不匹配
            if (nextClosePos == -1) {
                System.err.println("  ⚠ 警告: 从位置 " + startPos + " 开始未找到匹配的 " + closeTag + " 标签");
                return null;
            }
            
            // 如果找到了结束标签且在开始标签之前（或没有开始标签）
            if (nextOpenPos == -1 || nextClosePos < nextOpenPos) {
                tagDepth--;
                if (tagDepth == 0) {
                    // 找到匹配的结束标签
                    return content.substring(startPos, nextClosePos);
                }
                i = nextClosePos + closeTagLen;
            } else {
                // 确认这是一个真正的 XML 标签（后面跟空格或 >）
                int checkPos = nextOpenPos + openTagLen;
                if (checkPos < content.length()) {
                    char nextChar = content.charAt(checkPos);
                    if (nextChar == ' ' || nextChar == '>') {
                        // 是真正的标签
                        tagDepth++;
                        // 跳过标签直到 >
                        int tagEndPos = content.indexOf('>', nextOpenPos);
                        if (tagEndPos == -1) {
                            return null;
                        }
                        i = tagEndPos + 1;
                    } else {
                        // 不是标签，是SQL内容，跳过
                        i = nextOpenPos + openTagLen;
                    }
                } else {
                    i = nextOpenPos + openTagLen;
                }
            }
        }
        
        return null;  // 没有找到匹配的结束标签
    }
    
    /**
     * 提取 select 标签内容（保留兼容性）
     */
    private static String extractBalancedSelectContent(String content, int startPos) {
        return extractBalancedTagContent(content, startPos, "select");
    }
    
    /**
     * 不区分大小写的 indexOf
     */
    private static int indexOfIgnoreCase(String str, String searchStr, int startPos) {
        if (str == null || searchStr == null || startPos > str.length()) {
            return -1;
        }
        
        String lowerStr = str.toLowerCase();
        String lowerSearch = searchStr.toLowerCase();
        return lowerStr.indexOf(lowerSearch, startPos);
    }
    
    /**
     * Foreach 标签信息
     */
    private static class ForeachInfo {
        String attributes;
        int startPos;
        int endPos;
        String itemName;
        String collection;
    }
    
    // ========================================
    // 数据库连接和字段类型查询
    // ========================================
    
    /**
     * 从 application.yml 读取数据库配置
     */
    private static void loadDatabaseConfig() {
        if (DB_URL != null) {
            return; // 已加载
        }
        
        try {
            InputStream input = ConvertMySQLToDM.class.getClassLoader()
                .getResourceAsStream("application.yml");
            
            if (input == null) {
                System.out.println("⚠️  未找到 application.yml，将使用参数名推测字段类型");
                return;
            }
            
            Yaml yaml = new Yaml();
            Map<String, Object> config = yaml.load(input);
            
            // 解析 spring.datasource.dynamic.datasource.master
            Map<String, Object> spring = (Map<String, Object>) config.get("spring");
            if (spring == null) return;
            
            Map<String, Object> datasource = (Map<String, Object>) spring.get("datasource");
            if (datasource == null) return;
            
            Map<String, Object> dynamic = (Map<String, Object>) datasource.get("dynamic");
            if (dynamic == null) return;
            
            Map<String, Object> datasources = (Map<String, Object>) dynamic.get("datasource");
            if (datasources == null) return;
            
            Map<String, Object> master = (Map<String, Object>) datasources.get("master");
            if (master == null) return;
            
            DB_URL = (String) master.get("url");
            DB_USERNAME = (String) master.get("username");
            DB_PASSWORD = (String) master.get("password");
            
            if (DB_URL != null && DB_USERNAME != null && DB_PASSWORD != null) {
                System.out.println("✅ 已加载数据库配置：" + DB_URL.replaceAll("\\?.*", ""));
            } else {
                System.out.println("⚠️  数据库配置不完整，将使用参数名推测字段类型");
            }
            
        } catch (Exception e) {
            System.out.println("⚠️  读取数据库配置失败：" + e.getMessage());
            System.out.println("   将使用参数名推测字段类型");
        }
    }
    
    /**
     * 查询数据库字段类型
     * 
     * @param tableName 表名
     * @param columnName 字段名
     * @return JDBC类型名称（如 INT, VARCHAR, DECIMAL 等），如果查询失败返回 null
     */
    private static String getColumnType(String tableName, String columnName) {
        // 加载本地缓存（仅加载一次）
        loadColumnTypeCache();

        // 检查缓存
        String cacheKey = tableName.toUpperCase() + "." + columnName.toUpperCase();
        if (COLUMN_TYPE_CACHE.containsKey(cacheKey)) {
            return COLUMN_TYPE_CACHE.get(cacheKey);
        }
        
        // 确保已加载配置
        loadDatabaseConfig();
        
        if (DB_URL == null || DB_USERNAME == null || DB_PASSWORD == null) {
            return null; // 配置不完整，无法查询
        }
        
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            // 连接数据库
            conn = DriverManager.getConnection(DB_URL, DB_USERNAME, DB_PASSWORD);
            
            // 查询字段类型
            String sql = "SELECT DATA_TYPE, COLUMN_TYPE " +
                        "FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() " +
                        "AND UPPER(TABLE_NAME) = UPPER(?) " +
                        "AND UPPER(COLUMN_NAME) = UPPER(?)";
            
            ps = conn.prepareStatement(sql);
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            
            rs = ps.executeQuery();
            
            if (rs.next()) {
                String dataType = rs.getString("DATA_TYPE").toUpperCase();
                String columnType = rs.getString("COLUMN_TYPE").toUpperCase();
                String meta = buildColumnMeta(dataType, columnType);
                
                // 缓存结果并持久化
                COLUMN_TYPE_CACHE.put(cacheKey, meta);
                saveColumnTypeCache();
                
                return meta;
            }
            
        } catch (SQLException e) {
            // 忽略错误，返回 null
        } finally {
            // 关闭资源
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException ignored) {
            }
        }
        
        return null;
    }

    /**
     * 从本地文件加载字段类型缓存
     */
    private static void loadColumnTypeCache() {
        if (COLUMN_TYPE_CACHE_LOADED) {
            return;
        }
        COLUMN_TYPE_CACHE_LOADED = true;
        if (!Files.exists(COLUMN_TYPE_CACHE_FILE)) {
            return;
        }
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            String json = Files.readString(COLUMN_TYPE_CACHE_FILE, StandardCharsets.UTF_8);
            Map<String, String> map = objectMapper.readValue(
                json, objectMapper.getTypeFactory().constructMapType(HashMap.class, String.class, String.class)
            );
            if (map != null) {
                COLUMN_TYPE_CACHE.putAll(map);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 将字段类型缓存持久化到本地文件
     */
    private static void saveColumnTypeCache() {
        try {
            Files.createDirectories(COLUMN_TYPE_CACHE_FILE.getParent());
            ObjectMapper objectMapper = new ObjectMapper();
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(COLUMN_TYPE_CACHE);
            Files.writeString(COLUMN_TYPE_CACHE_FILE, json, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static String buildColumnMeta(String dataType, String columnType) {
        if (columnType == null || columnType.isEmpty() || dataType.equalsIgnoreCase(columnType)) {
            return dataType;
        }
        return dataType + "|" + columnType;
    }
    
    /**
     * 从 SQL 中提取参数对应的字段，并查询数据库类型
     * 
     * @param paramName 参数名（如 vin, dlrCode）
     * @param sqlContent SQL 语句内容
     * @return JDBC类型名称，如果查询失败返回 null
     */
    private static String extractAndQueryColumnType(String paramName, String sqlContent) {
        if (sqlContent == null || sqlContent.isEmpty()) {
            return null;
        }
        
        // 移除参数前缀（如 dto.vin -> vin）
        String cleanParamName = paramName;
        if (cleanParamName.contains(".")) {
            String[] parts = cleanParamName.split("\\.");
            cleanParamName = parts[parts.length - 1];
        }
        
        // 【关键修复】反向查找：从 #{paramName} 找到对应的列名
        // 例如：PART_AMOUNT=#{partPriceNew} -> 找到列名 PART_AMOUNT
        
        // 0. 【新增】按位置匹配：INSERT INTO table (col1, col2, ...) VALUES (#{param1}, #{param2}, ...)
        String columnByPosition = extractColumnByPosition(cleanParamName, sqlContent);
        if (columnByPosition != null) {
            String tableName = extractFirstTableName(sqlContent);
            if (tableName != null) {
                String jdbcType = getColumnType(tableName, columnByPosition);
                if (jdbcType != null) {
                    System.out.println("  → Found mapping (POSITION): #{" + cleanParamName + "} → " + columnByPosition);
                    System.out.println("    ✓ Type: " + jdbcType + " from table " + tableName);
                    return jdbcType;
                }
            }
        }

        // 0.5. 参数名本身就是下划线字段名时，优先直接按原名查找
        if (cleanParamName.contains("_")) {
            String directColumn = cleanParamName.toUpperCase();
            String tableName = extractFirstTableName(sqlContent);
            if (tableName != null) {
                String jdbcType = getColumnType(tableName, directColumn);
                if (jdbcType != null) {
                    System.out.println("  → Found direct snake_case mapping: #{" + cleanParamName + "} → " + directColumn);
                    System.out.println("    ✓ Type: " + jdbcType + " from table " + tableName);
                    return jdbcType;
                }
            }
        }
        
        // 1. 处理动态 INSERT 语句：camelCase 参数名转 snake_case 列名
        // INSERT 语句中，列名和参数分开在两个 <trim> 块中
        // 例如：<if test="dlrBalance != null">dlr_balance,</if> ... #{dlrBalance}
        String snakeCaseColumn = camelToSnakeCase(cleanParamName);
        
        // 查找 <if test="paramName"> ... columnName, ... </if> ... #{paramName}
        // 或者直接搜索 columnName, 后面跟着 #{paramName}（可能不在同一行）
        // 注意：需要忽略反引号、空白、XML 标签
        String cleanedSql = sqlContent.replaceAll("`", "").replaceAll("<[^>]+>", " ");
        Pattern insertPattern = Pattern.compile(
            "\\b" + Pattern.quote(snakeCaseColumn.toUpperCase()) + "\\s*,",
            Pattern.CASE_INSENSITIVE
        );
        Matcher insertMatcher = insertPattern.matcher(cleanedSql);
        
        if (insertMatcher.find()) {
            System.out.println("  → Trying INSERT/camelCase match: #{" + cleanParamName + "} → " + snakeCaseColumn.toUpperCase());
            String tableName = extractFirstTableName(sqlContent);
            if (tableName != null) {
                System.out.println("    Table: " + tableName);
                String jdbcType = getColumnType(tableName, snakeCaseColumn);
                if (jdbcType != null) {
                    System.out.println("    ✓ Type: " + jdbcType + " from database");
                    return jdbcType;
                } else {
                    System.out.println("    ✗ Database query returned null (check connection or column name)");
                }
            } else {
                System.out.println("    ✗ Failed to extract table name");
            }
        }
        
        // 1. 【优先】查找 table.column=#{paramName}（更精确）
        // 注意：#{param} 后面可以是 , } 或空白/换行
        Pattern tableParamPattern = Pattern.compile(
            "([a-zA-Z0-9_]+)\\.([a-zA-Z0-9_]+)\\s*=\\s*#\\{\\s*" + Pattern.quote(cleanParamName) + "\\s*\\}",
            Pattern.CASE_INSENSITIVE
        );
        Matcher tableParamMatcher = tableParamPattern.matcher(sqlContent);
        
        if (tableParamMatcher.find()) {
            String tableOrAlias = tableParamMatcher.group(1);
            String foundColumn = tableParamMatcher.group(2);
            System.out.println("  → Found mapping (table.column=#{param}): #{" + cleanParamName + "} → " + tableOrAlias + "." + foundColumn);
            
            // 尝试将别名解析为真实表名
            String realTableName = resolveTableAlias(sqlContent, tableOrAlias);
            System.out.println("    Alias '" + tableOrAlias + "' resolved to table: " + realTableName);
            
            String jdbcType = getColumnType(realTableName, foundColumn);
            if (jdbcType != null) {
                System.out.println("    ✓ Type: " + jdbcType + " from database");
                return jdbcType;
            } else {
                System.out.println("    ✗ Database query returned null");
            }
        }
        
        // 2. 【次优】查找 column=#{paramName}（不带表前缀）
        // 注意：#{param} 后面可以是 , } 或空白/换行
        Pattern paramPattern = Pattern.compile(
            "([a-zA-Z0-9_]+)\\s*=\\s*#\\{\\s*" + Pattern.quote(cleanParamName) + "\\s*\\}",
            Pattern.CASE_INSENSITIVE
        );
        Matcher paramMatcher = paramPattern.matcher(sqlContent);
        
        if (paramMatcher.find()) {
            String foundColumn = paramMatcher.group(1);
            System.out.println("  → Found mapping (column=#{param}): #{" + cleanParamName + "} → " + foundColumn);
            
            // 尝试从 FROM/UPDATE 中提取表名
            String tableName = extractFirstTableName(sqlContent);
            if (tableName != null) {
                System.out.println("    Table: " + tableName);
                String jdbcType = getColumnType(tableName, foundColumn);
                if (jdbcType != null) {
                    System.out.println("    ✓ Type: " + jdbcType + " from database");
                    return jdbcType;
                } else {
                    System.out.println("    ✗ Database query returned null");
                }
            } else {
                System.out.println("    ✗ Failed to extract table name");
            }
        }
        
        // 3. 回退：尝试用参数名转 SNAKE_CASE 查找（已在方法开头定义）
        // 在 SQL 中搜索 column = 或 table.column =
        Pattern pattern = Pattern.compile(
            "\\b([a-zA-Z0-9_]+\\.)?(" + Pattern.quote(snakeCaseColumn) + ")\\s*[=<>]",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher matcher = pattern.matcher(sqlContent);
        
        if (matcher.find()) {
            String tablePrefix = matcher.group(1);
            String foundColumn = matcher.group(2);
            
            if (tablePrefix != null) {
                String tableOrAlias = tablePrefix.replace(".", "");
                String realTableName = resolveTableAlias(sqlContent, tableOrAlias);
                String jdbcType = getColumnType(realTableName, foundColumn);
                if (jdbcType != null) {
                    return jdbcType;
                }
            } else {
                String firstTable = extractFirstTableName(sqlContent);
                if (firstTable != null) {
                    String jdbcType = getColumnType(firstTable, foundColumn);
                    return jdbcType;
                }
            }
        }
        
        return null;
    }
    
    /**
     * 按位置顺序匹配：INSERT INTO table (col1, col2, ...) VALUES (val1, val2, ...)
     * 找到参数对应的列名
     * 
     * @param paramName 参数名（如 partPriceOld）
     * @param sqlContent SQL 语句内容
     * @return 对应的列名，如果找不到返回 null
     */
    private static String extractColumnByPosition(String paramName, String sqlContent) {
        // 只处理 INSERT 语句
        if (!sqlContent.toUpperCase().contains("INSERT INTO")) {
            return null;
        }
        
        try {
            // 提取列名列表：INSERT INTO table (col1, col2, col3)
            Pattern columnPattern = Pattern.compile(
                "INSERT\\s+INTO\\s+\\w+\\s*\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );
            Matcher columnMatcher = columnPattern.matcher(sqlContent);
            
            if (!columnMatcher.find()) {
                return null;
            }
            
            String columnsStr = columnMatcher.group(1);
            // 移除 XML 标签和空白，提取列名
            columnsStr = columnsStr.replaceAll("<[^>]+>", " ");  // 移除 XML 标签
            String[] columns = columnsStr.split("[,\\s]+");
            
            // 清理列名
            List<String> cleanColumns = new ArrayList<>();
            for (String col : columns) {
                col = col.trim();
                if (!col.isEmpty() && !col.equalsIgnoreCase("IF") && !col.equalsIgnoreCase("TEST")) {
                    cleanColumns.add(col);
                }
            }
            
            // 提取参数列表：VALUES (val1, val2, val3)
            Pattern valuesPattern = Pattern.compile(
                "VALUES\\s*\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );
            Matcher valuesMatcher = valuesPattern.matcher(sqlContent);
            
            if (!valuesMatcher.find()) {
                return null;
            }
            
            String valuesStr = valuesMatcher.group(1);
            
            // 提取所有参数（包括 #{param}, UUID(), NOW() 等）
            List<String> params = new ArrayList<>();
            Pattern paramPattern = Pattern.compile(
                "#\\{([^}]+)\\}|\\w+\\(\\)|'[^']*'",
                Pattern.CASE_INSENSITIVE
            );
            Matcher paramMatcher = paramPattern.matcher(valuesStr);
            
            while (paramMatcher.find()) {
                String match = paramMatcher.group();
                if (match.startsWith("#{")) {
                    // 提取参数名
                    String param = paramMatcher.group(1).split(",")[0].trim();
                    params.add(param);
                } else {
                    // UUID(), NOW(), '1' 等占位符
                    params.add(null);
                }
            }
            
            // 按位置匹配
            for (int i = 0; i < params.size() && i < cleanColumns.size(); i++) {
                String param = params.get(i);
                if (param != null) {
                    String cleanParam = param;
                    if (cleanParam.contains(".")) {
                        String[] parts = cleanParam.split("\\.");
                        cleanParam = parts[parts.length - 1];
                    }
                    if (!cleanParam.equals(paramName)) {
                        continue;
                    }
                    String column = cleanColumns.get(i);
                    System.out.println("  → Position match: param[" + i + "] #{" + paramName + "} → column[" + i + "] " + column);
                    return column;
                }
            }
            
        } catch (Exception e) {
            // 解析失败，返回 null
            System.err.println("  ⚠ Failed to parse INSERT statement for position matching: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * 将 camelCase 转换为 SNAKE_CASE
     * 例如：originalPartAmount -> original_part_amount
     */
    private static String camelToSnakeCase(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return camelCase;
        }
        
        StringBuilder result = new StringBuilder();
        result.append(Character.toLowerCase(camelCase.charAt(0)));
        
        for (int i = 1; i < camelCase.length(); i++) {
            char ch = camelCase.charAt(i);
            if (Character.isUpperCase(ch)) {
                result.append('_');
                result.append(Character.toLowerCase(ch));
            } else {
                result.append(ch);
            }
        }
        
        return result.toString();
    }
    
    /**
     * 解析表别名为真实表名
     * 
     * @param sql SQL 语句
     * @param alias 表别名
     * @return 真实表名，如果无法解析返回别名本身
     */
    private static String resolveTableAlias(String sql, String alias) {
        // FROM tableName alias 或 FROM tableName AS alias
        Pattern pattern = Pattern.compile(
            "\\bFROM\\s+([a-zA-Z0-9_]+)(?:\\s+(?:AS\\s+)?" + Pattern.quote(alias) + "\\b)",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher matcher = pattern.matcher(sql);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // JOIN tableName alias 或 JOIN tableName AS alias
        pattern = Pattern.compile(
            "\\bJOIN\\s+([a-zA-Z0-9_]+)(?:\\s+(?:AS\\s+)?" + Pattern.quote(alias) + "\\b)",
            Pattern.CASE_INSENSITIVE
        );
        
        matcher = pattern.matcher(sql);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // 如果无法解析，返回别名本身（可能就是表名）
        return alias;
    }
    
    /**
     * 从 SQL 中提取第一个表名
     * 
     * @param sql SQL 语句
     * @return 表名，如果未找到返回 null
     */
    private static String extractFirstTableName(String sql) {
        // 尝试 UPDATE 语句
        Pattern updatePattern = Pattern.compile(
            "\\bUPDATE\\s+([a-zA-Z0-9_]+)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher updateMatcher = updatePattern.matcher(sql);
        if (updateMatcher.find()) {
            return updateMatcher.group(1);
        }
        
        // 尝试 INSERT INTO 语句
        Pattern insertPattern = Pattern.compile(
            "\\bINSERT\\s+INTO\\s+([a-zA-Z0-9_]+)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher insertMatcher = insertPattern.matcher(sql);
        if (insertMatcher.find()) {
            return insertMatcher.group(1);
        }
        
        // 尝试 FROM 子句
        Pattern fromPattern = Pattern.compile(
            "\\bFROM\\s+([a-zA-Z0-9_]+)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher fromMatcher = fromPattern.matcher(sql);
        if (fromMatcher.find()) {
            return fromMatcher.group(1);
        }
        
        return null;
    }
    
    /**
     * 根据 JDBC 类型生成默认值
     * 
     * @param paramName 参数名（用于特殊判断）
     * @param jdbcType JDBC类型名称（如 INT, VARCHAR, DECIMAL 等）
     * @return 默认值
     */
    private static Object generateValueByJdbcType(String paramName, String jdbcType) {
        String lowerParam = paramName.toLowerCase();
        String dataType = extractDataType(jdbcType);
        String columnType = extractColumnTypeDefinition(jdbcType);
        
        // 数字类型
        if (dataType.equals("INT") || dataType.equals("INTEGER") ||
            dataType.equals("TINYINT") || dataType.equals("SMALLINT") ||
            dataType.equals("MEDIUMINT") || dataType.equals("BIGINT")) {
            
            // ID 类型：使用 UUID 的哈希值生成唯一整数
            if (lowerParam.contains("id")) {
                if (lowerParam.endsWith("id") || lowerParam.equals("id")) {
                    // 使用 UUID 的哈希值，取正数部分（避免负数）
                    return Math.abs(java.util.UUID.randomUUID().hashCode());
                }
            }
            
            // 根据参数名特殊处理
            if (lowerParam.contains("year") && !lowerParam.contains("date")) {
                return 2024;
            }
            if (lowerParam.contains("month") && !lowerParam.contains("date")) {
                return 1;
            }
            if (lowerParam.contains("quarter")) {
                return 1;
            }
            if (lowerParam.contains("type") || lowerParam.contains("status")) {
                return 1;
            }
            
            // 默认返回 1
            return 1;
        }
        
        // 浮点数类型
        if (dataType.equals("DECIMAL") || dataType.equals("NUMERIC") ||
            dataType.equals("FLOAT") || dataType.equals("DOUBLE")) {
            
            // 系数字段（coef/coefficient）- 返回 1.0
            if (lowerParam.contains("coef") || lowerParam.contains("coefficient")) {
                return 1.0;
            }
            
            return 100.00;
        }
        
        // 日期时间类型
        if (dataType.equals("DATE") || dataType.equals("DATETIME") ||
            dataType.equals("TIMESTAMP")) {
            if (dataType.equals("DATETIME") || dataType.equals("TIMESTAMP")) {
                if (lowerParam.contains("end")) {
                    return "2024-12-31 23:59:59";
                }
                return "2024-01-01 00:00:00";
            }
            if (lowerParam.contains("start") || lowerParam.contains("begin")) {
                return "2024-01-01";
            } else if (lowerParam.contains("end")) {
                return "2024-12-31";
            }
            return "2024-01-01";
        }

        if (dataType.equals("JSON")) {
            return fitJsonLength(columnType);
        }
        
        // 字符串类型（VARCHAR, CHAR, TEXT 等）
        // 数据库明确是字符串类型，必须返回字符串（不能返回数字）
        String lowerParamForStr = paramName.toLowerCase();
        
        // 【重要】先排除金额/价格字段（即使是 VARCHAR，也应该返回数字字符串）
        // 例如：inStorePriceNotTax（不含税价格）虽然可能是 VARCHAR，但应该返回数字字符串如 "100.0"
        if (lowerParamForStr.contains("price") || lowerParamForStr.contains("amount") || 
            lowerParamForStr.contains("cost") || lowerParamForStr.contains("fee") || 
            lowerParamForStr.contains("money") || lowerParamForStr.contains("balance") ||
            lowerParamForStr.contains("total") || lowerParamForStr.contains("sum")) {
            return fitStringLength("1", columnType);
        }
        
        // 优先识别 code/no（必须是字符串）
        if (lowerParamForStr.contains("code") || lowerParamForStr.contains("no")) {
            return fitStringLength("1", columnType);
        }
        
        // ID 类型（字符串格式）
        if (lowerParamForStr.contains("id")) {
            if (lowerParamForStr.endsWith("id") || lowerParamForStr.equals("id")) {
                return fitStringLength("1", columnType);
            }
            return fitStringLength("1", columnType);
        }
        
        // VIN 码
        if (lowerParamForStr.contains("vin")) {
            return fitStringLength("1", columnType);
        }
        
        // 日期相关（字符串格式）
        if (lowerParamForStr.contains("datetime") || lowerParamForStr.contains("timestamp")) {
            if (lowerParamForStr.contains("end")) {
                return fitStringLength("2024-12-31 23:59:59", columnType);
            }
            return fitStringLength("2024-01-01 00:00:00", columnType);
        }
        if (lowerParamForStr.contains("date")) {
            if (lowerParamForStr.contains("start") || lowerParamForStr.contains("begin")) {
                return fitStringLength("2024-01-01", columnType);
            } else if (lowerParamForStr.contains("end")) {
                return fitStringLength("2024-12-31", columnType);
            }
            return fitStringLength("2024-01-01", columnType);
        }
        if (lowerParamForStr.contains("time")) {
            if (lowerParamForStr.contains("end")) {
                return fitStringLength("2024-12-31 23:59:59", columnType);
            }
            return fitStringLength("2024-01-01 00:00:00", columnType);
        }
        
        // 名称类型
        if (lowerParamForStr.contains("name") || lowerParamForStr.contains("user")) {
            return fitStringLength("1", columnType);
        }
        
        // 状态码
        if (lowerParamForStr.contains("status")) {
            return fitStringLength("1", columnType);
        }
        
        // 类型码
        if (lowerParamForStr.contains("type")) {
            return fitStringLength("1", columnType);
        }
        
        // 系数字段（coef/coefficient）- 返回数字字符串
        if (lowerParamForStr.contains("coef") || lowerParamForStr.contains("coefficient")) {
            return fitStringLength("1", columnType);
        }
        
        // 启用/禁用标志（is_enable, is_active, isCashSettle 等）
        if (lowerParamForStr.contains("enable") || lowerParamForStr.contains("active") || 
            lowerParamForStr.contains("flag") || lowerParamForStr.startsWith("is")) {
            return fitStringLength("1", columnType);
        }
        
        // 备注
        if (lowerParamForStr.contains("remark") || lowerParamForStr.contains("desc")) {
            return fitStringLength("1", columnType);
        }
        
        // 默认返回测试字符串
        return fitStringLength("1", columnType);
    }

    private static String extractDataType(String jdbcType) {
        if (jdbcType == null || jdbcType.isEmpty()) {
            return "";
        }
        int splitIndex = jdbcType.indexOf('|');
        return (splitIndex >= 0 ? jdbcType.substring(0, splitIndex) : jdbcType).toUpperCase();
    }

    private static String extractColumnTypeDefinition(String jdbcType) {
        if (jdbcType == null || jdbcType.isEmpty()) {
            return "";
        }
        int splitIndex = jdbcType.indexOf('|');
        if (splitIndex < 0 || splitIndex == jdbcType.length() - 1) {
            return jdbcType.toUpperCase();
        }
        return jdbcType.substring(splitIndex + 1).toUpperCase();
    }

    private static String fitStringLength(String value, String columnType) {
        if (value == null) {
            return null;
        }
        int maxLength = extractStringMaxLength(columnType);
        if (maxLength <= 0 || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static String fitJsonLength(String columnType) {
        String json = "{\"a\":1}";
        int maxLength = extractStringMaxLength(columnType);
        if (maxLength > 0 && maxLength < json.length()) {
            return "{}";
        }
        return json;
    }

    private static int extractStringMaxLength(String columnType) {
        if (columnType == null || columnType.isEmpty()) {
            return -1;
        }
        Matcher matcher = Pattern.compile("(?:CHAR|VARCHAR|TEXT)\\s*\\((\\d+)\\)", Pattern.CASE_INSENSITIVE).matcher(columnType);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return -1;
    }
    
    /**
     * 从 SQL 中提取表名和字段名的映射
     * 
     * @param sql SQL 语句
     * @return Map<columnAlias, tableName.columnName>
     */
    private static Map<String, String> extractTableColumnMapping(String sql) {
        Map<String, String> mapping = new HashMap<>();
        
        // 简单实现：提取 FROM/JOIN 后的表名
        Pattern tablePattern = Pattern.compile(
            "\\b(?:FROM|JOIN)\\s+([a-zA-Z0-9_]+)(?:\\s+(?:AS\\s+)?([a-zA-Z0-9_]+))?",
            Pattern.CASE_INSENSITIVE
        );
        
        Map<String, String> tableAliases = new HashMap<>();
        Matcher tableMatcher = tablePattern.matcher(sql);
        
        while (tableMatcher.find()) {
            String tableName = tableMatcher.group(1);
            String alias = tableMatcher.group(2);
            
            if (alias != null) {
                tableAliases.put(alias.toLowerCase(), tableName);
            }
            tableAliases.put(tableName.toLowerCase(), tableName);
        }
        
        // 提取字段：alias.column 或 column
        Pattern columnPattern = Pattern.compile(
            "\\b(?:([a-zA-Z0-9_]+)\\.)?([a-zA-Z0-9_]+)\\s+(?:AS\\s+)?([a-zA-Z0-9_]+)",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher columnMatcher = columnPattern.matcher(sql);
        
        while (columnMatcher.find()) {
            String tableAlias = columnMatcher.group(1);
            String columnName = columnMatcher.group(2);
            String columnAlias = columnMatcher.group(3);
            
            if (tableAlias != null) {
                String realTableName = tableAliases.get(tableAlias.toLowerCase());
                if (realTableName != null) {
                    mapping.put(columnAlias.toLowerCase(), realTableName + "." + columnName);
                }
            }
        }
        
        return mapping;
    }
    
    /**
     * 查找 Mapper Java 文件
     * 支持搜索不同包名结构的文件
     * 
     * @param mapperClassName Mapper 类名（不含 .java）
     * @param subFolder "mysql" 或 "dm"
     * @return Mapper 文件路径，如果找不到返回 null
     */
    private static Path findMapperJavaFile(String mapperClassName, String subFolder) {
        if (mapperClassName == null || mapperClassName.isEmpty()) {
            return null;
        }
        
        // 首先尝试标准路径：src/main/java/ly/dms/dm/mapper/{subFolder}/
        Path standardPath = Paths.get("src", "main", "java", "ly", "dms", "dm", "mapper", subFolder, mapperClassName + ".java");
        if (Files.exists(standardPath)) {
            return standardPath;
        }
        
        // 如果标准路径不存在，搜索整个 src/main/java 目录
        Path javaRoot = Paths.get("src", "main", "java");
        if (!Files.exists(javaRoot) || !Files.isDirectory(javaRoot)) {
            return null;
        }
        
        try {
            final Path[] found = {null};
            final String targetFileName = mapperClassName + ".java";
            
            Files.walkFileTree(javaRoot, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    try {
                        if (file.getFileName() != null && 
                            file.getFileName().toString().equals(targetFileName)) {
                            // 检查路径中是否包含 subFolder（mysql 或 dm）
                            String pathStr = file.toString().replace("\\", "/");
                            
                            // 优先匹配精确路径：/mapper/{subFolder}/
                            if (pathStr.contains("/mapper/" + subFolder + "/")) {
                                found[0] = file;
                                return FileVisitResult.TERMINATE;
                            }
                            
                            // 如果 subFolder 是 mysql，仅匹配 /mysql/ 路径
                            if (subFolder.equals("mysql") &&
                                pathStr.contains("/mysql/")) {
                                found[0] = file;
                                return FileVisitResult.TERMINATE;
                            }
                            
                            // 如果 subFolder 是 dm，且路径中包含 /dm/
                            if (subFolder.equals("dm") && 
                                pathStr.contains("/dm/")) {
                                found[0] = file;
                                return FileVisitResult.TERMINATE;
                            }
                        }
                    } catch (Exception e) {
                        // 忽略单个文件的错误，继续搜索
                    }
                    return FileVisitResult.CONTINUE;
                }
                
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                    // 忽略无法访问的文件，继续搜索
                    return FileVisitResult.CONTINUE;
                }
            });
            
            return found[0];
        } catch (IOException e) {
            System.err.println("搜索 Mapper 文件时出错 (" + mapperClassName + "): " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 在源项目中查找 XML 文件
     * 
     * @param xmlFileName XML 文件名（如 CheckWarehousingMapper.xml）
     * @return 源文件路径，如果找不到返回 null
     */
    private static Path findSourceXmlFile(String xmlFileName) {
        Path sourceProjectRoot = Paths.get(SOURCE_PROJECT_PATH);
        if (!Files.exists(sourceProjectRoot)) {
            System.err.println("警告：源项目路径不存在: " + SOURCE_PROJECT_PATH);
            return null;
        }
        
        try {
            final Path[] found = {null};
            final String targetFileName = xmlFileName;
            
            // 搜索整个源项目目录
            Files.walkFileTree(sourceProjectRoot, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    try {
                        if (file.getFileName() != null && 
                            file.getFileName().toString().equals(targetFileName)) {
                            // 检查是否是 mapper XML 文件（通常在 resources/mapper 目录下）
                            String pathStr = file.toString().replace("\\", "/");
                            if (pathStr.contains("/mapper/") || pathStr.contains("/resources/")) {
                                found[0] = file;
                                return FileVisitResult.TERMINATE;
                            }
                        }
                    } catch (Exception e) {
                        // 忽略单个文件的错误，继续搜索
                    }
                    return FileVisitResult.CONTINUE;
                }
                
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                    // 忽略无法访问的文件，继续搜索
                    return FileVisitResult.CONTINUE;
                }
            });
            
            return found[0];
        } catch (IOException e) {
            System.err.println("搜索源项目文件时出错: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 在源项目中查找 Java Mapper 文件
     * 
     * @param mapperClassName Mapper 类名（如 ICheckWarehousingMapper）
     * @return 源文件路径，如果找不到返回 null
     */
    private static Path findSourceJavaFile(String mapperClassName) {
        Path sourceProjectRoot = Paths.get(SOURCE_PROJECT_PATH);
        if (!Files.exists(sourceProjectRoot)) {
            System.err.println("警告：源项目路径不存在: " + SOURCE_PROJECT_PATH);
            return null;
        }
        
        try {
            final Path[] found = {null};
            final String targetFileName = mapperClassName + ".java";
            
            // 搜索整个源项目目录
            Files.walkFileTree(sourceProjectRoot, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    try {
                        if (file.getFileName() != null && 
                            file.getFileName().toString().equals(targetFileName)) {
                            // 检查是否是 mapper 文件（通常在 mapper 包下）
                            String pathStr = file.toString().replace("\\", "/");
                            if (pathStr.contains("/mapper/") || pathStr.contains("Mapper.java")) {
                                found[0] = file;
                                return FileVisitResult.TERMINATE;
                            }
                        }
                    } catch (Exception e) {
                        // 忽略单个文件的错误，继续搜索
                    }
                    return FileVisitResult.CONTINUE;
                }
                
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                    // 忽略无法访问的文件，继续搜索
                    return FileVisitResult.CONTINUE;
                }
            });
            
            return found[0];
        } catch (IOException e) {
            System.err.println("搜索源项目 Java 文件时出错: " + e.getMessage());
            return null;
        }
    }

    /**
     * 在本地项目中查找 Java 文件（不限定包路径）
     */
    private static Path findLocalJavaFileAny(String mapperClassName) {
        Path javaRoot = Paths.get("src", "main", "java");
        if (!Files.exists(javaRoot)) {
            return null;
        }
        try {
            Path found = findLocalJavaFile(javaRoot, mapperClassName + ".java");
            if (found != null) {
                return found;
            }
            return findLocalJavaFile(javaRoot, toMysqlClassName(mapperClassName) + ".java");
        } catch (IOException e) {
            return null;
        }
    }

    private static Path findLocalJavaFile(Path javaRoot, String targetFileName) throws IOException {
        final Path[] found = {null};
        Files.walkFileTree(javaRoot, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (file.getFileName() != null && file.getFileName().toString().equals(targetFileName)) {
                    found[0] = file;
                    return FileVisitResult.TERMINATE;
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return found[0];
    }

    /**
     * 拷贝 Mapper 中引用的实体类（从源项目到当前项目）
     */
    private static void copyEntityDependencies(String mapperContent) {
        if (mapperContent == null || mapperContent.isEmpty()) {
            return;
        }
        List<String> imports = extractImports(mapperContent);
        for (String imp : imports) {
            if (!isProjectImport(imp)) {
                continue;
            }
            Path source = findSourceJavaByFqn(imp);
            if (source == null || !Files.exists(source)) {
                continue;
            }
            Path targetDir = packageToDir(imp.substring(0, imp.lastIndexOf('.')));
            try {
                Files.createDirectories(targetDir);
                Path target = targetDir.resolve(imp.substring(imp.lastIndexOf('.') + 1) + ".java");
                String srcContent = Files.readString(source, StandardCharsets.UTF_8);
                String sanitized = sanitizeEntityContent(srcContent);
                Files.writeString(target, sanitized, StandardCharsets.UTF_8);
                System.out.println("✓ 已拷贝实体: " + imp);
            } catch (IOException ignored) {
            }
        }
    }

    private static List<String> extractImports(String content) {
        List<String> result = new ArrayList<>();
        Matcher matcher = Pattern.compile("import\\s+([^;]+);").matcher(content);
        while (matcher.find()) {
            String imp = matcher.group(1).trim();
            if (!imp.isEmpty()) {
                result.add(imp);
            }
        }
        return result;
    }

    private static boolean isProjectImport(String imp) {
        if (imp.startsWith("java.") || imp.startsWith("javax.") || imp.startsWith("org.")
            || imp.startsWith("com.baomidou.") || imp.startsWith("org.springframework.")) {
            return false;
        }
        // 仅拷贝项目内包（保留原包路径）
        return imp.startsWith("com.ly.");
    }

    private static Path findSourceJavaByFqn(String fqn) {
        if (fqn == null || fqn.isEmpty()) {
            return null;
        }
        String rel = fqn.replace(".", "/") + ".java";
        Path direct = Paths.get(SOURCE_PROJECT_PATH, "src", "main", "java", rel);
        if (Files.exists(direct)) {
            return direct;
        }

        // 兼容多模块：在源项目下递归查找同名文件并校验包名
        String className = fqn.substring(fqn.lastIndexOf('.') + 1);
        String packageName = fqn.substring(0, fqn.lastIndexOf('.'));
        Path sourceRoot = Paths.get(SOURCE_PROJECT_PATH);
        if (!Files.exists(sourceRoot)) {
            return null;
        }
        try {
            final Path[] found = {null};
            final String targetFileName = className + ".java";
            Files.walkFileTree(sourceRoot, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (file.getFileName() != null && file.getFileName().toString().equals(targetFileName)) {
                        String pkg = extractPackageName(file);
                        if (packageName.equals(pkg)) {
                            found[0] = file;
                            return FileVisitResult.TERMINATE;
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            return found[0];
        } catch (IOException ignored) {
            return null;
        }
    }
    
    /**
     * 根据源文件路径确定目标路径
     * 保持源项目的包结构
     * 
     * @param sourceFile 源文件路径
     * @param mapperClassName Mapper 类名
     * @return 目标文件路径
     */
    private static Path determineTargetPath(Path sourceFile, String mapperClassName) throws IOException {
        String sourcePathStr = sourceFile.toString().replace("\\", "/");
        
        // 提取包路径部分（从 src/main/java 之后的部分）
        int javaIndex = sourcePathStr.indexOf("/src/main/java/");
        if (javaIndex >= 0) {
            String packagePath = sourcePathStr.substring(javaIndex + "/src/main/java/".length());
            // 移除文件名，只保留包路径
            int lastSlash = packagePath.lastIndexOf("/");
            if (lastSlash >= 0) {
                packagePath = packagePath.substring(0, lastSlash);
            }
            
            // 构建目标路径：保持源项目包路径不变
            String[] packageParts = packagePath.split("/");
            StringBuilder targetPackage = new StringBuilder();
            boolean mapperFound = false;
            
            for (int i = 0; i < packageParts.length; i++) {
                if (i > 0) targetPackage.append("/");
                targetPackage.append(packageParts[i]);
                
                if (packageParts[i].equals("mapper")) {
                    mapperFound = true;
                }
            }
            
            // 如果没有找到 mapper 包，默认放在 ly/dms/dm/mapper
            if (!mapperFound) {
                targetPackage = new StringBuilder("ly/dms/dm/mapper");
            }
            
            // 构建路径：先创建基础路径，然后逐个添加包路径部分
            Path targetPath = Paths.get("src", "main", "java");
            String[] targetPackageParts = targetPackage.toString().split("/");
            for (String part : targetPackageParts) {
                if (!part.isEmpty()) {
                    targetPath = targetPath.resolve(part);
                }
            }
            return targetPath.resolve(mapperClassName + ".java");
        }
        
        // 如果无法解析包路径，使用默认路径
        return Paths.get("src", "main", "java", "ly", "dms", "dm", "mapper", mapperClassName + ".java");
    }

    /**
     * 将包名转换为目录路径（src/main/java/{package})
     */
    private static Path packageToDir(String packageName) {
        Path base = Paths.get("src", "main", "java");
        if (packageName == null || packageName.isEmpty()) {
            return base;
        }
        String[] parts = packageName.split("\\.");
        for (String part : parts) {
            if (!part.isEmpty()) {
                base = base.resolve(part);
            }
        }
        return base;
    }

    /**
     * 从内容中提取包名
     */
    private static String extractPackageNameFromContent(String content) {
        if (content == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("package\\s+([^;]+)\\s*;").matcher(content);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * MySQL 包名：追加 .mysql
     */
    private static String toMysqlPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return packageName;
        }
        if (packageName.endsWith(".mysql")) {
            return packageName;
        }
        return packageName + ".mysql";
    }

    /**
     * MySQL 类名：追加 Mysql 后缀
     */
    private static String toMysqlClassName(String className) {
        if (className == null || className.isEmpty()) {
            return className;
        }
        return className.endsWith("Mysql") ? className : className + "Mysql";
    }

    /**
     * DM 包名：保持与源包一致，移除 .mysql
     */
    private static String toDmPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return packageName;
        }
        if (packageName.endsWith(".mysql")) {
            return packageName.substring(0, packageName.length() - 6);
        }
        return packageName;
    }

    /**
     * DM namespace：强制使用源 MySQL namespace
     */
    private static String updateDmNamespaceWithOriginal(String content, String originalNamespace) {
        if (originalNamespace == null || originalNamespace.isEmpty()) {
            return content;
        }
        String currentNamespace = extractNamespace(content);
        if (currentNamespace == null) {
            return content;
        }
        String normalizedOriginal = normalizeDmNamespace(originalNamespace);
        if (normalizedOriginal.equals(currentNamespace)) {
            return content;
        }
        return content.replaceFirst("namespace\\s*=\\s*\"" + Pattern.quote(currentNamespace) + "\"",
                                    "namespace=\"" + normalizedOriginal + "\"");
    }

    /**
     * 更新 MySQL XML 的 namespace：包名追加 .mysql
     */
    private static String updateMysqlNamespace(String content) {
        String namespace = extractNamespace(content);
        if (namespace == null) {
            return content;
        }
        int lastDot = namespace.lastIndexOf('.');
        if (lastDot < 0) {
            return content;
        }
        String packageName = namespace.substring(0, lastDot);
        String className = namespace.substring(lastDot + 1);
        String mysqlPackage = toMysqlPackage(packageName);
        String mysqlClassName = toMysqlClassName(className);
        String newNamespace = mysqlPackage + "." + mysqlClassName;
        return content.replaceFirst("namespace\\s*=\\s*\"" + Pattern.quote(namespace) + "\"",
                                    "namespace=\"" + newNamespace + "\"");
    }

    /**
     * 规范化 DM namespace：去掉包名中的 .mysql，类名去掉 Mysql 后缀
     */
    private static String normalizeDmNamespace(String namespace) {
        if (namespace == null || namespace.isEmpty()) {
            return namespace;
        }
        int lastDot = namespace.lastIndexOf('.');
        if (lastDot < 0) {
            return namespace;
        }
        String packageName = namespace.substring(0, lastDot);
        String className = namespace.substring(lastDot + 1);
        if (packageName.endsWith(".mysql")) {
            packageName = packageName.substring(0, packageName.length() - 6);
        }
        if (className.endsWith("Mysql")) {
            className = className.substring(0, className.length() - 5);
        }
        return packageName + "." + className;
    }

    /**
     * 注释掉实体上的 Swagger / 参数校验注解
     */
    private static String sanitizeEntityContent(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        StringBuilder sb = new StringBuilder();
        String[] lines = content.split("\\R", -1);
        Pattern ann = Pattern.compile("^\\s*@(?:ApiModel|ApiModelProperty|ApiParam|Schema|Parameter|Operation|Tag|" +
            "NotBlank|NotNull|NotEmpty|Size|Pattern|Min|Max|Positive|PositiveOrZero|" +
            "Negative|NegativeOrZero|Email|Digits|Past|Future|FutureOrPresent|PastOrPresent)\\b");
        for (String line : lines) {
            if (ann.matcher(line).find()) {
                sb.append("// ").append(line).append("\n");
            } else {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }


    /**
     * 从 Java 文件中提取包名
     */
    private static String extractPackageName(Path javaFile) {
        if (javaFile == null || !Files.exists(javaFile)) {
            return null;
        }
        try {
            String content = new String(Files.readAllBytes(javaFile), StandardCharsets.UTF_8);
            Matcher matcher = Pattern.compile("package\\s+([^;]+)\\s*;").matcher(content);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    /**
     * 更新 DM XML 的 namespace（包名追加 .dm，类名不变）
     */
    private static String updateDmNamespace(String content) {
        String namespace = extractNamespace(content);
        if (namespace == null) {
            return content;
        }
        int lastDot = namespace.lastIndexOf('.');
        if (lastDot < 0) {
            return content;
        }
        String packageName = namespace.substring(0, lastDot);
        String className = namespace.substring(lastDot + 1);

        String dmPackage;
        if (packageName.contains(".mapper.mysql")) {
            dmPackage = packageName.replace(".mapper.mysql", ".mapper.dm");
        } else if (packageName.endsWith(".mapper") || packageName.contains(".mapper.")) {
            dmPackage = packageName + ".dm";
        } else {
            dmPackage = packageName + ".dm";
        }

        String newNamespace = dmPackage + "." + className;
        return content.replaceFirst("namespace\\s*=\\s*\"" + Pattern.quote(namespace) + "\"",
                                    "namespace=\"" + newNamespace + "\"");
    }

    /**
     * 提取 XML 的 namespace 值
     */
    private static String extractNamespace(String content) {
        Matcher matcher = Pattern.compile("namespace\\s*=\\s*\"([^\"]+)\"").matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 将 *.backup 文件名恢复为原名（若原文件不存在）否则删除 backup
     */
    private static void normalizeBackupFiles(Path rootDir, String baseExt) {
        if (rootDir == null || !Files.exists(rootDir)) {
            return;
        }
        try {
            Files.walkFileTree(rootDir, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    String fileName = file.getFileName().toString();
                    String backupSuffix = baseExt + ".backup";
                    if (fileName.endsWith(backupSuffix)) {
                        String originalName = fileName.substring(0, fileName.length() - ".backup".length());
                        Path target = file.getParent().resolve(originalName);
                        if (Files.exists(target)) {
                            Files.delete(file);
                        } else {
                            Files.move(file, target);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
        }
    }
}
