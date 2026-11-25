package asia.castis.evoucherservicefe.common.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Slf4j
public class RedisDedupService {

    private static final String PUBLISH_DEDUP_PREFIX = "DEDUP:PUBLISH:";

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    @Value("${redis.dedup.enabled:true}")
    private boolean dedupEnabled;

    @Value("${redis.dedup.ttl-hours:24}")
    private long ttlHours;

    public RedisDedupService(ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.redisTemplateProvider = redisTemplateProvider;
    }

    /**
     * Attempts to acquire an idempotency key for a publishId before dispatching to push-agent.
     *
     * @return true if this is the first time processing (proceed with push-agent),
     *         false if already processed (skip duplicate send).
     */
    public boolean tryAcquirePublishKey(Long publishId) {
        if (!dedupEnabled || publishId == null) {
            return true;
        }
        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            log.warn("StringRedisTemplate not available, bypassing dedup check for publishId={}", publishId);
            return true;
        }
        String key = PUBLISH_DEDUP_PREFIX + publishId;
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(ttlHours));
        if (Boolean.FALSE.equals(acquired)) {
            log.warn("Duplicate publish detected via Redis dedup key={}, skipping duplicate push-agent dispatch", key);
            return false;
        }
        return true;
    }

    /**
     * Releases the dedup key when processing fails and rolls back, allowing retries to proceed.
     */
    public void releasePublishKey(Long publishId) {
        if (!dedupEnabled || publishId == null) {
            return;
        }
        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            return;
        }
        String key = PUBLISH_DEDUP_PREFIX + publishId;
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Failed to release Redis dedup key={}: {}", key, e.getMessage());
        }
    }
}
