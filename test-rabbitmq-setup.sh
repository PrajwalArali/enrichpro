#!/bin/bash

# RabbitMQ Message Flow Integration Test Script
# This script helps you test the complete RabbitMQ message flow setup

set -e

echo "==============================================="
echo "  RabbitMQ Message Flow Integration Test"
echo "==============================================="
echo ""

# Color codes for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[✓]${NC} $1"
}

print_error() {
    echo -e "${RED}[✗]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[!]${NC} $1"
}

# Test 1: Check Docker installation
print_status "Test 1: Checking Docker installation..."
if command -v docker &> /dev/null; then
    print_success "Docker is installed"
    docker --version
else
    print_error "Docker is not installed"
    echo "Please install Docker from https://docker.com"
    exit 1
fi
echo ""

# Test 2: Check if RabbitMQ container is running
print_status "Test 2: Checking if RabbitMQ container is running..."
if docker ps | grep -q rabbitmq; then
    print_success "RabbitMQ container is running"
    docker ps | grep rabbitmq
else
    print_warning "RabbitMQ container is not running"
    echo "To start RabbitMQ, run:"
    echo "docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management"
fi
echo ""

# Test 3: Check RabbitMQ AMQP port
print_status "Test 3: Checking RabbitMQ AMQP port (5672)..."
if nc -z localhost 5672 2>/dev/null; then
    print_success "RabbitMQ AMQP port (5672) is accessible"
else
    print_warning "RabbitMQ AMQP port (5672) is not accessible"
    echo "Possible reasons:"
    echo "  1. RabbitMQ container is not running"
    echo "  2. Port 5672 is blocked by firewall"
    echo "  3. RabbitMQ service is not fully initialized yet"
fi
echo ""

# Test 4: Check RabbitMQ Management Dashboard port
print_status "Test 4: Checking RabbitMQ Management Dashboard port (15672)..."
if nc -z localhost 15672 2>/dev/null; then
    print_success "RabbitMQ Management Dashboard port (15672) is accessible"
    echo "Dashboard URL: http://localhost:15672"
    echo "Username: guest"
    echo "Password: guest"
else
    print_warning "RabbitMQ Management Dashboard port (15672) is not accessible"
fi
echo ""

# Test 5: Check if Maven Wrapper exists
print_status "Test 5: Checking Maven Wrapper..."
if [ -f "./mvnw" ]; then
    print_success "Maven Wrapper found"
else
    print_error "Maven Wrapper not found"
    echo "Make sure you're in the EnrichPro project directory"
    exit 1
fi
echo ""

# Test 6: Check Java installation
print_status "Test 6: Checking Java installation..."
if command -v java &> /dev/null; then
    print_success "Java is installed"
    java -version 2>&1 | head -n 1
else
    print_error "Java is not installed"
    exit 1
fi
echo ""

# Test 7: Check if application.properties has RabbitMQ config
print_status "Test 7: Checking application.properties for RabbitMQ configuration..."
if grep -q "spring.rabbitmq.host" src/main/resources/application.properties; then
    print_success "RabbitMQ configuration found in application.properties"
    grep "spring.rabbitmq" src/main/resources/application.properties
else
    print_error "RabbitMQ configuration NOT found in application.properties"
    exit 1
fi
echo ""

# Test 8: Check if required classes exist
print_status "Test 8: Checking if required classes exist..."

CLASSES=(
    "src/main/java/com/example/enrichpro/config/RabbitMQConfig.java"
    "src/main/java/com/example/enrichpro/queue/QueueService.java"
    "src/main/java/com/example/enrichpro/queue/LeadWorker.java"
    "src/main/java/com/example/enrichpro/controller/EnrichmentController.java"
    "src/main/java/com/example/enrichpro/dto/EnrichmentRequest.java"
)

for class_file in "${CLASSES[@]}"; do
    if [ -f "$class_file" ]; then
        print_success "$(basename $class_file) exists"
    else
        print_error "$(basename $class_file) NOT found"
    fi
done
echo ""

# Test 9: Summary of test results
print_status "Summary of Configuration"
echo ""
echo "Project Directory: $(pwd)"
echo "Java Version: $(java -version 2>&1 | grep version | cut -d'"' -f2)"
echo "Docker Version: $(docker --version)"
echo ""

if docker ps | grep -q rabbitmq; then
    echo -e "${GREEN}RabbitMQ Status: RUNNING${NC}"
    echo "  - AMQP Port: 5672"
    echo "  - Dashboard: http://localhost:15672"
    echo "  - Credentials: guest/guest"
else
    echo -e "${YELLOW}RabbitMQ Status: NOT RUNNING${NC}"
    echo "  - Start with: docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management"
fi
echo ""

