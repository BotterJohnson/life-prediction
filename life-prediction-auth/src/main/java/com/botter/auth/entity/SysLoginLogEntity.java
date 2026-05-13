package com.botter.auth.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;

import java.util.Date;

/**
 * 登录日志表 实体类
 */
@Table(value = "sys_login_log")
public class SysLoginLogEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column(value = "user_id")
    private Long userId;

    @Column(value = "username")
    private String username;

    @Column(value = "login_type")
    private String loginType;

    @Column(value = "ip")
    private String ip;

    @Column(value = "location")
    private String location;

    @Column(value = "browser")
    private String browser;

    @Column(value = "os")
    private String os;

    @Column(value = "device")
    private String device;

    @Column(value = "status")
    private Integer status;

    @Column(value = "message")
    private String message;

    @Column(value = "create_time")
    private Date createTime;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getLoginType() { return loginType; }
    public void setLoginType(String loginType) { this.loginType = loginType; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getBrowser() { return browser; }
    public void setBrowser(String browser) { this.browser = browser; }
    public String getOs() { return os; }
    public void setOs(String os) { this.os = os; }
    public String getDevice() { return device; }
    public void setDevice(String device) { this.device = device; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
