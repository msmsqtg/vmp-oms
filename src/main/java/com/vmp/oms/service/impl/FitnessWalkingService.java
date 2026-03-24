package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.imp.micro.service.admin.*;
import com.imp.micro.service.ums.*;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.TimeTool;
import com.vmp.oms.utils.order.FitnessWalkingOrderDTO;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class FitnessWalkingService extends AbstractOrderProcessor<FitnessWalkingOrderDTO>{
    private static Logger logger = LoggerFactory.getLogger(FitnessWalkingService.class);
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    private final OmsService omsService;

    public FitnessWalkingService(OmsService omsService) {
        this.omsService = omsService;
    }

    @Override
    protected void ruleValidate(long uid, FitnessWalkingOrderDTO info) throws JsonProcessingException, SchedulerException {
        //用户与活动是否匹配
        GetActivityUserInfoReq.Builder userInfoReq = GetActivityUserInfoReq.newBuilder();
        userInfoReq.setAUid(uid);
        GetActivityUserInfoResp.Builder userInfoRes = umsBlockingStub.getActivityUserInfo(userInfoReq.build()).toBuilder();
        if(userInfoRes.getCode()!=0){
            throw new RuntimeException(userInfoRes.getMsg());
        }
        ActivityUserInfoDTO userInfoData = userInfoRes.getData();
        if(userInfoData.getImpId() != info.getImpId()){
            throw new RuntimeException("活动与用户不匹配");
        }
        //商品校验，商品与用户身份是否匹配，商品状态和库存是否充足,虚拟商品的话是否过期
        GetUserTypeByUidReq.Builder userTypeReq = GetUserTypeByUidReq.newBuilder();
        userTypeReq.setUid(uid);
        GetUserTypeByUidResp.Builder userTypeRes = umsBlockingStub.getUserTypeByUid(userTypeReq.build()).toBuilder();
        UserTypeInfoDTO userTypeData = userTypeRes.getData();
        int userType = userTypeData.getType();
        //获取用户可以用商品
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(info.getImpId());
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new RuntimeException(detailRes.getMsg());
        }
        AddConfigurationDetailReq detailData = detailRes.getData();
        ConfigurationSignRulesBo signRulesBo = detailData.getSignRules();
        ConfigurationSignRulesUpBo.Builder signRules = ConfigurationSignRulesUpBo.newBuilder();
        if(userType==1){
            signRules = signRulesBo.getUp().toBuilder();
        }else if(userType==2){
            signRules = signRulesBo.getHelp().toBuilder();
        }
        List<ConfigurationSignRulesUpAwardsBo> awardsBo = signRules.getAwardsList();
        List<Integer> intList = new ArrayList<>();
        long stepValue = 0;//商品对应最低活力值
        int quotaNum = 0;//商品最多被同一人领取次数
        String productName="";
        long supplyChainSpuId = 0;//供应链商品spuId
        String validityPeriodStart = "";
        String validityPeriodEnd = "";
        int productType = 1;//商品类型 1 实物 2 虚拟商品 默认实物
        for (ConfigurationSignRulesUpAwardsBo item:
             awardsBo) {
            intList.add(item.getPrizeId());
            if(info.getProductId()==item.getPrizeId()){
                GetImpProductByIdReq.Builder productReq = GetImpProductByIdReq.newBuilder();
                productReq.setProductId(info.getProductId());
                GetImpProductByIdResp.Builder prizeRes = adminBlockingStub.getImpProductById(productReq.build()).toBuilder();
                if(prizeRes.getCode()!=0){
                    throw new RuntimeException(prizeRes.getMsg());
                }
                ImpProductDTO prizeData = prizeRes.getData();
                if(prizeData.getImpId()!=info.getImpId()){
                    throw new RuntimeException("商品与活动不匹配");
                }
                if(prizeData.getQty()<=0){
                    throw new RuntimeException("商品库存不足");
                }
                if(prizeData.getProductType()==2){//虚拟商品,供应链spuId是必填项,有效期是必填项,判断是否过期
                    if(prizeData.getSupplyChainSpuId()<=0){
                        throw new RuntimeException("供应商商品spuId为空");
                    }
                    if(StringUtils.isNullOrBlank(prizeData.getValidityPeriodStart())||StringUtils.isNullOrBlank(prizeData.getValidityPeriodEnd())){
                        throw new RuntimeException("虚拟商品,有效期配置异常");
                    }
                    boolean productStatus = TimeTool.isProductInEffect(prizeData.getValidityPeriodStart(),prizeData.getValidityPeriodEnd());
                    if(!productStatus){
                        throw new RuntimeException("商品已过期");
                    }
                    productType = (int) prizeData.getProductType();
                }
                stepValue = item.getStepValue();
                quotaNum = (int) prizeData.getQuotaNum();
                productName = item.getPrizeName();
                supplyChainSpuId = prizeData.getSupplyChainSpuId();
                validityPeriodStart = prizeData.getValidityPeriodStart();
                validityPeriodEnd = prizeData.getValidityPeriodEnd();
            }
        }
        if(!intList.contains(info.getProductId())){
            throw new RuntimeException("商品与用户不匹配");
        }
        //用户活力值是否够用
        GetUserAvailableRunReq.Builder runAvailableReq = GetUserAvailableRunReq.newBuilder();
        runAvailableReq.setUid(uid);
        GetUserAvailableRunResp.Builder runAvailableRes = umsBlockingStub.getUserAvailableRun(runAvailableReq.build()).toBuilder();
        if(runAvailableRes.getCode()!=0){
            throw new RuntimeException(runAvailableRes.getMsg());
        }
        UserRunInfoDTO runAvailableData = runAvailableRes.getData();
        long qty = runAvailableData.getQty();
        if(qty<stepValue){
            throw new RuntimeException("活力值不够");
        }
        //用户领取次数校验
        int userOrderNum = 0;
        int userOrderProductNum = 0;
        int limitMax = signRules.getLimitMax();
        //用户已领取次数
        JSONObject userOrderListRes = omsService.userOrderList(info.getImpId(),uid,4,3);
        if(!userOrderListRes.getString("code").equals("00000")){
            throw new RuntimeException(userOrderListRes.getString("msg"));
        }
        if(userOrderListRes.getJSONArray("data")!=null){
            userOrderNum = userOrderListRes.getJSONArray("data").size();
        }
        if(userOrderNum>=limitMax){
            throw new RuntimeException("每人最多能领取"+limitMax+"次");
        }
        //商品最多被领取次数
        JSONObject userOrderProductNumRes = omsService.userOrderProductList(info.getImpId(),uid,4,3,info.getProductId());
        if(!userOrderProductNumRes.getString("code").equals("00000")){
            throw new RuntimeException(userOrderProductNumRes.getString("msg"));
        }
        JSONArray userOrderProductNumList = userOrderProductNumRes.getJSONArray("data");
        if(userOrderProductNumList.size()>0){
            for (int i=0;i<userOrderProductNumList.size();i++){
                JSONObject obj = userOrderProductNumList.getJSONObject(i);
                if(obj.getInteger("productId")!=null){
                    long productId = obj.getInteger("productId");
                    long preProductId = info.getProductId();
                    if(productId==preProductId){
                        userOrderProductNum = obj.getIntValue("num");
                    }
                }
            }
        }
        if(userOrderProductNum>=quotaNum){
            throw new RuntimeException(productName+"最多每人领取"+quotaNum+"次");
        }
    }

    @Override
    protected long orderRecord(long uid, FitnessWalkingOrderDTO info) throws Exception {
        return omsService.orderSignInRecord(uid,info);
    }
}
