package com.vmp.oms.service.impl.h5;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.imp.micro.service.admin.*;
import com.imp.micro.service.ums.*;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.impl.AbstractIndexProcessor;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.TimeTool;
import com.vmp.oms.utils.TimestampConverter;
import com.vmp.oms.utils.h5.IndexReqDTO;
import com.vmp.oms.utils.order.TeamPurOrderProDTO;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;

@Service
public class IndexRunServiceImpl extends AbstractIndexProcessor<IndexReqDTO> {
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    private final OmsService omsService;
    private static final Logger logger = LoggerFactory.getLogger(IndexRunServiceImpl.class);
    ObjectMapper mapper = new ObjectMapper();
    public IndexRunServiceImpl(OmsService omsService) {
        this.omsService = omsService;
    }

    @Override
    protected JSONObject indexContent(long uid, IndexReqDTO info, JSONObject object) {
        try{
            //校验活动类型
            int type = object.getJSONObject("main").getIntValue("type");
            if(type != 4){
                throw new RuntimeException("活动类型异常");
            }
            //个性化信息,可用活力值、累计活力值明细
            GetUserAvailableRunReq.Builder runReq = GetUserAvailableRunReq.newBuilder();
            runReq.setUid(uid);
            GetUserAvailableRunResp.Builder runRes = umsBlockingStub.getUserAvailableRun(runReq.build()).toBuilder();
            if(runRes.getCode()==0){
                UserRunInfoDTO.Builder runData = runRes.getData().toBuilder();
                JSONObject userAccount = new JSONObject();
                userAccount.put("id",runData.getId());
                userAccount.put("activityUserId",runData.getActivityUserId());
                userAccount.put("qty",runData.getQty());
                userAccount.put("total",runData.getTotal());
                object.put("userAccount",userAccount);//可以活力值
            } else {
                logger.error("可用活力值异常:{}",runRes.getMsg());
            }
            //活力值组成部分
            GetUserAvailableRunDetailReq.Builder runDetailReq = GetUserAvailableRunDetailReq.newBuilder();
            runDetailReq.setUid(uid);
            GetUserAvailableRunDetailResp.Builder runDetailRes = umsBlockingStub.getUserAvailableRunDetail(runDetailReq.build()).toBuilder();
            if(runDetailRes.getCode()==0){
                JSONArray userAccountDetail = new JSONArray();
                for (UserAvailableRunDetailDTO item: runDetailRes.getDataList()) {
                    JSONObject accountDetail = new JSONObject();
                    accountDetail.put("accountId",item.getAccountId());
                    accountDetail.put("type",item.getType());
                    accountDetail.put("qty",item.getQty());
                    userAccountDetail.add(accountDetail);
                }
                object.put("userAccountDetail",userAccountDetail);//领取奖品活力值组成
            } else {
                logger.error("活力值明细异常:{}",runDetailRes.getMsg());
            }
            //获取用户身份
            GetUserTypeByUidReq.Builder userTypeReq = GetUserTypeByUidReq.newBuilder();
            userTypeReq.setUid(uid);
            GetUserTypeByUidResp.Builder userTypeRes = umsBlockingStub.getUserTypeByUid(userTypeReq.build()).toBuilder();
            int userType = 0;
            if(userTypeRes.getCode()==0){
                UserTypeInfoDTO.Builder userTypeData = userTypeRes.getDataBuilder();
                userType = userTypeData.getType();
                //获取商品配置
                GetConfigurationDetailInfoReq.Builder detailInfoReq = GetConfigurationDetailInfoReq.newBuilder();
                detailInfoReq.setImpId(info.getImpId());
                GetConfigurationDetailInfoResp.Builder detailInfoRes = adminBlockingStub.getConfigurationDetailInfo(detailInfoReq.build()).toBuilder();
                if(detailInfoRes.getCode()==0){
                    AddConfigurationDetailReq.Builder detailInfoData = detailInfoRes.getDataBuilder();
                    ConfigurationSignRulesBo.Builder signRules = detailInfoData.getSignRules().toBuilder();
                    ConfigurationSignRulesUpBo.Builder configurationBo = ConfigurationSignRulesUpBo.newBuilder();
                    if(userType==1) {
                        configurationBo = signRules.getUp().toBuilder();
                    } else if (userType == 2){
                        configurationBo = signRules.getHelpBuilder();
                    }
                    String goods = StringUtils.message2json(configurationBo.build());
                    JSONObject goodsObject = JSON.parseObject(goods);
                    JSONArray goodsArray = goodsObject.getJSONArray("awards");
                    for(int i =0;i<goodsArray.size();i++){
                        JSONObject obj = goodsArray.getJSONObject(i);
                        if(obj.getInteger("prizeId")>0){
                            //查商品可用库存
                            GetImpProductByIdReq.Builder prizeReq = GetImpProductByIdReq.newBuilder();
                            prizeReq.setProductId(obj.getLongValue("prizeId"));
                            GetImpProductByIdResp.Builder prizeRes = adminBlockingStub.getImpProductById(prizeReq.build()).toBuilder();
                            if(prizeRes.getCode()!=0){
                                throw new RuntimeException(prizeRes.getMsg());
                            }
                            ImpProductDTO prizeData = prizeRes.getData();
                            if(prizeData.getImpId()!=info.getImpId()){
                                throw new RuntimeException("商品与活动不匹配");
                            }
                            obj.put("qty",prizeData.getQty());
                            obj.put("quotaNum",prizeData.getQuotaNum());
                        }
                    }
                    object.put("goods",goodsArray);
                } else {
                    logger.error("首页商品配置异常:{}",detailInfoRes.getMsg());
                }
            }
            //用户手机号和姓名查询
            GetActivityUserInfoReq.Builder userInfoReq = GetActivityUserInfoReq.newBuilder();
            userInfoReq.setAUid(uid);
            GetActivityUserInfoResp.Builder userInfoRes = umsBlockingStub.getActivityUserInfo(userInfoReq.build()).toBuilder();
            if(userInfoRes.getCode()==0){
                ActivityUserInfoDTO.Builder userInfoData = userInfoRes.getDataBuilder();
                JSONObject userInfoObject = new JSONObject();
                if(!StringUtils.isNullOrBlank(userInfoData.getPhone())){
                    userInfoObject.put("phone",userInfoData.getPhone());
                }
                if(!StringUtils.isNullOrBlank(userInfoData.getName())){
                    userInfoObject.put("name",userInfoData.getName());
                }
                userInfoObject.put("id",uid);
                userInfoObject.put("userType",userType);//1团长 2 团员
                object.put("userInfo",userInfoObject);//用户是否授权是否填写资料
            } else {
                logger.error("用户授权信息异常:{}",userInfoRes.getMsg());
            }

            //商品领取状态
            CheckUserSignInStatusByDateReq.Builder signStatusReq = CheckUserSignInStatusByDateReq.newBuilder();
            signStatusReq.setUid(uid);
            long t = TimeTool.getCurrentTimestampInSeconds();
            Timestamp tt = TimeTool.convertLongToTimestamp(t);
            com.google.protobuf.Timestamp ttt = TimestampConverter.toProtobufTimestamp(tt);
            signStatusReq.setTimestamp(ttt);
            CheckUserSignInStatusByDateResp.Builder signStatusResp = umsBlockingStub.checkUserSignInStatusByDate(signStatusReq.build()).toBuilder();
            if(signStatusResp.getCode()==0){
                object.put("signStatus",signStatusResp.getData());//是否打卡 true 打了 false 没打
            } else{
                logger.error("用户打卡状态检查异常:{}",signStatusResp.getMsg());
            }
            //用户订单列表
            List<TeamPurOrderProDTO> reList = omsService.findOrderProListByImpIdAndUid(info.getImpId(),uid);
            String userOrderList = mapper.writeValueAsString(reList);
            JSONArray orderList = JSON.parseArray(userOrderList);
            object.put("orderList",orderList);
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }
}
