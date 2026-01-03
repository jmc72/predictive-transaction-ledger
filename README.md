# Predictive Transaction Ledger

A microservices-based financial transaction ledger system with intelligent balance prediction capabilities and accuracy
tracking. Demos microservice architecture, predictive analytics, and modern DevOps practices.

## Table of Contents

- [Overview](#overview)
- [Quick Start](#quick-start)
- [Architecture](#architecture)
- [Prediction Logic](#prediction-logic)
- [Accuracy Tracking](#accuracy-tracking)
- [Design Decisions](#design-decisions)
- [API Documentation](#api-documentation)
- [Development](#development)
- [Testing](#testing)
- [Deployment](#deployment)

## Overview

This system provides:

- **A Transaction Ledger**
  This allows the user to create and track accounts, transactions and balances. Transaction creation is an atomic operation,
  and transactions are immutable once created. ACID guarantees are upheld via a backend PostgreSQL db.
- **Balance Predictions**
  The system can forecast future account balances within a range, with a confidence score. The prediction algorithm is based
  on merchant name fuzzy matching, transaction pattern detection, and simple linear regression.
- **Prediction Accuracy Tracking**
  The system can calculate the accuracy of predictions and maintain prediction metrics per account.

## Quick Start

### Prerequisites

- Java 17+
- Docker & Docker Compose
- Minikube (for Kubernetes deployment)
- Gradle 8.5+

### Local Development (Docker Compose)

```bash
# 1. Clone and build
./gradlew clean build

# 2. Start all services
docker-compose up -d

# 3. Access the API documentation
open http://localhost:8080/swagger-ui.html

# 4. Run basic test script
./scripts/test-predictions.sh 
```

**Services Available:**

- API Gateway: http://localhost:8080
- Ledger Service: http://localhost:8081
- Prediction Service: http://localhost:8082
- Accuracy Service: http://localhost:8083
- Grafana Dashboard: http://localhost:9000 (login: admin/admin)
- PostgreSQL: localhost:5432

## Architecture

### Microservices Design

```
┌─────────────────────────────────────────────────┐
│              External Clients                   │
└─────────────────┬───────────────────────────────┘
                  │ 
          ┌───────▼────────┐
          │  API Gateway   │  Port 8080
          └───────┬────────┘
                  │
    ┌─────────────┼───────────────┐
    │             │               │
┌───▼──────┐   ┌──▼────────┐   ┌──▼────────┐
│ Ledger   ◄───► Prediction◄───► Accuracy  │
│ Service  │   │  Service  │   │ Service   │
└────┬─────┘   └───┬───────┘   └───────────┘
     │             │    
     └─────────────┘      Prometheus
            │             Grafana
     ┌──────▼──────┐  
     │  PostgreSQL │
     └─────────────┘
```

**Services**

- Ledger Service - Account management, transaction recording, balance calculation
- Prediction Service - Balance predictions and prediction management
- Accuracy Service - Prediction accuracy verification, accuracy metrics
- API Gateway - Request routing, error handling
- PostgreSQL - Shared db
- Prometheus - Metric scraping
- Grafana - Metrics dashboard

## Prediction Logic

The prediction system uses a hybrid approach combining pattern detection and liner regression analysis. The two approaches
are applied and a weighted average result is given, based on the confidence of each.

### 1. Fuzzy Matching Pattern Detection

Transaction descriptions vary by merchant and location, eg:

```
"STARBUCKS #12345 Ormeau Rd"
"STARBUCKS #67890 Belfast"
"STARBUCKS.COM #11223 University"
```

We apply the [Jaro-Winkler similarity algorithm](https://en.wikipedia.org/wiki/Jaro–Winkler_distance) to group similar transactions. This is available in the Apache library [org.apache.commons.text](https://commons.apache.org/proper/commons-text/)

```java
// Normalize descriptions:
normalize("STARBUCKS #12345 Ormeau Rd") == "STARBUCKS ORMEAU RD"
normalize("STARBUCKS.COM #11223 University") == "STARBUCKS UNIVERSITY"

// Calculate similarity score
JARO_WINKLER.apply(normalized1, normalized2) == 0.851
```

The Jaro-Winkler algorithm gives a similarity score from 0 - 1, so we say any score over 0.85 (85%) is a match. This algorithm
gives higher ratings to similar prefixes, so this works well for merchant names. Given more time or production scale we could
also consider other fuzzy matching algorithms, or a machine learning approach.

We group transactions by a normalized version of their description, which has a fuzzy match. Eg in the example above, both
Starbucks transactions would be in the group "STARBUCKS ORMEAU RD".

Grouping transactions has a worst case performance of O(n²) which is ok for the scale of this example (hundreds of transactions).
If performance was an issue, we could consider a dynamic programming or reverse indexed approach, or a multi-threaded algorithm.

### 2. Pattern Analysis

Once transactions are grouped by canonical description, we analyse recurring patterns. The Mean, standard deviation and
[Coefficient of Variation](https://en.wikipedia.org/wiki/Coefficient_of_variation) are calculated using the Apache library [apache.commons.math3.stat](https://commons.apache.org/proper/commons-math/userguide/stat.html).

First we try to detect patterns in individual transactions, by mean interval. We reject those groups with too few transactions,
or too much variance in intervals or amounts. We also calculate a confidence score in the range 0.0 - 1.0. Examples detected
with this approach are typically mortgage payments, salary or a weekly grocery shop.

```java
// Detect frequency from intervals between transactions, reject those with no clear pattern
intervals = [30, 31, 29, 30]
meanInterval == 30
patternFrequency == MONTHLY

// calculate mean, stdDev, relative std dev for amounts, reject those with too much variance
amounts = [-100.00, -110.00, -125.00, -75.00]
cv = stdDev / mean == 0.08 // < 20% tolerance, so valid group

// Calculate confidence based on interval consistency and amount consistency
// Always at least 50%
confidence = (intervalConfidence + amountConfidence) / 2
```

Now try to detect patterns in transactions grouped by week. Eg regular corner shop visits or lunch purchases that don't fit into
the pattern above, but average out over a week.

```java
// Group transactions into weeks
"Acme Sandwich Shop"
  "2025 week 12": [-8.50, -6.50, -7.00, -2.20]
  "2025 week 13": [-10.00, -5.50, -4.50]

// Now traverse weeks in prediction range, calclating totals.
// reject groups with too many blank weeks or too much variance
"2025 week 12": -24.20
"2025 week 13": -20.00
"2025 week 14": null
"2025 week 15": -22.00

// Calculate confidence based on amount consistency
// Always at least 50%
confidence = max(0.5, 1 - cv)
```

Given more time this would be explored further, e.g. group by month, quarter.

### 3. Pattern Based Balance Prediction

We then predict balance via the Pattern Strategy by calculating the number of occurrences of each pattern between now and the
prediction date.

A range is given, based on the standard deviation of each pattern amount, and the mean confidence score of each pattern is included.

```java
for (DetectedPattern pattern : patterns) {
  projectedChange += averageAmount * expectedOccurrences;
  projectedLowChange += (averageAmount - stdDev) * expectedOccurrences;
  projectedHighChange += (averageAmount + stdDev) * expectedOccurrences;
}

confidence = totalConfidence / totalPatterns;
```

### 4. Linear Regression

The second approach is a simple linear regression of the transaction amounts over time. This uses SimpleRegression from
[apache.commons.math3.stat](https://commons.apache.org/proper/commons-math/userguide/stat.html).

Transactions are sorted by timestamp, and arranged into two series of

- x: days from first transaction
- y: running total of amounts

```java
// extract y and x values from sorted transaction list
"Salary week 1", "01 July", 1000,
"Grocery shop", "02 July", -100,
"Rent", "04 July", -550,
"Service Car", "05 July", -320,
"Salary week 2", "08 July", 1000

regressionData = [0, 1000], [1, 900], [5, 350], [6, 20], [7, 1020]
regression.addData(regressionData);

return {
    regression.getSlope(),
    regression.getSlope() - regression.getSlopeConfidenceInterval(),
    // etc
}
```

Balances are predicted via the slope, with high and low estimates for a 95% confidence interval. [R squared](https://en.wikipedia.org/wiki/Coefficient_of_determination) is calculated
to assess how good the fit is, and calculate the prediction confidence score.

If the transaction count is low, we reduce the prediction confidence score.

```java
projectedChange = slope * daysFromLastTransaction;
projectedLowChange = slopeLow * daysFromLastTransaction;
projectedHighChange = slopeHigh * daysFromLastTransaction;

confidence = min(0.9, rSquared)
if (transactionCount < 10) {
  confidence = confidence * 0.8 
}
```

### 5. Combining Predictions

The final prediction combines both above approaches with a weighted average. If either prediction has less than 40% confidence,
we use the other. If both are low confidence, we use the pattern based prediction.

### Example Prediction

Example calculation (ignores low and high bounds for brevity)

```
Current Balance: £5,000
Predict For: 30 days from now

Detected Patterns:
- "SALARY" (monthly, £3,000, stddev: 0, confidence: 0.95)
- "RENT" (monthly, -£1,500, stddev: 0, confidence: 0.98)
- "SAINSBURYS" (weekly, -£250.00, stddev: 20, confidence: 0.85)
- "CO OP" (weekly, -£200.00, stddev: 20, confidence: 0.85)

Pattern Based Prediction:
  Patterns: (£3,000 * 1) + (-£1,500 * 1) + (-£250.00 * 4) + (-£200.00 * 4)
  Projected Change: £3000.00 - £15 - £1500 - £800 - £1000 = £-315.00
  Confidence: 0.92
  
Regression Based Prediction:
  Slope: -£25/day
  daysFromLast: 30
  projectedChange: £-750
  Confidence: 0.7

Calculation:
  Current Balance: £5000
  Pattern Based Prediction:
    Projected Change = -£315.00
    Confidence = 0.92
    Weight = 0.92 / (0.7 + 0.92) = 0.57
  Regression Based Prediction:
    Projected Change = -£750.00
    Confidence = 0.7
    Weight = 0.43
  Prediction: £5000 - (£315 * 0.57) - (£750 * 0.43)
  = £5000 - £179.55 - £322.50
  = £4497.95
  Confidence: 0.30 + 0.52 = 82%
```

## Accuracy Tracking

The Accuracy service simply compares the balance at a specific date with the predicted balance for that date. It then
calculates the error percentage and calls the Prediction Service to write this back to its db.

> **NOTE**: For testing and demo purposes, it is possible to create transactions with a future date, and use these to
> test the accuracy logic. This functionality is enabled via a feature flag.

### Prediction Accuracy scenario

```
Scenario: Balance prediction for 1 month in the future 

Prediction Made (2025-12-31):
  - For date: 2026-01-31
  - Predicted: £5,000
  - PredictedLow: £4,500
  - PredictedHigh: £5,500
  - Confidence: 0.92

Actual Balance (2026-01-31):
  - Amount: £5,100

Accuracy Calculation:
  - Error: |5100 - 5000| = £100
  - Error %: (100 / 5000) * 100 = 2%
```

## Design Decisions

### Microservices

I decided on a microservice approach, as opposed to a single Java monolith.

- The prediction logic is potentially compute heavy, and can scale independently of other services.
- The ledger service is finance focused, whereas prediction and accuracy services focus on analytics.
- A separate Accuracy and Prediction service allow expansion or technology changes, eg Python for ML
- The critical ledger service will remain isolated from any failures in other services.

This approach and the demo nature of the product led to a few other decisions:

### OpenAPI generated APIs and REST

I defined the REST apis in YAML, and generated code with the gradle plugin. This gives a contract based approach to
service communication, with auto-generated code for clients and servers. This is a well-supported and well-documented
approach, and leads to less boilerplate, along with type safe API calls. API documentation also comes out of the box.

Due to time constraints, some shared REST models and resources mean the services are still tightly coupled in some areas.

I also chose REST with Spring Boot RestClient (synchronous) for all inter service communication. Given the loads involved,
the performance is perfectly adequate. Synchronous REST is also much easier to work with and debug, due to the lack of
reactive code. REST also has simpler cli tooling than GRPC (eg curl etc).

In a production or enterprise scale environment we could instead use GRPC for inter service api calls, or a queue based
approach for async service -> service updates. If balance predictions are lengthy, an async completion update could be
made via webhook.

```
openapi/
├── api/
│   ├── accuracy-api.yaml
│   ├── api-gateway.yaml
│   ├── common-components.yaml
│   ├── ledger-api.yaml
│   ├── prediction-api.yaml
│   ├── components/                 # shared api models
│   └── resources/                  # api resource paths
├── clients
│   ├── build/generated/            # generated code for each service client
│   └── build.gradle                # build file
└── models
    ├── build/generated/            # generated code for shared models
    └── build.gradle                # build file
```

### Shared Postgres Instance

The ledger and prediction services share one Postgres instance, a common Microservice anti-pattern.

This does mean the services are not fully independent. However, the tradeoff is that this simplifies development and
deployment, and is adequate for our purposes.

The services do not share schemas or tables at the db level, and all service communication is via REST API calls. In a
production or enterprise scale environment, we could easily split this to one db per service.

### Single-Entry Ledger Accounting

The ledger service uses simple debit/credit tracking as opposed to full double-entry. This was again due to time
constraints, and in an effort to simplify the balance and prediction logic.

A production system would implement double-entry bookkeeping, with separate ledger accounts, credit and debit for every
transaction and a full audit trail etc.

### Other features not implemented due to time constraints

- The API Gateway could be expanded considerably. E.g. with oAuth or rate limiting.
- We assume that the timezone is always UTC
- We could consider a more complex regression model, or even a neural net based predictor
- Transaction grouping could use ML or AI based semantic labelling or improved fuzzy matching
- Seasonal pattern detection was not considered
- Caching for hot accounts or balance calculations was not considered

## API Documentation

### Swagger UI

Access interactive API documentation: [Swagger UI](http://localhost:8080/swagger-ui.html)

### Example Workflows

#### Create Account and Add Transactions

```bash
# Create account
ACCOUNT=$(curl -s -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"name": "My Savings"}' \
  | jq -r '.id')

# Add recurring transaction (salary)
curl -X POST http://localhost:8080/api/accounts/$ACCOUNT/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "transactionTimestamp": "2025-12-01T09:00:00Z",
    "amount": 5000.00,
    "description": "BIG CORP PAYMENT 12345"
  }'
```

#### 2. Predict Future Balance

```bash
# Predict balance 30 days from now, based on last 6 months (default)
curl "http://localhost:8080/api/accounts/$ACCOUNT/predictions/predict?predictFor=2026-01-30T00:00:00Z"

# Response:
{
  "accountId": "...",
  "predictedFor": "2025-01-30T00:00:00Z",
  "expectedBalance": 10739.19,
  "lowBalance": 9739.19,
  "highBalance": 11739.19,
  "confidence": 0.87,
  "basis": "Trend-based: Linear regression on 9 data points (R²=0.61, slope=70.55/day)"
}
```

#### 3. Verify Predictions

```bash
# Verify predictions (when future date arrives)
curl -X POST "http://localhost:8080/api/accounts/$ACCOUNT/accuracy/verify" 

# Verify one prediction
curl -X POST "http://localhost:8080/api/accounts/$ACCOUNT/accuracy/verify?predictionId=$PREDICTIONID" 

# Get accuracy metrics
curl "http://localhost:8080/api/accounts/$ACCOUNT/accuracy"
{
  "accountId": "...",
  "totalPredictions": 10,
  "verifiedPredictions": 8,
  "averageErrorPercentage": 3.2,
  "medianErrorPercentage": 2.1
}
```

## Development

### Project Structure

```
transaction-ledger/
├── openapi/                      # OpenAPI specifications and generated code
├── common/                       # Shared exceptions and exception handler
├── ledger-service/               # Ledger microservice
├── prediction-service/           # Prediction microservice
├── accuracy-service/             # Accuracy tracking microservice
├── api-gateway/                  # API Gateway
├── gradle/                       # Gradle Wrapper and additional build scripts
├── k8s/                          # Kubernetes manifests
├── scripts/                      # Deployment and test scripts
└── docker-compose.yml            # Local development
```

### Build Commands

```bash
# Clean build
./gradlew clean build

# Build all docker images
./gradlew buildDocker
# Build docker container for service

./gradlew :ledger-service:buildDocker

# Run static analysis
./gradlew check -x test

# Generate OpenAPI client and model code
./gradlew :openapi:clients:build

# Generate Rest Server code for one service
./gradlew :ledger-service:openapiGenerate
```

### Code Quality

The project uses three static analysis tools:

- **SpotBugs**: Detects potential bugs and code smells
- **PMD**: Checks code quality and best practices
- **Checkstyle**: Enforces coding standards and style

Run analysis:

```bash
./gradlew check

# View reports
open */build/reports/spotbugs/main.html
open */build/reports/pmd/main.html
open */build/reports/checkstyle/main.html
```

## Testing

```bash
# Run all tests
./gradlew test

# Run tests for specific service
./gradlew :prediction-service:test

# Run integration tests
./gradlew integrationTest
./gradlew ledger-service:integrationTest

# Run with coverage
./gradlew test jacocoTestReport
```

### Manual Testing

The following bash script assumes the service is running at http://localhost:8080 and will perform a full end-to-end test.

```bash
# Run prediction scenarios
./scripts/test-predictions.sh
```

## Deployment

This section will deploy the services to a local [Minikube](https://minikube.sigs.k8s.io/docs/start/) cluster, under the namespace **ledger**.

### Kubernetes (Minikube)

```bash
# Start Minikube
minikube start

# Deploy everything
./scripts/k8s-deploy.sh

# Expose service on port 8080 (execute in a separate terminal)
minikube tunnel

# Alternatively, Port forward for local access
./scripts/k8s-port-forward.sh

# Undeploy
./scripts/k8s-undeploy.sh
```

### Additional Production Features

Due to time constraints, the Minikube deployment does not include any monitoring features. The docker-compose
environment will spin up a Prometheus and Grafana instance and display a Spring dashboard for each service.

This is available at [http://localhost:9000](http://localhost:9000) with the login admin/admin

As well as metric monitoring, Additional production features for this environment could include service discovery, 
tracing, log aggregation or a service mesh.

## Questions?

Questions or comments to:

- James McCullough <j.mccullough.home@gmail.com>
