package com.douyin.common.bloom;

import com.google.common.hash.Funnels;
import com.google.common.hash.Hashing;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

@Slf4j
public class RedisBloomFilter {

    private final RedisTemplate<String, Object> redisTemplate;
    private final String key;
    private final long expectedInsertions;
    private final double falsePositiveRate;
    private final int numHashFunctions;
    private final long bitSize;
    private final DefaultRedisScript<Boolean> addScript;
    private final DefaultRedisScript<Boolean> containsScript;

    public RedisBloomFilter(RedisTemplate<String, Object> redisTemplate, String key,
                            long expectedInsertions, double falsePositiveRate) {
        this.redisTemplate = redisTemplate;
        this.key = key;
        this.expectedInsertions = expectedInsertions;
        this.falsePositiveRate = falsePositiveRate;
        this.bitSize = optimalNumOfBits(expectedInsertions, falsePositiveRate);
        this.numHashFunctions = optimalNumOfHashFunctions(expectedInsertions, bitSize);

        this.addScript = new DefaultRedisScript<>();
        this.addScript.setScriptText(buildAddScript());
        this.addScript.setResultType(Boolean.class);

        this.containsScript = new DefaultRedisScript<>();
        this.containsScript.setScriptText(buildContainsScript());
        this.containsScript.setResultType(Boolean.class);

        log.info("RedisBloomFilter initialized: key={}, bitSize={}, numHashFunctions={}",
                key, bitSize, numHashFunctions);
    }

    public boolean add(String value) {
        long[] offsets = getOffsets(value);
        Long[] args = new Long[offsets.length + 1];
        args[0] = bitSize;
        for (int i = 0; i < offsets.length; i++) {
            args[i + 1] = offsets[i];
        }
        return Boolean.TRUE.equals(redisTemplate.execute(addScript, Collections.singletonList(key), (Object[]) args));
    }

    public boolean contains(String value) {
        long[] offsets = getOffsets(value);
        Long[] args = new Long[offsets.length + 1];
        args[0] = bitSize;
        for (int i = 0; i < offsets.length; i++) {
            args[i + 1] = offsets[i];
        }
        return Boolean.TRUE.equals(redisTemplate.execute(containsScript, Collections.singletonList(key), (Object[]) args));
    }

    private long[] getOffsets(String value) {
        long[] offsets = new long[numHashFunctions];
        long hash1 = Hashing.murmur3_128().hashString(value, StandardCharsets.UTF_8).asLong();
        long hash2 = Hashing.sipHasher24().hashString(value, StandardCharsets.UTF_8).asLong();
        for (int i = 0; i < numHashFunctions; i++) {
            long combinedHash = hash1 + (long) i * hash2;
            offsets[i] = (combinedHash & Long.MAX_VALUE) % bitSize;
        }
        return offsets;
    }

    private String buildAddScript() {
        StringBuilder sb = new StringBuilder();
        sb.append("local key = KEYS[1]\n");
        sb.append("local size = tonumber(ARGV[1])\n");
        sb.append("local result = 0\n");
        for (int i = 0; i < numHashFunctions; i++) {
            sb.append("if redis.call('GETBIT', key, tonumber(ARGV[")
                    .append(i + 2).append("])) == 0 then\n");
            sb.append("  result = 1\n");
            sb.append("end\n");
        }
        for (int i = 0; i < numHashFunctions; i++) {
            sb.append("redis.call('SETBIT', key, tonumber(ARGV[")
                    .append(i + 2).append("]), 1)\n");
        }
        sb.append("return result == 1\n");
        return sb.toString();
    }

    private String buildContainsScript() {
        StringBuilder sb = new StringBuilder();
        sb.append("local key = KEYS[1]\n");
        sb.append("local size = tonumber(ARGV[1])\n");
        for (int i = 0; i < numHashFunctions; i++) {
            sb.append("if redis.call('GETBIT', key, tonumber(ARGV[")
                    .append(i + 2).append("])) == 0 then\n");
            sb.append("  return false\n");
            sb.append("end\n");
        }
        sb.append("return true\n");
        return sb.toString();
    }

    static long optimalNumOfBits(long n, double p) {
        return (long) (-n * Math.log(p) / (Math.log(2) * Math.log(2)));
    }

    static int optimalNumOfHashFunctions(long n, long m) {
        return Math.max(1, (int) Math.round((double) m / n * Math.log(2)));
    }

    public long getExpectedInsertions() {
        return expectedInsertions;
    }

    public double getFalsePositiveRate() {
        return falsePositiveRate;
    }
}
