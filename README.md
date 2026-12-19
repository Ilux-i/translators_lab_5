# Лабораторная № 5. Транслятор языка варианта 51

Консольное приложение на Java 21 проверяет программу, строит абстрактное синтаксическое дерево (AST) и проверяет правила инициализации переменных. Циклы и операторы `print` не выполняются. Даже для бесконечного цикла разбор завершается после проверки исходного текста.

## Сборка и запуск

Для локальной сборки нужны JDK 21 и Maven. Выполните команды из корня проекта.

```sh
mvn package
```

### Интерактивный ввод

```sh
java -jar target/translator.jar
```

Введите программу целиком.

```text
while(a{0}<3){
    print(a);
    a++;
}
```

После последней строки нажмите Enter. В macOS и Linux завершите ввод сочетанием Ctrl+D на пустой строке. В Windows нажмите Ctrl+Z, затем Enter.

### Ввод из файла

Передайте путь к файлу в кодировке UTF-8 единственным аргументом.

```sh
java -jar target/translator.jar tests/cases/basic.src
```

Оба способа запуска для этого примера дают одну строку.

```text
0 — Программа корректна.
```

## Коды результата

Первая цифра совпадает с кодом завершения процесса. При успехе сообщение идёт в `stdout`, при ошибке — в `stderr`. Для ошибок в исходном тексте приложение указывает строку и столбец, считая с единицы.

| Код | Значение |
| --- | --- |
| 0 | Программа корректна |
| 1 | Пустой ввод, неверные аргументы или ошибка чтения либо записи |
| 2 | Лексическая ошибка, например недопустимый символ |
| 3 | Синтаксическая ошибка, например пропущенная скобка или точка с запятой |
| 4 | Семантическая ошибка при инициализации переменной |

В [missing-semicolon.src](tests/cases/missing-semicolon.src) после `print(x)` пропущена точка с запятой. Парсер обнаруживает ошибку на следующем токене `x`.

```text
3 — Синтаксическая ошибка (строка 3, столбец 5). Ожидалось ';', получено 'x'.
```

## Входной язык

Программа состоит из одного цикла `while` с непустым телом в фигурных скобках. Внутри разрешены вложенные циклы, вывод значения переменной `print(a);` и инкремент `a++;`. В условии слева стоит переменная, справа — переменная или целое число.

Все уровни вложенности используют общие имена. Запись `a{5}` задаёт начальное значение при первом появлении имени в тексте. Без инициализатора начальное значение равно нулю. Допустимы `b{2}++;` и `print(c{3});`, если `b` и `c` встречаются впервые. Повторная явная инициализация запрещена.

Имена `VAR` соответствуют выражению `[a-zA-Z_][a-zA-Z0-9_]*`, числа `INT` — `0|[1-9][0-9]*`. Слова `while` и `print` зарезервированы. Пробелы, табуляции и переводы строк между токенами пропускаются.

### Грамматика

Парсер загружает [расширенную грамматику](src/main/resources/grammar.txt) из лабораторной № 4. Правило 0 задаёт новый стартовый символ, а `ε` обозначает пустую цепочку.

```text
0: <S'> ::= <Program>
1: <Program> ::= <While>
2: <While> ::= WHILE LPAREN <Condition> RPAREN LBRACE <StmtList> RBRACE
3: <Condition> ::= <VarOperand> <CmpOp> <Operand>
4: <VarOperand> ::= VAR <InitOpt>
5: <InitOpt> ::= LBRACE INT RBRACE
6: <InitOpt> ::= ε
7: <Operand> ::= <VarOperand>
8: <Operand> ::= INT
9: <CmpOp> ::= LT
10: <CmpOp> ::= GT
11: <CmpOp> ::= NE
12: <CmpOp> ::= LE
13: <StmtList> ::= <Stmt> <StmtListTail>
14: <StmtListTail> ::= <Stmt> <StmtListTail>
15: <StmtListTail> ::= ε
16: <Stmt> ::= <Print>
17: <Stmt> ::= <Inc>
18: <Stmt> ::= <While>
19: <Print> ::= PRINT LPAREN <VarOperand> RPAREN SEMI
20: <Inc> ::= <VarOperand> INC SEMI
```

