package com.botter.auth.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;

import java.util.Date;

/**
 * 操作日志表 实体类
 */
@Table(value = "sys_operation_log")
public class SysOperationLogEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column(value = "trace_id")
    private String traceId;

    @Column(value = "user_id")
    private Long userId;

    @Column(value = "username")
    private String username;

    @Column(value = "module")
    private String module;

    @Column(value = "operation")
    private String operation;

    @Column(value = "method")
    private String method;

    @Column(value = "params")
    private String params;

    @Column(value = "result")
    private String result;

    @Column(value = "ip")
    private String ip;

    @Column(value = "location")
    private String location;

    @Column(value = "user_agent")
    private String userAgent;

    @Column(value = "status")
    private Integer status;

    @Column(value = "error_msg")
    private String errorMsg;

    @Column(value = "cost_time")
    private Integer costTime;

    @Column(value = "create_time")
    private Date createTime;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getParams() { return params; }
    public void setParams(String params) { this.params = params; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public Integer getCostTime() { return costTime; }
    public void setCostTime(Integer costTime) { this.costTime = costTime; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
