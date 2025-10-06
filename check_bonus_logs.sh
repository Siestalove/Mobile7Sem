#!/bin/bash
# Скрипт для проверки логов бонусов в игре

ADB="/Users/jigi/Library/Android/sdk/platform-tools/adb"

echo "=== Мониторинг логов бонусов ==="
echo "Запустите игру на устройстве/эмуляторе и начните раунд"
echo "Нажмите Ctrl+C для остановки"
echo ""

# Проверяем, подключено ли устройство
if ! $ADB devices | grep -q "device$"; then
    echo "ОШИБКА: Устройство не подключено!"
    echo "Подключите устройство или запустите эмулятор"
    exit 1
fi

echo "Устройство подключено. Мониторинг логов..."
echo ""

$ADB logcat -c  # Очистить логи
$ADB logcat | grep -E "GameFragment.*(bonus|Bonus|BONUS|Settings loaded|Game started|Spawning)"
