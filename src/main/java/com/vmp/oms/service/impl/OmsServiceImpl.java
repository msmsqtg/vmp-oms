package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.imp.micro.service.admin.*;
import com.imp.micro.service.oms.OmsGrpc;
import com.imp.micro.service.oms.TeamUpListReq;
import com.imp.micro.service.oms.TeamUpListResp;
import com.imp.micro.service.ums.*;
import com.vmp.oms.mapper.*;
import com.vmp.oms.pojo.*;
import com.vmp.oms.service.ImpOrderService;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.impl.cron.order.OrderCancelService;
import com.vmp.oms.service.impl.mq.MessageSender;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.dto.InvitationUserInfoForOrderData;
import com.vmp.oms.utils.dto.InvitationUserInfoForOrderDataDto;
import com.vmp.oms.utils.order.*;
import com.vmp.oms.utils.vo.InvitationUserInfoForOrderVo;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class OmsServiceImpl implements OmsService {
    @GrpcClient("vmp-oms")
    OmsGrpc.OmsBlockingStub omsBlockingStub;
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @Resource
    ImpOrderMapper impOrderMapper;
    @Resource
    ImpOrderChildMapper impOrderChildMapper;
    @Resource
    ImpOrderExtInfoMapper impOrderExtInfoMapper;
    private final ImpOrderProductInfoMapper impOrderProductInfoMapper;
    private final ImpOrderWhitelistInfoMapper impOrderWhitelistInfoMapper;
    private final VmpInvOrderMapper vmpInvOrderMapper;
    @Resource
    ImpOrderService orderService;
    private final BmsServiceImpl bmsService;
    private static Logger logger = LoggerFactory.getLogger(OmsServiceImpl.class);
    private final ImpOrderWhitelistInfoMapper whitelistInfoMapper;
    private final OrderCancelService cancelService;
    private final RedisTemplate redisTemplate;
    private final Environment environment;

    public OmsServiceImpl(ImpOrderProductInfoMapper impOrderProductInfoMapper, ImpOrderWhitelistInfoMapper impOrderWhitelistInfoMapper, VmpInvOrderMapper vmpInvOrderMapper, BmsServiceImpl bmsService, ImpOrderWhitelistInfoMapper whitelistInfoMapper, OrderCancelService cancelService, RedisTemplate redisTemplate, Environment environment) {
        this.impOrderProductInfoMapper = impOrderProductInfoMapper;
        this.impOrderWhitelistInfoMapper = impOrderWhitelistInfoMapper;
        this.vmpInvOrderMapper = vmpInvOrderMapper;
        this.bmsService = bmsService;
        this.whitelistInfoMapper = whitelistInfoMapper;
        this.cancelService = cancelService;
        this.redisTemplate = redisTemplate;
        this.environment = environment;
    }

    @Override
    public JSONObject successLeaderList(long impId) throws Exception {
        JSONObject obj = new JSONObject();
        PageHelper.clearPage();
        PageHelper.startPage(1,100);
        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
        mainReq.setImpId(impId);
        GetConfigurationMainInfoResp mainRes = adminBlockingStub.getConfigurationMainInfo(mainReq.build());
        if(mainRes.getCode()!=0){
            throw new Exception(mainRes.getMsg());
        }
        AddConfigurationMainReq.Builder main = mainRes.getData().toBuilder();
        List<ImpOrderChild> orderList = new ArrayList<>();
        if(main.getType() == 1){//组团
            orderList = impOrderChildMapper.findSuccessOrderList(impId);
        } else if (main.getType() == 2) {//拼团
            orderList = impOrderChildMapper.findSuccessOrderList(impId);
            for(int i=0;i<orderList.size();i++){
                ImpOrderChild item = orderList.get(i);
                JSONObject childData = JSON.parseObject(item.getImpChildData());
                JSONObject o = new JSONObject();
                String name = StringUtils.maskLastName(childData.getString("name"));
                o.put("name",name);
                String childStr = o.toJSONString();
                item.setImpChildData(childStr);
            }
            //加上团长的
            List<ImpOrder> mainList = impOrderMapper.findImpSuccessList(impId);
            for(ImpOrder item:mainList){
                JSONObject mainData = JSON.parseObject(item.getImpMainData());
                ImpOrderChild child = new ImpOrderChild();
                JSONObject o = new JSONObject();
                String name = StringUtils.maskLastName(mainData.getString("name"));
                o.put("name",name);
                String childData = o.toJSONString();
                child.setImpChildData(childData);
                orderList.add(child);
            }
        } else if (main.getType() == 3) {
            List<ImpOrder> mainList = impOrderMapper.findListByImpId(impId);
            for(ImpOrder item:mainList){
                JSONObject mainData = JSON.parseObject(item.getImpMainData());
                ImpOrderChild child = new ImpOrderChild();
                JSONObject o = new JSONObject();
                String name = StringUtils.maskLastName(mainData.getString("name"));
                o.put("name",name);
                String childData = o.toJSONString();
                child.setImpChildData(childData);
                orderList.add(child);
            }
        } else if (main.getType() == 4) {//健步走
            GetUserSignRecordByImpIdReq.Builder signReq = GetUserSignRecordByImpIdReq.newBuilder();
            signReq.setImpId(impId);
            GetUserSignRecordByImpIdResp.Builder signRes = umsBlockingStub.getUserSignRecordByImpId(signReq.build()).toBuilder();
            if(signRes.getCode()!=0){
                throw new RuntimeException(signRes.getMsg());
            }
            List<UserSignRecordDTO> list = signRes.getDataList();
            for (UserSignRecordDTO item:
                 list) {
                ImpOrderChild child = new ImpOrderChild();
                JSONObject o = new JSONObject();
                if(!StringUtils.isNullOrBlank(item.getName())){
                    String name = StringUtils.maskLastName(item.getName());
                    o.put("name",name);
                }
                if(!StringUtils.isNullOrBlank(item.getPhone())){
                    String phone = StringUtils.maskPhoneNumber(item.getPhone());
                    o.put("phone",phone);
                }
                if(item.getCreateTime()!=null){
                    Timestamp t = TimestampConverter.toSqlTimestamp(item.getCreateTime());
                    long timeLong = TimeTool.convertTimestampToLong(t);
                    int timeDesc = TimeTool.checkTimestampWithinFiveMinutes(timeLong);
                    o.put("remark",timeDesc+"分钟前打卡成功");
                }
                String childData = o.toJSONString();
                child.setImpChildData(childData);
                orderList.add(child);
            }
        }
        PageInfo<ImpOrderChild>  oList = new PageInfo<>(orderList);
        List<ImpOrderChild> rList = oList.getList();
        JSONArray ob = JsonUtils.listToJsonArray(rList);
        obj.put("pages",oList.getPages());
        obj.put("total",oList.getTotal());
        obj.put("pageSize",oList.getPageSize());
        obj.put("pageNum",oList.getPageNum());
        obj.put("data",ob);
        return obj;
    }

    @Override
    public JSONObject findImpOrderList(Integer impId,String nickname, String phone, String agentCode,String agentOpenid,List<String> agentOrgNames, Integer status,Integer activityUserId, String orderNo, String startTime, String endTime,Integer pageIndex,Boolean export,Integer pageSize) {
        JSONObject obj = new JSONObject();
        if(export!=null&&export){
            //导出
            List<ImpOrder> mainList = impOrderMapper.findImpOrderList(impId,nickname,phone,agentCode,agentOpenid,agentOrgNames,status,activityUserId,orderNo,startTime,endTime);
            JSONArray ob = JsonUtils.listToJsonArray(mainList);
            obj.put("data",ob);
            return obj;
        } else {
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            List<ImpOrder> mainList = impOrderMapper.findImpOrderList(impId,nickname,phone,agentCode,agentOpenid,agentOrgNames,status,activityUserId,orderNo,startTime,endTime);
            PageInfo<ImpOrder> oList = new PageInfo<>(mainList);
            List<ImpOrder> rList = oList.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            obj.put("pages",oList.getPages());
            obj.put("total",oList.getTotal());
            obj.put("pageSize",oList.getPageSize());
            obj.put("pageNum",oList.getPageNum());
            obj.put("data",ob);
            return obj;
        }
    }

    @Override
    public JSONObject findImpChildOrderList(Integer impId,String nickname, String phone, String agentCode, Integer status, String orderNo, String startTime, String endTime,String sharePhone,Integer pageIndex,Integer pageSize) {
        JSONObject obj = new JSONObject();
        PageHelper.clearPage();
        PageHelper.startPage(pageIndex,pageSize);
        List<ImpOrderChild> mainList = impOrderChildMapper.findImpChildOrderList(impId,nickname,phone,agentCode,status,orderNo,startTime,endTime,sharePhone);
        PageInfo<ImpOrderChild> oList = new PageInfo<>(mainList);
        List<ImpOrderChild> rList = oList.getList();
        JSONArray ob = JsonUtils.listToJsonArray(rList);
        obj.put("pages",oList.getPages());
        obj.put("total",oList.getTotal());
        obj.put("pageSize",oList.getPageSize());
        obj.put("pageNum",oList.getPageNum());
        obj.put("data",ob);
        return obj;
    }

    @Override
    public JSONObject findImpProductList(Integer impId, String phone, String agentCode,List<String> agentNames,Integer status, String orderNo, String startTime, String endTime, String productName, Integer pageIndex,Boolean export,Integer pageSize) {
        if(export!=null&&export){
            JSONObject obj = new JSONObject();
            List<ImpOrderProductInfo> mainList = impOrderProductInfoMapper.findImpProductList(impId,phone,agentCode,agentNames,status,orderNo,startTime,endTime,productName);
            JSONArray ob = JsonUtils.listToJsonArray(mainList);
            obj.put("data",ob);
            return obj;
        } else {
            JSONObject obj = new JSONObject();
            if(pageIndex<=0){
                pageIndex = 1;
            }
            if(pageSize<=0){
                pageSize = 10;
            }
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            List<ImpOrderProductInfo> mainList = impOrderProductInfoMapper.findImpProductList(impId,phone,agentCode,agentNames,status,orderNo,startTime,endTime,productName);
            PageInfo<ImpOrderProductInfo> oList = new PageInfo<>(mainList);
            List<ImpOrderProductInfo> rList = oList.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            obj.put("pages",oList.getPages());
            obj.put("total",oList.getTotal());
            obj.put("pageSize",oList.getPageSize());
            obj.put("pageNum",oList.getPageNum());
            obj.put("data",ob);
            return obj;
        }
    }

    @Override
    public JSONObject findImpProductListTypeTwo(Integer impId,Integer impType, String phone, String agentCode, List<String> agentNames, Integer status, String orderNo, String startTime, String endTime,Integer writeOffStatus, String productName,Integer productType,Integer exchangeStatus,String exchangeNo, Integer pageIndex,Boolean export, Integer pageSize) {
        if(export!=null&&export){
            JSONObject obj = new JSONObject();
            List<ImpOrderProductInfo> mainList = impOrderProductInfoMapper.findImpProductListTypeTwo(impId,impType,phone,agentCode,agentNames,status,orderNo,startTime,endTime,writeOffStatus,productName,productType,exchangeStatus,exchangeNo);
            JSONArray ob = JsonUtils.listToJsonArray(mainList);
            obj.put("data",ob);
            return obj;
        } else {
            JSONObject obj = new JSONObject();
            if(pageIndex<=0){
                pageIndex = 1;
            }
            if(pageSize<=0){
                pageSize = 10;
            }
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            List<ImpOrderProductInfo> mainList = impOrderProductInfoMapper.findImpProductListTypeTwo(impId,impType,phone,agentCode,agentNames,status,orderNo,startTime,endTime,writeOffStatus,productName,productType,exchangeStatus,exchangeNo);
            PageInfo<ImpOrderProductInfo> oList = new PageInfo<>(mainList);
            List<ImpOrderProductInfo> rList = oList.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            obj.put("pages",oList.getPages());
            obj.put("total",oList.getTotal());
            obj.put("pageSize",oList.getPageSize());
            obj.put("pageNum",oList.getPageNum());
            obj.put("data",ob);
            return obj;
        }
    }

    @Override
    public JSONObject findImpChildOrderDetail(long mainId, Integer pageIndex, Integer pageSize) {
        JSONObject obj = new JSONObject();
        PageHelper.clearPage();
        PageHelper.startPage(pageIndex,pageSize);
        List<ImpOrderChild> mainList = impOrderChildMapper.findImpListByMainId(mainId);
        PageInfo<ImpOrderChild> oList = new PageInfo<>(mainList);
        List<ImpOrderChild> rList = oList.getList();
        JSONArray ob = JsonUtils.listToJsonArray(rList);
        obj.put("pages",oList.getPages());
        obj.put("total",oList.getTotal());
        obj.put("pageSize",oList.getPageSize());
        obj.put("pageNum",oList.getPageNum());
        obj.put("data",ob);
        return obj;
    }

    @Override
    public JSONObject findImpLeaderListForAgent(long impId, String agentOpenid,long status,Integer pageIndex,Integer pageSize) throws Exception {
        JSONObject obj = new JSONObject();
        PageHelper.clearPage();
        ImpOrderExtInfo agent = impOrderExtInfoMapper.findOneByImpIdAndAgentId(impId,agentOpenid,1);
        if(agent==null){
            logger.error("代理人在活动:{},中暂无订单:{}",impId,agentOpenid);
            JSONObject o = new JSONObject();
            obj.put("data",o);
            return obj;
        }
        TeamUpListReq.Builder req = TeamUpListReq.newBuilder();
        req.setImpId(impId);
        req.setAgentOpenid(agent.getAgentOpenid());
        req.setPageIndex(pageIndex);
        req.setPageSize(pageSize);
        req.setStatus(status);
        TeamUpListResp.Builder res = omsBlockingStub.getLeaderList(req.build()).toBuilder();
        if(res.getCode()!= 0){
            throw new Exception(res.getMsg());
        }
        String mainStr = StringUtils.message2json(res.build());
        JSONObject mainObj = JSON.parseObject(mainStr);
        obj.put("data",mainObj);
        return obj;
    }

    @Override
    public JSONObject xboxUserTeamUpInfo(String openid) throws Exception {
        JSONObject obj = new JSONObject();
        //查用户信息和对应活动
        GetActivityUserInfoByOpenidReq.Builder r = GetActivityUserInfoByOpenidReq.newBuilder();
        r.setOpenid(openid);
        GetActivityUserInfoResp.Builder b = umsBlockingStub.getActivityUserInfoByOpenid(r.build()).toBuilder();
        if(b.getCode()!=0){
            throw new Exception(b.getMsg());
        }
        ActivityUserInfoDTO.Builder data = b.getData().toBuilder();
        long aUid = data.getId();
        long impId = data.getImpId();
        //查组团成功的,查助力成功的
        List<ImpOrder> leaderList = impOrderMapper.findSuccessList(impId,aUid);
        //如果开启了集福，只有团长可以免登到盲盒
        AddConfigurationDetailReq detailConfig = getDetailConfig(impId,1);
        logger.info("集福模式下，只有团长可以免登到盲盒!{},配置值{}",leaderList,detailConfig.getFuCardsSwitch());
        List<ImpOrderChild> memberList = new ArrayList<>();
        if (detailConfig.getFuCardsSwitch() == 2) {
            //只有团长可以免登到盲盒
            if(leaderList.size()<=0){
                throw new IllegalArgumentException("集福模式下，只有团长可以免登到盲盒!");
            }
        } else {
            memberList = impOrderChildMapper.findSuccessList(impId,aUid);
        }
        //返回活动id
        Set<Integer> impIdArr = new HashSet<>();
        for(int i=0;i<leaderList.size();i++){
            impIdArr.add((int) leaderList.get(i).getImpId());
        }
        for(int j=0;j<memberList.size();j++){
            ImpOrder main = impOrderMapper.findOneById(memberList.get(j).getMainId());
            impIdArr.add((int) main.getImpId());
        }
        JSONArray impIds = (JSONArray) JSON.toJSON(impIdArr);
        obj.put("data",impIds);
        return obj;
    }

    private AddConfigurationDetailReq getDetailConfig(long impId, long orderId) {
        GetConfigurationDetailInfoReq detailReq = GetConfigurationDetailInfoReq.newBuilder()
                .setImpId(impId)
                .setOrderId(orderId)
                .build();
        GetConfigurationDetailInfoResp detailResp = adminBlockingStub.getConfigurationDetailInfo(detailReq);
        if (detailResp.getCode() != 0) {
            throw new IllegalArgumentException(detailResp.getMsg());
        }
        return detailResp.getData();
    }

    @Override
    public void impOrderStatusCheck(long impId, long mainId) {
        //查主表id,查活动状态
        PageHelper.clearPage();
        //判断团的状态 long impId, ImpOrder main
        ImpOrder orderNumberInfo = impOrderMapper.findOneById(mainId);
        if(orderNumberInfo == null){
            throw new IllegalArgumentException("订单不存在!");
        }
        TeamUpListDTO mStatus = orderService.getTeamUpDetail(impId,orderNumberInfo);
        if(mStatus.getStatus()==2){
            throw new IllegalArgumentException("该团已失效，助力失败!");
        }
        if(mStatus.getStatus()==3){
            throw new IllegalArgumentException("该团已组团成功，助力失败!");
        }
    }

    @Override
    public JSONObject findOrderProductInfoByMainIdChildId(long mainId, long childId) throws Exception {
        JSONObject obj = new JSONObject();
        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainIdChildId(mainId, childId);
        if(productInfo==null){
            throw new Exception("助力奖品信息查询失败");
        }
        ObjectMapper objectMapper = new ObjectMapper();
        String jsonString = objectMapper.writeValueAsString(productInfo);
        obj.put("data",jsonString);
        return obj;
    }

    @Override
    public List<TeamPurOrderProDTO> findOrderProListByImpIdAndUid(long impId, long uid) {
        List<ImpOrderProductInfo> productInfos = impOrderProductInfoMapper.findListByImpIdUid(impId,uid);
        List<TeamPurOrderProDTO> res = new ArrayList<>();
        for(ImpOrderProductInfo item:productInfos){
            if(item.getShipSwitch()!=2){
                continue;//不发放不展示
            }
            TeamPurOrderProDTO data = new TeamPurOrderProDTO();
            data.setId(item.getId());
            data.setProductId(item.getProductId());
            if(!StringUtils.isNullOrBlank(item.getProductImg())){
                data.setProductImg(item.getProductImg());
            }
            if(!StringUtils.isNullOrBlank(item.getProductName())){
                data.setProductName(item.getProductName());
            }
            if(item.getCreateTime()!=null){
                String createTime = TimeTool.timestampToString(item.getCreateTime());
                data.setCreateTime(createTime);
            }
            data.setProductType((int) item.getProductType());
            data.setExchangeStatus((int) item.getExchangeStatus());
            if(item.getProductType()==2){
                String start = "",startStr = "",end = "",endStr = "";
                if(item.getValidityPeriodStart()!=null){
                    start = TimeTool.timestampToStringDate(item.getValidityPeriodStart());
                    startStr = TimeTool.timestampToString(item.getValidityPeriodStart());
                    data.setValidityPeriodStart(start);
                }
                if(item.getValidityPeriodEnd()!=null){
                    end = TimeTool.timestampToStringDate(item.getValidityPeriodEnd());
                    endStr = TimeTool.timestampToString(item.getValidityPeriodEnd());
                    data.setValidityPeriodEnd(end);
                }
                //兑换状态
                int exchangeStatus = TimeTool.getFinalRedemptionStatus(data.getExchangeStatus(),startStr,endStr);
                data.setExchangeStatus(exchangeStatus);
            }

            //查订单编号
            ImpOrder main = impOrderMapper.findOneById(item.getMainId());
            if(!StringUtils.isNullOrBlank(main.getOrderNo())){
                data.setOrderNo(main.getOrderNo());
            }
            data.setWriteOffStatus((int) item.getWriteOffStatus());
            if(item.getWriteOffTime()!=null){
                String writeOffTime = TimeTool.timestampToString(item.getWriteOffTime());
                data.setWriteOffTime(writeOffTime);
            }
            data.setWriteOffUrl(item.getWriteOffNo());
            if(item.getProductImpType() == 1 && main.getImpType()==2&&main.getStatus()!=3){
                continue;
            }
            res.add(data);
        }
        return res;
    }

    @Override
    public JSONObject findOrderProInfoById(long id,long uid,String requestNo) throws Exception {
        JSONObject obj = new JSONObject();
        PageHelper.clearPage();
        logger.info("订单信息,id:{},用户id:{},请求号:{}",id,uid,requestNo);
        ImpOrderProductInfo item = impOrderProductInfoMapper.findOneById(id);
        if(item==null){
            throw new Exception("订单奖品不存在");
        }
        if(item.getActivityUserId()!=uid){
            throw new Exception("用户与订单不匹配");
        }
        TeamPurOrderProDetailDTO data = new TeamPurOrderProDetailDTO();
        data.setId(item.getId());
        data.setWriteOffType((int) item.getWriteOffType());
        if(!StringUtils.isNullOrBlank(item.getProductImg())){
            data.setProductImg(item.getProductImg());
        }
        if(!StringUtils.isNullOrBlank(item.getProductName())){
            data.setProductName(item.getProductName());
        }
        if(item.getCreateTime()!=null){
            String createTime = TimeTool.timestampToString(item.getCreateTime());
            data.setCreateTime(createTime);
        }
        PageHelper.clearPage();
        //查订单编号
        ImpOrder main = impOrderMapper.findOneById(item.getMainId());
        if(!StringUtils.isNullOrBlank(main.getOrderNo())){
            data.setOrderNo(main.getOrderNo());
        }
        data.setNum(item.getNum());
        if(item.getDeliveryTime()!=null){
            String deliverytime = TimeTool.timestampToString(item.getDeliveryTime());
            data.setDeliveryTime(deliverytime);
        }
        data.setProductPrice((int) item.getProductPrice());
        data.setSalePrice((int) item.getSalePrice());
        PageHelper.clearPage();
        //查代理人
        ImpOrderExtInfo ext = impOrderExtInfoMapper.findOneByMainId(item.getMainId());
        if(!StringUtils.isNullOrBlank(ext.getAgentName())){
            data.setAgentName(ext.getAgentName());
        }
        if(!StringUtils.isNullOrBlank(ext.getAgentPhone())){
            data.setAgentPhone(ext.getAgentPhone());
        }
        data.setWriteOffStatus((int) item.getWriteOffStatus());
        if(item.getWriteOffTime()!=null){
            String writeOffTime = TimeTool.timestampToString(item.getWriteOffTime());
            data.setWriteOffTime(writeOffTime);
        }
        data.setWriteOffUrl(item.getWriteOffNo());
        //如果是拜访签到核销就获取核销码过期时间
        if(item.getWriteOffType()==2&&!StringUtils.isNullOrBlank(requestNo)){
            String writeOffExpiryTime = "order:sign:expiry:time:request:"+requestNo;
            Boolean cacheStatus = redisTemplate.hasKey(writeOffExpiryTime);
            if(cacheStatus){
                String result = redisTemplate.opsForValue().get(writeOffExpiryTime).toString();
                long resultLong = Long.parseLong(result);
                long currentTime = TimeTool.getCurrentTimestampInSeconds();
                long expiryTime = resultLong - currentTime;
                data.setWriteOffExpiryTime(expiryTime);
            }
        }
        obj.put("data",data);
        return obj;
    }

    @Override
    public List<TeamPurOrderAgentDTO> findOrderProListByImpIdAndAgentOpenid(long impId, String agentOpenid, int writeOffStatus) {
        List<ImpOrderProductInfo> productInfos = impOrderProductInfoMapper.findListByImpIdAgentOpenid(impId,agentOpenid,writeOffStatus);
        List<TeamPurOrderAgentDTO> res = new ArrayList<>();
        for(ImpOrderProductInfo item:productInfos){
            TeamPurOrderAgentDTO data = new TeamPurOrderAgentDTO();
            data.setId(item.getId());
            if(!StringUtils.isNullOrBlank(item.getProductImg())){
                data.setProductImg(item.getProductImg());
            }
            if(!StringUtils.isNullOrBlank(item.getProductName())){
                data.setProductName(item.getProductName());
            }
            if(item.getCreateTime()!=null){
                String createTime = TimeTool.timestampToString(item.getCreateTime());
                data.setCreateTime(createTime);
            }
            data.setWriteOffType((int) item.getWriteOffType());
            //查订单编号
            ImpOrder main = impOrderMapper.findOneById(item.getMainId());
            if(!StringUtils.isNullOrBlank(main.getOrderNo())){
                data.setOrderNo(main.getOrderNo());
            }

            if(item.getProductImpType()==1&&main.getStatus()!=3){//组团商品不成功，不展示
                continue;
            }
            if(item.getChildId()<=0){
                //开团到主表取
                if(!StringUtils.isNullOrBlank(main.getUserPhone())){
                    data.setPhone(main.getUserPhone());
                }
                if(!StringUtils.isNullOrBlank(main.getImpMainData())){
                    JSONObject o = JSON.parseObject(main.getImpMainData());
                    String name = o.getString("name");
                    data.setName(name);
                }
                //子表找分享人信息
                List<ImpOrderChild> children = impOrderChildMapper.findByMainId(main.getId());
                if(children!=null&&children.size()>0){
                    for (ImpOrderChild child:children
                         ) {
                        if(!StringUtils.isNullOrBlank(child.getShareUserPhone())){
                            data.setShareUserPhone(child.getShareUserPhone());
                        }
                        if(!StringUtils.isNullOrBlank(child.getShareUserNickname())){
                            data.setShareUserName(child.getShareUserNickname());
                        }
                    }
                }
            } else {
                //助力到子表取
                ImpOrderChild child = impOrderChildMapper.findOneById(item.getChildId());
                if(!StringUtils.isNullOrBlank(child.getUserPhone())){
                    data.setPhone(child.getUserPhone());
                }
                if(!StringUtils.isNullOrBlank(child.getImpChildData())){
                    JSONObject o = JSON.parseObject(child.getImpChildData());
                    String name = o.getString("name");
                    data.setName(name);
                }
            }

            data.setWriteOffStatus((int) item.getWriteOffStatus());
            if(item.getWriteOffTime()!=null){
                String writeOffTime = TimeTool.timestampToString(item.getWriteOffTime());
                data.setWriteOffTime(writeOffTime);
            }
            if(!StringUtils.isNullOrBlank(item.getWriteOffNo())){
                data.setWriteOffUrl(item.getWriteOffNo());
            }
            res.add(data);
        }
        return res;
    }

    @Override
    public TeamPurOrderAgentDTO findOrderProInfoByImpIdAndOrderId(long impId, long orderId) {
        PageHelper.clearPage();
        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOrderProInfoByImpIdAndOrderId(impId,orderId);
        if(productInfo==null){
            throw new RuntimeException("订单数据异常");
        }
        TeamPurOrderAgentDTO data = new TeamPurOrderAgentDTO();
        data.setId(productInfo.getId());//商品表id
        if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
            data.setProductImg(productInfo.getProductImg());
        }
        if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
            data.setProductName(productInfo.getProductName());
        }
        if(productInfo.getCreateTime()!=null){
            String createTime = TimeTool.timestampToString(productInfo.getCreateTime());
            data.setCreateTime(createTime);
        }
        data.setWriteOffType((int) productInfo.getWriteOffType());
        //查订单编号
        ImpOrder main = impOrderMapper.findOneById(productInfo.getMainId());
        if(!StringUtils.isNullOrBlank(main.getOrderNo())){
            data.setOrderNo(main.getOrderNo());
        }
        if(!StringUtils.isNullOrBlank(main.getUserPhone())){
            data.setPhone(main.getUserPhone());
        }
        if(!StringUtils.isNullOrBlank(main.getImpMainData())){
            JSONObject o = JSON.parseObject(main.getImpMainData());
            String name = o.getString("name");
            data.setName(name);
        }
        //子表找分享人信息
        List<ImpOrderChild> children = impOrderChildMapper.findByMainId(main.getId());
        if(children!=null&&children.size()>0){
            for (ImpOrderChild child:children
            ) {
                if(!StringUtils.isNullOrBlank(child.getShareUserPhone())){
                    data.setShareUserPhone(child.getShareUserPhone());
                }
                if(!StringUtils.isNullOrBlank(child.getShareUserNickname())){
                    data.setShareUserName(child.getShareUserNickname());
                }
            }
        }
        data.setWriteOffStatus((int) productInfo.getWriteOffStatus());
        if(productInfo.getWriteOffTime()!=null){
            String writeOffTime = TimeTool.timestampToString(productInfo.getWriteOffTime());
            data.setWriteOffTime(writeOffTime);
        }
        if(!StringUtils.isNullOrBlank(productInfo.getWriteOffNo())){
            data.setWriteOffUrl(productInfo.getWriteOffNo());
        }
        //查二维码有效时间
        GetInvitationConfigurationInfoByImpIdReq.Builder invitationReq = GetInvitationConfigurationInfoByImpIdReq.newBuilder();
        invitationReq.setImpId(impId);
        invitationReq.setType(12);//健步走
        GetInvitationConfigurationInfoByImpIdResp.Builder invitationRes = adminBlockingStub.getInvitationConfigurationInfoByImpId(invitationReq.build()).toBuilder();
        if(invitationRes.getCode()!=0){
            throw new RuntimeException(invitationRes.getMsg());
        }
        String invitationInfoData = invitationRes.getData();
        long signTypeTwoTime = 0;
        if(!StringUtils.isNullOrBlank(invitationInfoData)){
            JSONObject invitationData = JSON.parseObject(invitationInfoData);
            int signInStatus = invitationData.getIntValue("signInStatus");//签到核销是否开启 0 未开启 1 开启
            int isVisitSignIn = invitationData.getIntValue("isVisitSignIn");//拜访签到是否开启  0 未开启 1 开启
            if(signInStatus==0&&isVisitSignIn==1){
                signTypeTwoTime = invitationData.getIntValue("qrcodeValidity");//签收码有效期（单位秒）
            }
        }
        data.setWriteOffExpiryTime((int) signTypeTwoTime);
        String requestNo = "WO"+ (new SnowflakeIdGenerator(5)).nextId();
        String writeOffExpiryTime = "order:sign:expiry:time:request:"+requestNo;
        long writeOffExpiryTmeLong = TimeTool.addSecondsToCurrentTimestamp(signTypeTwoTime);
        redisTemplate.opsForValue().set(writeOffExpiryTime,writeOffExpiryTmeLong);
        redisTemplate.expire(writeOffExpiryTime,6, TimeUnit.HOURS);
        data.setRequestNo(requestNo);
        //重置二维码,添加请求号传递二维码有效时间用
        if(!StringUtils.isNullOrBlank(data.getWriteOffUrl())){
            String wou = data.getWriteOffUrl() + "&requestNo="+requestNo;
            data.setWriteOffUrl(wou);
        }
        return data;
    }

    @Override
    public JSONObject syncWriteOffNo(WriteOffNoSyncDTO req) throws Exception {
        JSONObject object = new JSONObject();
        logger.info("同步的核销信息:{}",req);
        //查下活动id是否正确
        GetConfigurationMainInfoReq.Builder builder = GetConfigurationMainInfoReq.newBuilder();
        builder.setImpId(req.getImpId());
        GetConfigurationMainInfoResp res = adminBlockingStub.getConfigurationMainInfo(builder.build());
        if(res.getCode()!=0){
            throw new Exception(res.getMsg());
        }
        AddConfigurationMainReq.Builder main = res.getData().toBuilder();
        if(main==null){
            throw new Exception("活动非法");
        }
        //先找到对应的记录再修改
        ImpOrderProductInfo productInfo = new ImpOrderProductInfo();
        if(req.getUserType()==1){
            //团长
            productInfo = impOrderProductInfoMapper.findOneByMainId(req.getOrderId());
        } else if (req.getUserType() == 2){
            //团员
            productInfo = impOrderProductInfoMapper.findOneByChildId(req.getOrderId());
        }
        if(!StringUtils.isNullOrBlank(req.getSignNo())){
            productInfo.setWriteOffNo(req.getSignNo());
        }
        if(!StringUtils.isNullOrBlank(req.getSignUserPhone())){
            productInfo.setWriteOffPhone(req.getSignUserPhone());
        }
        if(req.getSignStatus()>0){
            productInfo.setWriteOffStatus(2);
            long t = TimeTool.getNowTimestamp();
            Timestamp tt = TimeTool.convertLongToTimestamp(t);
            productInfo.setWriteOffTime(tt);
        }
        impOrderProductInfoMapper.update(productInfo);
        object.put("id",productInfo.getId());
        return object;
    }

    @Override
    public void teamPurchaseHelpCheck(long impId, long uid,long orderId) {
        //活动状态校验
        teamActivityCheck(impId);
        //订单
        ImpOrder mOrder = impOrderMapper.findOneById(orderId);
        if(mOrder.getStatus()==2){
            throw new IllegalArgumentException("该团已失效，助力失败!");
        }
        if(mOrder.getStatus()==3){
            throw new IllegalArgumentException("该团已组团成功，助力失败!");
        }
        //是否助力过
        List<ImpOrderChild> list = impOrderChildMapper.findHelpNumByImpIdAndUid(impId,uid);
        //是否允许重复助力
        JSONObject child = bmsService.getConfigurationChild(impId,orderId);
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        int multipleHelpSwitch = childObject.getIntValue("multipleHelpSwitch");//重复助力
        String multipleHelpMsg = childObject.getString("multipleHelpMsg");//重复助力提示
        if(multipleHelpSwitch==2&&list.size()>0){
            throw new RuntimeException(multipleHelpMsg);
        }
    }

    @Override
    public void teamPurchaseUpCheck(long impId, long uid, long productId) {
        //活动状态校验
        teamActivityCheck(impId);
        //组团资格校验
        JSONObject child = bmsService.getConfigurationChild(impId,1);
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        int multipleTimesSwitch = childObject.getIntValue("multipleTimesSwitch");//重复组团开关
        String multipleTimesMsg = childObject.getString("multipleTimesMsg");//重复组团提示
        //用户
        List<ImpOrder> listSuccess = impOrderMapper.findSuccessList(impId,uid);
        List<ImpOrder> listActive = impOrderMapper.findActiveList(impId,uid);
        if(multipleTimesSwitch==2&&(listSuccess.size()>0||listActive.size()>0)){
            throw new RuntimeException(multipleTimesMsg);
        }
        //检查商品
        //商品表查询
        GetImpProductByIdReq.Builder productReq = GetImpProductByIdReq.newBuilder();
        productReq.setProductId(productId);
        GetImpProductByIdResp productResp = adminBlockingStub.getImpProductById(productReq.build());
        if(productResp.getCode()!=0){
            throw new IllegalArgumentException(productResp.getMsg());
        }
        ImpProductDTO.Builder product = productResp.getData().toBuilder();
        if(product.getQty()<=0){
            throw new RuntimeException("开团商品库存不足");
        }
    }

    @Override
    public void teamActivityCheck(long impId) {
        //获取活动信息
        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
        mainReq.setImpId(impId);
        PageHelper.clearPage();
        GetConfigurationMainInfoResp.Builder main = adminBlockingStub.getConfigurationMainInfo(mainReq.build()).toBuilder();
        if(main.getCode()!=0){
            throw new IllegalArgumentException(main.getMsg());
        }
        AddConfigurationMainReq.Builder mainRes = main.getData().toBuilder();
        //获取活动开始结束时间,获取活动状态 1 未开始 2 进行中 4 已结束 5 已暂停 6 已删除
        String startTime = mainRes.getStartTime();
        String endTime = mainRes.getEndTime();
        int status = TimeTool.validateActivityTime(startTime,endTime);
        int mainStatus = mainRes.getStatus();
        //先判断表中状态 1 未开始 4 已结束 5 已暂停 6 已删除 都不能组团
        int[] forbiddenStatus = {1, 4, 5, 6};
        if(ArrayUtils.contains(status,forbiddenStatus)||ArrayUtils.contains(mainStatus,forbiddenStatus)){
            int[] timeStatus = {1, 4};
            if(ArrayUtils.contains(status,timeStatus)){
                String msg="";
                if(status==1){
                    msg = "活动未开始";
                } else if(status==4){
                    msg = "活动已结束";
                }
                throw new IllegalArgumentException(msg);
            }
            int[] adminStatus = {5, 6};
            if(ArrayUtils.contains(mainStatus,adminStatus)){
                String msg="";
                if(mainStatus == 5){
                    msg = "活动已暂停";
                } else if (mainStatus == 6) {
                    msg = "活动已删除";
                }
                throw new IllegalArgumentException(msg);
            }
        }
    }

    @Override
    public JSONObject activityCodeCheck(long impId,String code) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            GetImpCodeInfoByImpIdAndCodeReq.Builder codeReq = GetImpCodeInfoByImpIdAndCodeReq.newBuilder();
            codeReq.setCode(code);
            codeReq.setImpId(impId);
            GetImpCodeInfoByImpIdAndCodeResp.Builder codeRes = adminBlockingStub.getImpCodeInfoByImpIdAndCode(codeReq.build()).toBuilder();
            if(codeRes.getCode()!=0){
                throw new RuntimeException(codeRes.getMsg());
            }
            ImpCodeInfoDTO.Builder codeInfo = codeRes.getDataBuilder();
            if(codeInfo.getStatus()==2){
                throw new RuntimeException("券码已使用");
            }
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    @Transactional(rollbackFor = {SQLException.class, Exception.class,RuntimeException.class})
    public JSONObject orderDelivery(long impId, long mainId) throws Exception {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        //找到订单状态及对应券码
        ImpOrder main = impOrderMapper.findOneById(mainId);
        if(main.getImpId()!=impId){
            throw new RuntimeException("订单与活动不匹配");
        }
        if(main.getStatus()!=1){
            throw new RuntimeException("订单状态异常");
        }
        ImpOrderProductInfo codeInfo = impOrderProductInfoMapper.findOneByMainId(mainId);
        if(codeInfo==null){
            throw new RuntimeException("预约订单不存在");
        }
        if(StringUtils.isNullOrBlank(codeInfo.getCode())){
            throw new RuntimeException("券码不存在");
        }
        String code = codeInfo.getCode();
        //查抽奖模式
        //查活动子表,抽奖规则
        JSONObject child = bmsService.getConfigurationChild(impId, 0);
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        Integer prizeDrawMode = childObject.getInteger("prizeDrawMode");//抽奖模式 1 随机抽奖 2 指定的客群抽奖
        Integer designateCustomerType = childObject.getInteger("designateCustomerType");//指定客群类型 抽奖券导入
        JSONObject product = new JSONObject();
        if(prizeDrawMode==2){
            //指定客群抽奖
            if(designateCustomerType==1){
                //客群类型是抽奖券导入,查白名单表,对应的奖项等级
                GetImpWhitelistWithImpIdAndCodeReq.Builder req = GetImpWhitelistWithImpIdAndCodeReq.newBuilder();
                req.setImpId(impId);
                req.setCode(code);
                req.setStatus(1);//白名单未使用
                GetImpWhitelistWithImpIdAndCodeResp.Builder res = adminBlockingStub.getImpWhitelistWithImpIdAndCode(req.build()).toBuilder();
                logger.info("白名单信息:{}",StringUtils.message2json(res.build()));
                if(res.getCode()!=0){
                    throw new RuntimeException(res.getMsg());
                }
                if(!StringUtils.isNullOrBlank(res.getData())){
                    JSONObject whitelist = JSON.parseObject(res.getData());
                    if(whitelist.getIntValue("prizeLevel")<=0){
                        throw new RuntimeException("奖品等级异常");
                    }
                    GetImpProductByImpIdAndPrizeLevelReq.Builder productReq = GetImpProductByImpIdAndPrizeLevelReq.newBuilder();
                    productReq.setImpId(impId);
                    productReq.setPrizeLevel(whitelist.getIntValue("prizeLevel"));
                    GetImpProductByImpIdAndPrizeLevelResp.Builder productRes = adminBlockingStub.getImpProductByImpIdAndPrizeLevel(productReq.build()).toBuilder();
                    if(productRes.getCode()!=0){
                        throw new RuntimeException(productRes.getMsg());
                    }
                    ImpOrderWhitelistInfo whitelistInfo = new ImpOrderWhitelistInfo();
                    whitelistInfo.setMainId(codeInfo.getMainId());
                    whitelistInfo.setWhitelistId(whitelist.getLong("id"));
                    whitelistInfo.setWhitelistType(2);//2 券码 1 姓名+身份证后四位
                    whitelistInfo.setCardNo(code);//券码
                    whitelistInfoMapper.add(whitelistInfo);//订单白名单信息
                    //奖品信息
                    product = JSON.parseObject(productRes.getData());
                }
            }
        } else if (prizeDrawMode==1) {
            //随机抽奖,通过活动id查奖品信息
            GetImpProductListByImpIdReq.Builder productRpcReq = GetImpProductListByImpIdReq.newBuilder();
            productRpcReq.setType(3);//prizeType
            productRpcReq.setImpId(impId);
            GetImpProductListByImpIdResp.Builder productRpcRes = adminBlockingStub.getImpProductListByImpId(productRpcReq.build()).toBuilder();
            if(productRpcRes.getCode()!=0){
                throw new RuntimeException(productRpcRes.getMsg());
            }
            Map<Integer, Integer> productStocks = new HashMap<>();
            if(productRpcRes.getDataCount()>0){
                List<ImpProductDTO> productList = productRpcRes.getDataList();
                for (ImpProductDTO item:productList) {
                    productStocks.put((int) item.getId(), (int) item.getQty());
                }
            }
            //通过库存随机出来的奖项
            Integer productId = LotteryUtil.getRandomItemByStock(productStocks);
            if(productId==null){
                throw new RuntimeException("商品库存不足");
            }
            //通过id获取奖品详细信息
            GetImpProductByIdReq.Builder productInfoReq = GetImpProductByIdReq.newBuilder();
            productInfoReq.setProductId(productId);
            GetImpProductByIdResp.Builder productInfoRes = adminBlockingStub.getImpProductById(productInfoReq.build()).toBuilder();
            if(productInfoRes.getCode()!=0){
                throw new RuntimeException(productInfoRes.getMsg());
            }
            String mainStr = StringUtils.message2json(productInfoRes.build());
            JSONObject mainObj = JSON.parseObject(mainStr);
            product = mainObj.getJSONObject("data");
        }

        //维护订单奖品信息
        if(product.getLong("id")>0){
            codeInfo.setProductId(product.getLong("id"));
        }
        if(product.getIntValue("prizeType")>0){
            codeInfo.setProductImpType(product.getIntValue("prizeType"));
        }
        if(product.getIntValue("productType")>0){
            codeInfo.setProductType(product.getIntValue("productType"));
        }
        if(!StringUtils.isNullOrBlank(product.getString("name"))){
            codeInfo.setProductName(product.getString("name"));
        }
        if(product.getIntValue("price")>0){
            codeInfo.setProductPrice(product.getIntValue("price"));
            codeInfo.setSalePrice(product.getIntValue("price"));
        }
        if(product.getIntValue("stock")>0){
            codeInfo.setProductStock(product.getIntValue("stock"));
        }
        if(!StringUtils.isNullOrBlank(product.getString("thumb"))){
            codeInfo.setProductImg(product.getString("thumb"));
        }
        if(product.getIntValue("prizeLevel")>0){
            codeInfo.setPrizeLevel(product.getIntValue("prizeLevel"));
        }
        if(!StringUtils.isNullOrBlank(product.getString("customePrizeName"))){
            codeInfo.setCustomePrizeName(product.getString("customePrizeName"));
        }

        //商品库存扣减
        if(product.getIntValue("qty")>0){//可用库存
            UpdateImpProductQtyByIdReq.Builder updateReq = UpdateImpProductQtyByIdReq.newBuilder();
            updateReq.setProductId(product.getLong("id"));
            updateReq.setQty(1);
            UpdateImpProductQtyByIdResp updateResp = adminBlockingStub.updateImpProductQtyById(updateReq.build());
            if(updateResp.getCode()!=0){
                throw new RuntimeException(updateResp.getMsg());
            }
            impOrderProductInfoMapper.updateProduct(codeInfo);//维护订单商品表

            //修改主表状态
            main.setStatus(3);
            impOrderMapper.update(main);

            ImpOrderExtInfo agentInfo = impOrderExtInfoMapper.findOneByMainId(mainId);
            if(agentInfo==null||agentInfo.getId()<=0){
                throw new RuntimeException("代理人信息异常");
            }
            //代理人信息
            GetAgentInfoByImpIdCodeAndTypeReq.Builder agentReq = GetAgentInfoByImpIdCodeAndTypeReq.newBuilder();
            agentReq.setImpId(impId);
            if(!StringUtils.isNullOrBlank(agentInfo.getAgentCode())){
                agentReq.setAgentCode(agentInfo.getAgentCode());
            }
            agentReq.setType(11);//邀约端关联定时抽奖的类型是11 拼团 10 组团 9
            PageHelper.clearPage();
            GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoByImpIdCodeAndType(agentReq.build()).toBuilder();
            if(agentRes.getCode()!= 0){
                throw new IllegalArgumentException(agentRes.getMsg());
            }
            AgentInfoDTO.Builder agent = agentRes.getData().toBuilder();
            //核销信息推送
            MessageSender sender = new MessageSender();
            ObjectMapper objectMapper = new ObjectMapper();
            TeamPurchaseSignDTO data = new TeamPurchaseSignDTO();
            data.setInviteId(agent.getInvitationId());//邀约活动id
            data.setRelaActivityId(impId);//拼团活动id
            data.setRelaActivityOrderId(mainId);//平台活动团长订单id 主表
            data.setRelaActivityType(3);//1 盲盒 2 拼团 3 定时抽奖
            data.setUserType(1);
            //获取姓名
            if(!StringUtils.isNullOrBlank(main.getImpMainData())){
                JSONObject nameObj = JSON.parseObject(main.getImpMainData());
                String name = nameObj.getString("name");
                data.setUserName(name);
            }
            if(!StringUtils.isNullOrBlank(product.getString("customePrizeName"))){
                data.setRewardProductName(product.getString("customePrizeName"));
            }
            if(!StringUtils.isNullOrBlank(agentInfo.getAgentName())){
                data.setSaleName(agentInfo.getAgentName());
            }
            if(!StringUtils.isNullOrBlank(agentInfo.getAgentOrg())){
                data.setSaleOrg(agentInfo.getAgentOrg());
            }
            if(!StringUtils.isNullOrBlank(agentInfo.getAgentPhone())){
                data.setSalePhone(agentInfo.getAgentPhone());
            }
            data.setUserPhone(main.getUserPhone());
            String infoStr = objectMapper.writeValueAsString(data);
            sender.run(infoStr);

            //最后修改白名单状态
            if(prizeDrawMode==2&&designateCustomerType==1){
                //客群类型是抽奖券导入,查白名单表,对应的奖项等级
                GetImpWhitelistWithImpIdAndCodeReq.Builder req = GetImpWhitelistWithImpIdAndCodeReq.newBuilder();
                req.setImpId(impId);
                req.setCode(code);
                req.setStatus(1);//白名单未使用
                GetImpWhitelistWithImpIdAndCodeResp.Builder res = adminBlockingStub.getImpWhitelistWithImpIdAndCode(req.build()).toBuilder();
                logger.info("白名单信息:{}",StringUtils.message2json(res.build()));
                if(res.getCode()!=0){
                    throw new RuntimeException(res.getMsg());
                }

                JSONObject whitelist = JSON.parseObject(res.getData());
                //最后修改白名单表状态
                UpdateWhitelistStatusReq.Builder whitelistUpdateReq = UpdateWhitelistStatusReq.newBuilder();
                whitelistUpdateReq.setCode(codeInfo.getCode());
                whitelistUpdateReq.setImpId(impId);
                whitelistUpdateReq.setId(whitelist.getLong("id"));
                UpdateWhitelistStatusResp.Builder whitelistUpdateRes = adminBlockingStub.updateWhitelistStatus(whitelistUpdateReq.build()).toBuilder();

                if(whitelistUpdateRes.getCode()!=0){
                    throw new RuntimeException(whitelistUpdateRes.getMsg());
                }
            }
        } else {
            //修改主表状态
            main.setStatus(2);
            main.setFailRemark("商品库存不足");
            impOrderMapper.update(main);
        }
        return object;
    }

    @Override
    public List<DrawProductListDTO> findImpProductList(long impId, long uid, long status) {
        List<DrawProductListDTO> res = new ArrayList<>();
        GetImpProductListByImpIdReq.Builder productReq = GetImpProductListByImpIdReq.newBuilder();
        productReq.setImpId(impId);
        productReq.setType(3);
        GetImpProductListByImpIdResp.Builder productRes = adminBlockingStub.getImpProductListByImpId(productReq.build()).toBuilder();
        if(productRes.getCode()!=0){
            throw new RuntimeException(productRes.getMsg());
        }
        List<ImpProductDTO> impProductDTOList = productRes.getDataList();
        for (ImpProductDTO item: impProductDTOList) {
            DrawProductListDTO data = new DrawProductListDTO();
            if(!StringUtils.isNullOrBlank(item.getName())){
                data.setProductName(item.getName());
            }
            if(!StringUtils.isNullOrBlank(item.getThumb())){
                data.setProductImg(item.getThumb());
            }
            data.setProductPrice((int) item.getPrice());
            data.setSalePrice((int) item.getTeamPrice());
            data.setProductStock((int) item.getStock());
            data.setProductId((int) item.getId());
            res.add(data);
        }
        if(status==0){//结果公示
            //商品id 活动id找券码
            for (DrawProductListDTO item: res) {
                List<String> codeList = impOrderProductInfoMapper.findCodeListByImpIdAndProductId(impId,item.getProductId());
                item.setCodeList(codeList);
            }
        }
        return res;
    }

    @Override
    @Transactional(rollbackFor = {SQLException.class,Exception.class,RuntimeException.class})
    public long orderDrawRecord(long uid, TimedDrawCreateDTO info) {
        //订单主表数据准备
        ImpOrder main = new ImpOrder();
        main.setImpId(info.getImpId());//活动id设置
        //活动主表信息查询
        JSONObject mainConfigure = bmsService.getConfigurationMain(info.getImpId());
        if(main==null){
            throw new RuntimeException("活动配置主表查询失败");
        }
        JSONObject mainObject = mainConfigure.getJSONObject("main");
        Timestamp endTime = mainObject.getTimestamp("endTime");
        Integer type = mainObject.getInteger("type");
        main.setImpType(type);//活动类型
        main.setActivityEndTime(endTime);//活动结束时间
        main.setUserPhone(info.getPhone());//预约手机号
        String orderNo = String.valueOf((new SnowflakeIdGenerator(4)).nextId());
        main.setOrderNo(orderNo);//订单编号
        main.setStatus(1);//待开奖
        main.setActivityUserId(uid);//用户id

        //查活动子表,抽奖规则,开奖时间
        JSONObject child = bmsService.getConfigurationChild(info.getImpId(), 0);
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        Timestamp orderOpenTime = childObject.getTimestamp("orderOpenTime");//开奖时间
        main.setOrderExpirationTime(orderOpenTime);

        JSONObject formData = new JSONObject();
        formData.put("name",info.getName());
        formData.put("phone",info.getPhone());
        formData.put("agentCode",info.getAgentCode());
        formData.put("code",info.getCode());
        String fData = formData.toString();
        main.setImpMainData(fData);

        impOrderMapper.add(main);
        if(main.getId()<=0){
            throw new RuntimeException("订单主表维护失败");
        }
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
            throw new RuntimeException("券码已使用");
        }

        //imp_order_product_info
        ImpOrderProductInfo orderProductInfo = new ImpOrderProductInfo();
        orderProductInfo.setActivityUserId(uid);
        orderProductInfo.setMainId(main.getId());
        orderProductInfo.setNum(1);
        orderProductInfo.setCodeId(codeInfo.getId());
        if(!StringUtils.isNullOrBlank(codeInfo.getCode())){
            orderProductInfo.setCode(codeInfo.getCode());
        }
        orderProductInfo.setWriteOffStatus(1);
        impOrderProductInfoMapper.add(orderProductInfo);

        //代理人信息
        GetAgentInfoByImpIdCodeAndTypeReq.Builder agentReq = GetAgentInfoByImpIdCodeAndTypeReq.newBuilder();
        agentReq.setImpId(info.getImpId());
        agentReq.setAgentCode(info.getAgentCode());
        agentReq.setType(11);//邀约端关联定时抽奖的类型是11 拼团 10 组团 9
        PageHelper.clearPage();
        GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoByImpIdCodeAndType(agentReq.build()).toBuilder();
        if(agentRes.getCode()!= 0){
            throw new IllegalArgumentException(agentRes.getMsg());
        }
        AgentInfoDTO.Builder agent = agentRes.getData().toBuilder();

        ImpOrderExtInfo extInfo = new ImpOrderExtInfo();
        extInfo.setMainId(main.getId());
        extInfo.setAgentId(agent.getId());//代理人id
        if(!StringUtils.isNullOrBlank(agent.getNumericWord())){
            extInfo.setAgentCode(agent.getNumericWord());//代理人工号
        }
        if(!StringUtils.isNullOrBlank(agent.getName())){
            extInfo.setAgentName(agent.getName());//代理人姓名
        }
        if(!StringUtils.isNullOrBlank(agent.getPhone())){
            extInfo.setAgentPhone(agent.getPhone());//代理人手机号
        }
        if(!StringUtils.isNullOrBlank(agent.getOrganizationName())){
            extInfo.setAgentOrg(agent.getOrganizationName());//代理人机构信息
        }
        if(!StringUtils.isNullOrBlank(agent.getOpenid())){
            extInfo.setAgentOpenid(agent.getOpenid());//代理人openid
        }
        impOrderExtInfoMapper.add(extInfo);

        GetImpCodeInfoByImpIdAndCodeReq.Builder codeUpdateReq = GetImpCodeInfoByImpIdAndCodeReq.newBuilder();
        codeUpdateReq.setImpId(info.getImpId());
        codeUpdateReq.setCode(info.getCode());
        if(!StringUtils.isNullOrBlank(info.getPhone())){
            codeUpdateReq.setUserPhone(info.getPhone());
        }
        codeUpdateReq.setUserId(uid);
        //修改券码使用状态
        GeneralResultResp.Builder codeUpdateRes = adminBlockingStub.impCodeStatusUpdateByImpIdAndCode(codeUpdateReq.build()).toBuilder();
        if(codeUpdateRes.getCode()!=0){
            throw new RuntimeException(codeUpdateRes.getMsg());
        }
        return main.getId();
    }

    @Override
    @Transactional(rollbackFor = {IOException.class, SQLException.class,Exception.class,RuntimeException.class,IllegalArgumentException.class})
    public long orderTeamRecord(long uid, TeamUpCreateDTO info) throws Exception {
        long mainId;
        //查活动主表信息
        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
        mainReq.setImpId(info.getImpId());
        GetConfigurationMainInfoResp mainRes = adminBlockingStub.getConfigurationMainInfo(mainReq.build());
        if(mainRes.getCode()!=0){
            throw new RuntimeException(mainRes.getMsg());
        }
        AddConfigurationMainReq.Builder mainData = mainRes.getData().toBuilder();
        int type = mainData.getType();
        String activityEndTimeStr = mainData.getEndTime();
        Timestamp activityEndTime = TimeTool.timestampFromString(activityEndTimeStr);
        //子表配置
        JSONObject child = bmsService.getConfigurationChild(info.getImpId(), info.getOrderId());
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject childObject = child.getJSONObject("child");
        int teamType = childObject.getIntValue("teamType");
        int whitelistType = childObject.getIntValue("whitelistType");
        int multipleHelpSwitch = childObject.getIntValue("multipleHelpSwitch");
        JSONObject rules = childObject.getJSONObject("rules");
        //开团,需要提交资料吗,获取主表rules数据
        JSONObject up = rules.getJSONObject("up");
        int needInfo = up.getIntValue("needInfo");

        JSONObject help = rules.getJSONObject("help");
        int needInfoHelp = help.getIntValue("needInfo");
        Integer checkUser = help.getInteger("checkName");
        //用户手机号查询
        String phone = "";
        GetActivityUserInfoReq.Builder userReq = GetActivityUserInfoReq.newBuilder();
        userReq.setAUid(uid);
        GetActivityUserInfoResp userResp = umsBlockingStub.getActivityUserInfo(userReq.build());
        if(userResp.getCode()!=0){
            throw new RuntimeException(userResp.getMsg());
        }
        ActivityUserInfoDTO.Builder user = userResp.getData().toBuilder();
        if(!StringUtils.isNullOrBlank(user.getPhone())){
            phone = user.getPhone();
        }
        //主表维护
        if(info.getShareUserId()<=0){//开团
            //商品表查询
            GetImpProductByIdReq.Builder productReq = GetImpProductByIdReq.newBuilder();
            productReq.setProductId(info.getProductId());
            GetImpProductByIdResp productResp = adminBlockingStub.getImpProductById(productReq.build());
            if(productResp.getCode()!=0){
                throw new RuntimeException(productResp.getMsg());
            }
            ImpProductDTO.Builder product = productResp.getData().toBuilder();
            int validityPeriod = (int) product.getValidityPeriod();
            int teamNum = (int) product.getTeamNum();

            String orderNo = String.valueOf((new SnowflakeIdGenerator(4)).nextId());
            //订单失效时间维护逻辑
            Timestamp exTime = TimeTool.addMinutesToCurrentTime(validityPeriod);

            //主表，代理人表，开团奖品表，开团白名单表维护
            ImpOrder main = new ImpOrder();
            main.setImpId(info.getImpId());
            main.setImpType(type);
            if(teamType==1){
                main.setImpTypeModel(2);//所有人
            } else if(teamType==2){
                main.setImpTypeModel(1);//指定白名单
            }
            main.setImpMainDataSwitch(needInfo);
            if(needInfo==1){
                //拿到用户提交的姓名身份证后四位
                JSONObject formData = new JSONObject();
                formData.put("name",info.getName());
                formData.put("phone",phone);
                String fData = formData.toString();
                main.setImpMainData(fData);
            }
            main.setActivityValidityPeriod(validityPeriod);
            main.setActivityEndTime(activityEndTime);
            main.setActivityParticipationNum(teamNum);
            main.setActivityUserId(uid);
            main.setUserPhone(phone);
            main.setOrderNo(orderNo);
            main.setOrderExpirationTime(exTime);
            long status = 1;
            main.setStatus(status);
            impOrderMapper.add(main);
            mainId = main.getId();
            //代理人信息维护
            long agentId = info.getAgentId();
            long agentActivityId = info.getAgentActivityId();
            GetAgentInfoByIdReq.Builder agentReq = GetAgentInfoByIdReq.newBuilder();
            agentReq.setAgentId(agentId);
            agentReq.setAgentActivityId(agentActivityId);
            agentReq.setType(2);
            PageHelper.clearPage();
            GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoById(agentReq.build()).toBuilder();
            if(agentRes.getCode()!= 0){
                throw new RuntimeException(agentRes.getMsg());
            }
            AgentInfoDTO.Builder agentInfo = agentRes.getData().toBuilder();
            ImpOrderExtInfo ext = new ImpOrderExtInfo();
            ext.setMainId(mainId);
            ext.setAgentId(info.getAgentId());
            String agentCode = agentInfo.getNumericWord();
            String agentName = agentInfo.getName();
            String agentPhone = agentInfo.getPhone();
            String agentOrg = agentInfo.getOrganizationName();
            String agentOpenid = agentInfo.getOpenid();
            if(!StringUtils.isNullOrBlank(agentCode)){
                ext.setAgentCode(agentCode);
            }
            if(!StringUtils.isNullOrBlank(agentName)){
                ext.setAgentName(agentName);
            }
            if(!StringUtils.isNullOrBlank(agentPhone)){
                ext.setAgentPhone(agentPhone);
            }
            if(!StringUtils.isNullOrBlank(agentOrg)){
                ext.setAgentOrg(agentOrg);
            }
            if(!StringUtils.isNullOrBlank(agentOpenid)){
                ext.setAgentOpenid(agentOpenid);
            }
            impOrderExtInfoMapper.add(ext);//没有分享人说明是组团,维护代理人信息
            //开团奖品表
            ImpOrderProductInfo productInfo = new ImpOrderProductInfo();
            productInfo.setMainId(mainId);
            productInfo.setProductId(product.getId());
            productInfo.setProductImpType(product.getPrizeType());
            productInfo.setProductType(product.getProductType());
            productInfo.setProductName(product.getName());
            productInfo.setProductPrice(product.getPrice());
            productInfo.setSalePrice(product.getTeamPrice());
            productInfo.setProductStock(product.getQty());
            productInfo.setShipSwitch(2);//是否发放,开团一定要发
            productInfo.setProductImg(product.getThumb());
            productInfo.setActivityUserId(uid);
            productInfo.setNum(1);
            productInfo.setWriteOffStatus(1);//开团总是待核销
            impOrderProductInfoMapper.add(productInfo);
            //白名单信息
            if(teamType == 2){
                GetImpWhitelistWithTypeReq.Builder req = GetImpWhitelistWithTypeReq.newBuilder();
                req.setImpId(info.getImpId());
                req.setName(info.getName());
                String phoneMask = StringUtils.maskPhoneNumber(phone);
                req.setIdCardNo(phoneMask);
                logger.info("白名单信息入参:姓名:{},手机号:{},用户id:{}",req.getName(),phone,uid);
                GetImpWhitelistWithTypeResp.Builder whitelist = adminBlockingStub.getImpWhitelistWithType(req.build()).toBuilder();
                if(whitelist.getCode() != 0){
                    logger.error("白名单信息:{},姓名:{},手机号:{},用户id:{}","不存在"+whitelist.getMsg(),req.getName(),phone,uid);
                    throw new RuntimeException(whitelist.getMsg());
                }
                long whitelistId = 0;
                if(whitelist.getDataList().size()>0){
                    logger.info("白名单信息:{},姓名:{},手机号:{},用户id:{}","存在",req.getName(),phone,uid);
                    //不在白名单中开团弹什么
                    for(int i=0;i<whitelist.getDataList().size();i++){
                        ImpWhitelistDTO whitelistDTO = whitelist.getData(i);
                        whitelistId = whitelistDTO.getId();
                    }
                }

                for(ImpWhitelistDTO item:whitelist.getDataList()){
                    //有白名单，且没有进行中和已成功的团才能开团
                    List<ImpOrderWhitelistInfo> whitelistInfos = impOrderWhitelistInfoMapper.findOrderListByImpIdAndWhitelistId(item.getImpId(),item.getId());
                    if(whitelistInfos.size()>0){
                        throw new RuntimeException("匹配白名单存在进行中或者已成功的团");
                    }
                }

                ImpOrderWhitelistInfo whitelistInfo = new ImpOrderWhitelistInfo();
                whitelistInfo.setMainId(mainId);
                whitelistInfo.setWhitelistType(whitelistType);
                whitelistInfo.setName(info.getName());
                whitelistInfo.setWhitelistId(whitelistId);
                impOrderWhitelistInfoMapper.add(whitelistInfo);
            }
            //从主订单主订单获取活动结束时间,订单过期时间
            long activityEx = TimeTool.getRemainingMilliseconds(main.getActivityEndTime());
            long orderEx = TimeTool.getRemainingMilliseconds(main.getOrderExpirationTime());
            long min = Math.min(activityEx,orderEx);
            logger.info("推送延迟消息:{},时间{}",mainId,min);
            long minSecond = TimeTool.millisecondsToRoundedSeconds(min);
            JSONObject jsonObject = JSONObject.parseObject("{\"orderId\":"+mainId+"}");
            cancelService.scheduleCancelOrderJob("orderKey"+mainId, jsonObject, (int) minSecond);
        } else {
            //助力
            mainId = info.getOrderId();
            ImpOrder mOrder = impOrderMapper.findOneById(mainId);
            if(mOrder.getStatus()==2){
                throw new RuntimeException("该团已失效，助力失败!");
            }
            if(mOrder.getStatus()==3){
                throw new RuntimeException("该团已组团成功，助力失败!");
            }
            //查订单主表信息
            ImpOrder main = impOrderMapper.findOneById(info.getOrderId());
            //查团的助力情况,如果是最后一个维护团状态及开团奖品可用库存,计算当前助力人数,小于可用助力不改状态
            List<ImpOrderChild> memberNumList = impOrderChildMapper.countActiveMemberNum(mainId);
            int memberNum = memberNumList.size();
            if((memberNum+1)>=main.getActivityParticipationNum()){//当前助力已完成就能成功就修改状态扣开团商品库存
                PageHelper.clearPage();
                mOrder.setStatus(3);
                //开团商品扣库存
                ImpOrderProductInfo mainProduct = impOrderProductInfoMapper.findOneByMainId(mainId);//childId 0
                UpdateImpProductQtyByIdReq.Builder updateReq = UpdateImpProductQtyByIdReq.newBuilder();
                updateReq.setProductId(mainProduct.getProductId());
                updateReq.setQty(1);
                UpdateImpProductQtyByIdResp updateResp = adminBlockingStub.updateImpProductQtyById(updateReq.build());
                if(updateResp.getCode()!=0){
                    //修改注定状态为失败
                    mOrder.setStatus(2);
                    mOrder.setFailRemark("拼团商品库存不足，感谢您的关注!");
                    logger.error("开团商品库存扣减失败:{}",updateResp.getMsg());
                    //订单奖品发放状态修改成不发放
                    mainProduct.setShipSwitch(1);//不发放
                    mainProduct.setShipStatus(2);//库存不足
                    logger.info("商品:{},发放状态修改为:{}",mainProduct.getProductId(),1);
                    impOrderProductInfoMapper.update(mainProduct);
                } else {
                    //推送团长核销消息
                    MessageSender sender = new MessageSender();
                    ObjectMapper objectMapper = new ObjectMapper();
                    TeamPurchaseSignDTO data = new TeamPurchaseSignDTO();
                    data.setInviteId(info.getAgentActivityId());//邀约活动id
                    data.setRelaActivityId(info.getImpId());//拼团活动id
                    data.setRelaActivityOrderId(mainId);//平台活动团长订单id 主表
                    data.setRelaActivityType(2);//拼团活动
                    data.setUserType(1);
                    //获取姓名
                    if(!StringUtils.isNullOrBlank(main.getImpMainData())){
                        JSONObject nameObj = JSON.parseObject(main.getImpMainData());
                        String name = nameObj.getString("name");
                        data.setUserName(name);
                    }
                    data.setRewardProductName(mainProduct.getProductName());
                    ImpOrderExtInfo agentInfo = impOrderExtInfoMapper.findOneByMainId(mainId);
                    if(agentInfo==null){
                        throw new RuntimeException("订单对应代理人信息异常");
                    }
                    if(!StringUtils.isNullOrBlank(agentInfo.getAgentName())){
                        data.setSaleName(agentInfo.getAgentName());
                    }
                    if(!StringUtils.isNullOrBlank(agentInfo.getAgentOrg())){
                        data.setSaleOrg(agentInfo.getAgentOrg());
                    }
                    if(!StringUtils.isNullOrBlank(agentInfo.getAgentPhone())){
                        data.setSalePhone(agentInfo.getAgentPhone());
                    }
                    data.setUserPhone(main.getUserPhone());
                    String infoStr = objectMapper.writeValueAsString(data);
                    sender.run(infoStr);
                }
                impOrderMapper.update(mOrder);
            }
            //助力商品表查询
            GetImpProductHelpByImpIdReq.Builder productReq = GetImpProductHelpByImpIdReq.newBuilder();
            productReq.setType(2);
            productReq.setImpId(info.getImpId());
            GetImpProductHelpByImpIdResp productResp = adminBlockingStub.getImpProductHelpByImpId(productReq.build());
            if(productResp.getCode()!=0){
                throw new RuntimeException(productResp.getMsg());
            }
            ImpProductDTO.Builder product = productResp.getData().toBuilder();
            //助力商品是否发放
            int shipSwitch;
            int shipStatus = 0;//1 助力失败 2 库存不足 3 不允许发放
            if(product.getHasHelpPrize()==1){
                //助力商品扣库存,扣库存失败不抛错,奖品改成不发放
                UpdateImpProductQtyByIdReq.Builder updateReq = UpdateImpProductQtyByIdReq.newBuilder();
                updateReq.setProductId(product.getId());
                updateReq.setQty(1);
                UpdateImpProductQtyByIdResp updateResp = adminBlockingStub.updateImpProductQtyById(updateReq.build());
                if(updateResp.getCode()!=0){
                    logger.error("助力商品库存扣减失败:{}",updateResp.getMsg());
                    shipSwitch = 1;
                    shipStatus = 2;
                } else {
                    shipSwitch = 2;
                    long qty = product.getQty();
                    if(product.getHasHelpPrize()==1&&qty<=0){
                        shipSwitch = 1;
                        shipStatus = 2;
                    }
                }
            } else {
                shipSwitch = 1;
                shipStatus = 3;
            }

            //订单子表
            ImpOrderChild childOrder = new ImpOrderChild();
            childOrder.setMainId(main.getId());
            childOrder.setMainNo(main.getOrderNo());
            childOrder.setActivityUserId(uid);
            childOrder.setUserPhone(phone);
            childOrder.setImpChildType(multipleHelpSwitch);
            childOrder.setImpChildDataSwitch(needInfoHelp);
            childOrder.setShareUserId(info.getShareUserId());
            if(needInfoHelp==1){
                //拿到用户提交的姓名身份证后四位
                JSONObject formData = new JSONObject();
                formData.put("name",info.getName());
                //是否需要校验助力姓名
                if(checkUser!=null&&checkUser==1){
                    Boolean nameCheckRes = NameValidator.isValidChineseName(info.getName());
                    if(!nameCheckRes){
                        throw new IllegalArgumentException("请输入您的真实姓名!");
                    }
                }
                String fData = formData.toString();
                childOrder.setImpChildData(fData);
            }
            //获取分享人手机号
            String sharePhone = "";
            GetActivityUserInfoReq.Builder shareUserReq = GetActivityUserInfoReq.newBuilder();
            shareUserReq.setAUid(info.getShareUserId());
            GetActivityUserInfoResp shareUserResp = umsBlockingStub.getActivityUserInfo(shareUserReq.build());
            if(shareUserResp.getCode()!=0){
                throw new RuntimeException(shareUserResp.getMsg());
            }
            ActivityUserInfoDTO.Builder shareUser = shareUserResp.getData().toBuilder();
            if(!StringUtils.isNullOrBlank(shareUser.getPhone())){
                sharePhone = user.getPhone();
            }
            childOrder.setShareUserPhone(sharePhone);
            impOrderChildMapper.add(childOrder);
            //助力奖品表
            ImpOrderProductInfo productInfo = new ImpOrderProductInfo();
            productInfo.setMainId(mainId);
            productInfo.setChildId(childOrder.getId());
            productInfo.setProductId(product.getId());
            productInfo.setProductImpType(product.getPrizeType());
            productInfo.setProductType(product.getProductType());
            productInfo.setProductName(product.getName());
            productInfo.setProductPrice(product.getPrice());
            productInfo.setSalePrice(product.getTeamPrice());
            productInfo.setProductStock(product.getQty());
            productInfo.setShipSwitch(shipSwitch);//是否发放
            productInfo.setShipStatus(shipStatus);//失败原因
            //助力如果不发放就是无需核销,发放就是待核销
            if(shipSwitch==2){
                productInfo.setWriteOffStatus(1);
            } else {
                productInfo.setWriteOffStatus(3);
            }
            productInfo.setProductImg(product.getThumb());
            productInfo.setActivityUserId(uid);
            productInfo.setNum(1);
            if(shipSwitch==1){
                productInfo.setWriteOffStatus(3);
            }
            if(shipSwitch==2){
                productInfo.setWriteOffStatus(1);
            }
            impOrderProductInfoMapper.add(productInfo);
            //助力是否发放奖品 ship_switch 1 不发放 2 发放
            if(shipSwitch==2){//推送助力奖品核销消息
                MessageSender sender = new MessageSender();
                ObjectMapper objectMapper = new ObjectMapper();
                TeamPurchaseSignDTO data = new TeamPurchaseSignDTO();
                data.setInviteId(info.getAgentActivityId());//邀约活动id
                data.setRelaActivityId(info.getImpId());//拼团活动id
                data.setRelaActivityOrderId(childOrder.getId());//拼团活动团员订单id 子表
                data.setRelaActivityType(2);//拼团活动
                data.setRewardProductName(productInfo.getProductName());
                ImpOrderExtInfo agentInfo = impOrderExtInfoMapper.findOneByMainId(mainId);
                if(agentInfo==null){
                    throw new RuntimeException("订单对应代理人信息异常");
                }
                if(!StringUtils.isNullOrBlank(agentInfo.getAgentName())){
                    data.setSaleName(agentInfo.getAgentName());
                }
                if(!StringUtils.isNullOrBlank(agentInfo.getAgentOrg())){
                    data.setSaleOrg(agentInfo.getAgentOrg());
                }
                if(!StringUtils.isNullOrBlank(agentInfo.getAgentPhone())){
                    data.setSalePhone(agentInfo.getAgentPhone());
                }
                data.setUserName(info.getName());
                data.setUserPhone(childOrder.getUserPhone());
                data.setUserType(2);
                String infoStr = objectMapper.writeValueAsString(data);
                sender.run(infoStr);
            }
            mainId = childOrder.getId();
        }
        return mainId;
    }

    @Override
    @Transactional(rollbackFor = {IOException.class, SQLException.class,Exception.class,RuntimeException.class,IllegalArgumentException.class})
    public long orderSignInRecord(long uid, FitnessWalkingOrderDTO info) throws Exception {
        //获取商品需要的活力值
        GetUserTypeByUidReq.Builder userTypeReq = GetUserTypeByUidReq.newBuilder();
        userTypeReq.setUid(uid);
        GetUserTypeByUidResp.Builder userTypeRes = umsBlockingStub.getUserTypeByUid(userTypeReq.build()).toBuilder();
        UserTypeInfoDTO userTypeData = userTypeRes.getData();
        int userType = userTypeData.getType();//用户类型
        long inviterId = userTypeData.getInviterId();//分享人id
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
        long productPrice = 0,productStock = 0,productType = 0,productSalePrice = 0,amount = 0,prizeType = 0,supplyChainSpuId = 0;//商品对应最低活力值
        String productName = "",productImage = "",customePrizeName = "",validityPeriodStart = "",validityPeriodEnd = "";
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
                productPrice = prizeData.getPrice();
                productName = item.getPrizeName();
                productStock = prizeData.getQty();
                productImage = item.getPrizeImage();
                productType = prizeData.getProductType();
                //productSalePrice = prizeData.getTeamPrice();
                amount = item.getStepValue();
                if(!StringUtils.isNullOrBlank(prizeData.getCustomePrizeName())){
                    customePrizeName = prizeData.getCustomePrizeName();
                }
                prizeType = prizeData.getPrizeType();
                if(productType==2){
                    supplyChainSpuId = prizeData.getSupplyChainSpuId();
                    validityPeriodStart = prizeData.getValidityPeriodStart();
                    validityPeriodEnd = prizeData.getValidityPeriodEnd();
                }
            }
        }
        //用户手机号和姓名查询
        GetActivityUserInfoReq.Builder userInfoReq = GetActivityUserInfoReq.newBuilder();
        userInfoReq.setAUid(uid);
        GetActivityUserInfoResp.Builder userInfoRes = umsBlockingStub.getActivityUserInfo(userInfoReq.build()).toBuilder();
        if(userInfoRes.getCode()!=0){
            throw new RuntimeException(userInfoRes.getMsg());
        }
        ActivityUserInfoDTO.Builder userInfoData = userInfoRes.getDataBuilder();
        String userName = userInfoData.getName();
        String userPhone = userInfoData.getPhone();
        String orderNo = String.valueOf((new SnowflakeIdGenerator(4)).nextId());
        //主表信息维护
        ImpOrder main = new ImpOrder();
        main.setImpId(info.getImpId());
        main.setImpType(4);//健步走
        main.setActivityUserId(uid);
        main.setUserNickname(userName);
        main.setUserPhone(userPhone);
        main.setStatus(3);
        main.setOrderNo(orderNo);
        //拿到用户提交的姓名身份证后四位
        JSONObject mainFormData = new JSONObject();
        mainFormData.put("name",userName);
        mainFormData.put("phone",userPhone);
        String mainFormDataStr = mainFormData.toString();
        main.setImpMainData(mainFormDataStr);
        impOrderMapper.add(main);
        if(userType==2){
            //查团长的姓名手机号
            GetActivityUserInfoReq.Builder shareUserReq = GetActivityUserInfoReq.newBuilder();
            shareUserReq.setAUid(inviterId);
            GetActivityUserInfoResp.Builder shareUserRes =  umsBlockingStub.getActivityUserInfo(shareUserReq.build()).toBuilder();
            if(shareUserRes.getCode()!=0){
                throw new RuntimeException(shareUserRes.getMsg());
            }
            ActivityUserInfoDTO.Builder shareUser = shareUserRes.getData().toBuilder();
            //订单子表
            ImpOrderChild childOrder = new ImpOrderChild();
            childOrder.setMainId(main.getId());
            childOrder.setMainNo(main.getOrderNo());
            childOrder.setActivityUserId(uid);
            childOrder.setUserPhone(userPhone);
            childOrder.setUserNickname(userName);
            childOrder.setShareUserId(shareUser.getId());
            //拿到用户提交的姓名身份证后四位
            JSONObject formData = new JSONObject();
            formData.put("name",shareUser.getName());
            String fData = formData.toString();
            childOrder.setImpChildData(fData);
            childOrder.setShareUserPhone(shareUser.getPhone());
            childOrder.setShareUserNickname(shareUser.getName());
            impOrderChildMapper.add(childOrder);
        }
        //商品表
        ImpOrderProductInfo productInfo = new ImpOrderProductInfo();
        productInfo.setActivityUserId(uid);
        productInfo.setMainId(main.getId());
        productInfo.setNum(1);
        productInfo.setProductId(info.getProductId());
        productInfo.setProductImpType(4);
        productInfo.setProductName(productName);
        productInfo.setProductStock(productStock);
        productInfo.setProductImg(productImage);
        productInfo.setWriteOffStatus(1);//待核销或者待签到
        if(productType==2){
            productInfo.setWriteOffStatus(3);//虚拟商品无核销
        }
        productInfo.setShipSwitch(2);//奖品需要发放
        productInfo.setAmount(amount);//订单金额
        productInfo.setProductPrice(productPrice);//商品价格
        if(!StringUtils.isNullOrBlank(customePrizeName)){
            productInfo.setCustomePrizeName(customePrizeName);
        }
        productInfo.setProductType(productType);
        productInfo.setProductImpType(prizeType);
        productInfo.setExchangeStatus(3);//默认无兑换
        //虚拟商品订单中要维护的数据
        if(productType==2){
            productInfo.setSupplyChainSpuId(supplyChainSpuId);
            Timestamp start = TimeTool.timestampFromString(validityPeriodStart);
            productInfo.setValidityPeriodStart(start);
            Timestamp end = TimeTool.timestampFromString(validityPeriodEnd);
            productInfo.setValidityPeriodEnd(end);
            productInfo.setExchangeStatus(1);//未兑换
        }
        //代理人信息维护
        GetUserAgentInfoByUidReq.Builder agentInfoReq = GetUserAgentInfoByUidReq.newBuilder();
        agentInfoReq.setUid(uid);
        GetUserAgentInfoByUidResp.Builder agentInfoRes = umsBlockingStub.getUserAgentInfoByUid(agentInfoReq.build()).toBuilder();
        if(agentInfoRes.getCode()!=0){
            throw new RuntimeException(agentInfoRes.getMsg());
        }
        JSONObject agentInfoObj;
        long agentId = 0;
        String agentCode="",agentName="",agentPhone="",agentOrg="",agentOpenid="";
        if(!StringUtils.isNullOrBlank(agentInfoRes.getData())){
            agentInfoObj = JSON.parseObject(agentInfoRes.getData());
            agentId = agentInfoObj.getLong("inviterId");
            if(!StringUtils.isNullOrBlank(agentInfoObj.getString("agentCode"))){
                agentCode = agentInfoObj.getString("agentCode");
            }
            if(!StringUtils.isNullOrBlank(agentInfoObj.getString("agentName"))){
                agentName = agentInfoObj.getString("agentName");
            }
            if(!StringUtils.isNullOrBlank(agentInfoObj.getString("agentPhone"))){
                agentPhone = agentInfoObj.getString("agentPhone");
            }
            if(!StringUtils.isNullOrBlank(agentInfoObj.getString("agentOrg"))){
                agentOrg = agentInfoObj.getString("agentOrg");
            }
            if(!StringUtils.isNullOrBlank(agentInfoObj.getString("agentOpenid"))){
                agentOpenid = agentInfoObj.getString("agentOpenid");
            }
        }
        ImpOrderExtInfo ext = new ImpOrderExtInfo();
        ext.setMainId(main.getId());
        ext.setAgentId(agentId);
        if(!StringUtils.isNullOrBlank(agentCode)){
            ext.setAgentCode(agentCode);
        }
        if(!StringUtils.isNullOrBlank(agentName)){
            ext.setAgentName(agentName);
        }
        if(!StringUtils.isNullOrBlank(agentPhone)){
            ext.setAgentPhone(agentPhone);
        }
        if(!StringUtils.isNullOrBlank(agentOrg)){
            ext.setAgentOrg(agentOrg);
        }
        if(!StringUtils.isNullOrBlank(agentOpenid)){
            ext.setAgentOpenid(agentOpenid);
        }
        impOrderExtInfoMapper.add(ext);//没有分享人说明是组团,维护代理人信息
        //扣减活力值,兑奖不扣减活力值,可用跟总值相当，只增不减
        /*UserSignInQtyUpdateReq.Builder qtyReq = UserSignInQtyUpdateReq.newBuilder();
        qtyReq.setType(3);
        qtyReq.setUid(uid);
        qtyReq.setQty((int) amount);
        UserSignInQtyUpdateResp.Builder qtyRes = umsBlockingStub.userSignInQtyUpdate(qtyReq.build()).toBuilder();
        if(qtyRes.getCode()!=0){
            throw new RuntimeException(qtyRes.getMsg());
        }*/
        //判断是核销还是拜访
        GetInvitationConfigurationInfoByImpIdReq.Builder invitationReq = GetInvitationConfigurationInfoByImpIdReq.newBuilder();
        invitationReq.setImpId(info.getImpId());
        invitationReq.setType(12);
        GetInvitationConfigurationInfoByImpIdResp.Builder invitationRes = adminBlockingStub.getInvitationConfigurationInfoByImpId(invitationReq.build()).toBuilder();
        if(invitationRes.getCode()!=0){
            throw new RuntimeException(invitationRes.getMsg());
        }
        String invitationInfoData = invitationRes.getData();
        int signType = 0;//签到模式 1 核销 2 拜访
        long invitationId = 0;//邀约活动id
        if(!StringUtils.isNullOrBlank(invitationInfoData)){
            JSONObject invitationData = JSON.parseObject(invitationInfoData);
            int signInStatus = invitationData.getIntValue("signInStatus");//签到核销是否开启 0 未开启 1 开启
            int isVisitSignIn = invitationData.getIntValue("isVisitSignIn");//拜访签到是否开启  0 未开启 1 开启
            invitationId = invitationData.getLong("id");
            if(signInStatus==1&&isVisitSignIn==0){
                signType = 1;
            } else if(signInStatus==0&&isVisitSignIn==1){
                signType = 2;
            }
        }
        if(signType==1){//推送健步走奖品领取核销
            MessageSender sender = new MessageSender();
            ObjectMapper objectMapper = new ObjectMapper();
            TeamPurchaseSignDTO data = new TeamPurchaseSignDTO();
            data.setInviteId(invitationId);//邀约活动id
            data.setRelaActivityId(info.getImpId());//拼团活动id
            data.setRelaActivityOrderId(main.getId());//平台活动团长订单id 主表
            data.setRelaActivityType(4);//健步走活动
            data.setUserType(1);
            productInfo.setWriteOffType(1);
            //获取姓名
            data.setUserName(userName);
            data.setRewardProductName(productName);
            ImpOrderExtInfo orderAgentInfo = impOrderExtInfoMapper.findOneByMainId(main.getId());
            if(orderAgentInfo==null){
                throw new RuntimeException("订单对应代理人信息异常");
            }
            if(!StringUtils.isNullOrBlank(orderAgentInfo.getAgentName())){
                data.setSaleName(orderAgentInfo.getAgentName());
            }
            if(!StringUtils.isNullOrBlank(orderAgentInfo.getAgentOrg())){
                data.setSaleOrg(orderAgentInfo.getAgentOrg());
            }
            if(!StringUtils.isNullOrBlank(orderAgentInfo.getAgentPhone())){
                data.setSalePhone(orderAgentInfo.getAgentPhone());
            }
            data.setUserPhone(main.getUserPhone());
            String infoStr = objectMapper.writeValueAsString(data);
            sender.run(infoStr);
        }else if (signType==2){//拜访签到
            productInfo.setWriteOffType(2);
        }

        impOrderProductInfoMapper.add(productInfo);

        if (signType==2) {
            String writeOffUrl = environment.getProperty("sign-in.domain")+"/signWalking?impId="+info.getImpId()+"&orderMainId="+productInfo.getId();
            productInfo.setWriteOffNo(writeOffUrl);
            impOrderProductInfoMapper.updateWriteOffNo(productInfo);
        }

        //商品库存扣减
        UpdateImpProductQtyByIdReq.Builder updateReq = UpdateImpProductQtyByIdReq.newBuilder();
        updateReq.setProductId(info.getProductId());
        updateReq.setQty(1);
        UpdateImpProductQtyByIdResp updateResp = adminBlockingStub.updateImpProductQtyById(updateReq.build());
        if(updateResp.getCode()!=0){
            throw new RuntimeException(updateResp.getMsg());
        }
        return main.getId();
    }

    @Override
    public JSONObject userOrderList(long impId, long uid, int type, int status) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            List<ImpOrder> list = impOrderMapper.userOrderList(impId,uid,type,status);
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonString = objectMapper.writeValueAsString(list);
            object.put("data",jsonString);
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject userOrderProductList(long impId, long uid, int type, int status, long productId) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            List<FitnessWalkingUserOrderDTO> list = impOrderMapper.userOrderProductList(impId,uid,type,status,productId);
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonString = objectMapper.writeValueAsString(list);
            object.put("data",jsonString);
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject userOrderWriteOff(long uid, long orderId, String requestNo) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            //获取时间
            String writeOffExpiryTime = "order:sign:expiry:time:request:"+requestNo;
            Boolean cacheStatus = redisTemplate.hasKey(writeOffExpiryTime);
            if(cacheStatus){
                String result = redisTemplate.opsForValue().get(writeOffExpiryTime).toString();
                long resultLong = Long.parseLong(result);
                long currentTime = TimeTool.getCurrentTimestampInSeconds();
                long expiryTime = resultLong - currentTime;
                if(expiryTime<0){
                    throw new RuntimeException("二维码已失效，请重新扫码!");
                }
                //判断
                ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneById(orderId);
                if(productInfo==null||productInfo.getId()<=0){
                    throw new RuntimeException("订单查询失败!");
                }
                if(productInfo.getActivityUserId()!=uid){
                    throw new RuntimeException("订单与用户不匹配");
                }
                if(productInfo.getWriteOffStatus()!=1){
                    throw new RuntimeException("礼品签收状态异常!");
                }
                ImpOrder impOrder = impOrderMapper.findOneById(productInfo.getMainId());
                if(impOrder==null||impOrder.getId()<=0){
                    throw new RuntimeException("订单查询失败!");
                }
                productInfo.setWriteOffStatus(2);
                long t = TimeTool.getNowTimestamp();
                Timestamp timestamp = TimeTool.convertLongToTimestamp(t);
                productInfo.setWriteOffTime(timestamp);
                if(!StringUtils.isNullOrBlank(impOrder.getUserPhone())){
                    productInfo.setWriteOffPhone(impOrder.getUserPhone());
                }
                impOrderProductInfoMapper.update(productInfo);
            } else {
                throw new RuntimeException("二维码有效时间查询异常");
            }
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject orderCardUseByMPF(long childOrderId,String uid,long impId) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            //数据处理一遍
            CardUseDTO mainReq = new CardUseDTO();
            //活动名称查询,查活动主表信息
            PageHelper.clearPage();
            GetConfigurationMainInfoReq.Builder mainConfigurationReq = GetConfigurationMainInfoReq.newBuilder();
            mainConfigurationReq.setImpId(impId);
            GetConfigurationMainInfoResp mainRes = adminBlockingStub.getConfigurationMainInfo(mainConfigurationReq.build());
            if(mainRes.getCode()!=0){
                throw new RuntimeException(mainRes.getMsg());
            }
            AddConfigurationMainReq.Builder mainConfigurationData = mainRes.getData().toBuilder();
            String title = "",productName = "",productPic = "";
            int productSpuId = 0;
            if(!StringUtils.isNullOrBlank(mainConfigurationData.getTitle())){
                title = mainConfigurationData.getTitle();
            }
            PageHelper.clearPage();
            //通过子订单号查数据
            ImpOrderProductInfo childProduct = impOrderProductInfoMapper.findOneById(childOrderId);
            if(childProduct==null){
                throw new RuntimeException("订单商品信息查询失败");
            }
            long uidLong = Long.parseLong(uid);
            if(childProduct.getActivityUserId()!=uidLong){
                throw new RuntimeException("用户与订单不匹配");
            }
            if(childProduct.getProductType()!=2){
                throw new RuntimeException("订单商品类型错误");
            }
            //订单兑换状态
            //兑换状态
            String start = "",end = "";
            if(childProduct.getValidityPeriodStart()!=null){
                start = TimeTool.timestampToString(childProduct.getValidityPeriodStart());
            }
            if(childProduct.getValidityPeriodEnd()!=null){
                end = TimeTool.timestampToString(childProduct.getValidityPeriodEnd());
            }
            int exchangeStatus = TimeTool.getFinalRedemptionStatus((int) childProduct.getExchangeStatus(),start,end);
            if(exchangeStatus!=1){
                throw new RuntimeException("订单商品兑换状态异常");
            }
            if(!StringUtils.isNullOrBlank(childProduct.getProductName())){
                productName = childProduct.getProductName();
            }
            if(!StringUtils.isNullOrBlank(childProduct.getProductImg())){
                productPic = childProduct.getProductImg();
            }
            productSpuId = (int) childProduct.getSupplyChainSpuId();
            PageHelper.clearPage();
            ImpOrder orderMain = impOrderMapper.findOneById(childProduct.getMainId());
            mainReq.setActivityName(title);//活动名称
            String businessId = environment.getProperty("virtualOrder.businessId");
            mainReq.setBusinessId(businessId);//固定值，配置
            // 生成一个随机UUID
            UUID uuid = UUID.randomUUID();
            String uuidString = uuid.toString();
            //获取请求头中的requestId
            mainReq.setRequestId(uuidString);
            mainReq.setProductName(productName);
            mainReq.setProductPic(productPic);
            CardUseDataDTO childReq = new CardUseDataDTO();
            childReq.setActivityId(String.valueOf(impId));
            childReq.setPWay(0);//固定值
            childReq.setQuantity(1);//固定值
            childReq.setTransactionType(0);//固定值
            childReq.setUserId(uid);
            List<CardUseDataVoucherDTO> vouchers = new ArrayList<>();
            CardUseDataVoucherDTO voucherDTO = new CardUseDataVoucherDTO();
            voucherDTO.setProductId(String.valueOf(productSpuId));
            voucherDTO.setTransactionCode(orderMain.getOrderNo());//主订单编号,虚拟的一个主订单对应一个订单商品
            voucherDTO.setTransactionNo(orderMain.getOrderNo());//主订单编号,虚拟的一个主订单对应一个订单商品
            vouchers.add(voucherDTO);
            childReq.setVouchers(vouchers);
            String domain = environment.getProperty("virtualOrder.domain");
            String url = domain+"/mpf-scm-interface/call/query/apply/performance/url";
            String key = environment.getProperty("virtualOrder.secretKey");
            String iv = environment.getProperty("virtualOrder.iv");
            String childReqStr = JSON.toJSONString(childReq);
            logger.info("虚拟商品去使用入参:{},uuid:{}",childReqStr,uuidString);
            String dataStr = AesCryptoUtil.encryptAesCbcFixedIV(childReqStr,key,iv);
            mainReq.setData(dataStr);
            JSONObject mainObj = (JSONObject) JSON.toJSON(mainReq);
            String response = IntegralApi.integralApi(url, mainObj);
            JSONObject obj = JSON.parseObject(response);
            if(obj.getIntValue("code")!=200){
                throw new Exception(obj.getString("msg"));
            }
            object.put("data",obj.getString("data"));
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject notifyFromMPFForCard(String data) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            String key = environment.getProperty("virtualOrder.secretKey");
            String iv = environment.getProperty("virtualOrder.iv");
            //解密
            String dataStr = AesCryptoUtil.decryptAesCbcFixedIV(data,key,iv);
            logger.info("去使用回调入参解密:{}",dataStr);
            JSONObject dataObj = JSON.parseObject(dataStr);
            CardNotifyDataDTO res = new CardNotifyDataDTO();
            res.setState(dataObj.getIntValue("state"));
            if(!StringUtils.isNullOrBlank(dataObj.getString("orderNo"))){
                res.setOrderNo(dataObj.getString("orderNo"));
            }
            if(!StringUtils.isNullOrBlank(dataObj.getString("transactionNo"))){
                res.setTransactionCode(dataObj.getString("transactionNo"));
            }
            if(!StringUtils.isNullOrBlank(dataObj.getString("errorMsg"))){
                res.setMsg(dataObj.getString("errorMsg"));
            }
            /*****回调处理逻辑*****/
            if(!StringUtils.isNullOrBlank(res.getTransactionCode())){
                PageHelper.clearPage();
                //通过订单编号找订单
                ImpOrder main = impOrderMapper.findOneByOrderNo(res.getTransactionCode());
                if(main==null){
                    logger.error("主订单信息异常:{}",res.getTransactionCode());
                }
                PageHelper.clearPage();
                ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(main.getId());
                if(productInfo==null){
                    logger.error("订单商品信息异常:{}",res.getTransactionCode());
                } else {
                    if(productInfo.getExchangeStatus()==1&&res.getState()==1){//回调成功才处理
                        if(res.getState()!=null&&res.getState()==1){
                            productInfo.setExchangeStatus(2);
                        }
                        if(!StringUtils.isNullOrBlank(res.getOrderNo())){
                            productInfo.setSupplyChainOrderNo(res.getOrderNo());
                        }
                        PageHelper.clearPage();
                        impOrderProductInfoMapper.updateVirtualInfo(productInfo);
                    }
                }
            }
        }catch (Exception e){
            logger.error("回调处理失败:{}",e.getMessage());
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject infoFromMPFForCard(long uid,long childOrderId) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            PageHelper.clearPage();
            //子订单编号查供应订单号
            ImpOrderProductInfo child = impOrderProductInfoMapper.findOneById(childOrderId);
            if(child==null){
                throw new RuntimeException("子订单号查询失败");
            }
            if(child.getActivityUserId()!= uid){
                throw new RuntimeException("订单与用户不匹配");
            }
            //判断卡券兑换状态
            String start = "",end = "";
            if(child.getValidityPeriodStart()!=null){
                start = TimeTool.timestampToString(child.getValidityPeriodStart());
            }
            if(child.getValidityPeriodEnd()!=null){
                end = TimeTool.timestampToString(child.getValidityPeriodEnd());
            }
            int exchangeStatus = TimeTool.getFinalRedemptionStatus((int) child.getExchangeStatus(),start,end);
            if(exchangeStatus!=2){
                throw new RuntimeException("订单商品兑换状态异常");
            }
            if(!StringUtils.isNullOrBlank(child.getSupplyChainOrderNo())){
                //调接口
                CardOrderShowDTO req = new CardOrderShowDTO();
                String businessId = environment.getProperty("virtualOrder.businessId");
                req.setBusinessId(businessId);
                String key = environment.getProperty("virtualOrder.secretKey");
                String iv = environment.getProperty("virtualOrder.iv");
                JSONObject data = new JSONObject();
                data.put("orderNo",child.getSupplyChainOrderNo());
                String dataStr = AesCryptoUtil.encryptAesCbcFixedIV(data.toString(),key,iv);
                req.setData(dataStr);
                String domain = environment.getProperty("virtualOrder.domain");
                String url = domain+"/mpf-scm-interface/call/query/get/order/details/url";
                JSONObject mainObj = (JSONObject) JSON.toJSON(req);
                String response = IntegralApi.integralApi(url, mainObj);
                JSONObject obj = JSON.parseObject(response);
                if(obj.getIntValue("code")!=200){
                    throw new Exception(obj.getString("msg"));
                }
                JSONObject resDataObj = obj.getJSONObject("data");
                if(!StringUtils.isNullOrBlank(resDataObj.getString("url"))){}
                object.put("data",resDataObj.getString("url"));
            }
        }catch (Exception e){
            logger.error("回调处理失败:{}",e.getMessage());
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }

    @Override
    public JSONObject saveInvitationUserInfo(InvitationUserInfoForOrderDataDto info) {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        try{
            CheckInvitationUserInfoForOrderReq.Builder req = CheckInvitationUserInfoForOrderReq.newBuilder();
            req.setInvitationId(info.getInvite_id());
            req.setInvitationUserId(info.getInvitation_user_id());
            InvitationUserInfoForOrderBo.Builder builder = InvitationUserInfoForOrderBo.newBuilder();
            InvitationUserInfoForOrderData i = info.getData();
            if(!StringUtils.isNullOrBlank(i.getName())){
                builder.setName(i.getName());
            }
            if(!StringUtils.isNullOrBlank(i.getPhone_no())){
                builder.setPhoneNo(i.getPhone_no());
            }
            if(!StringUtils.isNullOrBlank(i.getVerification_code())){
                builder.setVerificationCode(i.getVerification_code());
            }
            if(!StringUtils.isNullOrBlank(i.getId_card_no())){
                builder.setIdCardNo(i.getId_card_no());
            }
            if(!StringUtils.isNullOrBlank(i.getNumeric_word())){
                builder.setNumericWord(i.getNumeric_word());
            }
            if(!StringUtils.isNullOrBlank(i.getString_word())){
                builder.setStringWord(i.getString_word());
            }
            if(!StringUtils.isNullOrBlank(i.getOrganization_name())){
                builder.setOrganizationName(i.getString_word());
            }
            if(i.getLottery_count()!=0){
                builder.setLotteryCount(i.getLottery_count());
            }
            if(i.getGender()!=0){
                builder.setGender(i.getGender());
            }
            if (!StringUtils.isNullOrBlank(i.getRegion())){
                builder.setRegion(i.getRegion());
            }
            if(!StringUtils.isNullOrBlank(i.getImage_text())){
                builder.setImageText(i.getImage_text());
            }
            req.setData(builder.build());
            CheckInvitationUserInfoForOrderResp.Builder resp = adminBlockingStub.checkInvitationUserInfoForOrder(req.build()).toBuilder();
            if(resp.getCode()!=0){
                throw new RuntimeException(resp.getMsg());
            }
            //保存
            VmpInvOrder vmpInvOrder = new VmpInvOrder();
            com.imp.micro.service.admin.InvitationUserInfoForOrderVo.Builder res = resp.getData().toBuilder();
            vmpInvOrder.setActivityId(res.getInvitationId());
            vmpInvOrder.setInvitationUserId(res.getInvitationUserId());
            InvitationUserInfoForOrderData formData = new InvitationUserInfoForOrderData();
            if(!StringUtils.isNullOrBlank(res.getName())){
                formData.setName(res.getName());
            }
            if(!StringUtils.isNullOrBlank(res.getPhoneNo())){
                formData.setPhone_no(res.getPhoneNo());
            }
            if(!StringUtils.isNullOrBlank(res.getVerificationCode())){
                formData.setVerification_code(res.getVerificationCode());
            }
            if(!StringUtils.isNullOrBlank(res.getIdCardNo())){
                formData.setId_card_no(res.getIdCardNo());
            }
            if(!StringUtils.isNullOrBlank(res.getNumericWord())){
                formData.setNumeric_word(res.getNumericWord());
            }
            if(!StringUtils.isNullOrBlank(res.getStringWord())){
                formData.setString_word(res.getStringWord());
            }
            if(!StringUtils.isNullOrBlank(res.getOrganizationName())){
                formData.setOrganization_name(res.getOrganizationName());
            }
            if(res.getLotteryCount()!=0){
                formData.setLottery_count((int) res.getLotteryCount());
            }
            if(res.getGender()!=0){
                formData.setGender(res.getGender());
            }
            if (!StringUtils.isNullOrBlank(res.getRegion())){
                formData.setRegion(res.getRegion());
            }
            if(!StringUtils.isNullOrBlank(res.getImageText())){
                formData.setImage_text(res.getImageText());
            }
            vmpInvOrder.setFormData(JSON.toJSONString(formData));
            vmpInvOrderMapper.save(vmpInvOrder);
            object.put("data",vmpInvOrder.getId());
        }catch (Exception e){
            object.put("code","B0001");
            object.put("msg",e.getMessage());
        }
        return object;
    }
}
