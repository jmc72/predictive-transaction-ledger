#!/bin/bash

kubectl scale --replicas=0 deployment/"$1" -n ledger
sleep 1
kubectl scale --replicas=2 deployment/"$1" -n ledger
