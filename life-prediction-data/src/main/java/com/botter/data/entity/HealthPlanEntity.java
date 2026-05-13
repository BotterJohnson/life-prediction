package com.botter.data.entity;
import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.util.Date;

@Data
@Table("health_plan")
public class HealthPlanEntity {
    @JsonSerialize(using = ToStringSerializer.class)
    @Id(keyType = KeyType.Auto)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    @Column("user_id")
    private Long userId;
    private String title;
    private String description;
    private Integer status;
    private String source;
    @Column("create_time")
    private Date createTime;
    @Column("update_time")
    private Date updateTime;
}
