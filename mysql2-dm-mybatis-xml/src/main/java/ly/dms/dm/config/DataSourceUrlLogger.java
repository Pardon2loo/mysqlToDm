package ly.dms.dm.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class DataSourceUrlLogger {

    private static final Logger logger = LoggerFactory.getLogger(DataSourceUrlLogger.class);

    private final Environment environment;

    public DataSourceUrlLogger(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void logSlaveDataSourceUrl() {
        String slaveUrl = environment.getProperty("spring.datasource.dynamic.datasource.slave.url");
        if (slaveUrl == null || slaveUrl.isEmpty()) {
            logger.warn("Runtime slave datasource URL is empty.");
            return;
        }
        logger.info("Runtime slave datasource URL: {}", slaveUrl);
    }
}
