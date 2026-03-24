package com.vmp.oms.controller;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.imp.micro.service.oms.OmsGrpc;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.service.ImpOrderService;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.impl.FitnessWalkingService;
import com.vmp.oms.service.impl.TeamPurchaseService;
import com.vmp.oms.service.impl.TimedDrawService;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.order.*;
import com.vmp.oms.utils.JsonUtils;
import com.vmp.oms.utils.ResultInfoDTO;
import com.vmp.oms.utils.ResultListDTO;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.order.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;

import java.security.InvalidParameterException;
import java.util.List;
import java.util.Optional;

@Api(tags = "订单系统,oms")
@RestController
public class OmsController {
    @GrpcClient("vmp-oms")
    OmsGrpc.OmsBlockingStub omsBlockingStub;
    private final ImpOrderService impOrderService;
    private final OmsService omsService;
    private final BmsService bmsService;
    private final TeamPurchaseService teamPurchaseService;
    private final TimedDrawService timedDrawService;
    private final FitnessWalkingService fitnessWalkingService;
    private static Logger logger = LoggerFactory.getLogger(OmsController.class);
    ObjectMapper mapper = new ObjectMapper();
    public OmsController(ImpOrderService impOrderService, OmsService omsService, BmsService bmsService, TeamPurchaseService teamPurchaseService, TimedDrawService timedDrawService, FitnessWalkingService fitnessWalkingService) {
        this.impOrderService = impOrderService;
        this.omsService = omsService;
        this.bmsService = bmsService;
        this.teamPurchaseService = teamPurchaseService;
        this.timedDrawService = timedDrawService;
        this.fitnessWalkingService = fitnessWalkingService;
    }

