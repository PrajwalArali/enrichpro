# RabbitMQ Docker Setup Guide

## Overview
This guide provides Docker setup instructions for running RabbitMQ with Spring Boot integration.

## Prerequisites
- Docker installed on your system
- Docker daemon running

## Docker Run Command

```bash
docker run -d \
  --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=guest \
  -e RABBITMQ_DEFAULT_PASS=guest \
  rabbitmq:3-management
```

### Command Breakdown:

| Option | Description |
|--------|-------------|
| `-d` | Run container in detached mode (background) |
| `--name rabbitmq` | Assign container name as 'rabbitmq' for easy reference |
| `-p 5672:5672` | Expose AMQP port (maps host:container) |
| `-p 15672:15672` | Expose Management UI port |
| `-e RABBITMQ_DEFAULT_USER=guest` | Set default username (optional, default is 'guest') |
| `-e RABBITMQ_DEFAULT_PASS=guest` | Set default password (optional, default is 'guest') |
| `rabbitmq:3-management` | RabbitMQ image with management plugin included |

## Port Explanation

### 5672 - AMQP Protocol Port
- **Purpose**: AMQP (Advanced Message Queuing Protocol) - used for message communication
- **Used by**: Spring Boot application via RabbitTemplate
- **Configuration**: `spring.rabbitmq.port=5672` in application.properties
- **Direction**: Application → RabbitMQ

### 15672 - Management Dashboard Port
- **Purpose**: Web-based management interface for RabbitMQ administration
- **Used by**: Administrators and developers for monitoring and configuration
- **Access**: HTTP protocol (not AMQP)
- **Direction**: Browser → RabbitMQ Management UI

## Access Information

### Management Dashboard
- **URL**: http://localhost:15672
- **Username**: guest
- **Password**: guest
- **Features**:
  - View queues, exchanges, bindings
  - Monitor message rates
  - Manage users and permissions
  - Check server status

## Verify RabbitMQ is Running

```bash
# Check if container is running
docker ps -a | grep rabbitmq

# View container logs
docker logs rabbitmq

# Test AMQP connection (requires rabbitmq-server tools)
docker exec rabbitmq rabbitmq-diagnostics -q ping
```

## Spring Boot Configuration

Ensure your `application.properties` has the following RabbitMQ configuration:

```properties
# RabbitMQ Connection Configuration
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

This configuration matches the Docker container setup and allows your Spring Boot application to:
- Connect to the RabbitMQ server via AMQP protocol
- Authenticate using the default guest credentials
- Send and receive messages through configured queues and exchanges

## Docker Compose Alternative

For more complex setups, create a `docker-compose.yml`:

```yaml
version: '3.8'

services:
  rabbitmq:
    image: rabbitmq:3-management
    container_name: rabbitmq
    ports:
      - "5672:5672"      # AMQP port
      - "15672:15672"    # Management dashboard port
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
    healthcheck:
      test: ["CMD", "rabbitmq-diagnostics", "-q", "ping"]
      interval: 30s
      timeout: 10s
      retries: 5
    networks:
      - enrichpro-network

networks:
  enrichpro-network:
    driver: bridge
```

Run with: `docker-compose up -d`

## Useful Docker Commands

```bash
# Start RabbitMQ container
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management

# Stop RabbitMQ container
docker stop rabbitmq

# Start stopped container
docker start rabbitmq

# Remove container (stops and deletes it)
docker rm -f rabbitmq

# View real-time logs
docker logs -f rabbitmq

# Access RabbitMQ command line
docker exec -it rabbitmq bash

# Check RabbitMQ status inside container
docker exec rabbitmq rabbitmq-diagnostics status
```

## Troubleshooting

### Container fails to start
```bash
# Check Docker logs for error messages
docker logs rabbitmq

# Ensure ports 5672 and 15672 are not in use
lsof -i :5672
lsof -i :15672
```

### Cannot connect from Spring Boot application
1. Verify RabbitMQ container is running: `docker ps | grep rabbitmq`
2. Check application.properties has correct host/port
3. Verify network connectivity: `docker exec rabbitmq ping localhost`
4. Test connection from host: `telnet localhost 5672`

### Management dashboard not accessible
- Verify port 15672 is exposed: `docker ps`
- Wait 10-15 seconds for RabbitMQ to fully initialize
- Check firewall rules blocking port 15672
- Clear browser cache and try incognito mode

## Integration with Your Spring Boot Project

Your EnrichPro application is configured to work with this RabbitMQ setup:

1. **QueueService** publishes EnrichmentRequest messages to AMQP
2. **RabbitMQConfig** defines queues, exchanges, and bindings
3. **LeadWorker** consumes messages from the enrichment.request.queue
4. **EnrichmentController** initiates requests via HTTP endpoint

The complete flow:
```
GET /enrich?linkedin=... → EnrichmentController → QueueService → RabbitMQ AMQP (5672)
                                                                 → LeadWorker consumer
                                                                 → Management UI (15672)
```

## Next Steps

1. Start RabbitMQ with Docker
2. Verify connection with management dashboard
3. Start your Spring Boot EnrichPro application
4. Test enrichment endpoint: `GET http://localhost:8080/enrich?linkedin=https://linkedin.com/in/username`
5. Monitor messages in RabbitMQ dashboard at `http://localhost:15672`
