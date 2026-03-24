package com.vmp.oms.service.impl.cron.draw;

import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.service.OmsService;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class OrderDrawBusinessService {
    private static final Logger logger = LoggerFactory.getLogger(OrderDrawBusinessService.class);
    @Resource
    ImpOrderMapper orderMapper;
    @Resource
    OrderDrawService orderDrawService;
    @Resource
    OmsService omsService;

    public void orderDrawBusiness(long impId, String jobKey) throws SchedulerException {
        System.out.println(impId);//获取impId
        List<ImpOrder> lists = orderMapper.findImpActiveList(impId);
        try {
            for (ImpOrder item:lists) {
                if(item.getStatus()==1){//待派送的订单进入派送逻辑
                    try{
                        logger.info("待派送订单处理:{}",item.getOrderNo());
                        omsService.orderDelivery(impId,item.getId());
                    }catch (Exception e){
                        //修改主表状态
                        ImpOrder main = orderMapper.findOneById(item.getId());
                        main.setStatus(2);
                        main.setFailRemark(e.getMessage());
                        orderMapper.update(main);
                    }
                }
            }
        }catch (Exception e){
            logger.error("定时抽奖异常:{}",e.getMessage());
        }

        orderDrawService.cancelJob(jobKey);
    }
}
