package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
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
import com.vmp.oms.service.ImpOrderService;
import com.vmp.oms.service.impl.cron.order.OrderCancelService;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.order.TeamUpCreateDTO;
import com.vmp.oms.utils.order.TeamUpListDTO;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.security.InvalidParameterException;
import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImpOrderServiceImpl implements ImpOrderService {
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
    @Autowired
    private OrderCancelService cancelService;
    private final ImpOrderProductInfoMapper impOrderProductInfoMapper;

    public ImpOrderServiceImpl(ImpOrderProductInfoMapper impOrderProductInfoMapper) {
        this.impOrderProductInfoMapper = impOrderProductInfoMapper;
    }

    @Override
    public void add(ImpOrder order) {
        impOrderMapper.add(order);
    }
    @Override
    public ImpOrder findOneById(long id) {
        return impOrderMapper.findOneById(id);
    }
    private static Logger logger = LoggerFactory.getLogger(ImpOrderServiceImpl.class);
//    @Override
//    @Transactional
//    public long createOrder(long aUid, TeamUpCreateDTO info) throws InvalidParameterException, IllegalArgumentException, SchedulerException {
//        logger.info("uid:{}",aUid);
//        logger.info("info:{}",JSON.toJSONString(info));
//        GetActivityUserInfoReq.Builder auReq = GetActivityUserInfoReq.newBuilder();
//        auReq.setAUid(aUid);
//        PageHelper.clearPage();
//        GetActivityUserInfoResp.Builder au = umsBlockingStub.getActivityUserInfo(auReq.build()).toBuilder();
//        if(au.getCode()!=0){
//            throw new IllegalArgumentException(au.getMsg());
//        }
//        //获取活动信息
//        GetConfigurationMainInfoReq.Builder mainReq = GetConfigurationMainInfoReq.newBuilder();
//        mainReq.setImpId(info.getImpId());
//        PageHelper.clearPage();
//        GetConfigurationMainInfoResp.Builder main = adminBlockingStub.getConfigurationMainInfo(mainReq.build()).toBuilder();
//        if(main.getCode()!=0){
//            throw new IllegalArgumentException(main.getMsg());
//        }
//        AddConfigurationMainReq.Builder mainRes = main.getData().toBuilder();
//        //获取活动开始结束时间,获取活动状态 1 未开始 2 进行中 4 已结束 5 已暂停 6 已删除
//        String startTime = mainRes.getStartTime();
//        String endTime = mainRes.getEndTime();
//        int status = TimeTool.validateActivityTime(startTime,endTime);
//        int mainStatus = mainRes.getStatus();
//        //先判断表中状态 1 未开始 4 已结束 5 已暂停 6 已删除 都不能组团
//        int[] forbiddenStatus = {1, 4, 5, 6};
//        if(ArrayUtils.contains(status,forbiddenStatus)||ArrayUtils.contains(mainStatus,forbiddenStatus)){
//            int[] timeStatus = {1, 4};
//            if(ArrayUtils.contains(status,timeStatus)){
//                String msg="";
//                if(status==1){
//                    msg = "活动未开始";
//                } else if(status==4){
//                    msg = "活动已结束";
//                }
//                throw new IllegalArgumentException(msg);
//            }
//            int[] adminStatus = {5, 6};
//            if(ArrayUtils.contains(mainStatus,adminStatus)){
//                String msg="";
//                if(mainStatus == 5){
//                    msg = "活动已暂停";
//                } else if (mainStatus == 6) {
//                    msg = "活动已删除";
//                }
//                throw new IllegalArgumentException(msg);
//            }
//        }
//
//        //活动规则,是否允许重复组团,组团有效期,成团人数,是否启用黑名单,黑名单提示语,可抽奖次数,组团名额限制
//        GetConfigurationDetailInfoReq.Builder detailReq = GetConfigurationDetailInfoReq.newBuilder();
//        detailReq.setImpId(info.getImpId());
//        detailReq.setOrderId(info.getOrderId());
//        PageHelper.clearPage();
//        GetConfigurationDetailInfoResp.Builder detailRes = adminBlockingStub.getConfigurationDetailInfo(detailReq.build()).toBuilder();
//        if(detailRes.getCode()!=0){
//            throw new IllegalArgumentException(detailRes.getMsg());
//        }
//        AddConfigurationDetailReq.Builder detailInfo = detailRes.getData().toBuilder();
//        //基于订单的校验,是否允许重复组团,组团名额限制（限制数,提示语）
//        //创建订单前的校验,组团有效期,成团人数,是否启用黑名单
//        ImpOrder orderMain = new ImpOrder();
//        orderMain.setImpId(info.getImpId());
//        int period = detailInfo.getValidityPeriod();
//        int num = detailInfo.getParticipationNum();
//        orderMain.setActivityValidityPeriod(period);//活动有效时间,单位分钟
//        java.sql.Timestamp activityEndTime = TimeTool.timestampFromString(endTime);
//        orderMain.setActivityEndTime(activityEndTime);
//        orderMain.setActivityParticipationNum(num);
//        Timestamp exTime = TimeTool.addMinutesToCurrentTime(period);
//        orderMain.setOrderExpirationTime(exTime);
//        orderMain.setActivityUserId(aUid);
//
//        //用户信息
//        GetUserInfoReq.Builder uReq = GetUserInfoReq.newBuilder();
//        uReq.setAUid(aUid);
//        PageHelper.clearPage();
//        GetUserInfoResp.Builder uRes = umsBlockingStub.getUserInfo(uReq.build()).toBuilder();
//        UserInfoDTO.Builder uInfo = uRes.getData().toBuilder();
//        String phone = uInfo.getPhone();
//        //判断用户是否在黑名单中
//        int blacklistSwitch = detailInfo.getBlacklistSwitch();
//        if(blacklistSwitch == 1){//开启了黑名单校验
//            GetImpBlackListWithPhoneReq.Builder blacklistReq = GetImpBlackListWithPhoneReq.newBuilder();
//            blacklistReq.setPhone(phone);
//            blacklistReq.setImpId(info.getImpId());
//            GetImpBlackListWithPhoneResp.Builder blacklistResp = adminBlockingStub.getImpBlackListWithPhone(blacklistReq.build()).toBuilder();
//            if(blacklistResp.getCode()!=0){//查黑名单报错
//                throw new IllegalArgumentException("黑名单异常");
//            }
//            List<ImpBlacklistVo> blacklistVos = blacklistResp.getDataList();
//            if(blacklistVos.size()>0){//查到数据
//                throw new IllegalArgumentException(detailInfo.getBlacklistMsg());
//            }
//        }
//        String photo = uInfo.getProfilePhoto();
//        if(!StringUtils.isNullOrBlank(photo)){
//            orderMain.setUserProfilePhoto(uInfo.getProfilePhoto());
//        }
//        if(!StringUtils.isNullOrBlank(uInfo.getNickname())){
//            orderMain.setUserNickname(uInfo.getNickname());
//        }
//        if(!StringUtils.isNullOrBlank(uInfo.getPhone())){
//            orderMain.setUserPhone(uInfo.getPhone());
//        }
//        String orderNo = String.valueOf((new SnowflakeIdGenerator(3)).nextId());
//        orderMain.setOrderNo(orderNo);
//        orderMain.setImpId(info.getImpId());
//        //查是否可用重复组团的配置
//        int multipleTimesSwitch = detailInfo.getMultipleTimesSwitch();
//        PageHelper.clearPage();
//        //仅限新用户参与屏蔽
//        if(multipleTimesSwitch==2){
//            //查应成功和进行中的团(团长)
//            List<ImpOrder> activeList = impOrderMapper.findActiveList(info.getImpId(),aUid);
//            List<ImpOrder> successList = impOrderMapper.findSuccessList(info.getImpId(),aUid);
//            if((activeList.size()>0||successList.size()>0)){//不允许重复开团
//                throw new InvalidParameterException("不允许重复开团!");//开团只能搞一次
//            }
//        }
//        //查是否可以重复助力
//        int multipleHelpSwitch = detailInfo.getMultipleHelpSwitch();
//        if(multipleHelpSwitch==2){//不允许重复助力
//            //查应成功和进行中的团(助力)
//            PageHelper.clearPage();
//            List<ImpOrderChild> aChildList = impOrderChildMapper.findActiveList(info.getImpId(),aUid);
//            List<ImpOrderChild> aSuccessList = impOrderChildMapper.findSuccessList(info.getImpId(),aUid);
//            if((aChildList.size()>0||aSuccessList.size()>0)){//不允许重复助力
//                throw new InvalidParameterException("不允许重复助力!");//助力都只能搞一次
//            }
//        }
//        //判断黑名单 缺
//
//        //判断主表是否需要新增数据,如果是助力的话不需要,带shareUserId就是助力
//        long shareUserId = info.getShareUserId();
//        long mainId;
//        String mainNo;
//        if(shareUserId <= 0){
//            //判断是否开启了组团名额限制
//            int teamUpLimitSwitch = detailInfo.getTeamUpLimitSwitch();
//            if(teamUpLimitSwitch == 2){//限制名额
//                //查名额
//                int max = detailInfo.getTeamUpLimitMax();
//                PageHelper.clearPage();
//                //已经成功的团数,根据活动id查进行中和已完成的数量
//                List<ImpOrder> nList = impOrderMapper.findActiveSuccessListByImpId(info.getImpId());
//                if( nList.size() >= max ){
//                    throw new IllegalArgumentException(detailInfo.getTeamUpLimitMsg());
//                }
//            }
//            mainNo = orderNo;
//            orderMain.setStatus(1);
//            add(orderMain);
//            mainId = orderMain.getId();
//            //从主订单主订单获取活动结束时间,订单过期时间
//            long activityEx = TimeTool.getRemainingMilliseconds(orderMain.getActivityEndTime());
//            long orderEx = TimeTool.getRemainingMilliseconds(orderMain.getOrderExpirationTime());
//            long min = Math.min(activityEx,orderEx);
//            logger.info("推送延迟消息:{},时间{}",mainId,min);
//            long minSecond = TimeTool.millisecondsToRoundedSeconds(min);
//            JSONObject jsonObject = JSONObject.parseObject("{\"orderId\":"+mainId+"}");
//            cancelService.scheduleCancelOrderJob("orderKey"+mainId, jsonObject, (int) minSecond);
//        } else {
//            //查主表id,查活动状态
//            mainId = info.getOrderId();
//            PageHelper.clearPage();
//            //判断团的状态 long impId, ImpOrder main
//            ImpOrder orderNumberInfo = impOrderMapper.findOneById(mainId);
//            if(orderNumberInfo == null){
//                throw new IllegalArgumentException("订单不存在!");
//            }
//            mainNo = orderNumberInfo.getOrderNo();
//            TeamUpListDTO mStatus = getTeamUpDetail(info.getImpId(),orderNumberInfo);
//            if(mStatus.getStatus()==2){
//                throw new IllegalArgumentException("该团已失效，助力失败!");
//            }
//            if(mStatus.getStatus()==3){
//                throw new IllegalArgumentException("该团已组团成功，助力失败!");
//            }
//            PageHelper.clearPage();
//            //计算当前助力人数,小于可用助力不改状态
//            List<ImpOrderChild> memberNumList = impOrderChildMapper.countActiveMemberNum(mainId);
//            int memberNum = memberNumList.size();
//            if((memberNum+1)>=orderNumberInfo.getActivityParticipationNum()){//当前助力已完成就能成功就修改状态
//                PageHelper.clearPage();
//                ImpOrder mOrder = impOrderMapper.findOneById(mainId);
//                if(mOrder.getStatus()==2){
//                    throw new IllegalArgumentException("该团已失效，助力失败!");
//                }
//                if(mOrder.getStatus()==3){
//                    throw new IllegalArgumentException("该团已组团成功，助力失败!");
//                }
//                mOrder.setStatus(3);
//                impOrderMapper.update(mOrder);
//            }
//        }
//        //子表维护
//        ImpOrderChild child = new ImpOrderChild();
//        child.setMainId(mainId);
//        child.setMainNo(mainNo);
//        child.setActivityUserId(aUid);
//        //获取用户信息
//        child.setUserProfilePhoto(orderMain.getUserProfilePhoto());
//        child.setUserNickname(orderMain.getUserNickname());
//        child.setUserPhone(orderMain.getUserPhone());
//        //是否有介绍人
//        if(shareUserId > 0){
//            GetUserInfoReq.Builder shareReq = GetUserInfoReq.newBuilder();
//            shareReq.setAUid(shareUserId);
//            GetUserInfoResp.Builder shareRes = umsBlockingStub.getUserInfo(shareReq.build()).toBuilder();
//            if(shareRes.getCode() != 0){
//                throw new IllegalArgumentException(shareRes.getMsg());
//            }
//            UserInfoDTO.Builder userInfo = shareRes.getData().toBuilder();
//            child.setShareUserId(shareUserId);
//            if(!StringUtils.isNullOrBlank(userInfo.getProfilePhoto())){
//                child.setShareUserProfilePhoto(userInfo.getProfilePhoto());
//            }
//            if(!StringUtils.isNullOrBlank(userInfo.getNickname())){
//                child.setShareUserNickname(userInfo.getNickname());
//            }
//            if(!StringUtils.isNullOrBlank(userInfo.getPhone())){
//                child.setShareUserPhone(userInfo.getPhone());
//            }
//        }
//        impOrderChildMapper.add(child);
//        //代理人信息维护
//        long agentId = info.getAgentId();
//        long agentActivityId = info.getAgentActivityId();
//        GetAgentInfoByIdReq.Builder agentReq = GetAgentInfoByIdReq.newBuilder();
//        agentReq.setAgentId(agentId);
//        agentReq.setAgentActivityId(agentActivityId);
//        PageHelper.clearPage();
//        GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoById(agentReq.build()).toBuilder();
//        if(agentRes.getCode()!= 0){
//            throw new IllegalArgumentException(agentRes.getMsg());
//        }
//        AgentInfoDTO.Builder agentInfo = agentRes.getData().toBuilder();
//        ImpOrderExtInfo ext = new ImpOrderExtInfo();
//        ext.setMainId(mainId);
//        ext.setAgentId(info.getAgentId());
//        String agentCode = agentInfo.getNumericWord();
//        String agentName = agentInfo.getName();
//        String agentPhone = agentInfo.getPhone();
//        String agentOrg = agentInfo.getOrganizationName();
//        String agentOpenid = agentInfo.getOpenid();
//        if(!StringUtils.isNullOrBlank(agentCode)){
//            ext.setAgentCode(agentCode);
//        }
//        if(!StringUtils.isNullOrBlank(agentName)){
//            ext.setAgentName(agentName);
//        }
//        if(!StringUtils.isNullOrBlank(agentPhone)){
//            ext.setAgentPhone(agentPhone);
//        }
//        if(!StringUtils.isNullOrBlank(agentOrg)){
//            ext.setAgentOrg(agentOrg);
//        }
//        if(!StringUtils.isNullOrBlank(agentOpenid)){
//            ext.setAgentOpenid(agentOpenid);
//        }
//        if(shareUserId <= 0){//没有分享人说明是组团,维护代理人信息
//            impOrderExtInfoMapper.add(ext);
//        }
//        //开启集福维护订单商品表
//        //查是否开启集福
//        int fuCardsSwitch = detailInfo.getFuCardsSwitch();
//        if(fuCardsSwitch == 2){//开启了集福
//            //查集福商品列表
//            GetImpProductListByImpIdReq.Builder productReq = GetImpProductListByImpIdReq.newBuilder();
//            productReq.setImpId(info.getImpId());
//            GetImpProductListByImpIdResp.Builder productRpcRes = adminBlockingStub.getImpProductListByImpId(productReq.build()).toBuilder();
//            if(productRpcRes.getCode()!=0){
//                throw new RuntimeException(productRpcRes.getMsg());
//            }
//            //校验福卡数量
//            int participationNum = detailInfo.getParticipationNum();
//            if(productRpcRes.getDataCount()<=0||productRpcRes.getDataCount()<participationNum){
//                throw new IllegalArgumentException("请设置正确的福卡数量");
//            }
//            Map<Integer, Integer> productStocks = new HashMap<>();
//            if(productRpcRes.getDataCount()>0){
//                List<ImpProductDTO> productList = productRpcRes.getDataList();
//                for (ImpProductDTO item:productList) {
//                    productStocks.put((int) item.getId(), (int) item.getQty());
//                }
//            }
//            //通过库存随机出来的奖项
//            Integer productId = LotteryUtil.getRandomItemByStock(productStocks);
//            if(productId==null){
//                throw new RuntimeException("商品库存不足");
//            }
//            //通过id获取奖品详细信息
//            GetImpProductByIdReq.Builder productInfoReq = GetImpProductByIdReq.newBuilder();
//            productInfoReq.setProductId(productId);
//            GetImpProductByIdResp.Builder productInfoRes = adminBlockingStub.getImpProductById(productInfoReq.build()).toBuilder();
//            if(productInfoRes.getCode()!=0){
//                throw new RuntimeException(productInfoRes.getMsg());
//            }
//            String mainStr = StringUtils.message2json(productInfoRes.build());
//            JSONObject mainObj = JSON.parseObject(mainStr);
//            JSONObject product = mainObj.getJSONObject("data");
//            //组织订单商品信息
//            ImpOrderProductInfo codeInfo = new ImpOrderProductInfo();
//            if(product.getLong("id")>0){
//                codeInfo.setProductId(product.getLong("id"));
//            }
//            if(product.getIntValue("productType")>0){
//                codeInfo.setProductType(product.getIntValue("productType"));
//            }
//            if(!StringUtils.isNullOrBlank(product.getString("name"))){
//                codeInfo.setProductName(product.getString("name"));
//            }
//            if(!StringUtils.isNullOrBlank(product.getString("thumb"))){
//                codeInfo.setProductImg(product.getString("thumb"));
//            }
//            impOrderProductInfoMapper.add(codeInfo);
//        }
//        return mainId;
//    }

    /**
     * 创建订单核心逻辑（重构版）
     */
    @Override
    @Transactional
    public long createOrder(long aUid, TeamUpCreateDTO info) throws InvalidParameterException, IllegalArgumentException, SchedulerException {
        logger.info("createOrder start - uid:{}, info:{}", aUid, JSON.toJSONString(info));

        // 1. 获取并校验用户信息
        UserInfoDTO userInfo = getAndValidateUser(aUid);
        logger.info("createOrder - userInfo:{}", JSON.toJSONString(userInfo));

        // 2. 获取并校验活动主信息（状态、时间）
        AddConfigurationMainReq mainConfig = getAndValidateActivityMain(info.getImpId());
        logger.info("createOrder - mainConfig:{}", JSON.toJSONString(mainConfig));

        // 3. 获取活动详细规则配置
        AddConfigurationDetailReq detailConfig = getDetailConfig(info.getImpId(), info.getOrderId());
        logger.info("createOrder - detailConfig:{}", JSON.toJSONString(detailConfig));

        // 判断当前意图是否为“助力” (shareUserId > 0) 且有目标订单 (orderId > 0)
        if (info.getShareUserId() > 0 && info.getOrderId() > 0) {
            // 查询数据库：该用户是否已经参与过活动（是否助力过其他订单包含当前订单）
            boolean hasJoined = checkUserHasJoined(info.getImpId(),aUid,detailConfig);
            logger.info("createOrder - hasJoined:{}", hasJoined);
            if (hasJoined) {
                logger.info("监测到用户[{}]已助力过订单[{}]，触发自动降级策略 -> [转为开团模式]", aUid, info.getOrderId());

                // --- 动作：重写DTO参数，伪装成开团请求 ---
                info.setAccessPoint(1); // 标记为“开团”模式
                info.setShareUserId(0); // 抹除邀请人，视为团长
                info.setOrderId(0);     // 抹除目标订单ID，视为新单

                // 因为入参变了，之前的 detailConfig 是针对“助力”的，
                // 现在我们要进行“开团”校验，必须重新获取对应的开团配置。
                // 如果不刷新，第4步可能会拿着“助力配置”去校验，导致逻辑混乱。
                detailConfig = getDetailConfig(info.getImpId(), 0);
            }
        }
        boolean isLeader = info.getShareUserId() <= 0;
        logger.info("createOrder - isLeader:{},info:{}", isLeader, JSON.toJSONString(info));
        logger.info("createOrder - checkUserEligibility:{}", JSON.toJSONString(info));

        // 4. 用户资格前置校验（黑名单、重复参与）
        checkUserEligibility(aUid, info.getImpId(),isLeader, userInfo.getPhone(), detailConfig);
        logger.info("createOrder - checkUserEligibility pass");

        // 5. 核心业务分流：团长开团 OR 成员助力
        long mainId,childId;
        String mainNo;
        ImpOrder orderMainTemplate = buildBaseOrder(info.getImpId(),mainConfig.getType(), aUid, userInfo, detailConfig, mainConfig.getEndTime());
        if (isLeader) {
            // --- 团长开团逻辑 ---
            ImpOrder newOrder = handleLeaderCreate(orderMainTemplate, detailConfig);
            mainId = newOrder.getId();
            mainNo = newOrder.getOrderNo();
        } else {
            // --- 成员助力逻辑 ---
            ImpOrder targetOrder = handleMemberJoin(info.getOrderId(), detailConfig);
            mainId = targetOrder.getId();
            mainNo = targetOrder.getOrderNo();
            // 助力者继承团长的一些显示信息（如果需要，此处逻辑可视业务调整）
        }

        // 6. 创建子订单（参与记录）
        childId = createChildOrder(mainId, mainNo, aUid, userInfo, info.getShareUserId());

        // 7. 只有开团才保存代理人信息
        if (isLeader) {
            saveAgentInfo(mainId, info.getAgentId(), info.getAgentActivityId());
        }

        // 8. 处理集福/发奖逻辑
        handleFuCards(mainId,childId, info.getImpId(), detailConfig);

        if (isLeader) {
            return mainId;
        } else {
            return childId;
        }
    }

    // =================================================================================
    //                                  私有辅助方法
    // =================================================================================

    public boolean checkUserHasJoined(long impId, long uid,AddConfigurationDetailReq detailConfig) {
        logger.info("checkUserHasJoined - impId:{} uid:{} detailConfig:{}", impId, uid, JSON.toJSONString(detailConfig));
        if (detailConfig.getMultipleHelpSwitch() == 2) {//不允许重复助力
            List<ImpOrderChild> activeChild = impOrderChildMapper.findActiveList(impId, uid);
            logger.info("checkUserHasJoined - activeChild:{}", JSON.toJSONString(activeChild));
            List<ImpOrderChild> successChild = impOrderChildMapper.findSuccessList(impId, uid);
            logger.info("checkUserHasJoined - successChild:{}", JSON.toJSONString(successChild));
            if (!activeChild.isEmpty() || !successChild.isEmpty()) {
                return true;
            }
        }
        return false;
    }


    /**
     * 步骤1: 校验用户
     */
    private UserInfoDTO getAndValidateUser(long aUid) {
        GetActivityUserInfoReq auReq = GetActivityUserInfoReq.newBuilder().setAUid(aUid).build();
        GetActivityUserInfoResp auResp = umsBlockingStub.getActivityUserInfo(auReq);
        if (auResp.getCode() != 0) {
            throw new IllegalArgumentException(auResp.getMsg());
        }

        GetUserInfoReq uReq = GetUserInfoReq.newBuilder().setAUid(aUid).build();
        GetUserInfoResp uRes = umsBlockingStub.getUserInfo(uReq);
        return uRes.getData();
    }

    /**
     * 步骤2: 校验活动主状态和时间
     */
    private AddConfigurationMainReq getAndValidateActivityMain(long impId) {
        GetConfigurationMainInfoReq mainReq = GetConfigurationMainInfoReq.newBuilder().setImpId(impId).build();
        GetConfigurationMainInfoResp mainResp = adminBlockingStub.getConfigurationMainInfo(mainReq);
        if (mainResp.getCode() != 0) {
            throw new IllegalArgumentException(mainResp.getMsg());
        }
        AddConfigurationMainReq mainConfig = mainResp.getData();

        // 校验逻辑
        int status = TimeTool.validateActivityTime(mainConfig.getStartTime(), mainConfig.getEndTime());
        int mainStatus = mainConfig.getStatus();

        // 状态 1 未开始 4 已结束 5 已暂停 6 已删除
        int[] forbiddenStatus = {1, 4, 5, 6};
        if (ArrayUtils.contains(status, forbiddenStatus) || ArrayUtils.contains(mainStatus, forbiddenStatus)) {
            if (status == 1) throw new IllegalArgumentException("活动未开始");
            if (status == 4) throw new IllegalArgumentException("活动已结束");
            if (mainStatus == 5) throw new IllegalArgumentException("活动已暂停");
            if (mainStatus == 6) throw new IllegalArgumentException("活动已删除");
        }
        return mainConfig;
    }

    /**
     * 步骤3: 获取配置详情
     */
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

    /**
     * 步骤4: 资格检查 (黑名单 + 重复参与)
     */
    private void checkUserEligibility(long uid, long impId,boolean isLeader, String phone, AddConfigurationDetailReq detail) {
        // 4.1 黑名单校验
        if (detail.getBlacklistSwitch() == 1) {
            GetImpBlackListWithPhoneReq blacklistReq = GetImpBlackListWithPhoneReq.newBuilder()
                    .setPhone(phone)
                    .setImpId(impId)
                    .build();
            GetImpBlackListWithPhoneResp blacklistResp = adminBlockingStub.getImpBlackListWithPhone(blacklistReq);
            if (blacklistResp.getCode() != 0) {
                throw new IllegalArgumentException("黑名单服务异常");
            }
            if (blacklistResp.getDataCount() > 0) {
                throw new IllegalArgumentException(detail.getBlacklistMsg());
            }
        }

        // 4.2 重复开团校验 (2代表限制)
        if (detail.getMultipleTimesSwitch() == 2 && isLeader) {
            List<ImpOrder> activeList = impOrderMapper.findActiveList(impId, uid);
            List<ImpOrder> successList = impOrderMapper.findSuccessList(impId, uid);
            if (!activeList.isEmpty() || !successList.isEmpty()) {
                throw new InvalidParameterException("请勿重复参与!");
            }
        }

        // 4.3 重复助力校验 (2代表限制)
        if (detail.getMultipleHelpSwitch() == 2 && !isLeader) {
            List<ImpOrderChild> activeChild = impOrderChildMapper.findActiveList(impId, uid);
            List<ImpOrderChild> successChild = impOrderChildMapper.findSuccessList(impId, uid);
            if (!activeChild.isEmpty() || !successChild.isEmpty()) {
                throw new InvalidParameterException("不允许重复助力!");
            }
        }
    }

    /**
     * 构建基础订单对象
     */
    private ImpOrder buildBaseOrder(long impId,long impType, long uid, UserInfoDTO userInfo, AddConfigurationDetailReq detail, String activityEndTimeStr) {
        ImpOrder order = new ImpOrder();
        order.setImpId(impId);
        order.setActivityUserId(uid);
        order.setImpType(impType);//组团

        int period = detail.getValidityPeriod();
        order.setActivityValidityPeriod(period);
        order.setActivityParticipationNum(detail.getParticipationNum());
        order.setActivityEndTime(TimeTool.timestampFromString(activityEndTimeStr));
        order.setOrderExpirationTime(TimeTool.addMinutesToCurrentTime(period));

        if (!StringUtils.isNullOrBlank(userInfo.getProfilePhoto())) order.setUserProfilePhoto(userInfo.getProfilePhoto());
        if (!StringUtils.isNullOrBlank(userInfo.getNickname())) order.setUserNickname(userInfo.getNickname());
        if (!StringUtils.isNullOrBlank(userInfo.getPhone())) order.setUserPhone(userInfo.getPhone());

        return order;
    }

    /**
     * 逻辑分支A: 处理团长开团
     */
    private ImpOrder handleLeaderCreate(ImpOrder orderMain, AddConfigurationDetailReq detail) throws SchedulerException {
        // 名额限制校验 (2代表开启限制)
        if (detail.getTeamUpLimitSwitch() == 2) {
            List<ImpOrder> currentOrders = impOrderMapper.findActiveSuccessListByImpId(orderMain.getImpId());
            if (currentOrders.size() >= detail.getTeamUpLimitMax()) {
                throw new IllegalArgumentException(detail.getTeamUpLimitMsg());
            }
        }

        // 生成单号并保存
        String orderNo = String.valueOf((new SnowflakeIdGenerator(3)).nextId());
        orderMain.setOrderNo(orderNo);
        orderMain.setStatus(1); // 1: 进行中
        add(orderMain);

        // 设置过期取消任务
        scheduleCancelJob(orderMain);

        return orderMain;
    }

    /**
     * 逻辑分支B: 处理成员助力
     */
    private ImpOrder handleMemberJoin(long orderId, AddConfigurationDetailReq detail) {
        ImpOrder mainOrder = impOrderMapper.findOneById(orderId);
        if (mainOrder == null) {
            throw new IllegalArgumentException("订单不存在!");
        }

        // 校验目标团状态 (2:失效, 3:成功)
        TeamUpListDTO statusInfo = getTeamUpDetail(mainOrder.getImpId(), mainOrder);
        if (statusInfo.getStatus() == 2) throw new IllegalArgumentException("该团已失效，助力失败!");
        if (statusInfo.getStatus() == 3) throw new IllegalArgumentException("该团已组团成功，助力失败!");

        // 检查是否达成成团条件
        List<ImpOrderChild> members = impOrderChildMapper.countActiveMemberNum(orderId);
        // 当前已有 + 本次1人 >= 目标
        if ((members.size() + 1) >= mainOrder.getActivityParticipationNum()) {
            // 双重校验防止并发
            ImpOrder currentDbOrder = impOrderMapper.findOneById(orderId);
            if (currentDbOrder.getStatus() == 1) {
                currentDbOrder.setStatus(3); // 置为成功
                impOrderMapper.update(currentDbOrder);
            } else if (currentDbOrder.getStatus() == 2) {
                throw new IllegalArgumentException("该团已失效，助力失败!");
            }
        }
        return mainOrder;
    }

    /**
     * 辅助: 调度取消任务
     */
    private void scheduleCancelJob(ImpOrder order) throws SchedulerException {
        long activityEx = TimeTool.getRemainingMilliseconds(order.getActivityEndTime());
        long orderEx = TimeTool.getRemainingMilliseconds(order.getOrderExpirationTime());
        long minMs = Math.min(activityEx, orderEx);
        long delaySeconds = TimeTool.millisecondsToRoundedSeconds(minMs);

        logger.info("推送延迟消息 OrderId:{}, 延迟秒数:{}", order.getId(), delaySeconds);
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("orderId", order.getId());
        cancelService.scheduleCancelOrderJob("orderKey" + order.getId(), jsonObject, (int) delaySeconds);
    }

    /**
     * 步骤6: 创建子订单
     */
    private long createChildOrder(long mainId, String mainNo, long uid, UserInfoDTO userInfo, long shareUserId){
        ImpOrderChild child = new ImpOrderChild();
        child.setMainId(mainId);
        child.setMainNo(mainNo);
        child.setActivityUserId(uid);
        child.setUserProfilePhoto(userInfo.getProfilePhoto());
        child.setUserNickname(userInfo.getNickname());
        child.setUserPhone(userInfo.getPhone());

        // 处理推荐人信息
        if (shareUserId > 0) {
            GetUserInfoResp shareRes = umsBlockingStub.getUserInfo(GetUserInfoReq.newBuilder().setAUid(shareUserId).build());
            if (shareRes.getCode() == 0) {
                UserInfoDTO shareUser = shareRes.getData();
                child.setShareUserId(shareUserId);
                child.setShareUserProfilePhoto(shareUser.getProfilePhoto());
                child.setShareUserNickname(shareUser.getNickname());
                child.setShareUserPhone(shareUser.getPhone());
            }
        }
        impOrderChildMapper.add(child);
        return child.getId();
    }

    /**
     * 步骤7: 保存代理人信息
     */
    private void saveAgentInfo(long mainId, long agentId, long agentActivityId) {
        if (agentId <= 0) return;

        GetAgentInfoByIdReq agentReq = GetAgentInfoByIdReq.newBuilder()
                .setAgentId(agentId)
                .setAgentActivityId(agentActivityId)
                .build();
        GetAgentInfoByIdResp agentRes = adminBlockingStub.getAgentInfoById(agentReq);

        if (agentRes.getCode() != 0) {
            throw new IllegalArgumentException(agentRes.getMsg());
        }

        AgentInfoDTO agentInfo = agentRes.getData();
        ImpOrderExtInfo ext = new ImpOrderExtInfo();
        ext.setMainId(mainId);
        ext.setAgentId(agentId);

        if (!StringUtils.isNullOrBlank(agentInfo.getNumericWord())) ext.setAgentCode(agentInfo.getNumericWord());
        if (!StringUtils.isNullOrBlank(agentInfo.getName())) ext.setAgentName(agentInfo.getName());
        if (!StringUtils.isNullOrBlank(agentInfo.getPhone())) ext.setAgentPhone(agentInfo.getPhone());
        if (!StringUtils.isNullOrBlank(agentInfo.getOrganizationName())) ext.setAgentOrg(agentInfo.getOrganizationName());
        if (!StringUtils.isNullOrBlank(agentInfo.getOpenid())) ext.setAgentOpenid(agentInfo.getOpenid());

        impOrderExtInfoMapper.add(ext);
    }

    /**
     * 步骤8: 集福发卡/商品逻辑
     */
    private void handleFuCards(long mainId, long childId, long impId, AddConfigurationDetailReq detail) {
        // 2代表开启集福
        if (detail.getFuCardsSwitch() != 2) {
            return;
        }

        //排除掉已经集到的福卡,通过主订单号查已集到的福卡列表
        List<ImpOrderProductInfo> existingProducts = impOrderProductInfoMapper.findProductListByMainId(mainId);
        Set<Long> existingProductIds = existingProducts.stream()
                .map(ImpOrderProductInfo::getProductId)
                .collect(Collectors.toSet());
        logger.info("已集到的福卡列表: {}", existingProductIds);
        // 获取商品列表
        GetImpProductListByImpIdResp productRpcRes = adminBlockingStub.getImpProductListByImpId(
                GetImpProductListByImpIdReq.newBuilder().setImpId(impId).setType(1).build());//开团商品

        if (productRpcRes.getCode() != 0) {
            throw new RuntimeException(productRpcRes.getMsg());
        }

        // 校验库存并随机
        List<ImpProductDTO> productList = productRpcRes.getDataList();
        if (productList.size() < detail.getParticipationNum()) {
            throw new IllegalArgumentException("请设置正确的福卡数量");
        }

        Map<Integer, Integer> productStocks = new HashMap<>();
        for (ImpProductDTO item : productList) {
            // 核心逻辑：如果 ID 不在已领取的集合中，则加入抽奖池
            if (!existingProductIds.contains(item.getId())) {
                productStocks.put((int) item.getId(), (int) item.getQty());
            }
        }
        logger.info("可抽奖的福卡列表: {}", productStocks);
        // 5. 校验剩余可选数量是否满足配置要求
        // 注意：这里校验的是“剩余可抽奖的种类”是否足够
        if (existingProducts.size() >= detail.getParticipationNum() && productStocks.isEmpty()) {
            logger.info("用户已集齐所有福卡，mainId: {}", mainId);
            throw new IllegalArgumentException("用户已集齐所有福卡");
        }

        Integer productId = LotteryUtil.getRandomItemByStock(productStocks);
        if (productId == null) {
            throw new RuntimeException("商品库存不足");
        }
        logger.info("随机到的福卡ID: {}", productId);

        // 获取中奖商品详情并入库
        GetImpProductByIdResp productInfoRes = adminBlockingStub.getImpProductById(
                GetImpProductByIdReq.newBuilder().setProductId(productId).build());

        if (productInfoRes.getCode() != 0) {
            throw new RuntimeException(productInfoRes.getMsg());
        }

        // 简化的JSON解析（建议后续让RPC直接返回DTO，而不是转JSON再转回来）
        String mainStr = StringUtils.message2json(productInfoRes);
        JSONObject product = JSON.parseObject(mainStr).getJSONObject("data");

        ImpOrderProductInfo productRecord = new ImpOrderProductInfo();
        productRecord.setMainId(mainId); // 关联主订单
        productRecord.setChildId(childId);//关联子订单
        productRecord.setProductId(product.getLong("id"));
        productRecord.setProductType(product.getIntValue("productType"));
        productRecord.setProductName(product.getString("name"));
        productRecord.setProductImg(product.getString("thumb"));

        impOrderProductInfoMapper.add(productRecord);
    }

    @Override
    public List<TeamUpListDTO> getTeamUpList(long impId, long aUid, int type) throws Exception {
        logger.info("getTeamUpList impId:{} aUid:{} type:{}",impId,aUid,type);
        GetConfigurationMainInfoReq.Builder builder = GetConfigurationMainInfoReq.newBuilder();
        builder.setImpId(impId);
        GetConfigurationMainInfoResp mainRes = adminBlockingStub.getConfigurationMainInfo(builder.build());
        if(mainRes.getCode()!=0){
            throw new Exception(mainRes.getMsg());
        }
        //获取活动类型
        AddConfigurationMainReq.Builder mainInfo = mainRes.getData().toBuilder();
        int activityType = mainInfo.getType();
        List<TeamUpListDTO> reList = new ArrayList<>();
        if(activityType==1){//组团
            if(type == 1){
                PageHelper.clearPage();
                List<ImpOrder> list = impOrderMapper.findLeaderList(impId,aUid);
                for(int i=0;i< list.size();i++){
                    ImpOrder m = list.get(i);
                    TeamUpListDTO obj = getTeamUpDetail(impId,m);
                    ImpOrderChild leader = impOrderChildMapper.findOneOfLeaderByMainId(m.getId());
                    if(leader!=null){
                        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(leader.getId());
                        if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                            obj.setProductImg(productInfo.getProductImg());
                        }
                        if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductName())){
                            obj.setProductName(productInfo.getProductName());
                        }
                    }
                    reList.add(obj);
                }
            } else if(type == 2){
                PageHelper.clearPage();
                List<ImpOrderChild> list = impOrderChildMapper.findMemberList(impId,aUid);
                for(int i=0;i< list.size();i++){
                    ImpOrderChild child = list.get(i);
                    PageHelper.clearPage();
                    ImpOrder main = findOneById(child.getMainId());
                    TeamUpListDTO obj = getTeamUpDetail(impId,main);
                    ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(child.getId());
                    if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                        obj.setProductImg(productInfo.getProductImg());
                    }
                    if(productInfo!=null&&!StringUtils.isNullOrBlank(productInfo.getProductName())){
                        obj.setProductName(productInfo.getProductName());
                    }
                    reList.add(obj);
                }
            }
        } else if(activityType==2){//拼团
            if(type == 1){//返回productId和orderId
                PageHelper.clearPage();
                List<ImpOrder> list = impOrderMapper.findLeaderListByType(impId,aUid,2);
                for(int i=0;i< list.size();i++){
                    ImpOrder m = list.get(i);
                    TeamUpListDTO obj = getTeamUpDetail(impId,m);
                    reList.add(obj);
                }
            } else if(type == 2){
                PageHelper.clearPage();
                List<ImpOrderChild> list = impOrderChildMapper.findMemberList(impId,aUid);
                for(int i=0;i< list.size();i++){
                    ImpOrderChild child = list.get(i);
                    PageHelper.clearPage();
                    ImpOrder main = findOneById(child.getMainId());
                    TeamUpListDTO obj = getTeamUpDetail(impId,main);
                    reList.add(obj);
                }
            }
        } else if(activityType == 3){
            PageHelper.clearPage();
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
            Timestamp openTime = detail.getTimestamp("orderOpenTime");
            List<ImpOrder> list = impOrderMapper.findDrawOrderList(impId,aUid,activityType);
            for(int i=0;i< list.size();i++){
                ImpOrder m = list.get(i);
                TeamUpListDTO obj = getDrawOrderDetail(impId,m.getId(),openTime);
                reList.add(obj);
            }
        }
        logger.info("getTeamUpList res:{}",reList);
        return reList;
    }

    @Override
    public TeamUpListDTO getTeamUpDetail(long impId, ImpOrder main) {
        TeamUpListDTO obj = new TeamUpListDTO();
        if(main.getOrderNo()!=null){
            obj.setOrderNo(main.getOrderNo());
        }
        if(main.getOrderExpirationTime()!=null){
            long activityEx = TimeTool.convertTimestampToLong(main.getActivityEndTime());
            long orderEx = TimeTool.convertTimestampToLong(main.getOrderExpirationTime());
            long min = Math.min(activityEx,orderEx);

            Timestamp minTime = TimeTool.convertLongToTimestamp(min);
            long expireTime = TimeTool.getRemainingMilliseconds(minTime);//计算结束时间距离当前时间还有多久，单位:毫秒
            obj.setOrderExpirationTimeInt(expireTime);
            String exTimeStr = TimeTool.timestampToString(minTime);
            obj.setOrderExpirationTime(exTimeStr);
        }
        String enTimeStr = TimeTool.timestampToString(main.getActivityEndTime());
        obj.setActivityEndTime(enTimeStr);
        PageHelper.clearPage();
        int numbered = impOrderChildMapper.countByMainId((int) main.getId());
        int totalNum = (int) main.getActivityParticipationNum();
        int needNum = totalNum - numbered;
        if(needNum >= 0){
            obj.setNum(needNum);
        }else{
            obj.setNum(0);
        }
        obj.setTotalNum(totalNum);
        PageHelper.clearPage();
        List<ImpOrderChild> photoList = impOrderChildMapper.findMemberPhotoByMainId(impId,main.getId());
        JSONArray photos = new JSONArray();
        for(int j=0;j<photoList.size();j++){
            photos.add(photoList.get(j).getUserProfilePhoto());
        }
        obj.setPhotos(photos);
        //判断成团状态
        int status = (int) main.getStatus();
        obj.setStatus(status);
        //奖品信息
        if(main.getImpType()==2||main.getImpType()==3){
            //拼团 开团查 开团奖品
            ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(main.getId());
            if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                obj.setProductImg(productInfo.getProductImg());
            }
            if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                obj.setProductName(productInfo.getProductName());
            }
            if(!StringUtils.isNullOrBlank(productInfo.getCode())){
                obj.setCode(productInfo.getCode());
            }
            if(main.getOrderExpirationTime()!=null){
                java.sql.Timestamp openTime = main.getOrderExpirationTime();
                String openTimeStr = TimeTool.formatToMMdd(openTime);
                obj.setOpenTime(openTimeStr);
            }
            obj.setProductId(productInfo.getProductId());
            obj.setOrderId(productInfo.getMainId());
        }
        obj.setFailRemark(main.getFailRemark());
        return obj;
    }

    @Override
    public JSONObject orderInfo(long aUid, long orderId) {
        PageHelper.clearPage();
        ImpOrder mainOrder = impOrderMapper.findOneByMainIdUid(orderId,aUid);
        if(mainOrder==null){
            //通过子订单查订单
            ImpOrderChild childOrder = impOrderChildMapper.findOneById(orderId);
            mainOrder = findOneById(childOrder.getMainId());
            if(mainOrder==null&&mainOrder.getImpType()!=1){//组团才用这种方式兜底
                logger.error("orderInfo error,orderId:{}",orderId);
                return null;
            }
        }
        long activityEx = TimeTool.convertTimestampToLong(mainOrder.getActivityEndTime());
        long orderEx = TimeTool.convertTimestampToLong(mainOrder.getOrderExpirationTime());
        long min = Math.min(activityEx,orderEx);
        Timestamp minTime = TimeTool.convertLongToTimestamp(min);
        mainOrder.setOrderExpirationTime(minTime);
        if(!StringUtils.isNullOrBlank(mainOrder.getUserPhone())){
            String userPhone = StringUtils.maskPhoneNumber(mainOrder.getUserPhone());
            mainOrder.setUserPhone(userPhone);
        }
        long expireTime = TimeTool.getRemainingMilliseconds(minTime);//计算结束时间距离当前时间还有多久，单位:毫秒
        PageHelper.clearPage();
        List<ImpOrderChild> childOrder = impOrderChildMapper.findByMainId(mainOrder.getId());
        JSONObject object = new JSONObject();
        JSONObject main = JsonUtils.toJsonObject(mainOrder);
        //查订单商品信息
        if(mainOrder.getImpType() == 1){
            ImpOrderChild mainChild = impOrderChildMapper.findOneOfLeaderByMainId(mainOrder.getId());
            ImpOrderProductInfo productInfo;
            if(mainChild != null) {
                productInfo = impOrderProductInfoMapper.findOneByChildId(mainChild.getId());
                if (productInfo != null && !StringUtils.isNullOrBlank(productInfo.getProductName())) {
                    main.put("productName", productInfo.getProductName());
                }
                if (productInfo != null && !StringUtils.isNullOrBlank(productInfo.getProductImg())) {
                    main.put("productImg", productInfo.getProductImg());
                }
            }
        }

        JSONArray child = (JSONArray)JSONArray.toJSON(childOrder);
        for(int i=0;i<child.size();i++){
            JSONObject obj = child.getJSONObject(i);
            String phone = obj.getString("userPhone");
            String userPhone = StringUtils.maskPhoneNumber(phone);
            obj.put("userPhone",userPhone);

            ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByChildId(child.getJSONObject(i).getLong("id"));
            if(productInfo != null && !StringUtils.isNullOrBlank(productInfo.getProductName())){
                obj.put("productName",productInfo.getProductName());
            }
            if(productInfo != null && !StringUtils.isNullOrBlank(productInfo.getProductImg())){
                obj.put("productImg",productInfo.getProductImg());
            }
        }
        //查进行中的团,已助力人数
        List<ImpOrderChild> numArr = impOrderChildMapper.countActiveMemberNum(orderId);
        int num = numArr.size();
        //查订单需要的助力人数
        int total = (int) mainOrder.getActivityParticipationNum();
        int needNum = total - num;
        if(needNum<0){
            needNum = 0;
        }
        String createTime = TimeTool.timestampToString(mainOrder.getCreateTime());
        //查活动类型
        if(mainOrder.getImpType() == 2){
            ImpOrderExtInfo extInfo = impOrderExtInfoMapper.findOneByMainId(mainOrder.getId());
            if(extInfo != null && extInfo.getAgentId() > 0){
                object.put("agentId",extInfo.getAgentId());
            }
            //根据
            ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(mainOrder.getId());
            JSONObject productObj = new JSONObject();
            if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                productObj.put("productName",productInfo.getProductName());
            }
            if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                productObj.put("productImg",productInfo.getProductImg());
            }
            productObj.put("price",productInfo.getProductPrice());
            productObj.put("teamPrice",productInfo.getSalePrice());
            object.put("product",productObj);
        }
        object.put("needNum",needNum);
        object.put("main",main);
        object.put("child",child);
        object.put("expireTime",expireTime);
        object.put("createTime",createTime);
        logger.info("orderInfo res:{}",object);
        return object;
    }

    @Override
    public TeamUpListDTO getDrawOrderDetail(long impId, long orderId,Timestamp openTimeSql) {
        TeamUpListDTO obj = new TeamUpListDTO();
        obj.setOrderId((int) orderId);
        //配置表查询默认图片
        ImpOrder impOrder = impOrderMapper.findOneById(orderId);
        if(impOrder==null||impOrder.getId()<=0){
            throw new RuntimeException("订单不存在");
        }
        obj.setStatus((int) impOrder.getStatus());
        //查配置
        GetH5ConfigurationDrawInfoReq.Builder drawReq = GetH5ConfigurationDrawInfoReq.newBuilder();
        drawReq.setImpId(impId);
        GetH5ConfigurationDrawInfoResp.Builder drawRes = adminBlockingStub.getH5ConfigurationDrawInfo(drawReq.build()).toBuilder();
        if(drawRes.getCode()!=0){
            throw new RuntimeException(drawRes.getMsg());
        }
        H5ConfigurationDrawDTO.Builder drawDTO = drawRes.getData().toBuilder();
        //订单状态 1 未开奖 2 未中奖 3 已中奖
        String productImg = "",productName = "",openTime = "",code = "";
        openTime = TimeTool.formatToMMdd(openTimeSql);
        if(impOrder.getStatus()==1){
            if(!StringUtils.isNullOrBlank(drawDTO.getDrawCodeDefaultImg())){
                productImg = drawDTO.getDrawCodeDefaultImg();
            }
            if(!StringUtils.isNullOrBlank(drawDTO.getDrawCodeDefaultName())){
                productName = drawDTO.getDrawCodeDefaultName();
            }
        }
        if(impOrder.getStatus()==2){
            if(!StringUtils.isNullOrBlank(drawDTO.getDrawCodeFailImg())){
                productImg = drawDTO.getDrawCodeFailImg();
            }
            if(!StringUtils.isNullOrBlank(drawDTO.getDrawCodeFailName())){
                productName = drawDTO.getDrawCodeFailName();
            }
        }
        ImpOrderProductInfo productInfo = impOrderProductInfoMapper.findOneByMainId(orderId);
        obj.setOrderProductId(productInfo.getId());
        if(!StringUtils.isNullOrBlank(productInfo.getCode())){
            code = productInfo.getCode();
        }
        if(productInfo==null||productInfo.getId()<=0){
            throw new RuntimeException("订单商品不存在");
        }
        if(impOrder.getStatus()==3){//查商品表
            if(!StringUtils.isNullOrBlank(productInfo.getProductImg())){
                productImg = productInfo.getProductImg();
            }
            if(!StringUtils.isNullOrBlank(productInfo.getProductName())){
                productName = productInfo.getProductName();
            }
        }
        obj.setProductImg(productImg);
        obj.setProductName(productName);
        obj.setCode(code);
        obj.setOpenTime(openTime);
        return obj;
    }
}
