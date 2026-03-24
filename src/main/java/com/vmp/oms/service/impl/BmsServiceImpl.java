package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.imp.micro.service.admin.*;
import com.imp.micro.service.ums.*;
import com.vmp.oms.mapper.ImpOrderChildMapper;
import com.vmp.oms.mapper.ImpOrderExtInfoMapper;
import com.vmp.oms.mapper.ImpOrderMapper;
import com.vmp.oms.mapper.ImpOrderProductInfoMapper;
import com.vmp.oms.pojo.ImpOrder;
import com.vmp.oms.pojo.ImpOrderChild;
import com.vmp.oms.pojo.ImpOrderExtInfo;
import com.vmp.oms.pojo.ImpOrderProductInfo;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.utils.ArrayUtils;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.TimeTool;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.InvalidParameterException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Service
public class BmsServiceImpl implements BmsService {
    private static Logger logger = LoggerFactory.getLogger(BmsServiceImpl.class);
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    private final ImpOrderChildMapper impOrderChildMapper;
    private final ImpOrderExtInfoMapper impOrderExtInfoMapper;
    private final ImpOrderMapper impOrderMapper;
    private final ImpOrderProductInfoMapper impOrderProductInfoMapper;

    public BmsServiceImpl(ImpOrderChildMapper impOrderChildMapper, ImpOrderExtInfoMapper impOrderExtInfoMapper, ImpOrderMapper impOrderMapper, ImpOrderProductInfoMapper impOrderProductInfoMapper) {
        this.impOrderChildMapper = impOrderChildMapper;
        this.impOrderExtInfoMapper = impOrderExtInfoMapper;
        this.impOrderMapper = impOrderMapper;
        this.impOrderProductInfoMapper = impOrderProductInfoMapper;
    }

