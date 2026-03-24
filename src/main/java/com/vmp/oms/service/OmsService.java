package com.vmp.oms.service;

import com.alibaba.fastjson.JSONObject;
import com.vmp.oms.utils.dto.InvitationUserInfoForOrderDataDto;
import com.vmp.oms.utils.order.*;
import com.vmp.oms.utils.vo.InvitationUserInfoForOrderVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OmsService {
    JSONObject successLeaderList(long impId) throws Exception;
    JSONObject findImpOrderList(@Param("impId") Integer impId,
                                @Param("nickname") String nickname,
                                @Param("phone") String phone,
                                @Param("agentCode") String agentCode,
                                @Param("agentOpenid") String agentOpenid,
                                @Param("agentOrgNames") List<String> agentOrgNames,
                                @Param("status") Integer status,
                                @Param("activityUserId") Integer activityUserId,
                                @Param("orderNo") String orderNo,
                                @Param("startTime") String startTime,
                                @Param("endTime") String endTime,
                                @Param("pageIndex") Integer pageIndex,
                                @Param("export") Boolean export,
                                @Param("pageSize") Integer pageSize);
    JSONObject findImpChildOrderList(@Param("impId") Integer impId,
                                @Param("nickname") String nickname,
                                @Param("phone") String phone,
                                @Param("agentCode") String agentCode,
                                @Param("status") Integer status,
                                @Param("orderNo") String orderNo,
                                @Param("startTime") String startTime,
                                @Param("endTime") String endTime,
                                @Param("sharePhone") String sharePhone,
                                @Param("pageIndex") Integer pageIndex,
                                @Param("pageSize") Integer pageSize);
    JSONObject findImpProductList(@Param("impId") Integer impId,
                                     @Param("phone") String phone,
                                     @Param("agentCode") String agentCode,
                                     @Param("agentNames") List<String> agentNames,
                                     @Param("status") Integer status,
                                     @Param("orderNo") String orderNo,
                                     @Param("startTime") String startTime,
                                     @Param("endTime") String endTime,
                                     @Param("productName") String productName,
                                     @Param("pageIndex") Integer pageIndex,
                                     @Param("export") Boolean export,
                                     @Param("pageSize") Integer pageSize);
    JSONObject findImpProductListTypeTwo(@Param("impId") Integer impId,
                                         @Param("impType") Integer impType,
                                  @Param("phone") String phone,
                                  @Param("agentCode") String agentCode,
                                  @Param("agentNames") List<String> agentNames,
                                  @Param("status") Integer status,
                                  @Param("orderNo") String orderNo,
                                  @Param("startTime") String startTime,
                                  @Param("endTime") String endTime,
                                  @Param("writeOffStatus") Integer writeOffStatus,
                                  @Param("productName") String productName,
                                         @Param("productType") Integer productType,
                                         @Param("exchangeStatus") Integer exchangeStatus,
                                         @Param("exchangeNo") String exchangeNo,
                                  @Param("pageIndex") Integer pageIndex,
                                  @Param("export") Boolean export,
                                  @Param("pageSize") Integer pageSize);

    JSONObject findImpChildOrderDetail(long mainId,@Param("pageIndex") Integer pageIndex,
                                       @Param("pageSize") Integer pageSize);
    JSONObject findImpLeaderListForAgent(long impId,String agentOpenid,long status,@Param("pageIndex") Integer pageIndex,
                                         @Param("pageSize") Integer pageSize) throws Exception;
    JSONObject xboxUserTeamUpInfo(String openid) throws Exception;
    void impOrderStatusCheck(long impId,long mainId);
    JSONObject findOrderProductInfoByMainIdChildId(long mainId,long childId) throws Exception;
    List<TeamPurOrderProDTO> findOrderProListByImpIdAndUid(long impId, long uid);
    JSONObject findOrderProInfoById(long id,long uid,String requestNo) throws Exception;
    List<TeamPurOrderAgentDTO> findOrderProListByImpIdAndAgentOpenid(long impId, String agentOpenid, int writeOffStatus);
    TeamPurOrderAgentDTO findOrderProInfoByImpIdAndOrderId(long impId,long orderId);
    JSONObject syncWriteOffNo(WriteOffNoSyncDTO req) throws Exception;
    void teamPurchaseHelpCheck(long impId,long uid,long orderId);
    void teamPurchaseUpCheck(long impId,long uid,long productId);
    void teamActivityCheck(long impId);
    JSONObject activityCodeCheck(long impId,String code);
    JSONObject orderDelivery(long impId,long mainId) throws Exception;//派送订单
    List<DrawProductListDTO> findImpProductList(long impId, long uid, long status);
    long orderDrawRecord(long uid, TimedDrawCreateDTO info);
    long orderTeamRecord(long uid, TeamUpCreateDTO info) throws Exception;
    long orderSignInRecord(long uid, FitnessWalkingOrderDTO info) throws Exception;
    JSONObject userOrderList(long impId,long uid,int type,int status);
    JSONObject userOrderProductList(long impId,long uid,int type,int status,long productId);
    JSONObject userOrderWriteOff(long uid,long orderId,String requestNo);
    JSONObject orderCardUseByMPF(long childOrderId,String uid,long impId);//虚拟商品去使用接口
    JSONObject notifyFromMPFForCard(String data);//虚拟商品回调处理
    JSONObject infoFromMPFForCard(long uid,long childOrderId);
    JSONObject saveInvitationUserInfo(InvitationUserInfoForOrderDataDto info);
}
