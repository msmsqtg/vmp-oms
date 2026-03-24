package com.vmp.oms.pojo;


public class ImpOrderExtInfo {

  private long id;
  private long mainId;
  private long agentId;
  private String agentCode;
  private String agentName;
  private String agentPhone;
  private String agentOrg;
  private java.sql.Timestamp createTime;
  private java.sql.Timestamp updateTime;
  private java.sql.Timestamp deleteTime;
  private String agentOpenid;


  public long getId() {
    return id;
  }

  public void setId(long id) {
    this.id = id;
  }


  public long getMainId() {
    return mainId;
  }

  public void setMainId(long mainId) {
    this.mainId = mainId;
  }


  public long getAgentId() {
    return agentId;
  }

  public void setAgentId(long agentId) {
    this.agentId = agentId;
  }


  public String getAgentCode() {
    return agentCode;
  }

  public void setAgentCode(String agentCode) {
    this.agentCode = agentCode;
  }


  public String getAgentName() {
    return agentName;
  }

  public void setAgentName(String agentName) {
    this.agentName = agentName;
  }


  public String getAgentPhone() {
    return agentPhone;
  }

  public void setAgentPhone(String agentPhone) {
    this.agentPhone = agentPhone;
  }


  public String getAgentOrg() {
    return agentOrg;
  }

  public void setAgentOrg(String agentOrg) {
    this.agentOrg = agentOrg;
  }


  public java.sql.Timestamp getCreateTime() {
    return createTime;
  }

  public void setCreateTime(java.sql.Timestamp createTime) {
    this.createTime = createTime;
  }


  public java.sql.Timestamp getUpdateTime() {
    return updateTime;
  }

  public void setUpdateTime(java.sql.Timestamp updateTime) {
    this.updateTime = updateTime;
  }


  public java.sql.Timestamp getDeleteTime() {
    return deleteTime;
  }

  public void setDeleteTime(java.sql.Timestamp deleteTime) {
    this.deleteTime = deleteTime;
  }


  public String getAgentOpenid() {
    return agentOpenid;
  }

  public void setAgentOpenid(String agentOpenid) {
    this.agentOpenid = agentOpenid;
  }

}
