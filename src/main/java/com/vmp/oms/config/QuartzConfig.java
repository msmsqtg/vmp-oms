package com.vmp.oms.config;
import org.quartz.Scheduler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
public class QuartzConfig {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private QuartzClusterConfig quartzClusterConfig;

    @Bean
    public SchedulerFactoryBean schedulerFactoryBean() {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();
        factory.setDataSource(dataSource);

        // 设置 Quartz 属性
        Properties quartzProperties = quartzClusterConfig.defaultQuartzJDBCClusterProperties(); // 使用默认配置
        // 或者使用自定义配置:
        // Properties quartzProperties = quartzClusterConfig.quartzJDBCClusterProperties("MY_QRTZ_", true, 15000, 5);
        factory.setQuartzProperties(quartzProperties);

        factory.setOverwriteExistingJobs(true); // 是否覆盖已存在的 Job，建议设置为 true，方便更新 JobDetail
        factory.setAutoStartup(true); // 设置 Spring 容器启动后自动启动 Scheduler
        return factory;
    }

    @Bean
    public Scheduler scheduler() throws Exception {
        return schedulerFactoryBean().getScheduler();
    }
}
