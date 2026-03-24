package com.vmp.oms.service;

import com.alibaba.fastjson.JSONObject;
import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.utils.order.TeamUpCreateDTO;
import com.vmp.oms.utils.order.TeamUpListDTO;
import org.quartz.SchedulerException;

import java.security.InvalidParameterException;
import java.sql.Timestamp;
import java.util.List;

public interface ImpOrderService {
    void add(ImpOrder order);
    ImpOrder findOneById(long id);
    long createOrder(long aUid,TeamUpCreateDTO info) throws InvalidParameterException, IllegalArgumentException, SchedulerException;
    List<TeamUpListDTO> getTeamUpList(long impId, long aUid, int type) throws Exception;
    TeamUpListDTO getTeamUpDetail(long impId,ImpOrder main);
    JSONObject orderInfo(long aUid,long orderId);
    TeamUpListDTO getDrawOrderDetail(long impId, long orderId, Timestamp openTimeSql);

}
