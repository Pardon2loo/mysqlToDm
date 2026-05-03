package ly.dms.dm.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 生成 MySQL/DM XML 转换片段对比报告。
 * 仅截取发生变化的片段上下文，不输出完整 SQL。
 */
public class XmlConversionSnippetReportTool {

    private static final Path DEFAULT_MYSQL_DIR = Paths.get("D:\\qiwei\\ly-dms-dm\\src\\main\\resources\\mapper\\mysql");
    private static final Path DEFAULT_DM_DIR = Paths.get("D:\\qiwei\\ly-dms-dm\\src\\main\\resources\\mapper\\dm");
    private static final Path DEFAULT_OUTPUT = Paths.get("D:\\qiwei\\ly-dms-dm\\src\\test\\resources\\compare\\xml-conversion-snippets.md");

    private static final Pattern ELEMENT_PATTERN = Pattern.compile(
            "(?is)<(select|insert|update|delete|sql)\\b([^>]*)>(.*?)</\\1>");
    private static final Pattern ID_PATTERN = Pattern.compile("\\bid\\s*=\\s*\"([^\"]+)\"");

    public static void main(String[] args) throws IOException {
        Path mysqlDir = args.length > 0 ? Paths.get(args[0]) : DEFAULT_MYSQL_DIR;
        Path dmDir = args.length > 1 ? Paths.get(args[1]) : DEFAULT_DM_DIR;
        Path output = args.length > 2 ? Paths.get(args[2]) : DEFAULT_OUTPUT;

        Report report = buildReport(mysqlDir, dmDir);
        Files.createDirectories(output.getParent());
        Files.writeString(output, report.toMarkdown(mysqlDir, dmDir), StandardCharsets.UTF_8);

        System.out.println("片段对比报告已生成: " + output);
        System.out.println("扫描文件数: " + report.scannedFiles);
        System.out.println("有差异的 XML 数: " + report.changedFiles);
        System.out.println("差异片段数: " + report.changedStatements);
    }

    static Report buildReport(Path mysqlDir, Path dmDir) throws IOException {
        Report report = new Report();
        if (!Files.isDirectory(mysqlDir) || !Files.isDirectory(dmDir)) {
            throw new IOException("Mapper 目录不存在: mysql=" + mysqlDir + ", dm=" + dmDir);
        }

        List<Path> mysqlFiles = Files.list(mysqlDir)
                .filter(path -> path.getFileName().toString().endsWith(".xml"))
                .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                .toList();

        for (Path mysqlFile : mysqlFiles) {
            Path dmFile = dmDir.resolve(mysqlFile.getFileName().toString());
            if (!Files.exists(dmFile)) {
                continue;
            }

            report.scannedFiles++;
            FileDiff fileDiff = compareFile(mysqlFile, dmFile);
            if (!fileDiff.statementDiffs.isEmpty()) {
                report.changedFiles++;
                report.changedStatements += fileDiff.statementDiffs.size();
                report.fileDiffs.add(fileDiff);
            }
        }
        return report;
    }

    private static FileDiff compareFile(Path mysqlFile, Path dmFile) throws IOException {
        String mysqlContent = Files.readString(mysqlFile, StandardCharsets.UTF_8);
        String dmContent = Files.readString(dmFile, StandardCharsets.UTF_8);

        Map<String, XmlElement> mysqlElements = extractElements(mysqlContent);
        Map<String, XmlElement> dmElements = extractElements(dmContent);

        FileDiff fileDiff = new FileDiff(mysqlFile.getFileName().toString(), mysqlFile, dmFile);
        for (Map.Entry<String, XmlElement> entry : mysqlElements.entrySet()) {
            XmlElement mysqlElement = entry.getValue();
            XmlElement dmElement = dmElements.get(entry.getKey());
            if (dmElement == null) {
                continue;
            }

            String normalizedMysql = normalize(mysqlElement.rawContent);
            String normalizedDm = normalize(dmElement.rawContent);
            if (Objects.equals(normalizedMysql, normalizedDm)) {
                continue;
            }

            fileDiff.statementDiffs.add(buildStatementDiff(mysqlElement, dmElement));
        }
        return fileDiff;
    }

    private static StatementDiff buildStatementDiff(XmlElement mysqlElement, XmlElement dmElement) {
        List<String> mysqlLines = splitLines(mysqlElement.rawContent);
        List<String> dmLines = splitLines(dmElement.rawContent);

        int prefix = commonPrefix(mysqlLines, dmLines);
        int suffix = commonSuffix(mysqlLines, dmLines, prefix);

        int mysqlStart = Math.max(0, prefix - 1);
        int dmStart = Math.max(0, prefix - 1);
        int mysqlEnd = Math.min(mysqlLines.size(), Math.max(prefix + 1, mysqlLines.size() - suffix + 1));
        int dmEnd = Math.min(dmLines.size(), Math.max(prefix + 1, dmLines.size() - suffix + 1));

        return new StatementDiff(
                mysqlElement.id,
                mysqlElement.tagName,
                renderSnippet(mysqlLines, mysqlStart, mysqlEnd),
                renderSnippet(dmLines, dmStart, dmEnd)
        );
    }

