#!/bin/bash

echo "=== Predictive Transaction Ledger Test ==="

BASE_URL="http://localhost:8080/api"

# Create account
echo -e "\n1. Creating account..."
ACCOUNT_RESPONSE=$(curl -s -X POST $BASE_URL/accounts \
  -H "Content-Type: application/json" \
  -d '{"name": "Accuracy Test Account"}')

ACCOUNT_ID=$(echo $ACCOUNT_RESPONSE | jq -r '.id')
echo "   Account created: $ACCOUNT_ID"

add_months_transactions() {
  DATE="$1"
  TAG="$2"
  # Monthly salary (always on 1st)
  curl -s -X POST $BASE_URL/accounts/$ACCOUNT_ID/transactions \
    -H "Content-Type: application/json" \
    -d "{
      \"transactionTimestamp\": \"$DATE\",
      \"amount\": 3000.00,
      \"description\": \"Big Corp payment #$TAG\"
    }" > /dev/null
  echo "   Added salary for $DATE"

  # Monthly rent (always on 5th)
  RENT_DATE=$(date -u -v-${i}m -v-5d +%Y-%m-01T09:00:00Z)
  curl -s -X POST $BASE_URL/accounts/$ACCOUNT_ID/transactions \
    -H "Content-Type: application/json" \
    -d "{
      \"transactionTimestamp\": \"$RENT_DATE\",
      \"amount\": -1200.00,
      \"description\": \"Landlord co. #$TAG\"
    }" > /dev/null
  echo "   Added rent for $RENT_DATE"
}

add_grocery_shop() {
  DATE="$1"
  TAG="$2"
  AMOUNT=$((RANDOM % 80 + 40))
  curl -s -X POST $BASE_URL/accounts/$ACCOUNT_ID/transactions \
    -H "Content-Type: application/json" \
    -d "{
      \"transactionTimestamp\": \"$DATE\",
      \"amount\": -$AMOUNT.00,
      \"description\": \"Tesco #$TAG\"
    }" > /dev/null
}

# Add historical transactions (last 6 months)
echo -e "\n2. Adding historical transactions..."

for i in {6..1}; do
  DATE=$(date -u -v-${i}m +%Y-%m-01T09:00:00Z)
  add_months_transactions $DATE $i
done

# Weekly groceries (random amounts)
for i in {24..1}; do
  DAYS_AGO=$((i * 7))
  DATE=$(date -u -v-${DAYS_AGO}d +%Y-%m-%dT14:00:00Z)
  add_grocery_shop $DATE $DAYS_AGO
done
echo "   Added 24 weeks of grocery transactions"

# Get current balance
echo -e "\n3. Current balance:"
curl -s $BASE_URL/accounts/$ACCOUNT_ID/balance | jq '{balance: .balance, transactions: .transactionCount}'

# Make predictions for future dates
echo -e "\n5. Making predictions..."

# Predict for 1 month ahead
FUTURE_30=$(date -u -v+1m +%Y-%m-%dT00:00:00Z)
PAST_60=$(date -u -v-2m +%Y-%m-%dT00:00:00Z)
PRED_F30=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/predictions/predict?predictFor=$FUTURE_30&predictFrom=$PAST_60")
echo "   Prediction for 1 month ahead, based on last 2 months"
echo "$PRED_F30" | jq '{predicted: .predictedBalance, low: .predictedLow, high: .predictedHigh, confidence: .confidenceScore, basis: .predictionBasis}'
PRED_F30_ID=$(echo $PRED_F30 | jq -r '.id')

# Predict for 1 month ahead based on last year
FUTURE_30=$(date -u -v+1m +%Y-%m-%dT00:00:00Z)
PAST_YEAR=$(date -u -v-12m +%Y-%m-%dT00:00:00Z)
PRED_F30_Y=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/predictions/predict?predictFor=$FUTURE_30&predictFrom=$PAST_YEAR")
echo "   Prediction for 1 month ahead, based on last year"
echo "$PRED_F30_Y" | jq '{predicted: .predictedBalance, low: .predictedLow, high: .predictedHigh, confidence: .confidenceScore, basis: .predictionBasis}'
PRED_F30_Y_ID=$(echo $PRED_F30_Y | jq -r '.id')

