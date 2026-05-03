package ly.dms.dm.component;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.*;

@Component
public class SimpleMapperComparator {

    @Autowired
    private ApplicationContext applicationContext;

    /**
     * 自动发现并比较所有对应的MySQL和DM Mapper
     */
    public void compareAllMappers() {
        // 获取所有MySQL Mapper
        Map<String, Object> mysqlMappers = findMysqlMappers();
        
        // 获取所有DM Mapper
        Map<String, Object> dmMappers = findDmMappers();
        
        // 遍历MySQL Mapper，寻找对应的DM Mapper进行比较
        for (Map.Entry<String, Object> mysqlEntry : mysqlMappers.entrySet()) {
            String mysqlBeanName = mysqlEntry.getKey();
            Object mysqlMapper = mysqlEntry.getValue();
            
            // 尝试找到对应的DM Mapper
            String dmBeanName = convertToDmBeanName(mysqlBeanName);
            Object dmMapper = dmMappers.get(dmBeanName);
            
            if (dmMapper != null) {
                System.out.println("开始比较Mapper: " + mysqlBeanName + " vs " + dmBeanName);
                compareMapperPair(mysqlMapper, dmMapper, mysqlBeanName, dmBeanName);
            } else {
                System.out.println("未找到对应的DM Mapper: " + dmBeanName + " 对应 " + mysqlBeanName);
            }
        }
    }

    /**
     * 查找所有MySQL Mapper
     */
    private Map<String, Object> findMysqlMappers() {
        Map<String, Object> mappers = new HashMap<>();
        String[] beanNames = applicationContext.getBeanNamesForType(Object.class);
        
        for (String beanName : beanNames) {
            Object bean = applicationContext.getBean(beanName);
            Class<?> beanClass = bean.getClass();
            
            // 检查是否是Mapper接口的实现类，且使用了@DS("master")注解
            DS dsAnnotation = getDSAnnotation(beanClass);
            if (dsAnnotation != null && "master".equals(dsAnnotation.value())) {
                mappers.put(beanName, bean);
            }
        }
        return mappers;
    }

    /**
     * 查找所有DM Mapper
     */
    private Map<String, Object> findDmMappers() {
        Map<String, Object> mappers = new HashMap<>();
        String[] beanNames = applicationContext.getBeanNamesForType(Object.class);
        
        for (String beanName : beanNames) {
            Object bean = applicationContext.getBean(beanName);
            Class<?> beanClass = bean.getClass();
            
            // 检查是否是Mapper接口的实现类，且使用了@DS注解但不是"master"
            DS dsAnnotation = getDSAnnotation(beanClass);
            if (dsAnnotation != null && !"master".equals(dsAnnotation.value())) {
                mappers.put(beanName, bean);
            }
        }
        return mappers;
    }

    /**
     * 获取类上的@DS注解
     */
    private DS getDSAnnotation(Class<?> clazz) {
        DS ds = clazz.getAnnotation(DS.class);
        if (ds == null && clazz.getSuperclass() != null) {
            ds = clazz.getSuperclass().getAnnotation(DS.class);
        }
        return ds;
    }

    /**
     * 将MySQL Bean名称转换为DM Bean名称
     */
    private String convertToDmBeanName(String mysqlBeanName) {
        if (mysqlBeanName.endsWith("Impl")) {
            // 例如: iBigAreaMapperImpl -> iBigAreaMapperDmImpl
            return mysqlBeanName.replace("Impl", "DmImpl");
        } else {
            // 例如: iBigAreaMapper -> iBigAreaMapperDm
            return mysqlBeanName + "Dm";
        }
    }

    /**
     * 比较一对Mapper的所有查询方法
     */
    private void compareMapperPair(Object mysqlMapper, Object dmMapper, String mysqlName, String dmName) {
        Class<?> mysqlClass = mysqlMapper.getClass();
        Class<?> dmClass = dmMapper.getClass();

        Method[] mysqlMethods = mysqlClass.getMethods();
        
        for (Method mysqlMethod : mysqlMethods) {
            // 查找返回类型为List<Map>或Map的查询方法
            if (isQueryMethod(mysqlMethod)) {
                // 查找DM中对应的方法
                Method dmMethod = findCorrespondingMethod(dmClass, mysqlMethod);
                if (dmMethod != null) {
                    try {
                        System.out.println("  比较方法: " + mysqlMethod.getName());
                        
                        // 调用MySQL方法
                        Object mysqlResult = mysqlMethod.invoke(mysqlMapper, createEmptyParams(mysqlMethod));
                        
                        // 调用DM方法
                        Object dmResult = dmMethod.invoke(dmMapper, createEmptyParams(dmMethod));
                        
                        // 比较结果
                        compareResults(mysqlMethod.getName(), mysqlResult, dmResult);
                        
                    } catch (Exception e) {
                        System.err.println("  执行方法失败: " + mysqlMethod.getName() + ", 错误: " + e.getMessage());
                    }
                }
            }
        }
    }

