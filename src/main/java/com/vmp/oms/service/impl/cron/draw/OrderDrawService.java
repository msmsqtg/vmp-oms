package com.vmp.oms.service.impl.cron.draw;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.quartz.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class OrderDrawService {
    private static final Logger logger = LoggerFactory.getLogger(OrderDrawService.class);
    @Autowired
    private Scheduler scheduler;

    public void scheduleOrderDrawJob(String jobKey, String params, String startTimeStr) throws SchedulerException {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date startDate = null;

        try {
            startDate = sdf.parse(startTimeStr);
            Date now = new Date();
            if(startDate.before(now)){//创建定时任务时,保证触发时间大于当前时间
                logger.error("触发时间早于当前时间");
            } else {
                Boolean exist = checkIfJobExists(jobKey,"orderDrawGroup");
                if(exist){//如果已经存在就删除
                    cancelJob(jobKey);
                }
                //重新创建,如果错过触发依然会触发
                JSONObject param = JSON.parseObject(params);
                JobDetail jobDetail = JobBuilder.newJob(OrderDraw.class)
                        .withIdentity(jobKey, "orderDrawGroup")
                        .storeDurably()
                        .usingJobData("params", param.toJSONString())
                        .build();

                if(startDate != null){
                    Trigger trigger = TriggerBuilder.newTrigger()
                            .withIdentity(jobKey + "Trigger", "orderDrawGroup")
                            .startAt(startDate)
                            .forJob(jobDetail)
                            .build();

                    scheduler.scheduleJob(jobDetail, trigger);
                }
            }
        } catch (ParseException e) {
            logger.error(e.getMessage());
        }
    }

    public void cancelJob(String jobKey) throws SchedulerException {
        JobKey jKey = new JobKey(jobKey, "orderDrawGroup");
        scheduler.deleteJob(jKey);
    }

    public boolean checkIfJobExists(String jobName, String jobGroup) throws SchedulerException {
        JobKey jobKey = new JobKey(jobName, jobGroup);
        return scheduler.checkExists(jobKey);
    }
}
