#!/bin/bash

echo "Use minikube docker env"
eval $(minikube docker-env)

echo "Build images with docker env"
./gradlew clean buildDocker

echo "Apply kubectl scripts"
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secrets.yaml

kubectl apply -f k8s/postgres/
kubectl wait --for=condition=ready pod -l app=postgres -n ledger --timeout=120s

kubectl apply -f k8s/ledger-service/
kubectl apply -f k8s/prediction-service/
kubectl apply -f k8s/accuracy-service/
kubectl apply -f k8s/api-gateway/

kubectl get all -n ledger

