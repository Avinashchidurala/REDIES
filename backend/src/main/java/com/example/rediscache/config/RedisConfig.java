package com.example.rediscache.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisClientConfiguration;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis Cache Configuration for Upstash Cloud using Jedis
 * 
 * Using Jedis client which works well with Upstash SSL connections.
 * Based on working example:
 * Jedis jedis = new
 * Jedis(URI.create("rediss://default_ro:password@host:6379"));
 */
@Configuration
@EnableCaching
public class RedisConfig {

        @Value("${spring.data.redis.host}")
        private String redisHost;

        @Value("${spring.data.redis.port}")
        private int redisPort;

        @Value("${spring.data.redis.username:}")
        private String redisUsername;

        @Value("${spring.data.redis.password}")
        private String redisPassword;

        @Value("${spring.data.redis.ssl.enabled:false}")
        private boolean sslEnabled;

        /**
         * Configure Jedis connection factory with SSL for Upstash
         */
        @Bean
        public JedisConnectionFactory redisConnectionFactory() {
                RedisStandaloneConfiguration redisConfig = new RedisStandaloneConfiguration();
                redisConfig.setHostName(redisHost);
                redisConfig.setPort(redisPort);

                // Set username if provided (for Upstash ACL)
                if (redisUsername != null && !redisUsername.isEmpty()) {
                        redisConfig.setUsername(redisUsername);
                }
                redisConfig.setPassword(redisPassword);

                JedisClientConfiguration.JedisClientConfigurationBuilder builder = JedisClientConfiguration.builder()
                                .connectTimeout(Duration.ofSeconds(60))
                                .readTimeout(Duration.ofSeconds(60));

                if (sslEnabled) {
                        // Enable SSL for Upstash cloud Redis
                        builder.useSsl();
                }

                return new JedisConnectionFactory(redisConfig, builder.build());
        }

        /**
         * Configure the CacheManager with Redis
         */
        @Bean
        public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
                RedisCacheConfiguration defaultConfig = RedisCacheConfiguration
                                .defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(5))
                                .prefixCacheNameWith("product-service::")
                                .disableCachingNullValues()
                                .serializeKeysWith(
                                                RedisSerializationContext.SerializationPair.fromSerializer(
                                                                new StringRedisSerializer()))
                                .serializeValuesWith(
                                                RedisSerializationContext.SerializationPair.fromSerializer(
                                                                new GenericJackson2JsonRedisSerializer()));

                return RedisCacheManager.builder(connectionFactory)
                                .cacheDefaults(defaultConfig)
                                .build();
        }

        /**
         * RedisTemplate for custom Redis operations
         */
        @Bean
        public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
                RedisTemplate<String, Object> template = new RedisTemplate<>();
                template.setConnectionFactory(connectionFactory);
                template.setKeySerializer(new StringRedisSerializer());
                template.setHashKeySerializer(new StringRedisSerializer());
                template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
                template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
                template.afterPropertiesSet();
                return template;
        }
}