## Как работает SLR(1)-разбор

1. [Лексер](src/main/java/ru/smirnov/translator/lexer/Lexer.java) выделяет токены и запоминает их позиции. Конец ввода `EOF` соответствует символу `$` в таблице.
2. [Парсер](src/main/java/ru/smirnov/translator/parser/Parser.java) начинает с состояния `I0`. По состоянию на вершине стека и очередному токену он выбирает действие в [SLR-таблице](src/main/resources/slr-table.txt) из 39 состояний.
3. [Семантический анализатор](src/main/java/ru/smirnov/translator/semantic/SemanticAnalyzer.java) обходит [дерево программы](src/main/java/ru/smirnov/translator/ast/Program.java) в порядке появления переменных и проверяет инициализацию.

| Запись в таблице | Действие парсера |
| --- | --- |
| `s3` | Сдвинуть токен в стек, перейти в состояние 3 и прочитать следующий токен |
| `r5` | Свернуть правую часть правила 5 в `<InitOpt>`, построить узел и выполнить переход GOTO |
| `<InitOpt>=14` | После свёртки в `<InitOpt>` из состояния 7 перейти в состояние 14 |
| `acc` | Принять вход и передать дерево на семантическую проверку |
| Нет действия | Сообщить о синтаксической ошибке в позиции текущего токена |

## Тесты и логи

```sh
mvn test
```

[Spring Test и JUnit 5](src/test/java/ru/smirnov/translator/TranslatorIntegrationTest.java) проверяют 10 программ в обоих режимах ввода. Ещё две проверки охватывают отсутствующий файл и лишние аргументы. Для каждой программы тест сравнивает код завершения и оба потока с ожидаемым результатом. В [tests/logs](tests/logs) сохраняется одна строка фактического ответа, а исходный текст доступен в [tests/cases](tests/cases).

| Исходная программа | Сценарий | Код и лог |
| --- | --- | --- |
| [basic.src](tests/cases/basic.src) | Один цикл с `print` и `++` | [0 · basic.log](tests/logs/basic.log) |
| [nested.src](tests/cases/nested.src) | Вложенные циклы и сравнение переменных | [0 · nested.log](tests/logs/nested.log) |
| [initialization.src](tests/cases/initialization.src) | Инициализация перед `++` | [0 · initialization.log](tests/logs/initialization.log) |
| [infinite-ne.src](tests/cases/infinite-ne.src) | Бесконечный цикл с корректным синтаксисом | [0 · infinite-ne.log](tests/logs/infinite-ne.log) |
| [empty.src](tests/cases/empty.src) | Пустой ввод | [1 · empty.log](tests/logs/empty.log) |
| [lexical-error.src](tests/cases/lexical-error.src) | Символ `@` | [2 · lexical-error.log](tests/logs/lexical-error.log) |
| [missing-semicolon.src](tests/cases/missing-semicolon.src) | Пропущена `;` после `print` | [3 · missing-semicolon.log](tests/logs/missing-semicolon.log) |
| [empty-body.src](tests/cases/empty-body.src) | Пустой блок | [3 · empty-body.log](tests/logs/empty-body.log) |
| [unclosed-block.src](tests/cases/unclosed-block.src) | Отсутствует закрывающая скобка блока | [3 · unclosed-block.log](tests/logs/unclosed-block.log) |
| [duplicate-init.src](tests/cases/duplicate-init.src) | Повторная инициализация | [4 · duplicate-init.log](tests/logs/duplicate-init.log) |

## Docker

Сборка образа, интерактивный ввод и запуск с файлом из образа

```sh
docker build -t translator-lab5 .
docker run --rm -i translator-lab5
docker run --rm translator-lab5 tests/cases/basic.src
```

Тестовый образ загружает зависимости при сборке. Повторный запуск тестов работает без сети. На macOS и Linux подключите каталог логов, чтобы сохранить результаты на компьютере.

```sh
docker build --target tests -t translator-lab5-tests .
docker run --rm --network none -v "$PWD/tests/logs:/app/tests/logs" translator-lab5-tests
```
