package com.vmp.oms.rpc;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.PageHelper;
import com.imp.micro.service.admin.AddConfigurationDetailReq;
import com.imp.micro.service.admin.AdminGrpc;
import com.imp.micro.service.admin.GetConfigurationDetailInfoReq;
import com.imp.micro.service.admin.GetConfigurationDetailInfoResp;
import com.imp.micro.service.oms.*;
import com.vmp.oms.mapper.ImpOrderChildMapper;
import com.vmp.oms.mapper.ImpOrderExtInfoMapper;
import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.mapper.ImpOrderProductInfoMapper;
import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.pojo.ImpOrderChild;
import com.vmp.oms.pojo.ImpOrderExtInfo;
import com.vmp.oms.pojo.ImpOrderProductInfo;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.impl.cron.draw.OrderDrawService;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.TimeTool;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.client.inject.GrpcClient;
import net.devh.boot.grpc.server.service.GrpcService;

import javax.annotation.Resource;
import java.sql.Timestamp;

@GrpcService
public class OmsRpcService extends OmsGrpc.OmsImplBase {
    @Resource
    OmsService omsService;
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @Resource
    ImpOrderExtInfoMapper impOrderExtInfoMapper;
    @Resource
    ImpOrderMapper impOrderMapper;
    private final ImpOrderProductInfoMapper impOrderProductInfoMapper;
    private final ImpOrderChildMapper impOrderChildMapper;
    private final OrderDrawService orderDrawService;

    public OmsRpcService(ImpOrderProductInfoMapper impOrderProductInfoMapper, ImpOrderChildMapper impOrderChildMapper, OrderDrawService orderDrawService) {
        this.impOrderProductInfoMapper = impOrderProductInfoMapper;
        this.impOrderChildMapper = impOrderChildMapper;
        this.orderDrawService = orderDrawService;
    }

