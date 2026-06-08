#!/bin/bash

cd "$(dirname "$0")"

PORT=8082

echo "正在启动后厨管理后台..."
echo "访问地址: http://localhost:$PORT"
echo ""

if command -v python3 &> /dev/null; then
    python3 -m http.server $PORT
elif command -v python &> /dev/null; then
    python -m SimpleHTTPServer $PORT
else
    echo "未找到 Python，请使用其他方式启动静态文件服务器"
    echo "或者直接在浏览器中打开 index.html"
fi