    private static Map<String, XmlElement> extractElements(String content) {
        Map<String, XmlElement> elements = new LinkedHashMap<>();
        Matcher matcher = ELEMENT_PATTERN.matcher(content);
        while (matcher.find()) {
            String tagName = matcher.group(1).toLowerCase();
            String attrs = matcher.group(2);
            String raw = matcher.group();
            Matcher idMatcher = ID_PATTERN.matcher(attrs);
            if (!idMatcher.find()) {
                continue;
            }
            String id = idMatcher.group(1);
            elements.put(id, new XmlElement(id, tagName, raw));
        }
        return elements;
    }

    private static String normalize(String content) {
        return content.replace("\r\n", "\n").trim();
    }

    private static List<String> splitLines(String content) {
        return List.of(content.replace("\r\n", "\n").split("\n", -1));
    }

    private static int commonPrefix(List<String> left, List<String> right) {
        int max = Math.min(left.size(), right.size());
        int i = 0;
        while (i < max && left.get(i).trim().equals(right.get(i).trim())) {
            i++;
        }
        return i;
    }

    private static int commonSuffix(List<String> left, List<String> right, int prefix) {
        int leftIndex = left.size() - 1;
        int rightIndex = right.size() - 1;
        int count = 0;
        while (leftIndex >= prefix && rightIndex >= prefix
                && left.get(leftIndex).trim().equals(right.get(rightIndex).trim())) {
            count++;
            leftIndex--;
            rightIndex--;
        }
        return count;
    }

    private static String renderSnippet(List<String> lines, int start, int end) {
        int maxLines = 12;
        int actualStart = start;
        int actualEnd = end;
        if (actualEnd - actualStart > maxLines) {
            actualEnd = actualStart + maxLines;
        }

        StringBuilder sb = new StringBuilder();
        if (actualStart > 0) {
            sb.append("...\n");
        }
        for (int i = actualStart; i < actualEnd; i++) {
            sb.append(lines.get(i)).append("\n");
        }
        if (actualEnd < lines.size()) {
            sb.append("...");
        }
        return sb.toString().trim();
    }

    static class Report {
        int scannedFiles;
        int changedFiles;
        int changedStatements;
        List<FileDiff> fileDiffs = new ArrayList<>();

        String toMarkdown(Path mysqlDir, Path dmDir) {
            StringBuilder sb = new StringBuilder();
            sb.append("# XML 转换片段对比报告\n\n");
            sb.append("生成时间: ")
                    .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                    .append("\n\n");
            sb.append("MySQL 目录: `").append(mysqlDir).append("`\n\n");
            sb.append("DM 目录: `").append(dmDir).append("`\n\n");
            sb.append("## 汇总\n\n");
            sb.append("- 扫描 XML 文件数: ").append(scannedFiles).append("\n");
            sb.append("- 有差异的 XML 数: ").append(changedFiles).append("\n");
            sb.append("- 差异片段数: ").append(changedStatements).append("\n\n");

            for (FileDiff fileDiff : fileDiffs) {
                sb.append("## ").append(fileDiff.fileName).append("\n\n");
                sb.append("- MySQL: `").append(fileDiff.mysqlFile).append("`\n");
                sb.append("- DM: `").append(fileDiff.dmFile).append("`\n");
                sb.append("- 变化片段数: ").append(fileDiff.statementDiffs.size()).append("\n\n");

                for (StatementDiff diff : fileDiff.statementDiffs) {
                    sb.append("### ").append(diff.tagName).append(" `").append(diff.id).append("`\n\n");
                    sb.append("**MySQL 片段**\n\n");
                    sb.append("```xml\n").append(diff.mysqlSnippet).append("\n```\n\n");
                    sb.append("**DM 片段**\n\n");
                    sb.append("```xml\n").append(diff.dmSnippet).append("\n```\n\n");
                }
            }
            return sb.toString();
        }
    }

    static class FileDiff {
        final String fileName;
        final Path mysqlFile;
        final Path dmFile;
        final List<StatementDiff> statementDiffs = new ArrayList<>();

        FileDiff(String fileName, Path mysqlFile, Path dmFile) {
            this.fileName = fileName;
            this.mysqlFile = mysqlFile;
            this.dmFile = dmFile;
        }
    }

    static class StatementDiff {
        final String id;
        final String tagName;
        final String mysqlSnippet;
        final String dmSnippet;

        StatementDiff(String id, String tagName, String mysqlSnippet, String dmSnippet) {
            this.id = id;
            this.tagName = tagName;
            this.mysqlSnippet = mysqlSnippet;
            this.dmSnippet = dmSnippet;
        }
    }

    static class XmlElement {
        final String id;
        final String tagName;
        final String rawContent;

        XmlElement(String id, String tagName, String rawContent) {
            this.id = id;
            this.tagName = tagName;
            this.rawContent = rawContent;
        }
    }
}
