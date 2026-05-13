package com.botter.auth.dto;

import lombok.Data;
import java.util.Date;

/**
 * @ProjectName life-prediction-mics
 * @Author Botter
 * @Create 2025-11-27 13:55
 * @Description 描述信息
 */
@Data
public class AuthUserDTO {
    /**
     * 用户id
     */
    private String id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 身份证号
     */
    private String idCard;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 头像URL
     */
    private String avatar;

    /**
     * 性别:0-未知,1-男,2-女
     */
    private Integer gender;

    /**
     * 生日
     */
    private Date birthday;

    /**
     * 状态:0-禁用,1-正常,2-锁定
     */
    private Integer status;

    /**
     * 用户类型:user-普通用户,doctor-医生等
     */
    private String userType;

    /**
     * 注册来源:web,mobile,wechat,hospital
     */
    private String registerSource;

    /**
     * 注册IP
     */
    private String registerIp;

    /**
     * 最后登录时间
     */
    private Date lastLoginTime;

    /**
     * 最后登录IP
     */
    private String lastLoginIp;

    /**
     * 登录次数
     */
    private Integer loginCount;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建人
    */
    private Long creator;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新人
     */
    private Long updater;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除:0-未删除,1-已删除
     */
    private Integer deleted;

}