# Predict for 3 months ahead
FUTURE_90=$(date -u -v+3m +%Y-%m-%dT00:00:00Z)
PRED_F90=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/predictions/predict?predictFor=$FUTURE_90&predictFrom=$PAST_60")
echo "   Prediction for 3 months ahead, based on last 2 months"
echo "$PRED_F90" | jq '{predicted: .predictedBalance, low: .predictedLow, high: .predictedHigh, confidence: .confidenceScore, basis: .predictionBasis}'
PRED_F90_ID=$(echo $PRED_F90 | jq -r '.id')

# Predict for 3 months ahead based on last year
FUTURE_90=$(date -u -v+3m +%Y-%m-%dT00:00:00Z)
PRED_F90_Y=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/predictions/predict?predictFor=$FUTURE_90&predictFrom=$PAST_YEAR")
echo "   Prediction for 3 months ahead, based on last year"
echo "$PRED_F90_Y" | jq '{predicted: .predictedBalance, low: .predictedLow, high: .predictedHigh, confidence: .confidenceScore, basis: .predictionBasis}'
PRED_F90_Y_ID=$(echo $PRED_F90_Y | jq -r '.id')

echo -e "\n6. Add more transactions..."

for i in {1..3}; do
  DATE=$(date -u -v+${i}m +%Y-%m-01T09:00:00Z)
  add_months_transactions $DATE
done

# Weekly groceries (random amounts)
for i in {1..12}; do
  DAYS=$((i * 7))
  DATE=$(date -u -v+${DAYS}d +%Y-%m-%dT14:00:00Z)
  add_grocery_shop $DATE $DAYS
done
echo "   Added 12 weeks of grocery transactions"

# Verify predictions
echo -e "\n7. Verifying predictions..."
VERIFIED_30=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/accuracy/verify?predictionId=$PRED_F30_ID")
echo "$VERIFIED_30" | jq '[.[] | {date: .predictedFor, from: .predictedFrom, predicted: .predictedBalance, actual: .actualBalance, error: .errorPercentage}]'

VERIFIED_30_Y=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/accuracy/verify?predictionId=$PRED_F30_Y_ID")
echo "$VERIFIED_30_Y" | jq '[.[] | {date: .predictedFor, from: .predictedFrom, predicted: .predictedBalance, actual: .actualBalance, error: .errorPercentage}]'

VERIFIED_90=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/accuracy/verify?predictionId=$PRED_F90_ID")
echo "$VERIFIED_90" | jq '[.[] | {date: .predictedFor, from: .predictedFrom, predicted: .predictedBalance, actual: .actualBalance, error: .errorPercentage}]'

VERIFIED_90_Y=$(curl -s -X POST "$BASE_URL/accounts/$ACCOUNT_ID/accuracy/verify?predictionId=$PRED_F90_Y_ID")
echo "$VERIFIED_90_Y" | jq '[.[] | {date: .predictedFor, from: .predictedFrom, predicted: .predictedBalance, actual: .actualBalance, error: .errorPercentage}]'

# Get accuracy metrics
echo -e "\n8. Accuracy metrics:"
curl -s "$BASE_URL/accounts/$ACCOUNT_ID/accuracy" \
  | jq '{totalPredictions: .totalPredictions, verifiedPredictions: .verifiedPredictions, avgError: .averageErrorPercentage, medianError: .medianErrorPercentage}'

# List all predictions
echo -e "\n9. All predictions:"
curl -s "$BASE_URL/accounts/$ACCOUNT_ID/predictions" \
  | jq '[.[] | {date: .predictedFor, from: .predictedFrom, predicted: .predictedBalance, actual: .actualBalance, verified: (.verifiedAt != null)}]'

echo -e "\n=== Test Complete ==="
echo "Account ID: $ACCOUNT_ID"
echo "View in Swagger UI: http://localhost:8080/swagger-ui.html"

