#!/bin/bash

cd "$(dirname "$0")"

if [ -z "$JAVA_HOME" ]; then
    if [ -f "/opt/homebrew/opt/openjdk@11/bin/java" ]; then
        export JAVA_HOME="/opt/homebrew/opt/openjdk@11"
        export PATH="$JAVA_HOME/bin:$PATH"
    fi
fi

echo "正在启动咖啡点餐系统后端服务..."
echo "服务地址: http://localhost:8080"
echo "H2控制台: http://localhost:8080/h2-console"
echo ""

mvn spring-boot:run