    @ApiOperation("活动订单创建")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.POST,value = {"/team/up/create"})
    public ResultInfoDTO teamUpH5Add(@RequestBody Optional<TeamUpCreateDTO> createInfo, @RequestHeader("user-id") String userId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            if(createInfo.isPresent()){
                TeamUpCreateDTO info = createInfo.get();
                long aUid = Long.parseLong(userId);
                //判断
                int point = info.getAccessPoint();
                long shareUserId = info.getShareUserId();
                long orderId = info.getOrderId();
                if( point == 2 && (shareUserId <=0 || orderId <= 0)){
                    throw new IllegalArgumentException("分享进入的,必须要有分享人跟订单信息");
                } else if( point == 1 ) {
                    info.setShareUserId(0);//扫码不能有分享人
                    info.setOrderId(0);//扫码不能有订单Id
                }
                //查活动类型是拼团还是组团
                JSONObject obj = bmsService.getConfigurationMain(info.getImpId());
                int type = obj.getJSONObject("main").getIntValue("type");
                long id = 0;
                JSONObject object = new JSONObject();
                if(type == 1){
                    //组团
                    id = impOrderService.createOrder(aUid,info);
                } else if (type == 2){
                    //拼团
                    id = teamPurchaseService.execute(aUid,info);
                    if(info.getShareUserId()>0){
                        //助力返回奖品
                        JSONObject re = omsService.findOrderProductInfoByMainIdChildId(info.getOrderId(),id);
                        object.put("product",re.getJSONObject("data"));
                    }
                } else if (type == 3) {
                    //定时抽奖
                    TimedDrawCreateDTO r = new TimedDrawCreateDTO();
                    if(!StringUtils.isNullOrBlank(info.getName())){
                        r.setName(info.getName());
                    }
                    if(!StringUtils.isNullOrBlank(info.getPhone())){
                        r.setPhone(info.getPhone());
                    }
                    if(!StringUtils.isNullOrBlank(info.getAgentCode())){
                        r.setAgentCode(info.getAgentCode());
                    }
                    if(!StringUtils.isNullOrBlank(info.getCode())){
                        r.setCode(info.getCode());
                    }
                    r.setImpId(info.getImpId());
                    id = timedDrawService.execute(aUid,r);
                } else if (type == 4) {
                    FitnessWalkingOrderDTO r = new FitnessWalkingOrderDTO();
                    r.setImpId(info.getImpId());
                    r.setProductId((int) info.getProductId());
                    id = fitnessWalkingService.execute(aUid,r);
                }
                object.put("orderId",id);
                //返回订单id给前端
                resultDTO.setData(object);
            } else {
                resultDTO.setCode("B0001");
                resultDTO.setMsg("参数为空");
            }
        }catch (InvalidParameterException e){
            resultDTO.setCode("B0002");
            resultDTO.setMsg(e.getMessage());
        }catch (IllegalArgumentException e){
            resultDTO.setCode("B0003");
            resultDTO.setMsg(e.getMessage());
        } catch (SchedulerException e) {
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        } catch (JsonProcessingException e) {
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        } catch (Exception e) {
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("券码校验接口")
    @RequestMapping(method = RequestMethod.POST,value = {"/draw/code/check"})
    public ResultInfoDTO teamUpOrderInfo(@RequestParam("impId") Integer impId,@RequestParam("code") String code){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            //校验活动状态
            bmsService.activityStatusCheck(impId);
            JSONObject object = omsService.activityCodeCheck(impId,code);
            if(!object.get("code").equals("00000")){
                throw new Exception(object.getString("msg"));
            }
            resultDTO.setData(object);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("组团订单详情,根据订单id查")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/order/info"})
    public ResultInfoDTO teamUpOrderInfo(@RequestHeader("user-id") String userId,@RequestParam("orderId") long orderId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            //查订单数据
            long aUid = Long.parseLong(userId);
            JSONObject object = impOrderService.orderInfo(aUid,orderId);
            resultDTO.setData(object);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("订单列表,根据活动ID,用户ID查询,按发起跟参与分组")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/order/list"})
    public ResultListDTO teamUpOrderList(@RequestHeader("user-id") String userId, @RequestParam("impId") long impId, @RequestParam("type") int type){
        ResultListDTO resultDTO = new ResultListDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            int pageIndex = 1;
            int pageSize = 100;
            long aUid = Long.parseLong(userId);
            int num,total,pages;
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            //查订单数据,H5、我的组团列表、我发起的——用户id,查主表记录；我参与的——查子表记录，分享人为空的，type 身份标识
            List<TeamUpListDTO> reList = impOrderService.getTeamUpList(impId,aUid,type);
            PageInfo<TeamUpListDTO>  pageInfo = new PageInfo<>(reList);
            List<TeamUpListDTO> rList = pageInfo.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            resultDTO.setData(ob);
            num = pageInfo.getPageNum();
            total = (int) pageInfo.getTotal();
            pages = pageInfo.getPages();
            resultDTO.setPageNum(num);
            resultDTO.setTotal(total);
            resultDTO.setPages(pages);
            resultDTO.setPageSize(pageSize);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("用户奖品列表,根据用户查,商品图片、标题、订单编号、订单时间、write_off_status、write_off_time")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/order/product/list"})
    public ResultListDTO teamPurchaseProductList(@RequestHeader("user-id") String userId,@RequestParam("impId") long impId){
        ResultListDTO resultDTO = new ResultListDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            int pageIndex = 1;
            int pageSize = 100;
            long aUid = Long.parseLong(userId);
            int num,total,pages;
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            List<TeamPurOrderProDTO> reList = omsService.findOrderProListByImpIdAndUid(impId,aUid);
            PageInfo<TeamPurOrderProDTO>  pageInfo = new PageInfo<>(reList);
            List<TeamPurOrderProDTO> rList = pageInfo.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            resultDTO.setData(ob);
            num = pageInfo.getPageNum();
            total = (int) pageInfo.getTotal();
            pages = pageInfo.getPages();
            resultDTO.setPageNum(num);
            resultDTO.setTotal(total);
            resultDTO.setPages(pages);
            resultDTO.setPageSize(pageSize);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("活动商品列表")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/imp/product/list"})
    public ResultListDTO impProductList(@RequestHeader("user-id") String userId,@RequestParam("impId") long impId,@RequestParam(name = "status",required = false) Integer status){
        ResultListDTO resultDTO = new ResultListDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            if(status==null){
                status = 0;
            }
            long aUid = Long.parseLong(userId);
            List<DrawProductListDTO> reList = omsService.findImpProductList(impId,aUid,status);
            PageInfo<DrawProductListDTO>  pageInfo = new PageInfo<>(reList);
            List<DrawProductListDTO> rList = pageInfo.getList();
            JSONArray ob = JsonUtils.listToJsonArray(rList);
            resultDTO.setData(ob);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("用户奖品详情")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/order/product/info"})
    public ResultInfoDTO teamPurchaseProductInfo(@RequestHeader("user-id") String userId,@RequestParam("id") long id,@RequestParam(name = "requestNo",required = false) String requestNo){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long uid = Long.parseLong(userId);
            JSONObject obj = omsService.findOrderProInfoById(id,uid,requestNo);
            resultDTO.setData(obj.getJSONObject("data"));
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("助力校验")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/help/check"})
    public ResultInfoDTO teamPurchaseHelpCheck(@RequestHeader("user-id") String userId,@RequestParam("impId") long impId,@RequestParam("orderId") long orderId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long uid = Long.parseLong(userId);
            omsService.teamPurchaseHelpCheck(impId,uid,orderId);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("开团校验")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/up/check"})
    public ResultInfoDTO teamPurchaseUpCheck(@RequestHeader("user-id") String userId,@RequestParam("impId") long impId,@RequestParam("productId") long productId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long uid = Long.parseLong(userId);
            omsService.teamPurchaseUpCheck(impId,uid,productId);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("跑马灯,开团或预约成功记录,健步走打卡记录查询")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/leader/list"})
    public ResultListDTO teamUpLeaderList(@RequestParam("impId") long impId){
        ResultListDTO resultDTO = new ResultListDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            JSONObject obj = omsService.successLeaderList(impId);
            resultDTO.setPages(obj.getIntValue("pages"));
            resultDTO.setTotal(obj.getIntValue("pages"));
            resultDTO.setPageSize(obj.getIntValue("pageSize"));
            resultDTO.setPageNum(obj.getIntValue("pageNum"));
            resultDTO.setData(obj.getJSONArray("data"));
            resultDTO.setData(obj.getJSONArray("data"));
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }
    @ApiOperation("盲盒用户,组团情况查询,如果组团或者助力成功就是true,否则false")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/xbox/user/team/up/info"})
    public ResultInfoDTO teamUpLeaderDetail(@RequestParam("openid") String openId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            JSONObject obj = omsService.xboxUserTeamUpInfo(openId);
            resultDTO.setData(obj);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }
    @ApiOperation("核销信息同步接口,核销系统调用")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.POST,value = {"/team/purchase/product/sign"})
    public ResultInfoDTO teamUpLeaderDetailtest(@RequestBody Optional<WriteOffNoSyncDTO> writeOffInfo){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            logger.info("核销入参:{}",writeOffInfo.get());
            if(writeOffInfo.isPresent()){
                WriteOffNoSyncDTO info = writeOffInfo.get();
                if(info.getUserType() != 1 && info.getUserType() != 2){
                    throw new Exception("用户类型非法");
                }
                if(info.getOrderId()<=0){
                    throw new Exception("订单Id非法");
                }
                JSONObject obj = omsService.syncWriteOffNo(info);
                resultDTO.setData(obj);
            } else {
                resultDTO.setCode("B0001");
                resultDTO.setMsg("参数为空");
            }
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("去使用")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/virtual/product/use"})
    public ResultInfoDTO teamPurchaseVirtualProductUse(@RequestHeader("user-id") String userId,@RequestParam("impId") long impId,@RequestParam("childOrderId") long childOrderId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            JSONObject obj = omsService.orderCardUseByMPF(childOrderId,userId,impId);
            if(!obj.get("code").equals("00000")){
                throw new RuntimeException(obj.getString("msg"));
            }
            JSONObject o = new JSONObject();
            o.put("url",obj.getString("data"));
            resultDTO.setData(o);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("去使用回调接口")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.POST,value = {"/team/purchase/virtual/product/use/notify"})
    public ResultInfoDTO teamPurchaseVirtualProductUseNotify(@RequestBody Optional<CardNotifyDTO> data){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            logger.info("去使用回调入参:{}",data.get());
            if(data.isPresent()){
                CardNotifyDTO info = data.get();
                JSONObject obj = omsService.notifyFromMPFForCard(info.getData());
                if(!obj.get("code").equals("00000")){
                    throw new RuntimeException(obj.getString("msg"));
                }
            } else {
                resultDTO.setCode("B0001");
                resultDTO.setMsg("参数为空");
            }
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("去查看")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/virtual/product/show"})
    public ResultInfoDTO teamPurchaseVirtualProductShow(@RequestHeader("user-id") String userId,@RequestParam("childOrderId") long childOrderId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long uid = Long.parseLong(userId);
            JSONObject obj = omsService.infoFromMPFForCard(uid,childOrderId);
            if(!obj.get("code").equals("00000")){
                throw new RuntimeException(obj.getString("msg"));
            }
            JSONObject o = new JSONObject();
            o.put("url",obj.getString("data"));
            resultDTO.setData(o);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResultInfoDTO handleMissingServletRequestParameterException(MissingServletRequestParameterException ex) {
        String parameterName = ex.getParameterName();
        String parameterType = ex.getParameterType();
        String errorMessage = String.format("必填参数:'%s'缺失,类型:%s.", parameterName, parameterType);
        //这里可以添加日志记录。
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("B0001");
        resultDTO.setMsg(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorMessage).getBody());
        return resultDTO;
    }
}
