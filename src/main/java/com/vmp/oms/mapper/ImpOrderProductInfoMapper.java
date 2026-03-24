package com.vmp.oms.mapper;

import com.vmp.oms.pojo.ImpOrderProductInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ImpOrderProductInfoMapper {
    void add(ImpOrderProductInfo productInfo);
    void update(ImpOrderProductInfo productInfo);
    void updateVirtualInfo(ImpOrderProductInfo productInfo);
    void updateProduct(ImpOrderProductInfo productInfo);
    void updateWriteOffNo(ImpOrderProductInfo productInfo);
    ImpOrderProductInfo findOneByMainId(long orderId);
    ImpOrderProductInfo findOneByChildId(long childId);
    ImpOrderProductInfo findOneByImpIdAndProductId(long impId,long productId);
    ImpOrderProductInfo findOneByMainIdChildId(long mainId,long childId);
    List<ImpOrderProductInfo> findListByImpIdUid(long impId,long uid);
    List<ImpOrderProductInfo> findProductListByMainId(long mainId);
    ImpOrderProductInfo findOneById(long id);
    List<ImpOrderProductInfo> findListByImpIdAgentOpenid(long impId,String agentOpenid,@Param("writeOffStatus") Integer writeOffStatus);
    ImpOrderProductInfo findOrderProInfoByImpIdAndOrderId(long impId,long orderId);
    List<ImpOrderProductInfo> findImpProductList(@Param("impId") Integer impId,
                                                 @Param("phone") String phone,
                                                 @Param("agentCode") String agentCode,
                                                 @Param("agentOrgNames") List<String> agentOrgNames,
                                                 @Param("status") Integer status,
                                                 @Param("orderNo") String orderNo,
                                                 @Param("startTime") String startTime,
                                                 @Param("endTime") String endTime,
                                                 @Param("productName") String productName);
    List<ImpOrderProductInfo> findImpProductListTypeTwo(@Param("impId") Integer impId,
                                                        @Param("impType") Integer impType,
                                                        @Param("phone") String phone,
                                                        @Param("agentCode") String agentCode,
                                                        @Param("agentOrgNames") List<String> agentOrgNames,
                                                        @Param("status") Integer status,
                                                        @Param("orderNo") String orderNo,
                                                        @Param("startTime") String startTime,
                                                        @Param("endTime") String endTime,
                                                        @Param("writeOffStatus") Integer writeOffStatus,
                                                        @Param("productName") String productName,
                                                        @Param("productType") Integer productType,
                                                        @Param("exchangeStatus") Integer exchangeStatus,
                                                        @Param("exchangeNo") String exchangeNo);
    List<String> findCodeListByImpIdAndProductId(long impId,long productId);
}
