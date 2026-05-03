# MySQL -> 达梦迁移使用流程

## 1. 工具说明

本项目当前围绕 MySQL Mapper 迁移、批量转换、参数生成、结果对比、报告输出、源项目回写，主要使用以下工具：

### 1.1 ConvertMySQLToDM.java

路径：`src/main/java/ly/dms/dm/util/ConvertMySQLToDM.java`

负责单个 Mapper 的完整转换：

- XML 语法转换，MySQL -> 达梦
- 生成 DM Mapper 接口
- 生成 compare 参数 JSON
- 自动根据数据库字段类型生成参数默认值
- 自动根据字段长度裁剪字符串参数
- 更新 compare 所需配置

### 1.2 BatchConvertMapper.java

路径：`src/main/java/ly/dms/dm/util/BatchConvertMapper.java`

负责批量转换：

- 自动扫描 `src/main/resources/mapper/mysql`
- 自动转换全部 mysql XML 到 `src/main/resources/mapper/dm`
- 不再需要手工列出 XML 文件名

### 1.3 ComparisonUtil.java

路径：`src/main/java/ly/dms/dm/util/ComparisonUtil.java`

负责对比测试：

- 对比 MySQL 和达梦执行结果
- 支持查询方法和 DML 方法
- DML 自动回滚
- 输出详细 compare 报告
- 输出真实执行 SQL

### 1.4 MybatisMapperMigrationTool.java

路径：`src/test/java/ly/dms/dm/test/MybatisMapperMigrationTool.java`

负责项目间迁移与回写：

- 从源项目迁移 mapper 接口和 mybatis XML 到当前项目
- 生成 `.mysql` 包和 `Mysql` 后缀接口
- 复制 mapper 依赖的本地 `com.ly.*` 类
- 支持把当前项目转换后的 XML 再同步回源项目

### 1.5 XmlConversionSnippetReportTool.java

路径：`src/test/java/ly/dms/dm/test/XmlConversionSnippetReportTool.java`

负责 XML 片段对比报告：

- 扫描 `mapper/mysql` 和 `mapper/dm`
- 按 `select / insert / update / delete / sql` 的 `id` 对比
- 输出转换前片段 / 转换后片段
- 不输出整段完整 SQL，只截取变化上下文

---

## 2. 正确工作流程

当前推荐流程如下：

```text
步骤 1: 从源项目迁移 Mapper + XML
        ↓
步骤 2: 批量转换 mysql XML -> dm XML
        ↓
步骤 3: 自动生成 / 刷新 compare 参数 JSON
        ↓
步骤 4: 运行 compare 对比
        ↓
步骤 5: 输出汇总报告 / 片段报告
        ↓
步骤 6: 如需要，把 dm XML 回写源项目
```

### 2.1 不推荐的错误做法

```text
错误做法:
直接修改代码后就跑 compare

问题:
- 用到旧的 JSON 参数
- 旧的 dm XML 还没刷新
- 旧的 compare 报告会误导判断

正确做法:
先重新转换，再重新 compare
```

---

## 3. 详细执行步骤

### 步骤 1：从源项目迁移 Mapper 和 XML

工具：`MybatisMapperMigrationTool.java`

默认值：

- 源项目：`D:\qiwei\busi-csc-clue-service`
- 目标项目：`D:\qiwei\ly-dms-dm`

默认迁移模式：

```java
MybatisMapperMigrationTool.main(new String[]{"migrate"});
```

作用：

1. 扫描源项目 `src/main/resources/mapper` 下的 `*Mapper.xml`
2. 读取 XML `namespace`
3. 找到源 Mapper 接口
4. 在目标项目生成：
   - 原包名 + `.mysql`
   - 类名追加 `Mysql`
5. 将 XML 拷贝到：
   - `src/main/resources/mapper/mysql`
6. 将 XML `namespace` 改为新的 mysql Mapper
7. 递归复制 mapper 依赖的本地 `com.ly.*` 类

迁移后主要输出：

```text
src/main/java/.../mysql/*Mysql.java
src/main/resources/mapper/mysql/*.xml
```

### 步骤 2：批量转换 mysql XML -> dm XML

工具：`BatchConvertMapper.java`

当前批量入口：

```java
BatchConvertMapper.batchConvertMysqlDirectory();
```

当前行为：

- 自动扫描 `src/main/resources/mapper/mysql`
- 批量转换目录下全部 XML
- 不再需要手工指定文件名数组

输出目录：

- 输入：`src/main/resources/mapper/mysql`
- 输出：`src/main/resources/mapper/dm`

### 步骤 3：参数 JSON 自动生成

参数 JSON 在转换过程中一并生成，输出位置：

```text
src/test/resources/compare/{MapperName}/{MapperName}.json
```

