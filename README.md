# Лабораторна робота №5: Багатомовна розробка на JVM (Java 25 + Kotlin Interop, JSpecify та Coroutines)

**Дисципліна:** Розробка програмного забезпечення на платформі Java  

**Виконав:** Студент групи ІО-44, Чмуленко Владислав  

**Номер залікової книжки:** 4421  

**Варіант:** $V = 4421 \bmod 3 = 2$ (Оптимізатор динамічного каталогу та цінових стратегій `ProductCatalogOptimizer`)

---

## Опис реалізації

У межах лабораторної роботи побудовано гібридний мультимовний застосунок на базі **Java 25 LTS** та **Kotlin 2.3.0** з єдиним цільовим рівнем байткоду (`major version: 69`):

* **Контракт Null-Safety (`JSpecify`) та доменні моделі Java (`ua.kpi.comsys.polyglot.java`):**
    * пакет позначено анотацією `@NullMarked` у `package-info.java`, що встановлює ненульову семантику типів за замовчуванням на межі Java–Kotlin;
    * реалізовано незмінні записи `ProductBatchQuery` (із компактним конструктором валідації через `Objects.requireNonNull`) та `PricingSummary`;
    * у `JavaProductRepository` метод `findBasePrice(long productId)` явно розмічено `@Nullable` (імітує блокуючий I/O-запит тривалістю 150–250 мс та повертає `null` для невідомих ID), що змушує компілятор Kotlin у режимі `-Xjspecify-annotations=strict` обов'язково обробляти відсутність значення.
* **Kotlin-шар на корутинах та Java-friendly ABI (`ua.kpi.comsys.polyglot.kotlin`):**
    * `ProductCatalogOptimizer` використовує `LoomDispatcher` поверх віртуальних потоків (`Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`) та структуровану конкурентність (`coroutineScope` + `async` + `awaitAll`) для паралельного опитування цін товарів із підстановкою `defaultPrice` через оператор Елвіса `?:`;
    * для ідіоматичного виклику з Java без `.Companion` використано `@JvmStatic`, `@JvmOverloads` та `@Throws(IllegalArgumentException::class)` з поверненням `CompletableFuture<PricingSummary>`;
    * реалізовано Extension-функцію `JavaProductRepository.storeHeader()`, яка викликається з Java як статичний метод `RepositoryExtensionsKt.storeHeader(repository)`.
* **Клієнтський застосунок та тестування (`HybridApp`, `PolyglotInteropTest`):**
    * реалізовано Java 25 клієнт `ua.kpi.comsys.java.HybridApp` та набір модульних JUnit 5 тестів, що перевіряють міжмовну взаємодію, валідацію параметрів, роботу `@JvmOverloads` та паралельне виконання на віртуальних потоках.

---

## Інструкція зі збірки, запуску та верифікації байткоду

### Передумови
Для локальної збірки та запуску проєкту необхідно мати встановлені:
* **Java Development Kit (JDK)** версії 25;
* **Git** для клонування репозиторію.

Перевірити активну версію Java у терміналі можна командою:

```bash
java -version
```

### Покроковий запуск через консоль (Gradle Wrapper)

Проєкт використовує Gradle Wrapper, тому попереднє встановлення Gradle у систему не потрібне.

1. **Клонуйте репозиторій та перейдіть у директорію проєкту:**

```bash
git clone https://github.com/Miniv812/platform-java-lab5.git
cd platform-java-lab5
```

2. **Виконайте очищення, мультимовну збірку та запуск усіх модульних тестів:**

* Для **Windows (PowerShell / CMD)**:

```powershell
.\gradlew.bat clean build
```

* Для **Linux / macOS / Git Bash**:

```bash
./gradlew clean build
```

3. **Запустіть головний гібридний застосунок (`HybridApp`):**

* Для **Windows (PowerShell / CMD)**:

```powershell
.\gradlew.bat run
```

* Для **Linux / macOS / Git Bash**:

```bash
./gradlew run
```

4. **Перевірте версію байткоду згенерованих Kotlin-класів (`major version: 69` = Java 25):**

* Для **Windows (PowerShell)**:

```powershell
javap -v .\build\classes\kotlin\main\ua\kpi\comsys\polyglot\kotlin\ProductCatalogOptimizer.class | Select-String "major version"
```

* Для **Linux / macOS / Git Bash**:

```bash
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/ProductCatalogOptimizer.class | grep "major version"
```

5. **Перегляд детального HTML-звіту про тестування:**
   Після виконання `build` або `test` згенерований звіт JUnit 5 доступний у файлі:
   `build/reports/tests/test/index.html` (відкривається у будь-якому веббраузері).

### Запуск через IntelliJ IDEA
1. Відкрийте проєкт через `File` → `Open...` та оберіть кореневу папку репозиторію (`build.gradle.kts`).
2. Дочекайтеся завершення синхронізації Gradle (`Load Gradle Changes`).
3. Для запуску застосунку відкрийте `src/main/java/ua/kpi/comsys/java/HybridApp.java` та натисніть зелену іконку запуску біля методу `main()`.
4. Для запуску тестів відкрийте `src/test/java/ua/kpi/comsys/polyglot/PolyglotInteropTest.java` та запустіть клас тестів.

---

## Результати роботи

### Запуск головного застосунку `HybridApp` (`.\gradlew.bat run`)
<img width="974" height="228" alt="изображение" src="https://github.com/user-attachments/assets/32fe9d3e-a4c4-4b53-8ab6-58360a7f113f" />

### Верифікація версії байткоду Kotlin (`javap -v` → `major version: 69`)
<img width="974" height="57" alt="изображение" src="https://github.com/user-attachments/assets/97672041-3063-4bdc-a95e-53d1d51cfca1" />

### Запуск юніт-тестів у IntelliJ IDEA
<img width="974" height="320" alt="изображение" src="https://github.com/user-attachments/assets/8805a7cd-ac62-4bb9-b4b8-d38f0d263a6b" />

### Збірка та виконання тестів у консолі через Gradle
<img width="974" height="127" alt="изображение" src="https://github.com/user-attachments/assets/817f24e2-e805-4335-b045-4e3076bdf82c" />

### Згенерований HTML-звіт JUnit 5 (`build/reports/tests/test/index.html`)
<img width="974" height="344" alt="изображение" src="https://github.com/user-attachments/assets/e765fe7f-3a80-44ab-94eb-f890764b8e69" />
