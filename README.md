# Conversion Service

A Spring Boot microservice for video conversion, thumbnail generation, and timeline creation.

## 🎯 Features

- **Video Conversion**: FFmpeg-based DASH conversion with multiple quality levels (480p, 720p, 1080p)
- **Thumbnail Generation**: Extract main thumbnail and timeline thumbnails from videos
- **Timeline Preview**: Generate preview thumbnails at configurable intervals
- **Progress Tracking**: Real-time conversion progress updates
- **Webhook Support**: Callback notifications to Media Service
- **S3 Integration**: Download source videos and upload processed content

## 🏗️ Architecture

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────┐
│   Media Service │───▶│ Conversion Service│───▶│   FFmpeg    │
│                 │    │                  │    │             │
│ • Upload videos │    │ • Job management │    │ • Transcode │
│ • Track status  │    │ • Progress track │    │ • Generate  │
│ • Serve content │    │ • S3 operations  │    │   thumbnails│
└─────────────────┘    └──────────────────┘    └─────────────┘
                              │                       │
                              ▼                       ▼
                       ┌─────────────┐        ┌─────────────┐
                       │     S3      │        │ Generated   │
                       │             │        │ Content     │
                       │ • Input     │        │             │
                       │ • Output    │        │ • DASH      │
                       │ • Thumbnails│        │ • Thumbnails│
                       └─────────────┘        └─────────────┘
```

## 🚀 Current Implementation Status

### ✅ Completed Components

1. **Project Structure**

   - Spring Boot 3.2.0 application
   - Gradle build configuration
   - Multi-layered architecture

2. **Core Models**

   - `ConversionJob` entity with enhanced metadata
   - `ConversionStatus` enum
   - Database schema with thumbnail/timeline support

3. **API Layer**

   - `ConversionController` for internal APIs
   - Request/Response DTOs
   - RESTful endpoints

4. **Data Layer**

   - `ConversionJobRepository` with query methods
   - H2 database for development
   - JPA configuration

5. **Configuration**
   - Application properties with FFmpeg settings
   - Thumbnail/timeline configuration
   - S3 integration setup

### 🚧 Next Steps (To Be Implemented)

1. **ConversionService** - Main business logic
2. **FFmpegService** - Video processing engine
3. **S3Service** - File upload/download operations
4. **ThumbnailService** - Image extraction and processing
5. **WebhookService** - Callback notifications
6. **Async Processing** - Background job execution

## 📋 API Endpoints

### Internal APIs

```http
# Start conversion
POST /internal/conversion/start
Content-Type: application/json
{
  "mediaFileId": 123,
  "s3InputKey": "videos/video.mp4",
  "outputFormats": ["480p", "720p", "1080p"],
  "webhookUrl": "http://media-service:8081/api/v1/media-conversion/123/conversion/completed",
  "generateThumbnails": true,
  "thumbnailCount": 5,
  "generateTimeline": true,
  "timelineInterval": 10
}

# Get job status
GET /internal/jobs/{jobId}/status

# Cancel job
DELETE /internal/jobs/{jobId}

# Health check
GET /internal/health
```

## ⚙️ Configuration

### Environment Variables

Before running the application, set up your AWS credentials:

```bash
# Option 1: Environment Variables
export AWS_ACCESS_KEY_ID="your_aws_access_key"
export AWS_SECRET_ACCESS_KEY="your_aws_secret_key"
export AWS_DEFAULT_REGION="eu-north-1"

# Option 2: Create .env.local file
cp .env.example .env.local
# Edit .env.local with your actual credentials
```

### Application Configuration

Key configuration options in `application.properties`:

```properties
app:
  conversion:
    ffmpeg-path: /usr/local/bin/ffmpeg
    temp-dir: /tmp/conversions

  webhook:
    enabled: true
    timeout-ms: 5000
    retry-attempts: 3

  storage:
    s3:
      bucket: dash-conversion-video-input-bucket
      region: eu-north-1
```

## 🛠️ Development

### Prerequisites

- Java 17+
- FFmpeg 4.4+
- Gradle 8.5+
- AWS Account with S3 access

### Security Setup

1. **Set up AWS credentials**:

   ```bash
   # Method 1: Environment variables
   export AWS_ACCESS_KEY_ID="your_access_key"
   export AWS_SECRET_ACCESS_KEY="your_secret_key"
   export AWS_DEFAULT_REGION="eu-north-1"

   # Method 2: AWS CLI configuration
   aws configure

   # Method 3: Use .env.local file (recommended for development)
   cp .env.example .env.local
   # Edit .env.local with your credentials
   ```

2. **Verify configuration**:
   ```bash
   aws s3 ls  # Should list your S3 buckets
   ```

### Build & Run

```bash
./gradlew bootRun
```

### Database

- H2 Console: http://localhost:8082/h2-console
- JDBC URL: `jdbc:h2:mem:conversiondb`

## 📊 Database Schema

```sql
CREATE TABLE conversion_jobs (
    id VARCHAR(36) PRIMARY KEY,
    media_file_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    progress INT DEFAULT 0,
    progress_message VARCHAR(255),
    input_s3_key VARCHAR(500) NOT NULL,
    output_s3_prefix VARCHAR(500),
    dash_manifest_url VARCHAR(500),
    thumbnail_url VARCHAR(500),
    video_duration INT,
    video_width INT,
    video_height INT,
    video_bitrate BIGINT,
    video_fps DOUBLE,
    webhook_url VARCHAR(500),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    completed_at TIMESTAMP,
    error_message TEXT
);

CREATE TABLE timeline_thumbnails (
    job_id VARCHAR(36),
    timeline_url VARCHAR(500)
);
```

## 🔄 Integration with Media Service

The Conversion Service integrates with Media Service through:

1. **Incoming requests** from Media Service when videos are uploaded
2. **Status updates** via webhooks back to Media Service
3. **Shared S3 storage** for input/output files
