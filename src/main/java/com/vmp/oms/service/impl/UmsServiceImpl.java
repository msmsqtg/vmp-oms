package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.imp.micro.service.admin.AddConfigurationMainReq;
import com.imp.micro.service.admin.AdminGrpc;
import com.imp.micro.service.admin.GetConfigurationMainInfoReq;
import com.imp.micro.service.admin.GetConfigurationMainInfoResp;
import com.imp.micro.service.ums.*;
import com.vmp.oms.service.UmsService;
import com.vmp.oms.utils.StringUtils;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
public class UmsServiceImpl implements UmsService {
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @Override
    public JSONObject shareUserInfo(long aUid, long shareUserId) throws IllegalArgumentException{
        GetUserInfoReq.Builder aUserReq = GetUserInfoReq.newBuilder();
        aUserReq.setAUid(aUid);
        GetUserInfoResp.Builder aUserRes = umsBlockingStub.getUserInfo(aUserReq.build()).toBuilder();
        if(aUserRes.getCode() != 0){
            throw new IllegalArgumentException(aUserRes.getMsg());
        }
        //通过用户Id找活动id判断是组团还拼团
        UserInfoDTO.Builder userInfo = aUserRes.getData().toBuilder();
        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
        mainReq.setImpId(userInfo.getImpId());
        GetConfigurationMainInfoResp mainRes = adminBlockingStub.getConfigurationMainInfo(mainReq.build());
        if(mainRes.getCode()!=0){
            throw new IllegalArgumentException(mainRes.getMsg());
        }
        AddConfigurationMainReq.Builder main = mainRes.getData().toBuilder();
        int activityType = main.getType();
        String nickname = "",phone = "",photo = "";
        if(activityType == 1){
            //获取分享人
            GetUserInfoReq.Builder shareUserReq = GetUserInfoReq.newBuilder();
            shareUserReq.setAUid(shareUserId);
            GetUserInfoResp.Builder shareUserRes = umsBlockingStub.getUserInfo(shareUserReq.build()).toBuilder();
            if(shareUserRes.getCode() != 0){
                throw new IllegalArgumentException(shareUserRes.getMsg());
            }
            UserInfoDTO.Builder sRes = shareUserRes.getData().toBuilder();
            nickname = sRes.getNickname();
            phone = sRes.getPhone();
            photo = sRes.getProfilePhoto();
            if(StringUtils.isNullOrBlank(nickname) || StringUtils.isNullOrBlank(phone) || StringUtils.isNullOrBlank(photo)){
                throw new IllegalArgumentException("分享人信息不完善");
            }
        } else if (activityType == 2) {
            GetActivityUserInfoReq.Builder shareUserReq = GetActivityUserInfoReq.newBuilder();
            shareUserReq.setAUid(shareUserId);
            GetActivityUserInfoResp.Builder shareUserRes = umsBlockingStub.getActivityUserInfo(shareUserReq.build()).toBuilder();
            if(shareUserRes.getCode() != 0){
                throw new IllegalArgumentException(shareUserRes.getMsg());
            }
            ActivityUserInfoDTO.Builder user = shareUserRes.getData().toBuilder();
            phone = user.getPhone();
        } else if (activityType == 4){
            GetActivityUserInfoReq.Builder userInfoReq = GetActivityUserInfoReq.newBuilder();
            userInfoReq.setAUid(shareUserId);
            GetActivityUserInfoResp.Builder userInfoRes = umsBlockingStub.getActivityUserInfo(userInfoReq.build()).toBuilder();
            if(userInfoRes.getCode()!=0){
                throw new RuntimeException(userInfoRes.getMsg());
            }
            ActivityUserInfoDTO.Builder userInfoData = userInfoRes.getData().toBuilder();
            if(userInfoData!=null){
                if(!StringUtils.isNullOrBlank(userInfoData.getName())){
                    nickname = userInfoData.getName();
                }
                if(!StringUtils.isNullOrBlank(userInfoData.getPhone())){
                    phone = userInfoData.getPhone();
                }
            }
        }
        JSONObject object = new JSONObject();
        object.put("nickname",nickname);
        object.put("phone",phone);
        object.put("photo",photo);
        return object;
    }
}
