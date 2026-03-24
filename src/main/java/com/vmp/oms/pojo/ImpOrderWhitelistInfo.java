package com.vmp.oms.pojo;


public class ImpOrderWhitelistInfo {

  private long id;
  private long whitelistId;
  private long whitelistType;
  private String name;
  private String cardNo;
  private java.sql.Timestamp createTime;
  private java.sql.Timestamp updateTime;
  private java.sql.Timestamp deleteTime;
  private long mainId;


  public long getId() {
    return id;
  }

  public void setId(long id) {
    this.id = id;
  }


  public long getWhitelistId() {
    return whitelistId;
  }

  public void setWhitelistId(long whitelistId) {
    this.whitelistId = whitelistId;
  }


  public long getWhitelistType() {
    return whitelistType;
  }

  public void setWhitelistType(long whitelistType) {
    this.whitelistType = whitelistType;
  }


  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }


  public String getCardNo() {
    return cardNo;
  }

  public void setCardNo(String cardNo) {
    this.cardNo = cardNo;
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


  public long getMainId() {
    return mainId;
  }

  public void setMainId(long mainId) {
    this.mainId = mainId;
  }

}