    @Override
    public void getLeaderList(TeamUpListReq request, StreamObserver<TeamUpListResp> responseObserver) {
        TeamUpListResp.Builder builder = TeamUpListResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            JSONObject obj = omsService.findImpOrderList((int) request.getImpId(),request.getNickname(),
                    request.getPhone(),
                    request.getAgentCode(),
                    request.getAgentOpenid(),
                    request.getAgentNamesList(),
                    (int) request.getStatus(),
                    (int) request.getActivityUserId(),
                    request.getOrderNo(),
                    request.getStartTime(),
                    request.getEndTime(),
                    (int) request.getPageIndex(),
                    request.getExport(),
                    (int) request.getPageSize());
            builder.setPages(obj.getIntValue("pages"));
            builder.setTotal(obj.getIntValue("total"));
            builder.setPageSize(obj.getIntValue("pageSize"));
            builder.setPageNum(obj.getIntValue("pageNum"));
            JSONArray ob = obj.getJSONArray("data");
            //处理数据
            for(int i=0;i<ob.size();i++){
                OrderListVo.Builder data = OrderListVo.newBuilder();
                JSONObject o = ob.getJSONObject(i);
                data.setId(o.getLong("id"));
                /*if(o.getIntValue("impType")==2&&o.getIntValue("status")!=3){
                    continue;//拼团不成功的团不展示在代理人我的客户里
                }*/
                int impType = o.getIntValue("impType");
                if(impType!=1){//拼团
                    //查商品信息
                    ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(o.getLong("id"));
                    if(productInfo!=null){
                        if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                            data.setProductName(productInfo.getProductName());
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                            data.setProductImg(productInfo.getProductImg());
                        }
                        data.setPrice((int) productInfo.getProductPrice());
                        data.setTeamPrice((int) productInfo.getSalePrice());
                        data.setProductImpType(productInfo.getProductImpType());
                        data.setWriteOffStatus(productInfo.getWriteOffStatus());
                        data.setPrizeLevel((int) productInfo.getPrizeLevel());
                        if(productInfo.getWriteOffTime()!=null){
                            String tt = TimeTool.timestampToString(productInfo.getWriteOffTime());
                            data.setWriteOffTime(tt);
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getWriteOffPhone())){
                            data.setWriteOffPhone(productInfo.getWriteOffPhone());
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getCustomePrizeName())){
                            data.setCustomePrizeName(productInfo.getCustomePrizeName());
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getCode())){
                            data.setCode(productInfo.getCode());
                        }
                        if(productInfo.getDeliveryTime()!=null){
                            String tt = TimeTool.timestampToString(productInfo.getDeliveryTime());
                            data.setDeliveryTime(tt);
                        }
                    }
                } else if (impType==1){
                    //通过orderMainId找childId,通过childId找productInfo
                    ImpOrderChild impOrderChild = impOrderChildMapper.findOneOfLeaderByMainId(o.getLong("id"));
                    if(impOrderChild!=null){
                        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(impOrderChild.getId());
                        if(productInfo!=null){
                            if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                                data.setProductName(productInfo.getProductName());
                            }
                            if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                                data.setProductImg(productInfo.getProductImg());
                            }
                        }
                    }
                }
                if(!StringUtils.isNullOrBlank(o.getString("orderNo"))){
                    data.setOrderNo(o.getString("orderNo"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("userProfilePhoto"))){
                    data.setUserProfilePhoto(o.getString("userProfilePhoto"));
                }
                if(impType!=1){
                    JSONObject mainData = o.getJSONObject("impMainData");
                    if(mainData!=null&&!StringUtils.isNullOrBlank(mainData.getString("name"))){
                        data.setUserNickname(mainData.getString("name"));
                    }
                } else {
                    if(!StringUtils.isNullOrBlank(o.getString("userNickname"))){
                        data.setUserNickname(o.getString("userNickname"));
                    }
                }

                if(!StringUtils.isNullOrBlank(o.getString("activityUserId"))){
                    data.setActivityUserId(o.getLong("activityUserId"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("userPhone"))){
                    data.setUserPhone(o.getString("userPhone"));
                }

                data.setStatus(o.getIntValue("status"));
                if(!StringUtils.isNullOrBlank(o.getString("createTime"))){
                    long c = o.getLong("createTime");
                    String createTime = TimeTool.timestampToString(c,"");
                    data.setCreateTime(createTime);
                }

                if(!StringUtils.isNullOrBlank(o.getString("updateTime"))){
                    long c = o.getLong("updateTime");
                    String updateTime = TimeTool.timestampToString(c,"");
                    data.setUpdateTime(updateTime);
                }

                if(!StringUtils.isNullOrBlank(o.getString("shareUserPhone"))){
                    data.setShareUserPhone(o.getString("shareUserPhone"));
                }else{
                    data.setShareUserPhone("");
                }
                if(!StringUtils.isNullOrBlank(o.getString("shareUserNickname"))){
                    data.setShareUserNickname(o.getString("shareUserNickname"));
                } else {
                    data.setShareUserNickname("");
                }
                long en = 0,ex = 0;
                Integer enInt = o.getInteger("activityEndTime");
                if(enInt!=null){
                    en = enInt;
                }
                Integer exInt = o.getInteger("orderExpirationTime");
                if(exInt!=null){
                    ex = exInt;
                }

                if(en>0&&ex>0){
                    //计算结束时间,活动结束时间
                    long min = Math.min(en,ex);
                    String endTime = TimeTool.timestampToString(min,"");
                    data.setEndTime(endTime);
                }

                AgentInfoVo.Builder agent = AgentInfoVo.newBuilder();
                PageHelper.clearPage();
                ImpOrderExtInfo ext = impOrderExtInfoMapper.findOneByMainId(o.getIntValue("id"));
                if(!StringUtils.isNullOrBlank(ext.getAgentCode())){
                    agent.setAgentCode(ext.getAgentCode());
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentName())){
                    agent.setAgentName(ext.getAgentName());
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentPhone())){
                    agent.setAgentPhone(ext.getAgentPhone());
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentOrg())){
                    agent.setAgentOrg(ext.getAgentOrg());
                }

                data.setAgent(agent);
                builder.addData(data);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void getLeaderDetail(LeaderDetailReq request, StreamObserver<TeamUpListResp> responseObserver) {
        TeamUpListResp.Builder builder = TeamUpListResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            JSONObject obj = omsService.findImpChildOrderDetail(request.getOrderId(), (int) request.getPageIndex(), (int) request.getPageSize());
            builder.setPages(obj.getIntValue("pages"));
            builder.setTotal(obj.getIntValue("total"));
            builder.setPageSize(obj.getIntValue("pageSize"));
            builder.setPageNum(obj.getIntValue("pageNum"));
            JSONArray ob = obj.getJSONArray("data");
            //处理数据
            long mainId = request.getOrderId();
            ImpOrder mainObj = impOrderMapper.findOneById(mainId);
            long impType = mainObj.getImpType();
            if(impType==2){
                //拼团,团长姓名
                LeaderInfoDTO.Builder leader = LeaderInfoDTO.newBuilder();
                if(!StringUtils.isNullOrBlank(mainObj.getOrderNo())){
                    leader.setOrderNo(mainObj.getOrderNo());
                }
                leader.setStatus(mainObj.getStatus());
                if(!StringUtils.isNullOrBlank(mainObj.getImpMainData())){
                    JSONObject mainData = JSON.parseObject(mainObj.getImpMainData());
                    leader.setName(mainData.getString("name"));
                }
                if(!StringUtils.isNullOrBlank(mainObj.getUserPhone())){
                    leader.setPhone(mainObj.getUserPhone());
                }
                if(mainObj.getCreateTime()!=null){
                    String createTime = TimeTool.timestampToString(mainObj.getCreateTime());
                    leader.setCreateTime(createTime);
                }
                //开团奖品信息
                long orderId = mainId;
                ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(orderId);
                if(productInfo==null){
                    throw new Exception("开团商品不存在");
                }
                if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                    leader.setProductName(productInfo.getProductName());
                }
                if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                    leader.setProductImg(productInfo.getProductImg());
                }
                builder.setLeader(leader);
            }
            for(int i=0;i<ob.size();i++){
                OrderListVo.Builder data = OrderListVo.newBuilder();
                JSONObject o = ob.getJSONObject(i);
                data.setId(o.getLong("id"));
                if(!StringUtils.isNullOrBlank(o.getString("orderNo"))){
                    data.setOrderNo(o.getString("orderNo"));
                }
                if(!StringUtils.isNullOrBlank(o.getString("userProfilePhoto"))){
                    data.setUserProfilePhoto(o.getString("userProfilePhoto"));
                }
                if(impType == 2){
                    JSONObject childData = o.getJSONObject("impChildData");
                    if(!StringUtils.isNullOrBlank(childData.getString("name"))){
                        data.setUserNickname(childData.getString("name"));
                    }
                } else {
                    if(!StringUtils.isNullOrBlank(o.getString("userNickname"))){
                        data.setUserNickname(o.getString("userNickname"));
                    }
                }
                //商品名称图片,子订单
                ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(o.getLong("id"));
                if(productInfo!=null){
                    if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                        data.setProductName(productInfo.getProductName());
                    }
                    if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                        data.setProductImg(productInfo.getProductImg());
                    }
                }
                if(!StringUtils.isNullOrBlank(o.getString("userPhone"))){
                    data.setUserPhone(o.getString("userPhone"));
                }
                if(!StringUtils.isNullOrBlank(o.getString("shareUserPhone"))){
                    data.setShareUserPhone(o.getString("shareUserPhone"));
                }else{
                    data.setShareUserPhone("");
                }
                if(!StringUtils.isNullOrBlank(o.getString("shareUserNickname"))){
                    data.setShareUserNickname(o.getString("shareUserNickname"));
                } else {
                    data.setShareUserNickname("");
                }
                PageHelper.clearPage();
                ImpOrder main = impOrderMapper.findOneById(o.getIntValue("mainId"));
                data.setStatus((int) main.getStatus());
                if(!StringUtils.isNullOrBlank(o.getString("createTime"))){
                    data.setCreateTime(o.getString("createTime"));
                }
                data.setOrderNo(main.getOrderNo());
                builder.addData(data);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void getMemberList(TeamUpListReq request, StreamObserver<TeamUpListResp> responseObserver) {
        TeamUpListResp.Builder builder = TeamUpListResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            JSONObject obj = omsService.findImpChildOrderList((int) request.getImpId(),
                    request.getNickname(),
                    request.getPhone(),
                    request.getAgentCode(),
                    (int) request.getStatus(),
                    request.getOrderNo(),
                    request.getStartTime(),
                    request.getEndTime(),
                    request.getSharePhone(),
                    (int) request.getPageIndex(),
                    (int) request.getPageSize());
            builder.setPages(obj.getIntValue("pages"));
            builder.setTotal(obj.getIntValue("total"));
            builder.setPageSize(obj.getIntValue("pageSize"));
            builder.setPageNum(obj.getIntValue("pageNum"));
            JSONArray ob = obj.getJSONArray("data");
            //处理数据
            for(int i=0;i<ob.size();i++){
                OrderListVo.Builder data = OrderListVo.newBuilder();
                JSONObject o = ob.getJSONObject(i);
                data.setId(o.getLong("id"));
                if(!StringUtils.isNullOrBlank(o.getString("mainNo"))){
                    data.setOrderNo(o.getString("mainNo"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("userProfilePhoto"))){
                    data.setUserProfilePhoto(o.getString("userProfilePhoto"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("userNickname"))){
                    data.setUserNickname(o.getString("userNickname"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("userPhone"))){
                    data.setUserPhone(o.getString("userPhone"));
                }

                if(!StringUtils.isNullOrBlank(o.getString("createTime"))){
                    long c = o.getLong("createTime");
                    String createTime = TimeTool.timestampToString(c,"");
                    data.setCreateTime(createTime);
                }
                if(!StringUtils.isNullOrBlank(o.getString("updateTime"))){
                    long c = o.getLong("updateTime");
                    String updateTime = TimeTool.timestampToString(c,"");
                    data.setUpdateTime(updateTime);
                }
                if(!StringUtils.isNullOrBlank(o.getString("shareUserPhone"))){
                    data.setShareUserPhone(o.getString("shareUserPhone"));
                }else{
                    data.setShareUserPhone("");
                }
                PageHelper.clearPage();
                ImpOrder main = impOrderMapper.findOneById(o.getIntValue("mainId"));
                Timestamp en = main.getActivityEndTime();
                Timestamp ex = main.getOrderExpirationTime();
                long enTime = TimeTool.convertTimestampToLong(en);
                long exTime = TimeTool.convertTimestampToLong(ex);
                //计算结束时间,活动结束时间
                long min = Math.min(enTime,exTime);
                String endTime = TimeTool.timestampToString(min,"");
                data.setEndTime(endTime);
                data.setStatus((int) main.getStatus());
                if(!StringUtils.isNullOrBlank(o.getString("shareUserNickname"))){
                    data.setShareUserNickname(o.getString("shareUserNickname"));
                } else {
                    data.setShareUserNickname("");
                }
                if(main.getImpType()==2){//拼团
                    //查商品信息
                    ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(o.getLong("id"));
                    if(productInfo!=null){
                        if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                            data.setProductName(productInfo.getProductName());
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                            data.setProductImg(productInfo.getProductImg());
                        }
                        data.setPrice((int) productInfo.getProductPrice());
                        data.setTeamPrice((int) productInfo.getSalePrice());
                    }
                } else if(main.getImpType()==1){//普通订单
                    //查商品信息
                    ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(o.getLong("id"));
                    if(productInfo!=null){
                        if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                            data.setProductName(productInfo.getProductName());
                        }
                        if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                            data.setProductImg(productInfo.getProductImg());
                        }
                    }
                }
                AgentInfoVo.Builder agent = AgentInfoVo.newBuilder();
                PageHelper.clearPage();
                ImpOrderExtInfo ext = impOrderExtInfoMapper.findOneByMainId(o.getIntValue("mainId"));
                if(ext == null){
                    throw new Exception("代理人信息异常");
                }
                if(!StringUtils.isNullOrBlank(ext.getAgentCode())){
                    agent.setAgentCode(ext.getAgentCode());
                } else {
                    agent.setAgentCode("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentName())){
                    agent.setAgentName(ext.getAgentName());
                } else {
                    agent.setAgentName("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentPhone())){
                    agent.setAgentPhone(ext.getAgentPhone());
                } else {
                    agent.setAgentPhone("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentOrg())){
                    agent.setAgentOrg(ext.getAgentOrg());
                } else {
                    agent.setAgentOrg("");
                }

                data.setAgent(agent);
                builder.addData(data);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void getUserTeamUpStatus(GetUserTeamUpStatusReq request, StreamObserver<GetUserTeamUpStatusResp> responseObserver) {
        GetUserTeamUpStatusResp.Builder builder = GetUserTeamUpStatusResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("操作成功");
        try{
            JSONObject obj = omsService.xboxUserTeamUpInfo(request.getOpenid());
            for(int i=0;i<obj.getJSONArray("data").size();i++){
                UserTeamUpStatusVo.Builder impId = UserTeamUpStatusVo.newBuilder();
                long id = obj.getJSONArray("data").getLong(i);
                impId.setImpId(id);
                builder.addData(impId);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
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
    public void getProductList(GetProductListReq request, StreamObserver<TeamUpListResp> responseObserver) {
        TeamUpListResp.Builder builder = TeamUpListResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            JSONObject obj = omsService.findImpProductList((int) request.getImpId(),
                    request.getPhone(),
                    request.getAgentCode(),
                    request.getAgentNamesList(),
                    (int) request.getStatus(),
                    request.getOrderNo(),
                    request.getStartTime(),
                    request.getEndTime(),
                    request.getProductName(),
                    (int) request.getPageIndex(),
                    request.getExport(),
                    (int) request.getPageSize());
            builder.setPages(obj.getIntValue("pages"));
            builder.setTotal(obj.getIntValue("total"));
            builder.setPageSize(obj.getIntValue("pageSize"));
            builder.setPageNum(obj.getIntValue("pageNum"));
            JSONArray ob = obj.getJSONArray("data");
            //处理数据
            for(int i=0;i<ob.size();i++){
                OrderListVo.Builder data = OrderListVo.newBuilder();
                JSONObject o = ob.getJSONObject(i);
                //组织数据,商品及核销有关
                if(!StringUtils.isNullOrBlank(o.getString("productName"))){
                    data.setProductName(o.getString("productName"));
                }
                if(!StringUtils.isNullOrBlank(o.getString("productImg"))){
                    data.setProductImg(o.getString("productImg"));
                }
                data.setProductImpType(o.getIntValue("productImpType"));
                data.setPrice(o.getIntValue("productPrice"));
                data.setTeamPrice(o.getIntValue("salePrice"));
                if(!StringUtils.isNullOrBlank(o.getString("writeOffPhone"))){
                    data.setWriteOffPhone(o.getString("writeOffPhone"));
                }
                data.setWriteOffStatus(o.getIntValue("writeOffStatus"));
                if(!StringUtils.isNullOrBlank(o.getString("writeOffTime"))){
                    Timestamp t = o.getTimestamp("writeOffTime");
                    String tt = TimeTool.timestampToString(t);
                    data.setWriteOffTime(tt);
                }
                //活动
                PageHelper.clearPage();
                ImpOrder main = impOrderMapper.findOneById(o.getIntValue("mainId"));
                Timestamp en = main.getActivityEndTime();
                Timestamp ex = main.getOrderExpirationTime();
                long enTime = TimeTool.convertTimestampToLong(en);
                long exTime = TimeTool.convertTimestampToLong(ex);
                //计算结束时间,活动结束时间
                long min = Math.min(enTime,exTime);
                String endTime = TimeTool.timestampToString(min,"");
                data.setEndTime(endTime);
                if(!StringUtils.isNullOrBlank(main.getOrderNo())){
                    data.setOrderNo(main.getOrderNo());
                }
                if(!StringUtils.isNullOrBlank(main.getImpMainData())){
                    JSONObject nameObj = JSON.parseObject(main.getImpMainData());
                    data.setUserNickname(nameObj.getString("name"));
                }
                if(!StringUtils.isNullOrBlank(main.getUserPhone())){
                    data.setUserPhone(main.getUserPhone());
                }
                //订单状态
                data.setStatus((int) main.getStatus());
                if(o.getLong("childId")<=0){
                    //开团商品
//                    if(!StringUtils.isNullOrBlank(main.getUserPhone())){
//                        data.setUserPhone(main.getUserPhone());
//                    }
                    String createTime = TimeTool.timestampToString(main.getCreateTime());
                    data.setCreateTime(createTime);
                    String updateTime = TimeTool.timestampToString(main.getUpdateTime());
                    data.setUpdateTime(updateTime);
                } else {
                    ImpOrderChild child = impOrderChildMapper.findOneById(o.getLong("childId"));
//                    if(!StringUtils.isNullOrBlank(child.getUserPhone())){
//                        data.setUserPhone(child.getUserPhone());
//                    }
                    String createTime = TimeTool.timestampToString(child.getCreateTime());
                    data.setCreateTime(createTime);
                    String updateTime = TimeTool.timestampToString(child.getUpdateTime());
                    data.setUpdateTime(updateTime);
                    if(!StringUtils.isNullOrBlank(child.getImpChildData())){
                        JSONObject nameObj = JSON.parseObject(child.getImpChildData());
                        data.setUserHelpName(nameObj.getString("name"));
                    }
                    if(!StringUtils.isNullOrBlank(child.getUserPhone())){
                        data.setUserHelpPhone(child.getUserPhone());
                    }

                }
                data.setId(o.getIntValue("id"));
                data.setImpType(2);
                AgentInfoVo.Builder agent = AgentInfoVo.newBuilder();
                PageHelper.clearPage();
                ImpOrderExtInfo ext = impOrderExtInfoMapper.findOneByMainId(o.getIntValue("mainId"));
                if(ext == null){
                    throw new Exception("代理人信息异常");
                }
                if(!StringUtils.isNullOrBlank(ext.getAgentCode())){
                    agent.setAgentCode(ext.getAgentCode());
                } else {
                    agent.setAgentCode("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentName())){
                    agent.setAgentName(ext.getAgentName());
                } else {
                    agent.setAgentName("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentPhone())){
                    agent.setAgentPhone(ext.getAgentPhone());
                } else {
                    agent.setAgentPhone("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentOrg())){
                    agent.setAgentOrg(ext.getAgentOrg());
                } else {
                    agent.setAgentOrg("");
                }

                data.setAgent(agent);
                builder.addData(data);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void getProductListTypeTwo(GetProductListTypeTwoReq request, StreamObserver<TeamUpListResp> responseObserver) {
        TeamUpListResp.Builder builder = TeamUpListResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            JSONObject obj = omsService.findImpProductListTypeTwo((int) request.getImpId(),
                    (int) request.getImpType(),
                    request.getPhone(),
                    request.getAgentCode(),
                    request.getAgentNamesList(),
                    (int) request.getStatus(),
                    request.getOrderNo(),
                    request.getStartTime(),
                    request.getEndTime(),
                    (int) request.getWriteOffStatus(),
                    request.getProductName(),
                    (int)request.getProductType(),
                    (int)request.getExchangeStatus(),
                    request.getExchangeNo(),
                    (int) request.getPageIndex(),
                    request.getExport(),
                    (int) request.getPageSize());
            builder.setPages(obj.getIntValue("pages"));
            builder.setTotal(obj.getIntValue("total"));
            builder.setPageSize(obj.getIntValue("pageSize"));
            builder.setPageNum(obj.getIntValue("pageNum"));
            JSONArray ob = obj.getJSONArray("data");
            //处理数据
            for(int i=0;i<ob.size();i++){
                OrderListVo.Builder data = OrderListVo.newBuilder();
                JSONObject o = ob.getJSONObject(i);
                //组织数据,商品及核销有关
                if(!StringUtils.isNullOrBlank(o.getString("productName"))){
                    data.setProductName(o.getString("productName"));
                }
                if(!StringUtils.isNullOrBlank(o.getString("productImg"))){
                    data.setProductImg(o.getString("productImg"));
                }
                data.setAmount(o.getLongValue("amount"));
                data.setProductImpType(o.getIntValue("productImpType"));
                data.setPrice(o.getIntValue("productPrice"));
                data.setTeamPrice(o.getIntValue("salePrice"));
                data.setWriteOffStatus(o.getIntValue("writeOffStatus"));
                if(!StringUtils.isNullOrBlank(o.getString("writeOffTime"))){
                    Timestamp t = o.getTimestamp("writeOffTime");
                    String tt = TimeTool.timestampToString(t);
                    data.setWriteOffTime(tt);
                }
                if(!StringUtils.isNullOrBlank(o.getString("writeOffPhone"))){
                    data.setWriteOffPhone(o.getString("writeOffPhone"));
                }
                //团长
                //活动
                PageHelper.clearPage();
                ImpOrder main = impOrderMapper.findOneById(o.getIntValue("mainId"));
                if(request.getImpType()!=4){
                    Timestamp en = main.getActivityEndTime();
                    Timestamp ex = main.getOrderExpirationTime();
                    long enTime = TimeTool.convertTimestampToLong(en);
                    long exTime = TimeTool.convertTimestampToLong(ex);
                    //计算结束时间,活动结束时间
                    long min = Math.min(enTime,exTime);
                    String endTime = TimeTool.timestampToString(min,"");
                    data.setEndTime(endTime);
                }

                if(!StringUtils.isNullOrBlank(main.getOrderNo())){
                    data.setOrderNo(main.getOrderNo());
                }
                if(!StringUtils.isNullOrBlank(main.getImpMainData())){
                    JSONObject nameObj = JSON.parseObject(main.getImpMainData());
                    data.setUserNickname(nameObj.getString("name"));
                }
                if(!StringUtils.isNullOrBlank(main.getUserPhone())){
                    data.setUserPhone(main.getUserPhone());
                }
                if(o.getLong("childId")<=0){
                    //开团商品
                    String createTime = TimeTool.timestampToString(main.getCreateTime());
                    data.setCreateTime(createTime);
                    String updateTime = TimeTool.timestampToString(main.getUpdateTime());
                    data.setUpdateTime(updateTime);
                } else {
                    ImpOrderChild child = impOrderChildMapper.findOneById(o.getLong("childId"));
                    String createTime = TimeTool.timestampToString(child.getCreateTime());
                    data.setCreateTime(createTime);
                    String updateTime = TimeTool.timestampToString(child.getUpdateTime());
                    data.setUpdateTime(updateTime);
                    if(!StringUtils.isNullOrBlank(child.getImpChildData())){
                        JSONObject nameObj = JSON.parseObject(child.getImpChildData());
                        data.setUserHelpName(nameObj.getString("name"));
                    }
                    if(!StringUtils.isNullOrBlank(child.getUserPhone())){
                        data.setUserHelpPhone(child.getUserPhone());
                    }
                }
                //团状态
                data.setStatus((int) main.getStatus());
                data.setId(o.getIntValue("id"));
                data.setImpType(2);
                data.setProductType(1);
                //虚拟商品新增状态
                if(o.getIntValue("productType")==2){
                    data.setProductType(2);
                    data.setExchangeStatus(o.getIntValue("exchangeStatus"));
                    data.setSupplyChainSpuId(o.getLongValue("supplyChainSpuId"));
                    if(!StringUtils.isNullOrBlank(o.getString("supplyChainOrderNo"))){
                        data.setSupplyChainOrderNo(o.getString("supplyChainOrderNo"));
                    }
                    if(!StringUtils.isNullOrBlank(o.getString("exchangeTime"))){
                        Timestamp t = o.getTimestamp("exchangeTime");
                        String tt = TimeTool.timestampToString(t);
                        data.setExchangeTime(tt);
                    }
                }
                AgentInfoVo.Builder agent = AgentInfoVo.newBuilder();
                PageHelper.clearPage();
                ImpOrderExtInfo ext = impOrderExtInfoMapper.findOneByMainId(o.getIntValue("mainId"));
                if(ext == null){
                    throw new Exception("代理人信息异常");
                }
                if(!StringUtils.isNullOrBlank(ext.getAgentCode())){
                    agent.setAgentCode(ext.getAgentCode());
                } else {
                    agent.setAgentCode("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentName())){
                    agent.setAgentName(ext.getAgentName());
                } else {
                    agent.setAgentName("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentPhone())){
                    agent.setAgentPhone(ext.getAgentPhone());
                } else {
                    agent.setAgentPhone("");
                }

                if(!StringUtils.isNullOrBlank(ext.getAgentOrg())){
                    agent.setAgentOrg(ext.getAgentOrg());
                } else {
                    agent.setAgentOrg("");
                }

                data.setAgent(agent);
                builder.addData(data);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void orderDeliveryTriggerFromBms(OrderDeliveryTriggerFromBmsReq request, StreamObserver<OrderDeliveryTriggerFromBmsResp> responseObserver) {
        OrderDeliveryTriggerFromBmsResp.Builder builder = OrderDeliveryTriggerFromBmsResp.newBuilder();
        builder.setCode(0);
        builder.setMsg("查询成功");
        try{
            orderDrawService.scheduleOrderDrawJob(request.getJobKey(),request.getParams(),request.getStartTimeStr());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }catch (Exception e){
            builder.setCode(1);
            builder.setMsg(e.getMessage());
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }
    }
}
