package com.vmp.oms.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.utils.order.OrderCreateDTO;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractOrderProcessor<T extends OrderCreateDTO> {
    @Autowired
    BmsService bmsService;
    // 模板方法（final防止覆盖流程） 抽象方法子类可以实现
    public final long execute(long uid, T info) throws Exception {
        long id = 0;
        if(teamPurchaseSwitch()){
            //活动校验
            statusValidate(info.getImpId());
            //规则校验
            ruleValidate(uid,info);
            //数据维护
            id = orderRecord(uid,info);
        }
        return id;
    }
    // 钩子方法：可选覆盖
    protected boolean teamPurchaseSwitch() {//默认是拼团
        return true;
    }
    protected void statusValidate(long impId){
        if(impId <= 0){
            throw new IllegalArgumentException("活动ID是必填项");
        }
        bmsService.activityStatusCheck(impId);
    };
    protected abstract void ruleValidate(long uid,T info) throws JsonProcessingException, SchedulerException;
    protected abstract long orderRecord(long uid, T info) throws Exception;
}