    @Override
    public JSONObject indexInfo(long impId, long userId) throws Exception {
        GetConfigurationMainInfoReq.Builder req = GetConfigurationMainInfoReq.newBuilder();
        req.setImpId(impId);
        //主表
        GetConfigurationMainInfoResp.Builder res = adminBlockingStub.getConfigurationMainInfo(req.build()).toBuilder();
        if(res.getCode() != 0){
           throw new Exception(res.getMsg());
        }
        String mainStr = StringUtils.message2json(res.build());
        JSONObject object = new JSONObject();
        JSONObject mainObj = JSON.parseObject(mainStr);
        JSONObject obj = mainObj.getJSONObject("data");
        obj.remove("key");
        obj.remove("secret");
        object.put("main",obj);
        int type = res.getData().getType();

        //子表
        GetConfigurationDetailInfoReq.Builder reqDetail = GetConfigurationDetailInfoReq.newBuilder();
        reqDetail.setImpId(impId);
        GetConfigurationDetailInfoResp.Builder resDetail = adminBlockingStub.getConfigurationDetailInfo(reqDetail.build()).toBuilder();
        if(resDetail.getCode() != 0){
            throw new Exception(resDetail.getMsg());
        }
        String detailStr = StringUtils.message2json(resDetail.build());
        JSONObject detailObj = JSON.parseObject(detailStr);

        //开奖时间是否大于当前时间
        long currentTimeMillis = System.currentTimeMillis();
        long currentTimeSeconds = currentTimeMillis / 1000;
        JSONObject detail = detailObj.getJSONObject("data");
        Timestamp openTime = detail.getTimestamp("orderOpenTime");
        if(openTime!=null){
            long openTimeLong = TimeTool.convertTimestampToLong(openTime);
            long openTimeLongSeconds = openTimeLong/1000;
            if(openTimeLongSeconds>currentTimeSeconds){
                detail.put("orderOpenTimeCheck",true);//没有到开奖时间
            } else {
                detail.put("orderOpenTimeCheck",false);//已到开奖时间
            }
        }
        object.put("detail",detail);

        //h5
        GetH5ConfigurationInfoReq.Builder reqH5 = GetH5ConfigurationInfoReq.newBuilder();
        reqH5.setImpId(impId);
        GetH5ConfigurationInfoResp.Builder resH5 = adminBlockingStub.getH5ConfigurationInfo(reqH5.build()).toBuilder();
        if(resH5.getCode() != 0){
            throw new Exception(resH5.getMsg());
        }
        String h5Str = StringUtils.message2json(resH5.build());
        JSONObject h5Obj = JSON.parseObject(h5Str);
        object.put("h5",h5Obj.get("data"));

        //h5 detail
        if(type==2){
            GetH5ConfigurationDetailInfoReq.Builder reqH5Detail = GetH5ConfigurationDetailInfoReq.newBuilder();
            reqH5Detail.setImpId(impId);
            GetH5ConfigurationDetailInfoResp.Builder respH5Detail = adminBlockingStub.getH5ConfigurationDetailInfo(reqH5Detail.build()).toBuilder();
            if(respH5Detail.getCode()!= 0){
                throw new Exception(respH5Detail.getMsg());
            }
            String h5DetailStr = StringUtils.message2json(respH5Detail.build());
            JSONObject h5DetailObj = JSON.parseObject(h5DetailStr);
            object.put("h5Detail",h5DetailObj.get("data"));
        }
        //h5 draw
        if(type==3){
            GetH5ConfigurationDrawInfoReq.Builder reqH5Draw = GetH5ConfigurationDrawInfoReq.newBuilder();
            reqH5Draw.setImpId(impId);
            GetH5ConfigurationDrawInfoResp.Builder respH5DrawRes = adminBlockingStub.getH5ConfigurationDrawInfo(reqH5Draw.build()).toBuilder();
            if(respH5DrawRes.getCode()!= 0){
                throw new Exception(respH5DrawRes.getMsg());
            }
            String h5DrawStr = StringUtils.message2json(respH5DrawRes.build());
            JSONObject h5draw = JSON.parseObject(h5DrawStr);
            object.put("h5Draw",h5draw.get("data"));
        }
        //用户id
        object.put("userId",userId);
        //是否更新过用户信息
        GetUserInfoReq.Builder uReq = GetUserInfoReq.newBuilder();
        uReq.setAUid(userId);
        GetUserInfoResp.Builder u = umsBlockingStub.getUserInfo(uReq.build()).toBuilder();
        String nickname = "";
        String phone = "";
        String photo = "";
        if(u.getData().getNickname()!=null){
            nickname = u.getData().getNickname();
        }
        if(u.getData().getPhone()!=null){
            phone = u.getData().getPhone();
        }
        if(u.getData().getProfilePhoto()!=null){
            photo = u.getData().getProfilePhoto();
        }
        if(type ==1 ){
            if(StringUtils.isNullOrBlank(nickname) || StringUtils.isNullOrBlank(phone) || StringUtils.isNullOrBlank(photo)){
                object.put("isUpdateInfo",true);//是否需要跟新个人信息
            } else {
                object.put("isUpdateInfo",false);
            }
        } else if (type == 2) {
            //拼团用户更新逻辑,活动用户表没有手机号就授权
            //是否有手机号
            GetActivityUserInfoReq.Builder userReq = GetActivityUserInfoReq.newBuilder();
            userReq.setAUid(userId);
            GetActivityUserInfoResp userResp = umsBlockingStub.getActivityUserInfo(userReq.build());
            if(userResp.getCode()!=0){
                throw new Exception(userResp.getMsg());
            }
            ActivityUserInfoDTO.Builder user = userResp.getData().toBuilder();
            if(!StringUtils.isNullOrBlank(user.getPhone())){
                object.put("isUpdateInfo",false);//不需要获取
            } else {
                object.put("isUpdateInfo",true);//需要获取
            }
        }

        if(type==2||type==3){//组团和定时抽奖都需要查核销状态
            //查询用户开团(成功)和奖品未核销的信息 writeOffStatus 1 未核销 2 已核销 3 无需核销
            List<ImpOrder> successList = impOrderMapper.findSuccessList(impId,userId);
            if(successList.size()>0){//开团成功
                object.put("isWriteOff",false);
                for(ImpOrder item: successList){
                    //查开团奖品核销状态
                    ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(item.getId());
                    if(productInfo!=null){
                        if(productInfo.getShipSwitch() == 2 && productInfo.getWriteOffStatus() == 1){
                            object.put("isWriteOff",true);
                        }
                    }
                }
            }
        }
        PageHelper.clearPage();

        if(type==1){
            object.put("orderInfo",null);
            // 1. 查用户开团订单 (Leader)
            ImpOrderChild leaderChild = impOrderChildMapper.findOneOfLeaderByActivityUserId(userId);
            object.put("myOrder", buildOrderInfo(leaderChild));

            // 2. 查用户组团订单 (Member)
            ImpOrderChild memberChild = impOrderChildMapper.findOneOfMemberByActivityUserId(userId);
            object.put("joinOrder", buildOrderInfo(memberChild));

            //兼容不报错,暂时使用,需要前端修改
            object.put("orderInfo", buildOrderInfo(leaderChild));
        } else if (type == 2) {
            //查订单
            ImpOrder main = impOrderMapper.findActiveOneByImpIdAndUid(impId,userId);
            if(main != null){
                JSONObject o = new JSONObject();
                PageHelper.clearPage();
                ImpOrderExtInfo extInfo = impOrderExtInfoMapper.findOneByMainId(main.getId());
                if(extInfo==null){
                    throw new Exception("代理人信息异常");
                }
                ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(main.getId());
                if(productInfo==null){
                    throw new Exception("开团奖品信息异常");
                }
                o.put("agentId",extInfo.getAgentId());
                o.put("orderId",main.getId());
                o.put("productId",productInfo.getProductId());
                object.put("orderInfo",o);
            } else {
                object.put("orderInfo",null);
            }
        } else if (type == 3) {
            //查预约订单
            List<ImpOrder> list = impOrderMapper.findUserDrawOrder(impId,userId,3);//定时抽奖
            JSONObject listObj = new JSONObject();
            if(list==null||list.size()<=0){
                object.put("drawOrderList",listObj);
            } else {
                ObjectMapper mapper = new ObjectMapper();
                try {
                    List<String> codeList = new ArrayList<>();
                    for(ImpOrder item:list){
                       ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(item.getId());
                       if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getCode())){
                           codeList.add(productInfo.getCode());
                       }
                    }
                    if(codeList.size()>0){
                        String jsonString = mapper.writeValueAsString(codeList);
                        JSONArray jsonArray = JSONArray.parseArray(jsonString);
                        object.put("drawOrderList",jsonArray);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e.getMessage());
                }
            }
        }

        //查商品配置主表活动类型是拼团就查
        if(type==2||type==3){
            GetImpProductListByImpIdReq.Builder proReq = GetImpProductListByImpIdReq.newBuilder();
            proReq.setImpId(impId);
            if(type==3){
                proReq.setType(3);//定时抽奖查商品
            } else {
                proReq.setType(1);//拼团 开团奖品需要选择 所以只查开团奖品
            }
            GetImpProductListByImpIdResp.Builder proResp = adminBlockingStub.getImpProductListByImpId(proReq.build()).toBuilder();
            if(proResp.getCode() != 0){
                throw new Exception(proResp.getMsg());
            }
            String proStr = StringUtils.message2json(proResp.build());
            JSONObject proObj = JSON.parseObject(proStr);
            object.put("product",proObj.get("data"));

            //助力表单
            GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
            detailReq.setImpId(impId);
            PageHelper.clearPage();
            GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
            if(detailRes.getCode()!=0){
                throw new IllegalArgumentException(detailRes.getMsg());
            }
            String helpStr = StringUtils.message2json(detailRes.build());
            JSONObject helpObj = JSON.parseObject(helpStr);
            JSONObject childHelp = helpObj.getJSONObject("data");
            if(childHelp==null){
                throw new Exception("活动配置子表查询失败");
            }
            logger.info("获取到的后台配置子表内容:{}",childHelp);
            JSONObject rules = childHelp.getJSONObject("rules");
            JSONObject help;
            if(rules!=null){
                help = rules.getJSONObject("help");
                if(help!=null){
                    object.put("help",help);
                }
            }
        }
        return object;
    }

    // ---------------------------------------------------------
    /**
     * 抽取公共逻辑：将 ImpOrderChild 转换为前端需要的 JSONObject
     */
    private JSONObject buildOrderInfo(ImpOrderChild child) throws Exception {
        if (child == null) {
            return null;
        }

        JSONObject o = new JSONObject();
        o.put("shareUserId", child.getShareUserId());
        o.put("orderId", child.getMainId());

        // 统一清除分页插件状态
        PageHelper.clearPage();

        // 统一查询扩展信息
        ImpOrderExtInfo extInfo = impOrderExtInfoMapper.findOneByMainId(child.getMainId());
        if (extInfo == null) {
            // 建议区分一下异常，方便定位是哪种订单出的错
            throw new Exception("订单 " + child.getMainId() + " 代理人信息异常");
        }
        o.put("agentId", extInfo.getAgentId());

        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(child.getId());
        if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductName())){
            o.put("productName",productInfo.getProductName());
        }
        if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductImg())){
            o.put("productImg",productInfo.getProductImg());
        }

        return o;
    }

    @Override
    public JSONObject teamPurchaseProductInfo(long impId,long productId,long uid) throws Exception {
        GetImpProductByIdReq.Builder req = GetImpProductByIdReq.newBuilder();
        req.setProductId(productId);
        GetImpProductByIdResp.Builder product = adminBlockingStub.getImpProductById(req.build()).toBuilder();
        if(product.getCode() != 0){
            throw new Exception(product.getMsg());
        }
        if(product.getData().getImpId() != impId){
            throw new IllegalArgumentException("活动与奖品不匹配");
        }
        JSONObject object = new JSONObject();
        String proStr = StringUtils.message2json(product.build());
        JSONObject proObj = JSON.parseObject(proStr);
        object.put("product",proObj.get("data"));

        //查活动类型 主表有
        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
        mainReq.setImpId(impId);
        GetConfigurationMainInfoResp.Builder mainRes = adminBlockingStub.getConfigurationMainInfo(mainReq.build()).toBuilder();
        if(mainRes.getCode() != 0){
            throw new Exception(mainRes.getMsg());
        }
        String mainStr = StringUtils.message2json(mainRes.build());
        JSONObject mainObj = JSON.parseObject(mainStr);
        object.put("main",mainObj.get("data"));
        int type = mainRes.getData().getType();

        if(type!=3){
            //是否有手机号
            GetActivityUserInfoReq.Builder userReq = GetActivityUserInfoReq.newBuilder();
            userReq.setAUid(uid);
            GetActivityUserInfoResp userResp = umsBlockingStub.getActivityUserInfo(userReq.build());
            if(userResp.getCode()!=0){
                throw new Exception(userResp.getMsg());
            }
            ActivityUserInfoDTO.Builder user = userResp.getData().toBuilder();
            if(!StringUtils.isNullOrBlank(user.getPhone())){
                object.put("isPhone",false);//不需要获取
            } else {
                object.put("isPhone",true);//需要获取
            }
        }
        //开团是否需要提交资料
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(impId);
        PageHelper.clearPage();
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new IllegalArgumentException(detailRes.getMsg());
        }
        String detailStr = StringUtils.message2json(detailRes.build());
        JSONObject detailObj = JSON.parseObject(detailStr);
        JSONObject child = detailObj.getJSONObject("data");
        if(child==null){
            throw new RuntimeException("活动配置子表查询失败");
        }
        logger.info("获取到的后台配置子表内容:{}",child);
        JSONObject rules = child.getJSONObject("rules");
        JSONObject up,draw;
        if(rules!=null){
            up = rules.getJSONObject("up");
            if(up!=null){
                object.put("up",up);
            }
            draw = rules.getJSONObject("draw");
            if(draw!=null){
                object.put("draw",draw);
            }
        }
        return object;
    }

    @Override
    public JSONObject getConfigurationMain(long impId) {
        GetConfigurationMainInfoReq.Builder req = GetConfigurationMainInfoReq.newBuilder();
        req.setImpId(impId);
        //主表
        GetConfigurationMainInfoResp.Builder res = adminBlockingStub.getConfigurationMainInfo(req.build()).toBuilder();
        if(res.getCode() != 0){
            throw new RuntimeException(res.getMsg());
        }
        String mainStr = StringUtils.message2json(res.build());
        JSONObject object = new JSONObject();
        JSONObject mainObj = JSON.parseObject(mainStr);
        object.put("main",mainObj.get("data"));
        return object;
    }

    @Override
    public JSONObject getConfigurationChild(long impId,long orderId) {
        //活动规则,是否允许重复组团,组团有效期,成团人数,是否启用黑名单,黑名单提示语,可抽奖次数,组团名额限制
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(impId);
        detailReq.setOrderId(orderId);
        PageHelper.clearPage();
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new IllegalArgumentException(detailRes.getMsg());
        }
        String mainStr = StringUtils.message2json(detailRes.build());
        JSONObject object = new JSONObject();
        JSONObject mainObj = JSON.parseObject(mainStr);
        object.put("child",mainObj.get("data"));
        return object;
    }

    @Override
    public void activityStatusCheck(long impId) {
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
    public void activityBlacklistCheck(long impId,long aUid) {
        //活动规则,是否允许重复组团,组团有效期,成团人数,是否启用黑名单,黑名单提示语,可抽奖次数,组团名额限制
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(impId);
        PageHelper.clearPage();
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new IllegalArgumentException(detailRes.getMsg());
        }
        AddConfigurationDetailReq.Builder detailInfo = detailRes.getData().toBuilder();
        //用户信息
        GetUserInfoReq.Builder uReq = GetUserInfoReq.newBuilder();
        uReq.setAUid(aUid);
        PageHelper.clearPage();
        GetUserInfoResp.Builder uRes = umsBlockingStub.getUserInfo(uReq.build()).toBuilder();
        UserInfoDTO.Builder uInfo = uRes.getData().toBuilder();
        String phone = uInfo.getPhone();
        //判断用户是否在黑名单中
        int blacklistSwitch = detailInfo.getBlacklistSwitch();
        if(blacklistSwitch == 1){//开启了黑名单校验
            GetImpBlackListWithPhoneReq.Builder blacklistReq = GetImpBlackListWithPhoneReq.newBuilder();
            blacklistReq.setPhone(phone);
            blacklistReq.setImpId(impId);
            GetImpBlackListWithPhoneResp.Builder blacklistResp = adminBlockingStub.getImpBlackListWithPhone(blacklistReq.build()).toBuilder();
            if(blacklistResp.getCode()!=0){//查黑名单报错
                throw new IllegalArgumentException("黑名单异常");
            }
            List<ImpBlacklistVo> blacklistVos = blacklistResp.getDataList();
            if(blacklistVos.size()>0){//查到数据
                throw new IllegalArgumentException(detailInfo.getBlacklistMsg());
            }
        }
    }

    @Override
    public void activityTeamUpRepeatCheck(long impId, long aUid) {
        //活动规则,是否允许重复组团,组团有效期,成团人数,是否启用黑名单,黑名单提示语,可抽奖次数,组团名额限制
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(impId);
        PageHelper.clearPage();
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new IllegalArgumentException(detailRes.getMsg());
        }
        AddConfigurationDetailReq.Builder detailInfo = detailRes.getData().toBuilder();
        //查是否可用重复组团的配置
        int multipleTimesSwitch = detailInfo.getMultipleTimesSwitch();
        PageHelper.clearPage();
        //查应成功和进行中的团(团长)
        List<ImpOrder> activeList = impOrderMapper.findActiveList(impId,aUid);
        List<ImpOrder> successList = impOrderMapper.findSuccessList(impId,aUid);
        //查应成功和进行中的团(助力)
        PageHelper.clearPage();
        List<ImpOrderChild> aChildList = impOrderChildMapper.findActiveList(impId,aUid);
        List<ImpOrderChild> aSuccessList = impOrderChildMapper.findSuccessList(impId,aUid);
        if(multipleTimesSwitch == 2 && (activeList.size()>0||successList.size()>0||aChildList.size()>0||aSuccessList.size()>0)){//不允许重复组团
            throw new InvalidParameterException("仅限新用户参与!");//开团或者助力都只能搞一次
        }
    }

    @Override
    public void activityTeamUpLimitCheck(long impId) {
        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
        detailReq.setImpId(impId);
        PageHelper.clearPage();
        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
        if(detailRes.getCode()!=0){
            throw new IllegalArgumentException(detailRes.getMsg());
        }
        AddConfigurationDetailReq.Builder detailInfo = detailRes.getData().toBuilder();
        int teamUpLimitSwitch = detailInfo.getTeamUpLimitSwitch();
        if(teamUpLimitSwitch == 2){//限制名额
            //查名额
            int max = detailInfo.getTeamUpLimitMax();
            PageHelper.clearPage();
            //已经成功的团数,根据活动id查进行中和已完成的数量
            List<ImpOrder> nList = impOrderMapper.findActiveSuccessListByImpId(impId);
            if( nList.size() >= max ){
                throw new IllegalArgumentException(detailInfo.getTeamUpLimitMsg());
            }
        }
    }

    @Override
    public JSONObject indexBaseInfo(long impId) throws Exception {
        JSONObject object = new JSONObject();
        object.put("code","00000");
        object.put("msg","操作成功");
        GetConfigurationMainInfoReq.Builder req = GetConfigurationMainInfoReq.newBuilder();
        req.setImpId(impId);
        //主表
        GetConfigurationMainInfoResp.Builder res = adminBlockingStub.getConfigurationMainInfo(req.build()).toBuilder();
        if(res.getCode() != 0){
            throw new Exception(res.getMsg());
        }
        String mainStr = StringUtils.message2json(res.build());
        JSONObject mainObj = JSON.parseObject(mainStr);
        JSONObject obj = mainObj.getJSONObject("data");
        obj.remove("key");
        obj.remove("secret");
        object.put("main",obj);

        //子表
        GetConfigurationDetailInfoReq.Builder reqDetail = GetConfigurationDetailInfoReq.newBuilder();
        reqDetail.setImpId(impId);
        GetConfigurationDetailInfoResp.Builder resDetail = adminBlockingStub.getConfigurationDetailInfo(reqDetail.build()).toBuilder();
        if(resDetail.getCode() != 0){
            throw new Exception(resDetail.getMsg());
        }
        String detailStr = StringUtils.message2json(resDetail.build());
        JSONObject detailObj = JSON.parseObject(detailStr);
        JSONObject detail = detailObj.getJSONObject("data");
        object.put("detail",detail);

        //h5
        GetH5ConfigurationInfoReq.Builder reqH5 = GetH5ConfigurationInfoReq.newBuilder();
        reqH5.setImpId(impId);
        GetH5ConfigurationInfoResp.Builder resH5 = adminBlockingStub.getH5ConfigurationInfo(reqH5.build()).toBuilder();
        if(resH5.getCode() != 0){
            throw new Exception(resH5.getMsg());
        }
        String h5Str = StringUtils.message2json(resH5.build());
        JSONObject h5Obj = JSON.parseObject(h5Str);
        object.put("h5",h5Obj.get("data"));

        //h5SignInInfo
        GetH5ConfigurationSignInInfoReq.Builder reqH5Sign = GetH5ConfigurationSignInInfoReq.newBuilder();
        reqH5Sign.setImpId(impId);
        GetH5ConfigurationSignInInfoResp.Builder resH5Sign = adminBlockingStub.getH5ConfigurationSignInInfo(reqH5Sign.build()).toBuilder();
        if(resH5Sign.getCode()!= 0){
            throw new Exception(resH5Sign.getMsg());
        }
        JSONObject h5Sign = JSON.parseObject(resH5Sign.getData());
        object.put("h5SignInInfo",h5Sign);
        return object;
    }
}
