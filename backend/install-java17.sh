#!/bin/bash

echo "======================================"
echo "Java 17 安装脚本"
echo "======================================"
echo ""

# 检测系统类型
if [[ "$OSTYPE" == "darwin"* ]]; then
    echo "检测到 macOS 系统"
    echo ""

    # 检查 Homebrew 是否安装
    if ! command -v brew &> /dev/null; then
        echo "❌ Homebrew 未安装，正在安装..."
        /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
    else
        echo "✅ Homebrew 已安装"
    fi

    echo ""
    echo "正在通过 Homebrew 安装 Java 17..."
    brew install openjdk@17

    echo ""
    echo "正在配置环境变量..."

    # 检测当前使用的 shell
    if [[ "$SHELL" == */zsh ]]; then
        SHELL_CONFIG="$HOME/.zshrc"
    else
        SHELL_CONFIG="$HOME/.bash_profile"
    fi

    # 添加到 PATH
    echo "" >> "$SHELL_CONFIG"
    echo "# Java 17 (OpenJDK)" >> "$SHELL_CONFIG"
    echo 'export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"' >> "$SHELL_CONFIG"
    echo 'export JAVA_HOME="/opt/homebrew/opt/openjdk@17"' >> "$SHELL_CONFIG"

    echo "✅ 已将 Java 17 添加到 $SHELL_CONFIG"
    echo ""
    echo "请执行以下命令使配置生效："
    echo "  source $SHELL_CONFIG"
    echo ""
    echo "或者重新打开终端窗口"

else
    echo "检测到 Linux 系统，推荐使用 SDKMAN 安装"
    echo ""

    # 检查 SDKMAN 是否安装
    if [[ ! -d "$HOME/.sdkman" ]]; then
        echo "正在安装 SDKMAN..."
        curl -s "https://get.sdkman.io" | bash
        source "$HOME/.sdkman/bin/sdkman-init.sh"
    else
        echo "✅ SDKMAN 已安装"
        source "$HOME/.sdkman/bin/sdkman-init.sh"
    fi

    echo ""
    echo "正在通过 SDKMAN 安装 Java 17..."
    sdk install java 17.0.9-tem
    sdk default java 17.0.9-tem

    echo ""
    echo "✅ Java 17 安装完成"
fi

echo ""
echo "======================================"
echo "验证安装"
echo "======================================"

# 如果在 macOS 上刚安装，需要手动设置 JAVA_HOME
if [[ "$OSTYPE" == "darwin"* ]]; then
    export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"
    export JAVA_HOME="/opt/homebrew/opt/openjdk@17"
fi

echo ""
echo "当前 Java 版本："
java -version 2>&1 | head -1

echo ""
echo "JAVA_HOME: $JAVA_HOME"

echo ""
echo "======================================"
echo "下一步操作"
echo "======================================"
echo ""
echo "1. 如果刚安装完成，请执行："
if [[ "$OSTYPE" == "darwin"* ]]; then
    echo "   source $SHELL_CONFIG"
else
    echo "   source ~/.sdkman/bin/sdkman-init.sh"
fi
echo ""
echo "2. 验证 Java 版本："
echo "   java -version"
echo ""
echo "3. 编译项目："
echo "   cd /Users/cxw/Codes/chefs_way2/模板/springboot-init-master"
echo "   ./mvnw clean compile -DskipTests"
echo ""
echo "4. 启动应用："
echo "   ./mvnw spring-boot:run"
echo ""
