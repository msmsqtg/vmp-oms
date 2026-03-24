package com.vmp.oms.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.imp.micro.service.admin.AdminGrpc;
import com.imp.micro.service.admin.AgentInfoDTO;
import com.imp.micro.service.admin.GetAgentInfoByIdReq;
import com.imp.micro.service.admin.GetAgentInfoByIdResp;
import com.imp.micro.service.oms.LeaderDetailReq;
import com.imp.micro.service.oms.OmsGrpc;
import com.imp.micro.service.oms.TeamUpListResp;
import com.imp.micro.service.ums.*;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.service.ImpOrderService;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.impl.FitnessWalkingService;
import com.vmp.oms.service.impl.TeamPurchaseService;
import com.vmp.oms.service.impl.TimedDrawService;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.*;
import com.vmp.oms.utils.dto.InvitationUserInfoForOrderData;
import com.vmp.oms.utils.dto.InvitationUserInfoForOrderDataDto;
import com.vmp.oms.utils.order.TeamPurOrderAgentDTO;
import com.vmp.oms.utils.order.TeamUpCreateDTO;
import com.vmp.oms.utils.vo.InvitationUserInfoForOrderVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@Api(tags = "代理人订单信息,oms")
@RestController
public class InviterController {
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @GrpcClient("vmp-oms")
    OmsGrpc.OmsBlockingStub omsBlockingStub;
    @GrpcClient("vmp-ums")
    UmsGrpc.UmsBlockingStub umsBlockingStub;
    private final ImpOrderService impOrderService;
    private final OmsService omsService;
    private final BmsService bmsService;
    private final TeamPurchaseService teamPurchaseService;
    private final TimedDrawService timedDrawService;
    private final FitnessWalkingService fitnessWalkingService;
    private static Logger logger = LoggerFactory.getLogger(OmsController.class);
    ObjectMapper mapper = new ObjectMapper();

    public InviterController(ImpOrderService impOrderService, OmsService omsService, BmsService bmsService, TeamPurchaseService teamPurchaseService, TimedDrawService timedDrawService, FitnessWalkingService fitnessWalkingService) {
        this.impOrderService = impOrderService;
        this.omsService = omsService;
        this.bmsService = bmsService;
        this.teamPurchaseService = teamPurchaseService;
        this.timedDrawService = timedDrawService;
        this.fitnessWalkingService = fitnessWalkingService;
    }

