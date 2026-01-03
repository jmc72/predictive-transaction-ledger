#!/bin/bash

kubectl port-forward -n ledger service/api-gateway 8080:8080
