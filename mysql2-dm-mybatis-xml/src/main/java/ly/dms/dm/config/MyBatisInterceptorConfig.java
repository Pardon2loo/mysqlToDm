package ly.dms.dm.config;

import jakarta.annotation.PostConstruct;
import ly.dms.dm.util.SqlInterceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;


import java.util.List;

/**
 * MyBatis 拦截器配置
 * 用于注册 SQL 拦截器到所有 SqlSessionFactory
 */
@Configuration
public class MyBatisInterceptorConfig {

    @Autowired
    private List<SqlSessionFactory> sqlSessionFactories;

    @Autowired
    private SqlInterceptor sqlInterceptor;

    @PostConstruct
    public void addInterceptor() {
        for (SqlSessionFactory sqlSessionFactory : sqlSessionFactories) {
            sqlSessionFactory.getConfiguration().addInterceptor(sqlInterceptor);
        }
        System.out.println("SQL Interceptor registered to " + sqlSessionFactories.size() + " SqlSessionFactory instances");
    }
}
