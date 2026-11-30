#!/bin/bash

# Demo script for VSpec

echo "VSpec Demo - v0.7.0 Semantic-First Foundation"
echo "==================="

# Build
echo "Building..."
./gradlew jar -q

# Demo commands
echo ""
echo "1. Compile sample.vspec"
java -jar build/libs/cdl-0.7.0.jar build sample.vspec
echo "Compilation facade completed; v0.7.0 does not write an IR artifact"

echo ""
echo "2. Generate OpenAPI from sample.vspec"
java -jar build/libs/cdl-0.7.0.jar gen openapi -i sample.vspec -o demo.openapi.yaml
echo "OpenAPI generated: demo.openapi.yaml"

echo ""
echo "3. Lint sample.vspec"
java -jar build/libs/cdl-0.7.0.jar lint sample.vspec

echo ""
echo "4. Format sample.vspec"
java -jar build/libs/cdl-0.7.0.jar fmt sample.vspec

echo ""
echo "Demo complete. Check demo.openapi.yaml"
