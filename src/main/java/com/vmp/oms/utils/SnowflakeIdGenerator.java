package com.vmp.oms.utils;

public class SnowflakeIdGenerator {

    // 起始时间戳（2023-01-01 00:00:00）
    private static final long START_TIMESTAMP = 1672531200000L;

    // 机器 ID 的位数
    private static final long MACHINE_ID_BITS = 10L;

    // 序列号的位数
    private static final long SEQUENCE_BITS = 12L;

    // 最大机器 ID
    private static final long MAX_MACHINE_ID = ~(-1L << MACHINE_ID_BITS);

    // 最大序列号
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    // 机器 ID 左移位数
    private static final long MACHINE_ID_SHIFT = SEQUENCE_BITS;

    // 时间戳左移位数
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_ID_BITS;

    private final long machineId; // 机器 ID
    private long sequence = 0L;   // 序列号
    private long lastTimestamp = -1L; // 上次生成 ID 的时间戳

    /**
     * 构造函数
     *
     * @param machineId 机器 ID（0 到 1023）
     */
    public SnowflakeIdGenerator(long machineId) {
        if (machineId < 0 || machineId > MAX_MACHINE_ID) {
            throw new IllegalArgumentException("Machine ID must be between 0 and " + MAX_MACHINE_ID);
        }
        this.machineId = machineId;
    }

    /**
     * 生成下一个 ID
     *
     * @return 生成的 ID
     */
    public synchronized long nextId() {
        long currentTimestamp = getCurrentTimestamp();

        if (currentTimestamp < lastTimestamp) {
            throw new RuntimeException("Clock moved backwards. Refusing to generate ID.");
        }

        if (currentTimestamp == lastTimestamp) {
            // 同一毫秒内生成 ID
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                // 序列号溢出，等待下一毫秒
                currentTimestamp = waitNextMillis(currentTimestamp);
            }
        } else {
            // 新的一毫秒，重置序列号
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        // 生成 ID
        return ((currentTimestamp - START_TIMESTAMP) << TIMESTAMP_SHIFT)
                | (machineId << MACHINE_ID_SHIFT)
                | sequence;
    }

    /**
     * 获取当前时间戳（毫秒）
     *
     * @return 当前时间戳
     */
    private long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 等待下一毫秒
     *
     * @param currentTimestamp 当前时间戳
     * @return 下一毫秒的时间戳
     */
    private long waitNextMillis(long currentTimestamp) {
        long nextTimestamp = getCurrentTimestamp();
        while (nextTimestamp <= currentTimestamp) {
            nextTimestamp = getCurrentTimestamp();
        }
        return nextTimestamp;
    }

}