    /**
     * 判断是否为查询方法
     */
    private boolean isQueryMethod(Method method) {
        Class<?> returnType = method.getReturnType();
        return (returnType == List.class && method.getParameterCount() <= 1) ||
               (returnType == Map.class && method.getParameterCount() <= 1);
    }

    /**
     * 查找对应的DM方法
     */
    private Method findCorrespondingMethod(Class<?> dmClass, Method mysqlMethod) {
        try {
            return dmClass.getMethod(mysqlMethod.getName(), mysqlMethod.getParameterTypes());
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * 创建空参数
     */
    private Object[] createEmptyParams(Method method) {
        Class<?>[] paramTypes = method.getParameterTypes();
        Object[] params = new Object[paramTypes.length];
        for (int i = 0; i < paramTypes.length; i++) {
            // 为Map参数创建空Map，其他参数设为null
            if (Map.class.isAssignableFrom(paramTypes[i])) {
                params[i] = new HashMap<>();
            } else {
                params[i] = null;
            }
        }
        return params;
    }

    /**
     * 比较查询结果
     */
    private void compareResults(String methodName, Object mysqlResult, Object dmResult) {
        if (mysqlResult instanceof List && dmResult instanceof List) {
            List<Map<String, Object>> mysqlList = (List<Map<String, Object>>) mysqlResult;
            List<Map<String, Object>> dmList = (List<Map<String, Object>>) dmResult;
            
            if (!mysqlList.isEmpty() && !dmList.isEmpty()) {
                Map<String, Object> mysqlMap = mysqlList.get(0);
                Map<String, Object> dmMap = dmList.get(0);
                
                // 获取字段差异
                Set<String> mysqlKeys = mysqlMap.keySet();
                Set<String> dmKeys = dmMap.keySet();
                
                Set<String> mysqlOnly = new HashSet<>(mysqlKeys);
                mysqlOnly.removeAll(dmKeys);
                
                Set<String> dmOnly = new HashSet<>(dmKeys);
                dmOnly.removeAll(mysqlKeys);
                
                Set<String> commonKeys = new HashSet<>(mysqlKeys);
                commonKeys.retainAll(dmKeys);
                
                // 检查值差异
                Map<String, Object[]> valueDiffs = new LinkedHashMap<>();
                for (String key : commonKeys) {
                    Object mysqlValue = mysqlMap.get(key);
                    Object dmValue = dmMap.get(key);
                    if (!Objects.equals(mysqlValue, dmValue)) {
                        valueDiffs.put(key, new Object[]{mysqlValue, dmValue});
                    }
                }
                
                // 输出结果
                if (!mysqlOnly.isEmpty() || !dmOnly.isEmpty() || !valueDiffs.isEmpty()) {
                    System.out.println("    方法 " + methodName + " 存在差异:");
                    if (!mysqlOnly.isEmpty()) {
                        System.out.println("      MySQL独有字段: " + mysqlOnly);
                    }
                    if (!dmOnly.isEmpty()) {
                        System.out.println("      DM独有字段: " + dmOnly);
                    }
                    if (!valueDiffs.isEmpty()) {
                        System.out.println("      值不同字段:");
                        for (Map.Entry<String, Object[]> entry : valueDiffs.entrySet()) {
                            System.out.println("        " + entry.getKey() + 
                                             ": MySQL=" + entry.getValue()[0] + 
                                             " | DM=" + entry.getValue()[1]);
                        }
                    }
                } else {
                    System.out.println("    方法 " + methodName + " 结果一致");
                }
            } else {
                System.out.println("    方法 " + methodName + " 结果为空");
            }
        }
    }
}
