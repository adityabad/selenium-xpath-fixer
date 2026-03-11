# JAR Download & Sample Use Case

## Where to Get the JAR

The JARs are built in your project. After running `mvn package` in `selenium-xpath-fixer`:

| File | Location | Use |
|------|----------|-----|
| **Library JAR** | `selenium-xpath-fixer/target/selenium-xpath-fixer-1.0.0.jar` | Add to classpath with Selenium |
| **Fat JAR** (with Selenium) | `selenium-xpath-fixer/target/selenium-xpath-fixer-1.0.0-with-deps.jar` | Standalone - includes all deps |
| **Copies in project root** | `selenium-xpath-fixer/selenium-xpath-fixer-1.0.0.jar` | Same as above |

---

## Sample Use Case

### Scenario
You're automating Google search and example.com. XPaths often break when:
- Google changes their DOM
- IDs are dynamic (e.g., `id="input-48291"`)
- Indices shift (`//div[3]` becomes `//div[4]`)

The XPath fixer automatically tries alternative locators when the original fails.

### Run the Sample

```bash
# 1. Build the xpath-fixer JAR first
cd selenium-xpath-fixer
mvn clean package

# 2. Run the sample (from selenium-xpath-fixer folder)
mvn exec:java -f sample/pom.xml
```

**Prerequisites:** Chrome browser + ChromeDriver (or set `webdriver.chrome.driver`)

### Sample Code (from `sample/src/main/java/SampleUseCase.java`)

```java
import com.xpathfixer.ResilientWebDriver;
import com.xpathfixer.ResilientBy;
import com.xpathfixer.DomReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

// 1. Wrap your driver - all findElement calls auto-correct on failure
WebDriver driver = new ResilientWebDriver(new ChromeDriver());
driver.get("https://www.google.com");

// If //textarea[@name='q'] breaks, fixer tries contains(), text-based, etc.
WebElement searchBox = driver.findElement(By.xpath("//textarea[@name='q']"));
searchBox.sendKeys("Selenium");
searchBox.submit();

// 2. One-off retry when you have a plain WebDriver
WebElement heading = ResilientBy.findWithRetry(driver, "//h1[contains(text(),'Example')]");
System.out.println(heading.getText());

// 3. DOM Reader for debugging broken XPaths
DomReader dom = new DomReader(driver);
String structure = dom.getDomSummary(3);  // See DOM structure
```

### Using the Fat JAR Directly

If you have the fat JAR and want to run your own class:

```bash
# Compile your class (with xpath-fixer on classpath)
javac -cp "selenium-xpath-fixer-1.0.0-with-deps.jar" YourTest.java

# Run
java -cp "selenium-xpath-fixer-1.0.0-with-deps.jar;." YourTest
```

On Linux/Mac use `:` instead of `;` in the classpath.
