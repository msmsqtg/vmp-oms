package com.vmp.oms.config;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.quartz.QuartzProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
public class QuartzClusterConfig {

    @Autowired
    private QuartzProperties quartzProperties;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Environment environment;

    /**
     * 配置 Quartz 使用 JDBC 存储，并启用集群模式。
     *
     * @param tablePrefix               Quartz 表的前缀 (例如: QRTZ_)
     * @param isClustered               是否启用集群模式 (true/false)
     * @param clusterCheckinInterval    集群节点的心跳检测间隔 (毫秒)
     * @return Properties Quartz 配置属性
     */
    public Properties quartzJDBCClusterProperties(String tablePrefix, boolean isClustered, long clusterCheckinInterval) {
        Properties properties = new Properties();

        // 设置 JobStore 类型为 JDBC
        properties.setProperty("org.quartz.jobStore.class", "org.quartz.impl.jdbcjobstore.JobStoreTX");

        // 配置数据源
        properties.setProperty("org.quartz.jobStore.dataSource", "quartzDataSource");
        properties.setProperty("org.quartz.dataSource.quartzDataSource.driver", environment.getProperty("spring.quartz.datasource.driver-class-name"));
        properties.setProperty("org.quartz.dataSource.quartzDataSource.URL", environment.getProperty("spring.quartz.datasource.url"));
        properties.setProperty("org.quartz.dataSource.quartzDataSource.user", environment.getProperty("spring.quartz.datasource.username"));
        properties.setProperty("org.quartz.dataSource.quartzDataSource.password", environment.getProperty("spring.quartz.datasource.password"));
        properties.setProperty("org.quartz.dataSource.quartzDataSource.maxConnections", environment.getProperty("spring.quartz.datasource.hikari.maximum-pool-size", "10")); // 示例使用 HikariCP

        // 配置 JDBC 代理
        properties.setProperty("org.quartz.jobStore.driverDelegateClass", "org.quartz.impl.jdbcjobstore.StdJDBCDelegate");

        // 设置表前缀
        properties.setProperty("org.quartz.jobStore.tablePrefix", tablePrefix);

        // 启用集群
        properties.setProperty("org.quartz.jobStore.isClustered", String.valueOf(isClustered));
        properties.setProperty("org.quartz.jobStore.clusterCheckinInterval", String.valueOf(clusterCheckinInterval));

        // 其他 JDBC JobStore 配置
        properties.setProperty("org.quartz.jobStore.misfireThreshold", "60000"); // 错过触发的阈值 (毫秒)
        properties.setProperty("org.quartz.jobStore.acquireTriggersWithinLock", "true"); // 避免死锁

        // 其他 Quartz 核心配置 (可以从 Spring Boot 的 QuartzProperties 中获取)
        properties.setProperty("org.quartz.scheduler.instanceName", quartzProperties.getSchedulerName());
        properties.setProperty("org.quartz.scheduler.instanceId", "AUTO"); // 让 Quartz 自动生成 Instance ID
        properties.setProperty("org.quartz.threadPool.class", quartzProperties.getProperties().getOrDefault("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool"));
        properties.setProperty("org.quartz.threadPool.threadCount", quartzProperties.getProperties().getOrDefault("org.quartz.threadPool.threadCount", "10"));
        properties.setProperty("org.quartz.threadPool.threadPriority", quartzProperties.getProperties().getOrDefault("org.quartz.threadPool.threadPriority", "5"));

        return properties;
    }

    /**
     * 使用默认值配置 Quartz JDBC 存储集群。
     *
     * @return Properties Quartz 配置属性
     */
    public Properties defaultQuartzJDBCClusterProperties() {
        Properties properties = quartzJDBCClusterProperties("QRTZ_", true, 20000); // 默认表前缀 QRTZ_, 启用集群, 心跳间隔 20 秒, 一次处理 1 个错过触发
        return properties;
    }
}
