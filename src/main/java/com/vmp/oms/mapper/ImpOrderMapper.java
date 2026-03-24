package com.vmp.oms.mapper;

import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.utils.order.FitnessWalkingUserOrderDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
@Mapper
public interface ImpOrderMapper {
    void add(ImpOrder order);
    void update(ImpOrder order);
    ImpOrder findOneById(long id);
    ImpOrder findOneByMainIdUid(long mainId,long uid);
    ImpOrder findOneByImpId(long impId);
    List<ImpOrder> findActiveList(long impId,long aUid);//查进行中
    List<ImpOrder> findSuccessList(long impId,long aUid);//查成功
    List<ImpOrder> findImpActiveList(long impId);//查进行中
    List<ImpOrder> findImpSuccessList(long impId);//查成功
    List<ImpOrder> findLeaderList(long impId,long aUid);//查全部
    List<ImpOrder> findDrawOrderList(long impId,long aUid,long activityType);//用户预约订单查询
    List<ImpOrder> findActiveSuccessListByImpId(long impId);//查活动下面成功和进行中团
    List<ImpOrder> findImpOrderList(@Param("impId") Integer impId,
                                    @Param("nickname") String nickname,
                                    @Param("phone") String phone,
                                    @Param("agentCode") String agentCode,
                                    @Param("agentOpenid") String agentOpenid,
                                    @Param("agentOrgNames") List<String> agentOrgNames,
                                    @Param("status") Integer status,
                                    @Param("activityUserId") Integer activityUserId,
                                    @Param("orderNo") String orderNo,
                                    @Param("startTime") String startTime,
                                    @Param("endTime") String endTime);
    ImpOrder findActiveOneByImpIdAndUid(long impId,long aUid);//查进行中
    List<ImpOrder> findLeaderListByType(long impId,long aUid,long activityType);//查全部 1 组团 2 拼团
    Boolean isUserDrawOrder(long impId,long aUid,long activityType);//用户是否有预约订单
    Boolean isPhoneDrawOrder(long impId,String phone,long activityType);//手机号是否有预约订单
    List<ImpOrder> findUserDrawOrder(long impId,long aUid,long activityType);//用户预约订单查询
    List<ImpOrder> findListByImpId(long impId);
    List<ImpOrder> userOrderList(long impId,long uid,int type,int status);
    List<FitnessWalkingUserOrderDTO> userOrderProductList(long impId,long uid,int type,int status,long productId);
    ImpOrder findOneByOrderNo(String orderNo);
}