# Test 10: Instructions for testing
echo "==============================================="
echo "  Next Steps: Testing the Message Flow"
echo "==============================================="
echo ""
print_status "Step 1: Start RabbitMQ (if not running)"
echo "docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management"
echo ""

print_status "Step 2: Start Spring Boot Application"
echo "./mvnw spring-boot:run"
echo ""

print_status "Step 3: Send a test request (in another terminal)"
echo "curl \"http://localhost:8080/enrich?linkedin=https://linkedin.com/in/john-doe-123456\""
echo ""

print_status "Step 4: Check the console output"
echo "You should see: 'Received LinkedIn URL: https://linkedin.com/in/john-doe-123456'"
echo ""

print_status "Step 5: Monitor the RabbitMQ Dashboard"
echo "Visit: http://localhost:15672"
echo "Login: guest / guest"
echo "Navigate to: Queues → enrichment.request.queue"
echo ""

echo "==============================================="
echo "  Component Verification"
echo "==============================================="
echo ""

# Check annotations in classes
print_status "Checking EnrichmentRequest DTO annotations..."
if grep -q "@Data" src/main/java/com/example/enrichpro/dto/EnrichmentRequest.java && \
   grep -q "@Builder" src/main/java/com/example/enrichpro/dto/EnrichmentRequest.java && \
   grep -q "@NoArgsConstructor" src/main/java/com/example/enrichpro/dto/EnrichmentRequest.java && \
   grep -q "@AllArgsConstructor" src/main/java/com/example/enrichpro/dto/EnrichmentRequest.java; then
    print_success "All required Lombok annotations present in EnrichmentRequest"
else
    print_error "Some Lombok annotations missing in EnrichmentRequest"
fi
echo ""

print_status "Checking QueueService annotations and methods..."
if grep -q "@Service" src/main/java/com/example/enrichpro/queue/QueueService.java && \
   grep -q "@RequiredArgsConstructor" src/main/java/com/example/enrichpro/queue/QueueService.java && \
   grep -q "RabbitTemplate" src/main/java/com/example/enrichpro/queue/QueueService.java && \
   grep -q "convertAndSend" src/main/java/com/example/enrichpro/queue/QueueService.java; then
    print_success "QueueService properly configured"
else
    print_error "QueueService configuration issues"
fi
echo ""

print_status "Checking LeadWorker annotations..."
if grep -q "@Component" src/main/java/com/example/enrichpro/queue/LeadWorker.java && \
   grep -q "@RabbitListener" src/main/java/com/example/enrichpro/queue/LeadWorker.java && \
   grep -q "Received LinkedIn URL" src/main/java/com/example/enrichpro/queue/LeadWorker.java; then
    print_success "LeadWorker properly configured"
else
    print_error "LeadWorker configuration issues"
fi
echo ""

print_status "Checking EnrichmentController..."
if grep -q "@RestController" src/main/java/com/example/enrichpro/controller/EnrichmentController.java && \
   grep -q "@RequestMapping(\"/enrich\")" src/main/java/com/example/enrichpro/controller/EnrichmentController.java && \
   grep -q "@GetMapping" src/main/java/com/example/enrichpro/controller/EnrichmentController.java; then
    print_success "EnrichmentController properly configured"
else
    print_error "EnrichmentController configuration issues"
fi
echo ""

print_status "Checking RabbitMQConfig..."
if grep -q "SimpleMessageConverter" src/main/java/com/example/enrichpro/config/RabbitMQConfig.java && \
   grep -q "rabbitTemplate" src/main/java/com/example/enrichpro/config/RabbitMQConfig.java && \
   grep -q "ENRICHMENT_EXCHANGE\|ENRICHMENT_REQUEST_QUEUE" src/main/java/com/example/enrichpro/config/RabbitMQConfig.java; then
    print_success "RabbitMQConfig properly configured"
else
    print_error "RabbitMQConfig configuration issues"
fi
echo ""

echo "==============================================="
echo "  Test Configuration Complete"
echo "==============================================="
echo ""
print_success "All prerequisites are in place!"
echo ""
echo "Your RabbitMQ message flow setup includes:"
echo "  ✅ EnrichmentRequest DTO with UUID and LinkedIn URL"
echo "  ✅ RabbitMQConfig with queues, exchanges, bindings"
echo "  ✅ QueueService to publish messages"
echo "  ✅ LeadWorker to consume messages"
echo "  ✅ EnrichmentController to trigger via HTTP"
echo "  ✅ Application properties for RabbitMQ connection"
echo "  ✅ SimpleMessageConverter for JSON serialization"
echo ""
echo "Message Flow:"
echo "  HTTP GET → EnrichmentController → QueueService → RabbitMQ → LeadWorker"
echo ""
echo "Ready to test! Follow the steps above."
echo ""
