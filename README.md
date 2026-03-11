# Selenium XPath Auto-Fixer

A Java library that **auto-corrects broken XPaths** during Selenium execution. When your XPath fails to find an element, it automatically tries alternative locators derived from the failed XPath—no more brittle locators breaking your tests.

## Features

- **Auto-correction on failure**: When `findElement(By.xpath(...))` fails, automatically tries:
  - Removing index predicates (e.g., `//div[3]` → `//div`)
  - Relaxing `@id` to `contains(@id,'partial')`
  - Relaxing `@class` to `contains(@class,'partial')`
  - Text-based fallbacks: `//*[contains(text(),'...')]`
  - CSS selector equivalents
  - Tag + partial attribute combinations

- **Stale element recovery**: `ResilientWebElement` re-finds elements when they go stale using the cached locator

- **DOM reader utility**: `DomReader` for debugging and alternative locator generation

## Requirements

| Requirement | Version |
|-------------|---------|
| **Java** | 17+ |
| **Selenium** | 4.15.0 |
| **Maven** | 3.6+ |

**Prerequisites:** Chrome browser and ChromeDriver (or set `webdriver.chrome.driver` system property).

## Installation

### Maven

```xml
<dependency>
    <groupId>com.xpathfixer</groupId>
    <artifactId>selenium-xpath-fixer</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Build from source

```bash
cd selenium-xpath-fixer
mvn clean package
```

This produces:
- `target/selenium-xpath-fixer-1.0.0.jar` — library JAR (use with Selenium on classpath)
- `target/selenium-xpath-fixer-1.0.0-with-deps.jar` — fat JAR with Selenium bundled

## Quick Start

```java
import com.xpathfixer.ResilientWebDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

WebDriver rawDriver = new ChromeDriver();
WebDriver driver = new ResilientWebDriver(rawDriver);

driver.get("https://example.com");

// Auto-corrects if the XPath breaks (e.g., index changed, ID changed)
driver.findElement(By.xpath("//button[@id='submit-btn']")).click();
driver.findElement(By.xpath("//div[3]/span[@class='label']")).getText();
```

## Usage

### Option 1: Wrap your WebDriver (recommended)

```java
import com.xpathfixer.ResilientWebDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

WebDriver rawDriver = new ChromeDriver();
WebDriver driver = new ResilientWebDriver(rawDriver);

driver.get("https://example.com");

// This will auto-correct if the XPath breaks (e.g., index changed, ID changed)
driver.findElement(By.xpath("//button[@id='submit-btn']")).click();
driver.findElement(By.xpath("//div[3]/span[@class='label']")).getText();
```

### Option 2: One-off retry with plain WebDriver

```java
import com.xpathfixer.ResilientBy;
import org.openqa.selenium.WebDriver;

WebElement el = ResilientBy.findWithRetry(driver, "//button[@id='dynamic-id-12345']");
```

### Option 3: DOM reader for debugging

```java
import com.xpathfixer.DomReader;

DomReader dom = new DomReader(driver);
String summary = dom.getDomSummary(3);  // Get DOM structure (depth 3)
List<WebElement> buttons = dom.findByRoleAndText("button", "Submit");
```

## How it works

1. **First attempt**: Uses your original XPath as-is
2. **On failure**: `XPathFixer` parses the failed XPath and generates alternatives:
   - Strips `[1]`, `[2]`, etc. (indices often shift)
   - Converts `@id='btn-abc123'` → `contains(@id,'btn-')`
   - Converts `@class='btn primary'` → `contains(@class,'primary')`
   - Extracts text and tries `//*[contains(text(),'Submit')]`
   - Tries CSS: `button#submit-btn`
3. **Returns** the first element found by any alternative

## Common XPath issues solved

| Problem | Fix applied |
|---------|-------------|
| Dynamic IDs (`id="item-48291"` changes) | `contains(@id,'item-')` |
| Index shifted (`//div[3]` → element moved) | Remove index: `//div` |
| Class order changed | `contains(@class,'primary')` |
| Stale element after DOM update | Re-find using cached locator |
| Partial attribute match | `contains(@attr,'value')` |

## Running the sample

```bash
# 1. Build the library first
mvn clean package

# 2. Run the sample
mvn exec:java -f sample/pom.xml
```

The sample demonstrates Google search automation and DOM inspection. See [SAMPLE_USAGE.md](SAMPLE_USAGE.md) for JAR locations and detailed sample code.

## Project structure

```
selenium-xpath-fixer/
├── pom.xml
├── src/main/java/
│   ├── SampleUseCase.java
│   └── com/xpathfixer/
│       ├── XPathFixer.java       # Core: parses failed XPath, generates alternatives
│       ├── ResilientWebDriver.java
│       ├── ResilientWebElement.java
│       ├── ResilientBy.java
│       └── DomReader.java
├── sample/
│   └── pom.xml
└── target/
```

## License

MIT
