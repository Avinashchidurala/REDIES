package com.example.rediscache.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Product Entity
 * 
 * This class represents a product in our e-commerce catalog.
 * It's both a JPA entity (stored in database) and cached in Redis.
 * 
 * IMPORTANT: Implements Serializable for Redis caching
 * Even though we use JSON serialization, Serializable is a good practice
 */
@Entity
@Table(name = "products")
@Data // Lombok: generates getters, setters, toString, equals, hashCode
@NoArgsConstructor // Lombok: generates no-args constructor (required by JPA)
@AllArgsConstructor // Lombok: generates all-args constructor
public class Product implements Serializable {

    // Serial version UID for serialization compatibility
    private static final long serialVersionUID = 1L;

    /**
     * Product ID - Primary key, auto-generated
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Product name - e.g., "iPhone 15 Pro"
     */
    @Column(nullable = false, length = 200)
    private String name;

    /**
     * Product description - detailed product info
     */
    @Column(length = 1000)
    private String description;

    /**
     * Product price - using BigDecimal for precision
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /**
     * Product category - e.g., "Electronics", "Clothing"
     */
    @Column(nullable = false, length = 100)
    private String category;

    /**
     * Stock quantity
     */
    @Column(nullable = false)
    private Integer stockQuantity = 0;

    /**
     * Timestamp when product was created
     */
    @Column(name = "created_at")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime createdAt;

    /**
     * Timestamp when product was last updated
     */
    @Column(name = "updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime updatedAt;

    /**
     * Automatically set timestamps before persisting
     */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    /**
     * Automatically update timestamp on updates
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
