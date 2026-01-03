CREATE TABLE balance_predictions (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    predicted_for TIMESTAMP NOT NULL,
    predicted_from TIMESTAMP NOT NULL,
    predicted_balance DECIMAL(19,2) NOT NULL,
    predicted_low DECIMAL(19,2),
    predicted_high DECIMAL(19,2),
    confidence_score DOUBLE PRECISION,
    prediction_basis VARCHAR(500),
    actual_balance DECIMAL(19,2),
    error_percentage DOUBLE PRECISION,
    predicted_at TIMESTAMP NOT NULL,
    verified_at TIMESTAMP
);

CREATE INDEX idx_predictions_account ON balance_predictions(account_id, predicted_for, predicted_from);
