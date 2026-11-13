#!/bin/bash
set -e
awslocal sqs create-queue --queue-name staylink-booking-updates --region eu-west-2
echo "StayLink queue ready"
