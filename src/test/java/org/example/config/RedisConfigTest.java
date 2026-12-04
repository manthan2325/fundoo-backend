package org.example.config;

import org.example.dto.response.NoteResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RedisConfigTest {

    private final RedisConfig redisConfig = new RedisConfig();

    @Test
    void redisConfigHasEnableCachingAnnotation() {
        assertTrue(RedisConfig.class.isAnnotationPresent(EnableCaching.class));
    }

    @Test
    void cacheManagerConfiguresNoteCachesWithTenMinuteTtlAndJsonSerialization() {
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisCacheManager cacheManager = redisConfig.cacheManager(connectionFactory);
        Map<String, RedisCacheConfiguration> configs = cacheManager.getCacheConfigurations();

        assertTrue(configs.containsKey("noteById"));
        assertTrue(configs.containsKey("notes"));

        RedisCacheConfiguration noteByIdConfig = configs.get("noteById");
        RedisCacheConfiguration notesConfig = configs.get("notes");

        assertEquals(Duration.ofMinutes(10), noteByIdConfig.getTtlFunction().getTimeToLive("id:1:10", null));
        assertEquals(Duration.ofMinutes(10), notesConfig.getTtlFunction().getTimeToLive("active:1", null));
        assertFalse(noteByIdConfig.getAllowCacheNullValues());
        assertFalse(notesConfig.getAllowCacheNullValues());

        // Verify key serializer handles String keys
        RedisSerializationContext.SerializationPair<String> keyPair =
                noteByIdConfig.getKeySerializationPair();
        byte[] serializedKey = keyPair.write("id:1:10").array();
        assertEquals("id:1:10", keyPair.read(java.nio.ByteBuffer.wrap(serializedKey)));

        // Verify noteById value serializer round-trips NoteResponseDto as JSON
        RedisSerializationContext.SerializationPair<Object> notePair =
                noteByIdConfig.getValueSerializationPair();

        NoteResponseDto dto = new NoteResponseDto(10L, "Title", "Desc", true, false, false);
        byte[] dtoBytes = notePair.write(dto).array();
        String json = new String(dtoBytes);
        assertTrue(json.contains("\"title\":\"Title\""));
        assertEquals(dto, notePair.read(java.nio.ByteBuffer.wrap(dtoBytes)));

        // Verify notes value serializer round-trips List<NoteResponseDto> as JSON
        RedisSerializationContext.SerializationPair<Object> listPair =
                notesConfig.getValueSerializationPair();

        List<NoteResponseDto> list = List.of(dto);
        byte[] listBytes = listPair.write(list).array();
        assertEquals(list, listPair.read(java.nio.ByteBuffer.wrap(listBytes)));
    }
}
