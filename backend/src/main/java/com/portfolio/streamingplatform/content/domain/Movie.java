package com.portfolio.streamingplatform.content.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Getter
@Entity
@Table(name = "movies")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Movie {

    @Id
    @Column(nullable = false, updatable = false, length = 36)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String genre;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VideoStatus status;

    @Column(name = "raw_video_key", length = 500)
    private String rawVideoKey;

    @Column(name = "hls_master_playlist_key", length = 500)
    private String hlsMasterPlaylistKey;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "datetime2")
    private Instant createdAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "updated_at", nullable = false, columnDefinition = "datetime2")
    private Instant updatedAt;

    private Movie(UUID id, String title, String genre, String description, VideoStatus status) {
        this.id = id;
        this.title = title;
        this.genre = genre;
        this.description = description;
        this.status = status;
    }

    public static Movie create(String title, String genre, String description) {
        return new Movie(UUID.randomUUID(), title, genre, description, VideoStatus.PENDING);
    }

    public void updateMetadata(String title, String genre, String description) {
        this.title = title;
        this.genre = genre;
        this.description = description;
    }

    public void markUploaded(String rawVideoKey) {
        this.rawVideoKey = rawVideoKey;
        this.hlsMasterPlaylistKey = null;
        this.status = VideoStatus.UPLOADED;
        this.failureReason = null;
    }

    public void markQueued(String rawVideoKey) {
        this.rawVideoKey = rawVideoKey;
        this.hlsMasterPlaylistKey = null;
        this.status = VideoStatus.QUEUED;
        this.failureReason = null;
    }

    public void markEncoding() {
        this.status = VideoStatus.ENCODING;
        this.failureReason = null;
    }

    public void markReady(String hlsMasterPlaylistKey) {
        this.hlsMasterPlaylistKey = hlsMasterPlaylistKey;
        this.status = VideoStatus.READY;
        this.failureReason = null;
    }

    public void markFailed(String failureReason) {
        this.status = VideoStatus.FAILED;
        this.failureReason = failureReason;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

}