    @ApiOperation("代理人,组团列表")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/agent/leader/list"})
    public ResultInfoDTO teamUpAgentLeaderList(@RequestHeader("openid") String openid, @RequestParam("impId") long impId, @RequestParam("status") int status, @RequestParam("pageIndex") int pageIndex, @RequestParam("pageSize") int pageSize){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            if(impId <=0){
                throw new Exception("组团活动id不能为空!");
            }
            if(pageIndex<=0){
                pageIndex = 1;
            }
            if(pageSize<=0){
                pageSize = 10;
            }
            if(status == 4){
                status = 0;
            }
            JSONObject obj = omsService.findImpLeaderListForAgent(impId,openid,status,pageIndex,pageSize);
            JSONObject o = (JSONObject) obj.get("data");
            resultDTO.setData(o);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人我的客户")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/agent/order/product/list"})
    public ResultListDTO teamPurchaseAgentProductList(@RequestHeader("openid") String openid, @RequestParam("impId") long impId, @RequestParam(name = "writeOffStatus",required = false) Integer writeOffStatus, @RequestParam("pageIndex") int pageIndex, @RequestParam("pageSize") int pageSize){
        ResultListDTO resultDTO = new ResultListDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            int num,total,pages;
            PageHelper.clearPage();
            PageHelper.startPage(pageIndex,pageSize);
            if(writeOffStatus==null){
                writeOffStatus = 0;
            }
            List<TeamPurOrderAgentDTO> reList = omsService.findOrderProListByImpIdAndAgentOpenid(impId,openid,writeOffStatus);
            PageInfo<TeamPurOrderAgentDTO> pageInfo = new PageInfo<>(reList);
            List<TeamPurOrderAgentDTO> rList = pageInfo.getList();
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

    @ApiOperation("代理人,我的客户,详情")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/purchase/agent/order/product/info"})
    public ResultInfoDTO teamPurchaseAgentProductList(@RequestParam("impId") long impId,@RequestParam("orderId") long orderId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            TeamPurOrderAgentDTO reList = omsService.findOrderProInfoByImpIdAndOrderId(impId,orderId);
            String jsonString = mapper.writeValueAsString(reList);
            JSONObject jsonObject = JSON.parseObject(jsonString);
            resultDTO.setData(jsonObject);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,组团列表")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/agent/leader/detail"})
    public ResultInfoDTO teamUpLeaderDetail(@RequestParam("orderId") long orderId,@RequestParam("pageIndex") int pageIndex,@RequestParam("pageSize") int pageSize){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            LeaderDetailReq.Builder req = LeaderDetailReq.newBuilder();
            req.setOrderId(orderId);
            req.setPageIndex(pageIndex);
            req.setPageSize(pageSize);
            TeamUpListResp.Builder res = omsBlockingStub.getLeaderDetail(req.build()).toBuilder();
            if(res.getCode()!= 0){
                throw new Exception(res.getMsg());
            }
            String mainStr = StringUtils.message2json(res.build());
            JSONObject mainObj = JSON.parseObject(mainStr);
            resultDTO.setData(mainObj);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,团长排行榜")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/leader/sign/in/list"})
    public ResultDataDTO leaderSignInList(@RequestParam("impId") long impId, @RequestParam("pageIndex") int pageIndex, @RequestParam("pageSize") int pageSize, @RequestHeader("openid") String openid){
        ResultDataDTO resultDTO = new ResultDataDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            GetAgentTotalInfoReq.Builder builder = GetAgentTotalInfoReq.newBuilder();
            builder.setImpId(impId);
            builder.setOpenid(openid);
            builder.setPageIndex(pageIndex);
            builder.setPageSize(pageSize);
            GetAgentTotalInfoResp.Builder builderRes = umsBlockingStub.getLeaderTotalInfo(builder.build()).toBuilder();
            if(builderRes.getCode()!=0){
                throw new RuntimeException(builderRes.getMsg());
            }
            String str = builderRes.getData();
            JSONObject object = JSON.parseObject(str);
            resultDTO.setTotal(object.getInteger("total"));
            resultDTO.setPages(object.getInteger("pages"));
            resultDTO.setPageSize(object.getInteger("pageSize"));
            resultDTO.setPageNum(object.getInteger("pageNum"));
            JSONArray arr = object.getJSONArray("data");
            resultDTO.setData(arr);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,团队排行榜")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/agent/sign/in/list"})
    public ResultDataDTO agentSignInList(@RequestParam("impId") long impId,@RequestParam("pageIndex") int pageIndex, @RequestParam("pageSize") int pageSize,@RequestHeader("openid") String openid){
        ResultDataDTO resultDTO = new ResultDataDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            GetAgentTotalInfoReq.Builder builder = GetAgentTotalInfoReq.newBuilder();
            builder.setImpId(impId);
            builder.setOpenid(openid);
            builder.setPageIndex(pageIndex);
            builder.setPageSize(pageSize);
            GetAgentTotalInfoResp.Builder builderRes = umsBlockingStub.getAgentTotalInfo(builder.build()).toBuilder();
            if(builderRes.getCode()!=0){
                throw new RuntimeException(builderRes.getMsg());
            }
            String str = builderRes.getData();
            JSONObject object = JSON.parseObject(str);
            resultDTO.setTotal(object.getInteger("total"));
            resultDTO.setPages(object.getInteger("pages"));
            resultDTO.setPageSize(object.getInteger("pageSize"));
            resultDTO.setPageNum(object.getInteger("pageNum"));
            JSONArray arr = object.getJSONArray("data");
            resultDTO.setData(arr);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,机构排行榜")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/org/sign/in/list"})
    public ResultDataDTO orgSignInList(@RequestParam("impId") long impId,@RequestParam("pageIndex") int pageIndex, @RequestParam("pageSize") int pageSize){
        ResultDataDTO resultDTO = new ResultDataDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            GetOrgTotalInfoReq.Builder builder = GetOrgTotalInfoReq.newBuilder();
            builder.setImpId(impId);
            builder.setPageIndex(pageIndex);
            builder.setPageSize(pageSize);
            GetOrgTotalInfoResp.Builder builderRes = umsBlockingStub.getOrgTotalInfo(builder.build()).toBuilder();
            if(builderRes.getCode()!=0){
                throw new RuntimeException(builderRes.getMsg());
            }
            String str = builderRes.getData();
            JSONObject object = JSON.parseObject(str);
            resultDTO.setTotal(object.getInteger("total"));
            resultDTO.setPages(object.getInteger("pages"));
            resultDTO.setPageSize(object.getInteger("pageSize"));
            resultDTO.setPageNum(object.getInteger("pageNum"));
            JSONArray arr = object.getJSONArray("data");
            resultDTO.setData(arr);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,代理人个人")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/agent/sign/in/info"})
    public ResultInfoDTO agentSignInList(@RequestParam("impId") long impId,@RequestHeader("openid") String openid,@RequestHeader("agentId") String agentId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            PageHelper.clearPage();
            GetAgentTotalInfoByOpenidReq.Builder builder = GetAgentTotalInfoByOpenidReq.newBuilder();
            builder.setImpId(impId);
            builder.setOpenid(openid);
            builder.setAgentId(Long.parseLong(agentId));
            GetAgentTotalInfoByOpenidResp.Builder builderRes = umsBlockingStub.getAgentTotalInfoByOpenid(builder.build()).toBuilder();
            if(builderRes.getCode()!=0){
                throw new RuntimeException(builderRes.getMsg());
            }
            SignInQtyDataDTO.Builder r = builderRes.getDataBuilder();
            String str = StringUtils.message2json(r.build());
            JSONObject obj = JSON.parseObject(str);
            resultDTO.setData(obj);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人,代理人对应机构")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/org/sign/in/info"})
    public ResultInfoDTO orgSignInList(@RequestParam("impId") long impId,@RequestHeader("agentId") String agentId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            PageHelper.clearPage();
            GetOrgTotalInfoByNameReq.Builder builder = GetOrgTotalInfoByNameReq.newBuilder();
            builder.setImpId(impId);

            long agentIdLong = Long.parseLong(agentId);
            GetAgentInfoByIdReq.Builder agentReq = GetAgentInfoByIdReq.newBuilder();
            agentReq.setAgentActivityId(impId);
            agentReq.setAgentId(agentIdLong);
            agentReq.setType(4);
            GetAgentInfoByIdResp.Builder agentRes = adminBlockingStub.getAgentInfoById(agentReq.build()).toBuilder();
            if(agentRes.getCode()!=0){
                throw new RuntimeException(agentRes.getMsg());
            }
            AgentInfoDTO.Builder agentInfo = agentRes.getDataBuilder();
            if(agentInfo==null){
                throw new RuntimeException("代理人信息为空");
            }
            if(!StringUtils.isNullOrBlank(agentInfo.getOrganizationName())){
                builder.setOrgName(agentInfo.getOrganizationName());
            }

            GetOrgTotalInfoByNameResp.Builder builderRes = umsBlockingStub.getOrgTotalInfoByName(builder.build()).toBuilder();
            if(builderRes.getCode()!=0){
                throw new RuntimeException(builderRes.getMsg());
            }
            SignInQtyDataDTO.Builder r = builderRes.getDataBuilder();
            String str = StringUtils.message2json(r.build());
            JSONObject obj = JSON.parseObject(str);
            resultDTO.setData(obj);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人资料提交接口")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.POST,value = {"/invitation/data"})
    public ResultInfoDTO invitationData(@RequestBody Optional<InvitationUserInfoForOrderDataDto> info, @RequestHeader("user-id") String userId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            if(!info.isPresent()){
                throw new RuntimeException("代理人资料为空");
            }
            InvitationUserInfoForOrderDataDto invitationUserInfoForOrderVo = info.get();
            invitationUserInfoForOrderVo.setInvitation_user_id(Long.parseLong(userId));
            JSONObject object = omsService.saveInvitationUserInfo(invitationUserInfoForOrderVo);
            if(!object.getString("code").equals("00000")){
                throw new RuntimeException(object.getString("msg"));
            }
            resultDTO.setData(object);
            return resultDTO;
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }
}
