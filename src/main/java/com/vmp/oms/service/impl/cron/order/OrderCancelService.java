package com.vmp.oms.service.impl.cron.order;

import com.alibaba.fastjson.JSONObject;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderCancelService {

    @Autowired
    private Scheduler scheduler;

    public void scheduleCancelOrderJob(String jobKey, JSONObject params, int delaySeconds) throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(OrderCancel.class)
                .withIdentity(jobKey, "cancelOrderGroup")
                .storeDurably()
                .usingJobData("params", params.toJSONString())
                .build();

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobKey + "Trigger", "cancelOrderGroup")
                .startAt(DateBuilder.futureDate(delaySeconds, DateBuilder.IntervalUnit.SECOND))
                .forJob(jobDetail)
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withMisfireHandlingInstructionFireNow())
                .build();

        scheduler.scheduleJob(jobDetail, trigger);
    }

    public void cancelJob(String jobKey) throws SchedulerException {
        JobKey jKey = new JobKey(jobKey, "cancelOrderGroup");
        scheduler.deleteJob(jKey);
    }
}
