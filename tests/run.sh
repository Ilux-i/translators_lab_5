#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
jar=target/translator.jar
if [ ! -f "$jar" ]; then
    echo "Сначала соберите JAR командой sh build.sh" >&2
    exit 1
fi

mkdir -p tests/logs
tmp=$(mktemp -d)
trap 'rm -f "$tmp/out" "$tmp/err" "$tmp/want"; rmdir "$tmp"' EXIT
total=0
failed=0
while IFS='|' read -r name expected_code answer; do
    src="tests/cases/$name.src"
    log="tests/logs/$name.log"
    : > "$tmp/want"
    if [ -n "$answer" ]; then
        printf '%b\n' "$answer" > "$tmp/want"
    fi

    code=0
    java -jar "$jar" -test "$src" > "$tmp/out" 2> "$tmp/err" || code=$?
    {
        printf 'Исходная программа\n'
        cat "$src"
        printf '\nКод завершения — %s\n' "$code"
        cat "$tmp/err"
        printf 'Ответ\n'
        if [ -s "$tmp/out" ]; then
            cat "$tmp/out"
        else
            echo "(пустой вывод)"
        fi
    } > "$log"

    total=$((total + 1))
    if [ "$code" = "$expected_code" ] && cmp -s "$tmp/want" "$tmp/out" &&
        grep -q "^$code — " "$tmp/err"; then
        echo "OK  $name"
    else
        failed=$((failed + 1))
        echo "FAIL  $name — проверьте код, ответ и диагностику в $log" >&2
        diff -u "$tmp/want" "$tmp/out" || true
    fi
done < tests/expected.txt
echo "Пройдено $((total - failed)) из $total. Логи в tests/logs/"
[ "$total" -gt 0 ] && [ "$failed" -eq 0 ]
