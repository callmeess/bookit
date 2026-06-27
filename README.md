# InSpace Backend

> **AI-driven autonomous end-to-end testing platform that performs cross-platform UI functional testing on web, mobile, and desktop applications through a perception-action-validation cycle.**

## Table of Contents

- [InSpace Backend](#inspace-backend)
  - [Table of Contents](#table-of-contents)
  - [Overview](#overview)
    - [Key Concepts](#key-concepts)
  - [Architecture](#architecture)
    - [Technology Stack](#technology-stack)
  - [Quick Start](#quick-start)
    - [Prerequisites](#prerequisites)
    - [Environment Setup](#environment-setup)
  - [Access Links](#access-links)
  - [Docker Compose Files](#docker-compose-files)
  - [Development](#development)
    - [Building the Project](#building-the-project)
    - [Running Locally](#running-locally)
  - [Quick Reference](#quick-reference)

---

## Overview

InSpace is a comprehensive test management platform that enables autonomous test execution across multiple platforms (Web, Mobile, Desktop). The backend API manages test cases, test executions, and coordinates with AI agents to perform automated testing.

### Key Concepts

- **Projects**: Top-level organization unit (Web/Mobile/Desktop)
- **Modules**: Logical grouping of test cases within a project
- **Test Cases**: Collection of sequential test steps
- **Test Steps**: Individual actions with expected outcomes
- **Test Executions**: Runtime instances of test case execution
- **AI Agent Integration**: External AI service that performs actual test execution

---

## Architecture

### Technology Stack

- **Framework**: Spring Boot 3.x
- **Language**: Java 17+
- **Database**: PostgreSQL 15+
- **Message Broker**: RabbitMQ
- **Metrics**: Prometheus + Grafana
- **Logging**: Loki + Promtail
- **Profiling**: Pyroscope
- **Load Testing**: k6
- **Migration**: Flyway
- **API Documentation**: OpenAPI 3 (Swagger)

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8+
- Docker & Docker Compose
- PostgreSQL 15+ (if running locally without Docker)
- RabbitMQ (if running locally without Docker)

### Environment Setup

**1. Clone the repository:**

```bash
git clone <repository-url>
cd InSpace-back/Api
```

**Run migrations** (after navigating to `Api` folder):

```bash
mvn initialize flyway:repair

# or
./mvnw initialize flyway:repair
```

**2. Create `.env` file** (duplicate `.env.example` — ready to go):

```bash
cp .env.example .env
```

**3. Configure environment variables** in `.env`:

```properties
# Database Configuration
DB_NAME=inspace_db
DB_USERNAME=postgres
DB_PASSWORD=your_password

# JWT Configuration
JWT_SECRET=your_secret_key_minimum_32_characters
JWT_EXPIRATION=86400000

# OpenAI Configuration (for AI capabilities)
OPENAI_KEY=your_openai_key

# AI Agent Configuration (external testing agent)
SPRING_AI_AGENT_URL=http://your-ai-agent-url

# RabbitMQ Configuration
RABBITMQ_USER=admin
RABBITMQ_PASSWORD=admin123
RABBITMQ_VHOST=/
```

**4. Start the application** (choose one method):

**Option A: Full Stack with Docker**

```bash
cd Api
docker compose up -d --build
```

---

## Access Links

**Application:**

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- API Docs: http://localhost:8080/v3/api-docs

**Infrastructure:**

- PostgreSQL: `localhost:5433`
- RabbitMQ Management: http://localhost:15672 (admin/admin123)

**Monitoring & Observability:**

- Grafana: http://localhost:3000 (admin/admin)
- Prometheus: http://localhost:9090
- Loki: http://localhost:3100
- Pyroscope: http://localhost:4040

---

## Docker Compose

Use the full-stack Docker Compose to build and start the application and its services:

```bash
cd Api
docker compose up -d --build
```

---

## Development

### Building the Project

```bash
# Clean and build
./mvnw clean install

# Build without tests
./mvnw clean install -DskipTests

# Run tests only
./mvnw test

```

### Running Locally

```bash
# Start application with Docker Compose (full stack)
docker compose up -d --build

# Run application locally (if needed)
./mvnw spring-boot:run

# With specific profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## Quick Reference

| Command                                                     | Purpose                            |
| ----------------------------------------------------------- | ---------------------------------- |
| `docker compose -f docker-compose.infra.yaml up -d`         | Start infrastructure only (dev)    |
| `docker compose up -d --build`                              | Start full stack (production-like) |
| `docker compose -f docker-compose.observability.yaml up -d` | Start monitoring stack             |
| `docker compose ps`                                         | Check running containers           |
| `docker compose logs -f [service]`                          | View logs                          |
| `docker compose down`                                       | Stop all services                  |
| `docker compose down -v`                                    | Stop and remove volumes            |
| `./mvnw spring-boot:run`                                    | Run API locally                    |
| `./mvnw clean install`                                      | Build project                      |
| `./mvnw test`                                               | Run tests                          |

---

Deployed on :
http://35.180.178.220:8081/swagger-ui/index.html#