当前参数生成已改为：

1. 先按 SQL 反查字段
2. 再按数据库字段类型生成
3. 再按字段长度做收缩
4. 未命中字段类型时，使用最小安全值

#### 当前最小安全值策略

| 类型 | 默认值 |
| --- | --- |
| 字符串 | `"1"` |
| 数字 | `1` |
| 日期 | `"2024-01-01"` |
| JSON | `{"a":1}` |

#### 当前已支持的识别能力

- 驼峰字段识别：`extendsJson -> EXTENDS_JSON`
- 下划线字段识别：`extends_json -> EXTENDS_JSON`
- INSERT 位次匹配：`INSERT INTO (...) VALUES (...)`
- 嵌套参数：`#{param.extendsJson}`
- foreach 集合参数：`jsonFieldMappingList`、`noFieldMappingList`

### 步骤 4：运行 compare 对比

核心工具：`ComparisonUtil.java`

compare 输出目录：

```text
src/test/resources/compare/{MapperName}/{MapperName}Compare.txt
```

报告内容包括：

- SUCCESS / ERROR
- 方法名
- 合并后的参数
- MySQL SQL
- DM SQL
- 执行错误原因

#### 当前 compare 汇总报告

汇总文件：`src/test/resources/compare/compare-report.md`

内容包括：

- 成功率
- 错误率
- 错误原因分类
- 具体出错 XML
- 具体出错方法

### 步骤 5：查看 XML 转换前后片段

工具：`XmlConversionSnippetReportTool.java`

默认输出：`src/test/resources/compare/xml-conversion-snippets.md`

作用：

- 对比 `mapper/mysql` 和 `mapper/dm`
- 按 `id` 输出转换片段
- 展示“转换前代码片段”和“转换后代码片段”
- 不输出整段完整 SQL

### 步骤 6：把改好的 XML 回写源项目

工具：`MybatisMapperMigrationTool.java`

当前已增加：`sync-back` 模式

默认回写方式：

```java
MybatisMapperMigrationTool.main(new String[]{"sync-back"});
```

默认行为：

- 当前项目：`D:\qiwei\ly-dms-dm\src\main\resources\mapper\dm`
- 回写到源项目：`D:\qiwei\busi-csc-clue-service\src\main\resources\mapper\dm`

也支持指定参数：

```java
MybatisMapperMigrationTool.main(
    new String[]{"sync-back", "D:\\qiwei\\ly-dms-dm", "D:\\qiwei\\busi-csc-clue-service", "dm"}
);
```

---

## 4. 当前转换重点优化

### 4.1 参数生成优化

- 参数生成改为数据库优先
- 不再按参数名猜 `CODE001` / `测试名称`
- 未命中字段时才走最小安全值

### 4.2 长度控制优化

- 支持解析 `VARCHAR|VARCHAR(5)` 这类缓存定义
- 自动按字段长度裁剪字符串

### 4.3 JSON 识别优化

- `JSON` 列默认生成合法 JSON
- `extendsJson` / `extends_json` 都能识别

### 4.4 日期函数优化

- `DATE(#{...})` 取前 10 位后转日期
- `DATE_ADD(..., INTERVAL NVL(...) DAY)` 支持
- `DATE_ADD(..., INTERVAL NVL(...) HOUR)` 支持

### 4.5 递归日期序列优化

支持把这种 MySQL 写法：

```sql
with recursive tab1(TJ_DATE) as (
    select @num := '2024-01-01'
    union all
    select @num := DATE_ADD(@num, interval 1 day)
    from tab1
    where TJ_DATE < '2024-12-31'
)
```

转换成达梦标准递归 CTE：

```sql
with recursive tab1(TJ_DATE) as (
    select TO_DATE('2024-01-01', 'YYYY-MM-DD')
    union all
    select TJ_DATE + 1
    from tab1
    where TJ_DATE < TO_DATE('2024-12-31', 'YYYY-MM-DD')
)
```

### 4.6 保留字优化

当前会自动给达梦保留字加双引号，典型如：`MODEL`、`LEVEL`、`COMMENT`

支持场景：

- `a.MODEL`
- `SET MODEL =`
- `MODEL,`
- `SELECT MODEL FROM`
- `<sql id="Base_Column_List">MODEL</sql>`

---



## 6. 当前报告文件

- `src/test/resources/compare/compare-report.md`
- `src/test/resources/compare/tool-optimization-summary.md`
- `src/test/resources/compare/xml-conversion-snippets.md`

---

## 7. 最后说明

当前文档以以下工具实现为准：

- `ConvertMySQLToDM.java`
- `BatchConvertMapper.java`
- `ComparisonUtil.java`
- `MybatisMapperMigrationTool.java`
- `XmlConversionSnippetReportTool.java`
