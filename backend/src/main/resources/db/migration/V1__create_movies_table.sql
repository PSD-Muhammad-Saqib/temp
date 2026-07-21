CREATE TABLE movies (
    id VARCHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    genre VARCHAR(100) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    raw_video_key VARCHAR(500) NULL,
    hls_master_playlist_key VARCHAR(500) NULL,
    failure_reason VARCHAR(1000) NULL,
    created_at DATETIME2 NOT NULL,
    updated_at DATETIME2 NOT NULL,
    CONSTRAINT pk_movies PRIMARY KEY (id)
);

CREATE INDEX idx_movies_title ON movies (title);
CREATE INDEX idx_movies_genre ON movies (genre);
CREATE INDEX idx_movies_status ON movies (status);
CREATE INDEX idx_movies_created_at ON movies (created_at);
