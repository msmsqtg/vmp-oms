package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.PageHelper;
import com.imp.micro.service.admin.*;
import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.order.TimedDrawCreateDTO;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;

@Service
public class TimedDrawService extends AbstractOrderProcessor<TimedDrawCreateDTO> {
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    private static Logger logger = LoggerFactory.getLogger(TimedDrawService.class);
    private final BmsService bmsService;
    private final OmsService omsService;
    private final ImpOrderMapper impOrderMapper;

    public TimedDrawService(BmsService bmsService, OmsService omsService, ImpOrderMapper impOrderMapper) {
        this.bmsService = bmsService;
        this.omsService = omsService;
        this.impOrderMapper = impOrderMapper;
    }

    @Override
    protected void ruleValidate(long uid, TimedDrawCreateDTO info) {
        //查活动主表获取活动结束时间
        JSONObject main = bmsService.getConfigurationMain(info.getImpId());
        if(main==null){
            throw new RuntimeException("活动配置主表查询失败");
        }

        JSONObject mainObject = main.getJSONObject("main");
        Timestamp endTime = mainObject.getTimestamp("endTime");
        int impType = main.getIntValue("type");
        //查活动子表,抽奖规则
        JSONObject child = bmsService.getConfigurationChild(info.getImpId(), 0);
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        Integer wxOpenidSwitch = childObject.getInteger("wxOpenidSwitch");//同一微信号是否允许重复，1 不限制 2 限制
        String wxOpenidMsg = childObject.getString("wxOpenidMsg");//重复提示
        Integer userPhoneSwitch = childObject.getInteger("userPhoneSwitch");//同一手机号重复参与，1 不限制 2 限制
        String userPhoneMsg = childObject.getString("userPhoneMsg");//重复提示
        JSONObject rules = childObject.getJSONObject("rules");
        Integer orderType = childObject.getInteger("orderType");//派送方式 按时抽奖
        Timestamp orderOpenTime = childObject.getTimestamp("orderOpenTime");//开奖时间
        Integer prizeDrawMode = childObject.getInteger("prizeDrawMode");//抽奖模式 1 随机抽奖 2 指定的客群抽奖
        Integer designateCustomerType = childObject.getInteger("designateCustomerType");//指定客群类型 抽奖券导入
        //比较活动时间
        int timeResult =  orderOpenTime.compareTo(endTime);
        if(orderType == 1 && timeResult < 0){
            throw new RuntimeException("开奖时间不能早于活动结束时间");
        }
        if(prizeDrawMode==2&&designateCustomerType<=0){
            throw new RuntimeException("客群类型是必填项");
        }
        //同一用户是否可用重复参与,只判断预约记录不管订单状态
        if(wxOpenidSwitch==2){
            Boolean userOrder = impOrderMapper.isUserDrawOrder(info.getImpId(),uid,impType);
            if(!userOrder){
                throw new RuntimeException(wxOpenidMsg);
            }
        }
        //同一手机号是否可用重复参与
        if(userPhoneSwitch==2){
            Boolean phoneOrder = impOrderMapper.isPhoneDrawOrder(info.getImpId(),info.getPhone(),impType);
            if(!phoneOrder){
                throw new RuntimeException(userPhoneMsg);
            }
        }
        //预约信息校验,获取主表rules数据
        JSONObject draw = rules.getJSONObject("draw");
        if(draw!=null){
            int needInfo = draw.getIntValue("needInfo");
            if(needInfo == 1){
                JSONArray formData = draw.getJSONArray("data");
                for(int i=0;i<formData.size();i++){
                    JSONObject o = formData.getJSONObject(i);
                    if(o.getIntValue("check")==1&&o.getString("type").equals("name")){
                        if(StringUtils.isNullOrBlank(info.getName())){
                            String name = o.getString("name");
                            throw new RuntimeException("预约"+name+"是必填项");
                        }
                    }
                    if(o.getIntValue("check")==1&&o.getString("type").equals("mobile")){
                        if(StringUtils.isNullOrBlank(info.getPhone())){
                            String name = o.getString("name");
                            throw new RuntimeException("预约"+name+"是必填项");
                        }
                    }
                    if(o.getIntValue("check")==1&&o.getString("type").equals("agentCode")){
                        if(StringUtils.isNullOrBlank(info.getAgentCode())){
                            String name = o.getString("name");
                            throw new RuntimeException("预约"+name+"是必填项");
                        }
                    }
                }
            }
        }
        //判断券码是否存在
        if(StringUtils.isNullOrBlank(info.getCode())){
            throw new RuntimeException("预约券码是必填项");
        }
        //判断券码有效性
        GetImpCodeInfoByImpIdAndCodeReq.Builder codeReq = GetImpCodeInfoByImpIdAndCodeReq.newBuilder();
        codeReq.setCode(info.getCode());
        codeReq.setImpId(info.getImpId());
        GetImpCodeInfoByImpIdAndCodeResp.Builder codeRes = adminBlockingStub.getImpCodeInfoByImpIdAndCode(codeReq.build()).toBuilder();
        if(codeRes.getCode()!=0){
            throw new RuntimeException(codeRes.getMsg());
        }
        ImpCodeInfoDTO.Builder codeInfo = codeRes.getDataBuilder();
        if(codeInfo.getStatus()==2){
            throw new RuntimeException("当前券码已使用");
        }
        //代理人信息校验
        GetAgentInfoByImpIdCodeAndTypeReq.Builder agentReq = GetAgentInfoByImpIdCodeAndTypeReq.newBuilder();
        agentReq.setImpId(info.getImpId());
        agentReq.setAgentCode(info.getAgentCode());
        agentReq.setType(11);//邀约端关联定时抽奖的类型是11 拼团 10 组团 9
        PageHelper.clearPage();
        GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoByImpIdCodeAndType(agentReq.build()).toBuilder();
        if(agentRes.getCode()!= 0){
            throw new IllegalArgumentException(agentRes.getMsg());
        }
    }

    @Override
    protected long orderRecord(long uid, TimedDrawCreateDTO info) {
        return omsService.orderDrawRecord(uid,info);
    }
}
