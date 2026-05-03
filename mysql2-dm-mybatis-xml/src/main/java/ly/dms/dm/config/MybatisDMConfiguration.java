package ly.dms.dm.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusProperties;
import com.baomidou.mybatisplus.autoconfigure.SpringBootVFS;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.MybatisMapWrapperFactory;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
@ConditionalOnClass(org.apache.ibatis.session.Configuration.class)
public class MybatisDMConfiguration {


    @Autowired
    private DataSource dataSource;

    @Autowired
    private MybatisPlusProperties mybatisPlusProperties;

    @Bean
    public MybatisSqlSessionFactoryBean sqlSessionFactory() throws Exception {
        // 初始化 MP 的 SqlSessionFactoryBean
        MybatisSqlSessionFactoryBean sessionFactory = new MybatisSqlSessionFactoryBean();
        sessionFactory.setDataSource(dataSource);
        sessionFactory.setVfs(SpringBootVFS.class);

        // 合并 MP 和原生 MyBatis 的配置
        MybatisConfiguration configuration = new MybatisConfiguration();
        // 1. 合并 YML 中的 configuration 配置（如 map-underscore-to-camel-case）
        configuration.setMapUnderscoreToCamelCase(true);
       //configuration.setLogImpl(org.apache.ibatis.logging.stdout.StdOutImpl.class);
        // 2. 注册 MybatisMapWrapperFactory（核心）
        configuration.setObjectWrapperFactory(new MybatisMapWrapperFactory());

        // 设置 MP 的全局配置（如 db-type=dm）
        GlobalConfig globalConfig = mybatisPlusProperties.getGlobalConfig();
        if (globalConfig != null) {
            sessionFactory.setGlobalConfig(globalConfig);
        }

        // 其他配置（mapper 扫描、XML 路径等）
        sessionFactory.setConfiguration(configuration);
        sessionFactory.setMapperLocations(mybatisPlusProperties.resolveMapperLocations());
        sessionFactory.setTypeAliasesPackage(mybatisPlusProperties.getTypeAliasesPackage());

        return sessionFactory;
    }
}
