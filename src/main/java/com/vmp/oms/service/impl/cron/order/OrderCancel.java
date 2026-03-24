package com.vmp.oms.service.impl.cron.order;

import com.alibaba.fastjson.JSONObject;
import com.vmp.oms.utils.cron.ApplicationContextUtils;
import org.quartz.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;

public class OrderCancel implements Job {
    private static final Logger logger = LoggerFactory.getLogger(OrderCancel.class);
    private ApplicationContext applicationContext;
    @Override
    public void execute(JobExecutionContext context) {
        logger.info("MyJob is executing...");
        JobDataMap dataMap = context.getJobDetail().getJobDataMap();
        if(dataMap!=null){
            JSONObject obj = JSONObject.parseObject(dataMap.getString("params"));
            if(obj!=null){
                logger.info("Received JSON parameter: {}", obj.toJSONString());
                applicationContext = ApplicationContextUtils.getApplicationContext();
                OrderCancelTeamUpService orderCancelService = applicationContext.getBean(OrderCancelTeamUpService.class);
                try {
                    JobKey jobKey = context.getJobDetail().getKey();
                    orderCancelService.cancelOrder(obj.getLong("orderId"),jobKey.getName());
                } catch (SchedulerException e) {
                    logger.error(e.getMessage());
                }
            }
        }
    }
}
