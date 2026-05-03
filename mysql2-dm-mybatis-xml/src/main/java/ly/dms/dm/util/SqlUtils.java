package ly.dms.dm.util;

import java.util.*;

public class SqlUtils {






    /**
     * 比较两个Map中Key的差异
     * @param map1 第一个Map
     * @param map2 第二个Map
     * @return MapComparisonResult 包含差异信息的结果对象
     */
    public static MapComparisonResult compareMapKeys(Map<String, Object> map1, Map<String, Object> map2) {
        Set<String> keys1 = map1 != null ? map1.keySet() : new HashSet<>();
        Set<String> keys2 = map2 != null ? map2.keySet() : new HashSet<>();

        // 获取map1独有的keys
        Set<String> onlyInMap1 = new HashSet<>(keys1);
        onlyInMap1.removeAll(keys2);

        // 获取map2独有的keys
        Set<String> onlyInMap2 = new HashSet<>(keys2);
        onlyInMap2.removeAll(keys1);

        // 获取两个map都有的keys
        Set<String> commonKeys = new HashSet<>(keys1);
        commonKeys.retainAll(keys2);

        return new MapComparisonResult(onlyInMap1, onlyInMap2, commonKeys);
    }

    /**
     * Map键比较结果类
     */
    public static class MapComparisonResult {
        private final Set<String> onlyInFirst;   // 仅在第一个map中存在的key
        private final Set<String> onlyInSecond;  // 仅在第二个map中存在的key
        private final Set<String> common;        // 两个map都存在的key

        public MapComparisonResult(Set<String> onlyInFirst, Set<String> onlyInSecond, Set<String> common) {
            this.onlyInFirst = onlyInFirst;
            this.onlyInSecond = onlyInSecond;
            this.common = common;
        }

        public Set<String> getOnlyInFirst() {
            return onlyInFirst;
        }

        public Set<String> getOnlyInSecond() {
            return onlyInSecond;
        }

        public Set<String> getCommon() {
            return common;
        }

        /**
         * 打印比较结果
         */
        public void printComparison(String firstMapName, String secondMapName) {
            System.out.println("=== " + firstMapName + " 与 " + secondMapName + " 的Key差异比较 ===");

            if (!onlyInFirst.isEmpty()) {
                System.out.println(firstMapName + " 独有的Key (" + onlyInFirst.size() + "个): " +
                        sortSet(onlyInFirst));
            } else {
                System.out.println(firstMapName + " 没有独有的Key");
            }

            if (!onlyInSecond.isEmpty()) {
                System.out.println(secondMapName + " 独有的Key (" + onlyInSecond.size() + "个): " +
                        sortSet(onlyInSecond));
            } else {
                System.out.println(secondMapName + " 没有独有的Key");
            }

            if (!common.isEmpty()) {
                System.out.println("两个Map共有的Key (" + common.size() + "个): " +
                        sortSet(common));
            } else {
                System.out.println("两个Map没有共有的Key");
            }

            System.out.println("=== 比较完成 ===\n");
        }

        private Set<String> sortSet(Set<String> set) {
            return set.stream().sorted().collect(java.util.stream.Collectors.toSet());
        }
    }





    /**
     * 比较两个Map中相同key的值差异
     * @param map1 第一个Map
     * @param map2 第二个Map
     * @return 返回包含值差异的Map，key为字段名，value为{mysqlValue, dmValue}数组
     */
    public static Map<String, Object[]> compareSameKeyValues(Map<String, Object> map1, Map<String, Object> map2) {
        Map<String, Object[]> differences = new LinkedHashMap<>();

        // 获取两个map的公共key（排除bigAreaCode）
        Set<String> commonKeys = new HashSet<>(map1.keySet());
        commonKeys.retainAll(map2.keySet());
        commonKeys.remove("bigAreaCode"); // 如果不需要比较bigAreaCode的话

        for (String key : commonKeys) {
            Object value1 = map1.get(key);
            Object value2 = map2.get(key);

            // 比较值是否不同
            if (!Objects.equals(value1, value2)) {
                differences.put(key, new Object[]{value1, value2});
            }
        }

        return differences;
    }

    /**
     * 批量比较两个List中bigAreaCode相同的记录
     * @param mysqlList MySQL数据列表
     * @param dmList DM数据列表
     * @return 返回每条匹配记录的值差异
     */
    public static Map<String, Map<String, Object[]>> compareListsByBigAreaCode(
            List<Map<String, Object>> mysqlList,
            List<Map<String, Object>> dmList,String  Key) {

        Map<String, Map<String, Object[]>> results = new LinkedHashMap<>();

        // 按bigAreaCode建立索引
        Map<String, Map<String, Object>> mysqlMapByCode = indexByBigAreaCode(mysqlList,Key);
        Map<String, Map<String, Object>> dmMapByCode = indexByBigAreaCode(dmList,Key);

        // 找出共同的bigAreaCode
        Set<String> commonCodes = new HashSet<>(mysqlMapByCode.keySet());
        commonCodes.retainAll(dmMapByCode.keySet());

        for (String code : commonCodes) {
            Map<String, Object> mysqlMap = mysqlMapByCode.get(code);
            Map<String, Object> dmMap = dmMapByCode.get(code);

            // 比较相同key的值差异
            Map<String, Object[]> differences = compareSameKeyValues(mysqlMap, dmMap);
            if (!differences.isEmpty()) {
                results.put(code, differences);
            }
        }

        return results;
    }

    /**
     * 按bigAreaCode建立索引
     */
    private static Map<String, Map<String, Object>> indexByBigAreaCode(List<Map<String, Object>> list, String Key) {
        Map<String, Map<String, Object>> index = new HashMap<>();
        for (Map<String, Object> map : list) {
            if (map.containsKey(Key)) {
                String bigAreaCode = (String) map.get(Key);
                index.put(bigAreaCode, map);
            }
        }
        return index;
    }

    /**
     * 打印比较结果
     */
    public static void printComparisonResults(Map<String, Map<String, Object[]>> results, String compareKey) {
        if (results.isEmpty()) {
            System.out.println(  String.format("所有%s相同的记录中，相同字段的值都一致。", compareKey));
            return;
        }

        System.out.println("=== 发现值差异的记录 ===");
        for (Map.Entry<String, Map<String, Object[]>> entry : results.entrySet()) {
            String bigAreaCode = entry.getKey();
            Map<String, Object[]> differences = entry.getValue();

            System.out.println(" " +compareKey+" : " + bigAreaCode);
            for (Map.Entry<String, Object[]> diffEntry : differences.entrySet()) {
                String field = diffEntry.getKey();
                Object[] values = diffEntry.getValue();
                System.out.println("   " + field + ": MySQL=" + values[0] + " | DM=" + values[1]);
            }
        }
    }


}
