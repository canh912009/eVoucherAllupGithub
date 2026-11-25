package asia.castis.evoucherservicefe.common.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisDedupServiceTest {

    @Mock
    private ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void tryAcquirePublishKey_blocksDuplicateDispatch() {
        when(redisTemplateProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(eq("DEDUP:PUBLISH:42"), eq("1"), eq(Duration.ofHours(24))))
                .thenReturn(true)
                .thenReturn(false);

        RedisDedupService service = new RedisDedupService(redisTemplateProvider);
        ReflectionTestUtils.setField(service, "dedupEnabled", true);
        ReflectionTestUtils.setField(service, "ttlHours", 24L);

        assertTrue(service.tryAcquirePublishKey(42L));
        assertFalse(service.tryAcquirePublishKey(42L));

        service.releasePublishKey(42L);
        verify(redisTemplate).delete("DEDUP:PUBLISH:42");
    }
}
