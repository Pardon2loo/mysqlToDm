# MySQL -> 达梦数据库转换工具详解

## 1. 工具概述

当前核心转换工具是：

- `src/main/java/ly/dms/dm/util/ConvertMySQLToDM.java`

它负责：

1. MySQL XML -> 达梦 XML 转换
2. 生成 compare 参数 JSON
3. 生成或补齐对应 Mapper 文件
4. 输出 compare 所需配置

配套工具：

- `BatchConvertMapper.java`
- `MybatisMapperMigrationTool.java`
- `XmlConversionSnippetReportTool.java`

---

## 2. 当前输出目录

### 2.1 MySQL XML

`src/main/resources/mapper/mysql`

### 2.2 DM XML

`src/main/resources/mapper/dm`

### 2.3 compare 参数

`src/test/resources/compare/{MapperName}/{MapperName}.json`

### 2.4 compare 报告

`src/test/resources/compare/{MapperName}/{MapperName}Compare.txt`

### 2.5 XML 片段对比报告

`src/test/resources/compare/xml-conversion-snippets.md`

---

## 3. SQL 转换能力

### 3.1 基础函数替换

- `IFNULL` -> `NVL`
- `IF` -> `CASE WHEN`
- `NOW()` -> `SYSDATE`
- `CURDATE()` -> `TRUNC(SYSDATE)`
- `UUID()` -> `SYS_GUID()`
- `FORMAT` -> `TRUNC`
- `DATE_FORMAT` -> `TO_CHAR`
- `datediff` -> 日期相减表达式

### 3.2 日期函数增强

#### `DATE(...)`

当前规则：

- `DATE(#{param})`
  -> `TO_DATE(SUBSTR(#{param}, 1, 10), 'YYYY-MM-DD')`

#### `DATE_ADD(...)`

当前已支持：

- `DATE_ADD(date, INTERVAL 1 DAY)`
- `DATE_ADD(date, INTERVAL 1 HOUR)`
- `DATE_ADD(date, INTERVAL NVL(col,0) DAY)`
- `DATE_ADD(date, INTERVAL NVL(col,0) HOUR)`

#### 递归日期序列

当前已支持转换这类 MySQL 写法：

```sql
with recursive tab1(TJ_DATE) as (
    select @num := '2024-01-01'
    union all
    select @num := DATE_ADD(@num, interval 1 day)
    from tab1
    where TJ_DATE < '2024-12-31'
)
```

转换后变成达梦标准递归 CTE：

```sql
with recursive tab1(TJ_DATE) as (
    select TO_DATE('2024-01-01', 'YYYY-MM-DD')
    union all
    select TJ_DATE + 1
    from tab1
    where TJ_DATE < TO_DATE('2024-12-31', 'YYYY-MM-DD')
)
```

### 3.3 保留字处理

当前会自动给达梦保留字加双引号。

典型关键字：

- `MODEL`
- `LEVEL`
- `COMMENT`
- `USER`
- `DATE`
- `TIME`

支持场景：

- `a.MODEL -> a."MODEL"`
- `SET MODEL = -> SET "MODEL" =`
- `MODEL, -> "MODEL",`
- `SELECT MODEL FROM -> SELECT "MODEL" FROM`
- `<sql id="Base_Column_List">MODEL</sql>`

### 3.4 其他转换

- `GROUP_CONCAT`
- `SELECT EXISTS`
- `LIMIT`
- 反引号移除
- 数字开头列名加双引号

---

## 4. 参数 JSON 生成机制

### 4.1 当前生成顺序

1. 从 SQL 中找参数
2. 反查参数对应列
3. 从数据库读取字段类型
4. 按字段类型和字段长度生成值
5. 未命中列类型时，使用最小安全值

### 4.2 当前不再使用的旧策略

以前会按参数名猜值，例如：

- `code -> CODE001`
- `name -> 测试名称`
- `id -> 随机 UUID`

现在已经收敛为：

- 优先数据库字段
- 不再把业务猜测值当默认值

### 4.3 当前默认值规则

| 情况 | 默认值 |
| --- | --- |
| 普通字符串 | `"1"` |
| 数字 | `1` |
| 日期 | `"2024-01-01"` |
| JSON | `{"a":1}` |

### 4.4 长度控制

当前支持读取 `VARCHAR|VARCHAR(5)` 这种缓存格式，并自动按长度收缩字符串。

例如：

- `ORDER_NO VARCHAR(5)` 不能再生成超长的 `"CODE001"`
- 应该收缩成 `"1"` 或其他不超长值

### 4.5 已增强的字段映射能力

- 驼峰映射：`extendsJson -> EXTENDS_JSON`
- 下划线映射：`extends_json -> EXTENDS_JSON`
- INSERT 位次映射
- 嵌套参数叶子名映射：`#{param.extendsJson}`、`#{map.orderNo}`
- foreach 集合参数

---

## 5. 典型问题和对应修复

### 5.1 JSON 字段生成错误

问题表现：

```json
"extendsJson": "TEST"
```

正确行为：

```json
"extendsJson": "{\"a\":1}"
```

当前修复点：

- JSON 类型字段识别增强
- INSERT 位次匹配增强
- 驼峰字段映射增强

### 5.2 字段长度超限

问题表现：

- `ORDER_NO` 超长
- `CHECK_QW_USER_ID` 超长

当前修复点：

- 参数生成改为按数据库字段长度裁剪
- 未命中列时用最小安全值，不再生成长业务串

### 5.3 日期函数不兼容

问题表现：

- `DATE(#{param.workDate})`
- `DATE_ADD(..., INTERVAL NVL(...) DAY/HOUR)`
- `@num := DATE_ADD(@num, interval 1 day)`

当前修复点：

- `DATE(...)` 增强
- `DATE_ADD(...)` 支持表达式
- 递归日期序列专项转换

### 5.4 达梦关键字未加引号

问题表现：

- `MODEL` 未加双引号

当前修复点：

- `table.MODEL`
- `SET MODEL =`
- `MODEL,`
- `SELECT MODEL FROM`
- `Base_Column_List` 场景全部补齐

---

## 6. 批量转换方式

批量转换工具：

- `src/main/java/ly/dms/dm/util/BatchConvertMapper.java`

当前入口：

```java
BatchConvertMapper.batchConvertMysqlDirectory();
```

当前行为：

- 自动扫描 `src/main/resources/mapper/mysql`
- 转换目录下全部 XML
- 不需要手工列文件

---

## 7. 相关报告

### 7.1 compare 汇总报告

- `src/test/resources/compare/compare-report.md`

### 7.2 工具优化说明

- `src/test/resources/compare/tool-optimization-summary.md`

### 7.3 XML 片段对比报告

- `src/test/resources/compare/xml-conversion-snippets.md`

---

## 8. 当前结论

当前项目中的转换逻辑，已经从“关键字猜测型工具”升级成了“数据库字段优先型工具”。

当前最关键的变化是：

- 参数值不再按业务名猜
- 优先按字段类型和字段长度生成
- JSON、日期、递归日期序列、达梦保留字都补了专项处理
