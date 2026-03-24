package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.imp.micro.service.admin.*;
import com.imp.micro.service.ums.ActivityUserInfoDTO;
import com.imp.micro.service.ums.GetActivityUserInfoReq;
import com.imp.micro.service.ums.GetActivityUserInfoResp;
import com.imp.micro.service.ums.UmsGrpc;
import com.vmp.oms.mapper.ImpOrderChildMapper;
import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.mapper.ImpOrderWhitelistInfoMapper;
import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.pojo.ImpOrderChild;
import com.vmp.oms.pojo.ImpOrderWhitelistInfo;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.utils.NameValidator;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.order.TeamUpCreateDTO;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamPurchaseService extends AbstractOrderProcessor<TeamUpCreateDTO> {
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    private static Logger logger = LoggerFactory.getLogger(TeamPurchaseService.class);
    private final BmsService bmsService;
    private final ImpOrderMapper impOrderMapper;
    private final ImpOrderChildMapper impOrderChildMapper;
    private final ImpOrderWhitelistInfoMapper impOrderWhitelistInfoMapper;
    private final OmsServiceImpl omsService;

    @Autowired
    public TeamPurchaseService(BmsService bmsService, ImpOrderMapper impOrderMapper, ImpOrderChildMapper impOrderChildMapper,ImpOrderWhitelistInfoMapper impOrderWhitelistInfoMapper,OmsServiceImpl omsService) {
        this.bmsService = bmsService;
        this.impOrderMapper = impOrderMapper;
        this.impOrderChildMapper = impOrderChildMapper;
        this.impOrderWhitelistInfoMapper = impOrderWhitelistInfoMapper;
        this.omsService = omsService;
    }

    @Override
    protected void ruleValidate(long uid, TeamUpCreateDTO info) throws JsonProcessingException {
        //校验活动状态
        omsService.teamActivityCheck(info.getImpId());
        //获取拼团模式查活动
        JSONObject child = bmsService.getConfigurationChild(info.getImpId(), info.getOrderId());
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        String whitelistOutMsg = childObject.getString("nonDesignateCustomerMsg");
        int teamType = childObject.getIntValue("teamType");
        int whitelistType = childObject.getIntValue("whitelistType");
        int multipleTimesSwitch = childObject.getIntValue("multipleTimesSwitch");//重复组团开关
        String multipleTimesMsg = childObject.getString("multipleTimesMsg");//重复组团提示
        int multipleHelpSwitch = childObject.getIntValue("multipleHelpSwitch");//重复助力
        String multipleHelpMsg = childObject.getString("multipleHelpMsg");//重复助力提示
        JSONObject rules = childObject.getJSONObject("rules");
        ObjectMapper objectMapper = new ObjectMapper();
        // 将 POJO 对象转换为 JSON 字符串
        String infoStr = objectMapper.writeValueAsString(info);

        if(info.getShareUserId()<=0&&teamType==2){//没有分享人就是开团,且拼团模式是白名单就校验白名单
            //判断用户是否在白名单中,不在就不允许开团
            GetImpWhitelistWithTypeReq.Builder req = GetImpWhitelistWithTypeReq.newBuilder();
            req.setImpId(info.getImpId());
            req.setName(info.getName());
            //脱敏手机号
            GetActivityUserInfoReq.Builder userInfo = GetActivityUserInfoReq.newBuilder();
            userInfo.setAUid(uid);
            GetActivityUserInfoResp userInfoRes = umsBlockingStub.getActivityUserInfo(userInfo.build());
            if(userInfoRes.getCode()!=0){
                throw new RuntimeException(userInfoRes.getMsg());
            }
            ActivityUserInfoDTO.Builder uRes = userInfoRes.getData().toBuilder();
            if(StringUtils.isNullOrBlank(uRes.getPhone())){
                throw new RuntimeException("手机号为空");
            }
            String phone = StringUtils.maskPhoneNumber(uRes.getPhone());
            req.setIdCardNo(phone);
            logger.info("白名单信息入参:姓名:{},手机号:{},用户id:{}",req.getName(),uRes.getPhone(),uid);
            GetImpWhitelistWithTypeResp.Builder whitelist = adminBlockingStub.getImpWhitelistWithType(req.build()).toBuilder();
            if(whitelist.getCode() != 0){
                logger.error("白名单信息:{},姓名:{},手机号:{},用户id:{}",whitelist.getMsg(),req.getName(),uRes.getPhone(),uid);
                throw new RuntimeException(whitelist.getMsg());
            }
            if(whitelist.getDataList().size()<=0){
                logger.error("白名单信息:{},姓名:{},手机号:{},用户id:{}","不存在",req.getName(),uRes.getPhone(),uid);
                //不在白名单中开团弹什么
                throw new RuntimeException(whitelistOutMsg);
            } else {
                for(ImpWhitelistDTO item:whitelist.getDataList()){
                    //有白名单，且没有进行中和已成功的团才能开团
                    List<ImpOrderWhitelistInfo> whitelistInfos = impOrderWhitelistInfoMapper.findOrderListByImpIdAndWhitelistId(item.getImpId(),item.getId());
                    if(whitelistInfos.size()>0){
                        throw new RuntimeException("匹配白名单存在进行中或者已成功的团");
                    }
                }
            }
            String whitelistStr = StringUtils.message2json(whitelist.build());
            logger.info("白名单信息:{}",whitelistStr);
        }
        //参与规则校验，开团及助力资料,商品库存查询
        if(info.getShareUserId()<=0){
            logger.info("拼团订单入参:{}",infoStr);
            if(teamType==2&&whitelistType==1&&(info.getName()==null)){
                throw new RuntimeException("用户提交资料缺失");
            }
            if(info.getAgentActivityId()<=0){
                throw new RuntimeException("邀约活动Id异常");
            }
            //重复开团校验
            if(multipleTimesSwitch==2){//限制重复开团
                //用户该活动是否有成功或者进行中的活动
                List<ImpOrder> active = impOrderMapper.findActiveList(info.getImpId(),uid);
                List<ImpOrder> success = impOrderMapper.findSuccessList(info.getImpId(),uid);
                if(active.size()>0||success.size()>0){
                    throw new RuntimeException(multipleTimesMsg);
                }
            }
            //开团,需要提交资料吗,获取主表rules数据
            JSONObject up = rules.getJSONObject("up");
            int needInfo = up.getIntValue("nendInfo");
            if(needInfo == 1){
                JSONArray formData = up.getJSONArray("data");
                for(int i=0;i<formData.size();i++){
                    JSONObject o = formData.getJSONObject(i);
                    if(o.getIntValue("check")==1&&o.getString("type").equals("name")){
                        if(StringUtils.isNullOrBlank(info.getName())){
                            String name = o.getString("name");
                            throw new RuntimeException("开团{}是必填项"+name);
                        }
                    }
                }
            }
            //校验开团商品类型和库存
            GetImpProductByIdReq.Builder productReq = GetImpProductByIdReq.newBuilder();
            productReq.setProductId(info.getProductId());
            GetImpProductByIdResp productResp = adminBlockingStub.getImpProductById(productReq.build());
            if(productResp.getCode()!=0){
                throw new RuntimeException(productResp.getMsg());
            }
            ImpProductDTO.Builder product = productResp.getData().toBuilder();
            if(product.getPrizeType()!=1){
                throw new RuntimeException("奖品类型错误");
            }
            long qty = product.getQty();
            if(qty<=0){
                throw new RuntimeException("拼团商品库存不足,感谢您的关注!");
            }
        } else {
            logger.info("拼团订单入参:{}",infoStr);
            if(teamType==2&&whitelistType==1&&(info.getName()==null)){
                throw new RuntimeException("用户提交资料缺失");
            }
            //不能给自己助力
            ImpOrder main = impOrderMapper.findOneById(info.getOrderId());
            if(main.getActivityUserId() == uid){
                throw new RuntimeException("不允许给自己助力");
            }
            //重复助力校验
            if(multipleHelpSwitch==2){
                List<ImpOrderChild> num = impOrderChildMapper.findHelpNumByImpIdAndUid(info.getImpId(),uid);
                if(num.size()>0){
                    throw new RuntimeException(multipleHelpMsg);
                }
            }
            //助力,需要提交资料吗
            JSONObject help = rules.getJSONObject("help");
            int needInfo = help.getIntValue("nendInfo");
            Integer checkName = help.getInteger("checkName");
            if(needInfo == 1){
                JSONArray formData = help.getJSONArray("data");
                for(int i=0;i<formData.size();i++){
                    JSONObject o = formData.getJSONObject(i);
                    if(o.getIntValue("check")==1&&o.getString("type").equals("name")){
                        if(StringUtils.isNullOrBlank(info.getName())){
                            String name = o.getString("name");
                            throw new RuntimeException("开团{}是必填项"+name);
                        } else {
                            if(checkName!=null&&checkName==1){//校验名字 1 需要 2 不需要
                                Boolean nameCheckRes = NameValidator.isValidChineseName(info.getName());
                                if(!nameCheckRes){
                                    throw new IllegalArgumentException("请输入您的真实姓名!");
                                }
                            }
                        }
                    }
                }
            }
            //助力奖品校验
            GetImpProductHelpByImpIdReq.Builder productReq = GetImpProductHelpByImpIdReq.newBuilder();
            productReq.setImpId(info.getImpId());
            productReq.setType(2);
            GetImpProductHelpByImpIdResp productResp = adminBlockingStub.getImpProductHelpByImpId(productReq.build());
            if(productResp.getCode()!=0){
                logger.info("助力商品异常:{}",productResp.getMsg());
            }
            ImpProductDTO.Builder product = productResp.getData().toBuilder();
            if(product!=null){
                //是否需要发放
                long qty = product.getQty();
                if(product.getHasHelpPrize()==1&&qty<=0){
                    logger.info("助力商品库存不足:{}",product.getId());
                }
            }
        }
        //最后完成订单逻辑
    }

    @Override
    protected long orderRecord(long uid, TeamUpCreateDTO info) throws Exception {
        return omsService.orderTeamRecord(uid,info);
    }

    @Override
    protected boolean teamPurchaseSwitch() {
        return true;
    }
}
