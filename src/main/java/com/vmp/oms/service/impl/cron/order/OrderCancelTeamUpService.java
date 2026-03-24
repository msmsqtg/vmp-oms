package com.vmp.oms.service.impl.cron.order;

import com.alibaba.fastjson.JSON;
import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.pojo.ImpOrder;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class OrderCancelTeamUpService {
    private static final Logger logger = LoggerFactory.getLogger(OrderCancelTeamUpService.class);
    @Resource
    ImpOrderMapper orderMapper;
    @Resource
    OrderCancelService cancelService;

    public void cancelOrder(long orderId,String jobKey) throws SchedulerException {
        ImpOrder order = orderMapper.findOneById(orderId);
        if(order!=null&&order.getStatus()==1){//进行中置为失效
            logger.info("组团置为失效:{}", JSON.toJSONString(order));
            order.setStatus(2);
            order.setFailRemark("活动已过期,感谢您的关注!");
            orderMapper.update(order);
        }
        cancelService.cancelJob(jobKey);
    }
}
