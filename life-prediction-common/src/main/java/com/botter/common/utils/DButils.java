package com.botter.common.utils;

/**
 * @ProjectName life-prediction-mics
 * @Author Botter
 * @Create 2025-11-25 22:02
 * @Description 描述信息
 */
public class DButils {
    // 固定配置（无需修改，默认参数）
    private static final long START_STAMP = 1480166465631L; // 起始时间戳
    private static final long SEQUENCE_BIT = 12;  // 序列号位数（0-4095）
    private static final long MACHINE_BIT = 5;    // 机器ID位数
    private static final long DATA_CENTER_BIT = 5;// 数据中心ID位数

    // 最大值计算
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BIT);         // 4095
    private static final long MAX_MACHINE_NUM = ~(-1L << MACHINE_BIT);       // 31
    private static final long MAX_DATA_CENTER_NUM = ~(-1L << DATA_CENTER_BIT); // 31

    // 左移位数
    private static final long MACHINE_LEFT = SEQUENCE_BIT;
    private static final long DATA_CENTER_LEFT = SEQUENCE_BIT + MACHINE_BIT;
    private static final long TIMESTAMP_LEFT = DATA_CENTER_LEFT + DATA_CENTER_BIT;

    // 默认固定参数（无需初始化）
    private static final long DATA_CENTER_ID = 11L; // 默认数据中心ID
    private static final long MACHINE_ID = 11L;    // 默认机器ID

    // 全局状态（保证线程安全和唯一性）
    private static long sequence = 0L;
    private static long lastStamp = -1L;

    /**
     * 无参生成唯一ID（直接调用即可）
     * @return 64位雪花唯一ID
     */
    public static synchronized long nextId() {
        long currStamp = System.currentTimeMillis();

        // 时钟回拨校验（避免重复ID）
        if (currStamp < lastStamp) {
            throw new RuntimeException("系统时间异常：当前时间戳小于上次生成时间戳");
        }

        // 同一毫秒序列号自增，不同毫秒重置为0
        if (currStamp == lastStamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            // 同一毫秒序列号达上限，阻塞到下一个毫秒
            if (sequence == 0L) {
                currStamp = getNextMill();
            }
        } else {
            sequence = 0L;
        }

        lastStamp = currStamp;

        // 拼接ID
        return (currStamp - START_STAMP) << TIMESTAMP_LEFT
                | DATA_CENTER_ID << DATA_CENTER_LEFT
                | MACHINE_ID << MACHINE_LEFT
                | sequence;
    }

    /**
     * 阻塞到下一个毫秒
     */
    private static long getNextMill() {
        long mill = System.currentTimeMillis();
        while (mill <= lastStamp) {
            mill = System.currentTimeMillis();
        }
        return mill;
    }

    /**
     * 私有化构造方法，禁止实例化
     */
    private DButils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

}
