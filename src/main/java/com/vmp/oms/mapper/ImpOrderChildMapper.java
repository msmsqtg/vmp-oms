package com.vmp.oms.mapper;

import com.vmp.oms.pojo.ImpOrderChild;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
@Mapper
public interface ImpOrderChildMapper {
    void add(ImpOrderChild order);
    List<ImpOrderChild> findActiveList(long impId,long aUid);//查进行中
    List<ImpOrderChild> findSuccessList(long impId,long aUid);//查成功
    ImpOrderChild findOneById(long id);
    List<ImpOrderChild> findByMainId(long id);
    ImpOrderChild findOneByActivityUserId(long id);
    ImpOrderChild findOneOfLeaderByActivityUserId(long id);
    ImpOrderChild findOneOfMemberByActivityUserId(long id);
    ImpOrderChild findOneOfLeaderByMainId(long id);
    List<ImpOrderChild> findMemberList(long impId,long aUid);
    int countByMainId(int mainId);
    List<ImpOrderChild> findMemberPhotoByMainId(long impId,long mainId);
    List<ImpOrderChild> countActiveMemberNum(long orderId);//查进行中的活动,目前助力人数
    List<ImpOrderChild> findImpChildOrderList(@Param("impId") Integer impId,
                                            @Param("nickname") String nickname,
                                            @Param("phone") String phone,
                                            @Param("agentCode") String agentCode,
                                            @Param("status") Integer status,
                                            @Param("orderNo") String orderNo,
                                            @Param("startTime") String startTime,
                                            @Param("endTime") String endTime,
                                            @Param("sharePhone") String sharePhone);
    List<ImpOrderChild> findImpListByMainId(long mainId);
    List<ImpOrderChild> findSuccessOrderList(long impId);
    List<ImpOrderChild> findHelpNumByImpIdAndUid(long impId,long uid);
}
