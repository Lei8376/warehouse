#!/bin/bash
# 停止当前后端进程
echo "🔴 停止当前后端进程..."
pkill -f "com.warehouse.WarehouseApplication" 2>/dev/null
pkill -f "spring-boot:run" 2>/dev/null
sleep 2

# 设置Java环境
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH

echo "✅ Java version: $(java -version 2>&1 | head -1)"

# 进入后端目录并重新编译
cd /Users/sl8376/warehouse/backend

echo "🔨 重新编译中..."
mvn clean compile -q

if [ $? -ne 0 ]; then
  echo "❌ 编译失败！请检查错误信息"
  exit 1
fi

echo "✅ 编译成功！启动后端..."
mvn spring-boot:run
